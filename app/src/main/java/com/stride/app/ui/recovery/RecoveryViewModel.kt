package com.stride.app.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.usecase.FinishActivityUseCase
import com.stride.app.service.RouteTrackingService
import com.stride.app.service.ServiceLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Notices a recording that the phone cut short and lets the person decide what happens to it
@HiltViewModel
class RecoveryViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val finishActivity: FinishActivityUseCase,
    private val serviceLauncher: ServiceLauncher
) : ViewModel() {

    private val _interrupted = MutableStateFlow(false)
    val interrupted: StateFlow<Boolean> = _interrupted.asStateFlow()

    private var checking = false

    init {
        check()
    }

    // Runs at start and every time the app comes back to the front
    fun check() {
        if (checking || _interrupted.value) return
        checking = true
        viewModelScope.launch {
            try {
                // A recording idle for many hours is closed but never while the recorder runs
                if (!RouteTrackingService.isRunning) finishActivity.closeStale()
                if (activityRepository.getActive() != null && !RouteTrackingService.isRunning) {
                    // A recorder that the system is restarting needs a moment to come up
                    delay(RECORDER_GRACE_MILLIS)
                    // An open activity without a running recorder means the phone stopped the app
                    if (activityRepository.getActive() != null && !RouteTrackingService.isRunning) {
                        _interrupted.value = true
                    }
                }
            } finally {
                checking = false
            }
        }
    }

    fun resume() {
        viewModelScope.launch {
            _interrupted.value = false
            val active = activityRepository.getActive() ?: return@launch
            activityRepository.resumeAfterInterruption(active.id)
            // If the system refuses to start the recorder the walk is saved as it was
            if (!serviceLauncher.startRouteTracking()) finishActivity.finishInterrupted()
        }
    }

    fun finish() {
        viewModelScope.launch {
            _interrupted.value = false
            finishActivity.finishInterrupted()
        }
    }

    private companion object {
        const val RECORDER_GRACE_MILLIS = 1_500L
    }
}
