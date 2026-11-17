package com.stride.app.ui.activities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.repository.ActivityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ActivitiesUiState(
    val isLoading: Boolean = true,
    val filter: ActivityType? = null,
    val activities: List<Activity> = emptyList(),
    val totalDistanceMeters: Double = 0.0
)

@HiltViewModel
class ActivitiesViewModel @Inject constructor(
    activityRepository: ActivityRepository
) : ViewModel() {

    private val filter = MutableStateFlow<ActivityType?>(null)

    val uiState: StateFlow<ActivitiesUiState> = combine(
        activityRepository.observeFinished(),
        filter
    ) { all, selected ->
        val visible = if (selected == null) all else all.filter { it.type == selected }
        ActivitiesUiState(
            isLoading = false,
            filter = selected,
            activities = visible,
            totalDistanceMeters = visible.sumOf { it.distanceMeters }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivitiesUiState()
    )

    fun setFilter(type: ActivityType?) {
        filter.value = type
    }
}
