package com.stride.app.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.usecase.FinishActivityUseCase
import com.stride.app.domain.usecase.StartActivityUseCase
import com.stride.app.core.flow.throttleLatest
import com.stride.app.domain.model.RoutePoint
import com.stride.app.service.ServiceLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecordViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val startActivity: StartActivityUseCase,
    private val finishActivity: FinishActivityUseCase,
    private val serviceLauncher: ServiceLauncher,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Null means the default activity from settings is used until the user picks another one
    private val pickedType = MutableStateFlow<ActivityType?>(null)
    private val selectedType: Flow<ActivityType> = combine(pickedType, settingsRepository.settings) { picked, settings ->
        picked ?: settings.defaultActivity
    }
    private val eventChannel = Channel<RecordEvent>(Channel.BUFFERED)
    val events: Flow<RecordEvent> = eventChannel.receiveAsFlow()

    private val ticker: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val points: Flow<List<RoutePoint>> = activityRepository.observeActive()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else activityRepository.observePoints(id)
        }
        // The live map is redrawn every couple of seconds and long routes are thinned for drawing
        .throttleLatest(MAP_REFRESH_MILLIS)
        .map { thinForDisplay(it) }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<RecordUiState> = combine(
        selectedType,
        activityRepository.observeActive(),
        points,
        ticker
    ) { type, activity, routePoints, now ->
        RecordUiState(
            selectedType = activity?.type ?: type,
            activity = activity,
            points = routePoints,
            elapsedMillis = activity?.elapsedMillis(now) ?: 0L
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecordUiState()
    )

    // A recording that was cut short by the phone is handled by the recovery prompt in the app shell

    fun selectType(type: ActivityType) {
        pickedType.value = type
    }

    fun start() {
        viewModelScope.launch {
            val result = startActivity(selectedType.first())
            if (!serviceLauncher.startRouteTracking()) {
                if (result.created) activityRepository.delete(result.id)
                eventChannel.send(RecordEvent.StartFailed)
            }
        }
    }

    fun pause() {
        viewModelScope.launch {
            activityRepository.getActive()?.let { activityRepository.pause(it.id) }
        }
    }

    fun resume() {
        viewModelScope.launch {
            activityRepository.getActive()?.let { activityRepository.resume(it.id) }
        }
    }

    // The recording service notices the finished activity and stops itself
    fun finish() {
        viewModelScope.launch {
            val savedId = finishActivity()
            eventChannel.send(if (savedId != null) RecordEvent.Saved(savedId) else RecordEvent.Discarded)
        }
    }

    private companion object {
        const val MAP_REFRESH_MILLIS = 2_000L
        const val MAX_LIVE_POINTS = 1_500

        // Keeps the first and last point and spreads the rest evenly
        fun thinForDisplay(points: List<RoutePoint>): List<RoutePoint> {
            if (points.size <= MAX_LIVE_POINTS) return points
            val step = (points.size + MAX_LIVE_POINTS - 1) / MAX_LIVE_POINTS
            return points.filterIndexed { index, _ -> index % step == 0 || index == points.lastIndex }
        }
    }
}
