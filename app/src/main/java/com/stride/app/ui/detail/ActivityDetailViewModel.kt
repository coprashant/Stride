package com.stride.app.ui.detail

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.gpx.GpxWriter
import com.stride.app.core.math.SplitCalculator
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ElevationSample
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.model.Split
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.displayTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DetailUiState(
    val isLoading: Boolean = true,
    val activity: Activity? = null,
    val points: List<RoutePoint> = emptyList(),
    val splits: List<Split> = emptyList(),
    val elevation: List<ElevationSample> = emptyList()
)

sealed interface DetailEvent {
    data class ShareGpx(val file: File) : DetailEvent
    data object ExportFailed : DetailEvent
    data object Deleted : DetailEvent
}

@HiltViewModel
class ActivityDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val activityRepository: ActivityRepository,
    settingsRepository: SettingsRepository,
    private val dispatchers: DispatcherProvider,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val activityId: Long = savedStateHandle.get<Long>("id") ?: -1L

    private val eventChannel = Channel<DetailEvent>(Channel.BUFFERED)
    val events: Flow<DetailEvent> = eventChannel.receiveAsFlow()

    val uiState: StateFlow<DetailUiState> = combine(
        activityRepository.observeActivity(activityId),
        activityRepository.observePoints(activityId),
        settingsRepository.units
    ) { activity, points, units ->
        DetailUiState(
            isLoading = false,
            activity = activity,
            points = points,
            splits = SplitCalculator.calculate(points, Formatters.splitMeters(units)),
            elevation = SplitCalculator.elevationProfile(points)
        )
    }
        .flowOn(dispatchers.default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetailUiState()
        )

    fun rename(title: String) {
        viewModelScope.launch { activityRepository.rename(activityId, title) }
    }

    fun delete() {
        viewModelScope.launch {
            activityRepository.delete(activityId)
            eventChannel.send(DetailEvent.Deleted)
        }
    }

    fun exportGpx() {
        viewModelScope.launch {
            val activity = activityRepository.getActivity(activityId)
            if (activity == null) {
                eventChannel.send(DetailEvent.ExportFailed)
                return@launch
            }
            try {
                val points = activityRepository.getPoints(activityId)
                val file = withContext(dispatchers.io) {
                    val directory = File(appContext.cacheDir, "exports").apply { mkdirs() }
                    val target = File(directory, "stride_activity_${activity.id}_${activity.date.adText}.gpx")
                    target.writeText(GpxWriter.write(activity, points, activity.displayTitle(appContext)))
                    target
                }
                eventChannel.send(DetailEvent.ShareGpx(file))
            } catch (error: java.io.IOException) {
                eventChannel.send(DetailEvent.ExportFailed)
            }
        }
    }
}
