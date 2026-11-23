package com.stride.app.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.usecase.FinishActivityUseCase
import com.stride.app.service.RouteTrackingService
import com.stride.app.service.ServiceLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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

    init {
        viewModelScope.launch {
            // A recording forgotten for many hours is closed without asking
            finishActivity.closeStale()
            val active = activityRepository.getActive()
            // An open activity without a running recorder means the phone stopped the app
            if (active != null && !RouteTrackingService.isRunning) _interrupted.value = true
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
}
