package com.stride.app.ui.share

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.ui.detail.ShareUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShareCardUiState(
    val activity: Activity? = null,
    val points: List<RoutePoint> = emptyList(),
    val units: UnitSystem = UnitSystem.METRIC,
    val calendarMode: CalendarMode = CalendarMode.AD
)

sealed interface ShareCardEvent {
    data class Saved(val uri: Uri) : ShareCardEvent
    data class Share(val uri: Uri) : ShareCardEvent
    data object Failed : ShareCardEvent
}

@HiltViewModel
class ShareCardViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    activityRepository: ActivityRepository,
    settingsRepository: SettingsRepository,
    converter: BsDateConverter,
    dateProvider: AdDateProvider,
    private val dispatchers: DispatcherProvider,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val activityId: Long = savedStateHandle.get<Long>("id") ?: -1L
    private val bsAvailable = converter.toBs(dateProvider.today()) != null

    val uiState: StateFlow<ShareCardUiState> = combine(
        activityRepository.observeActivity(activityId),
        activityRepository.observePoints(activityId),
        settingsRepository.settings
    ) { activity, points, settings ->
        ShareCardUiState(
            activity = activity,
            points = points,
            units = settings.units,
            calendarMode = if (settings.calendarMode == CalendarMode.BS && bsAvailable) CalendarMode.BS else CalendarMode.AD
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShareCardUiState())

    private val _options = MutableStateFlow(CardOptions())
    val options: StateFlow<CardOptions> = _options.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val eventChannel = Channel<ShareCardEvent>(Channel.BUFFERED)
    val events: Flow<ShareCardEvent> = eventChannel.receiveAsFlow()

    fun update(transform: (CardOptions) -> CardOptions) = _options.update(transform)

    fun save(data: CardData, options: CardOptions) = export(data, options) { bitmap, name ->
        ImageExporter.saveToGallery(appContext, bitmap, name)?.let { ShareCardEvent.Saved(it) }
    }

    fun share(data: CardData, options: CardOptions) = export(data, options) { bitmap, name ->
        ImageExporter.writeCacheFile(appContext, bitmap, name)
            ?.let { ShareCardEvent.Share(ShareUtils.fileUri(appContext, it)) }
    }

    // Renders at full size off the main thread then hands the picture to the action
    private fun export(
        data: CardData,
        options: CardOptions,
        action: (android.graphics.Bitmap, String) -> ShareCardEvent?
    ) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val event = withContext(dispatchers.io) {
                var bitmap: android.graphics.Bitmap? = null
                try {
                    bitmap = ShareCardRenderer.render(
                        appContext, data, options, ShareCardRenderer.fullSide(options.format)
                    )
                    val name = "stride_${activityId}_${options.format.name.lowercase()}_${System.currentTimeMillis()}.png"
                    action(bitmap, name)
                } catch (error: Exception) {
                    null
                } catch (error: OutOfMemoryError) {
                    null
                } finally {
                    bitmap?.recycle()
                }
            }
            eventChannel.send(event ?: ShareCardEvent.Failed)
            _busy.value = false
        }
    }
}
