package com.stride.app.ui.activities

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.ui.format.displayTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class ActivitySortOrder {
    NEWEST,
    OLDEST,
    LONGEST_DISTANCE,
    LONGEST_DURATION
}

data class ActivitiesUiState(
    val isLoading: Boolean = true,
    val filter: ActivityType? = null,
    val searchQuery: String = "",
    val sortOrder: ActivitySortOrder = ActivitySortOrder.NEWEST,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val totalCount: Int = 0,
    val activities: List<Activity> = emptyList(),
    val totalDistanceMeters: Double = 0.0
)

@HiltViewModel
class ActivitiesViewModel @Inject constructor(
    activityRepository: ActivityRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val filter = MutableStateFlow<ActivityType?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(ActivitySortOrder.NEWEST)
    private val dateRange = MutableStateFlow<ActivityDateRange?>(null)

    val uiState: StateFlow<ActivitiesUiState> = combine(
        activityRepository.observeFinished(),
        filter,
        searchQuery,
        sortOrder,
        dateRange
    ) { all, selected, query, order, range ->
        val visible = filterAndSortActivities(
            activities = all,
            type = selected,
            query = query,
            sortOrder = order,
            startDate = range?.start,
            endDate = range?.end,
            searchableTitle = { it.displayTitle(context) }
        )
        ActivitiesUiState(
            isLoading = false,
            filter = selected,
            searchQuery = query,
            sortOrder = order,
            startDate = range?.start,
            endDate = range?.end,
            totalCount = all.size,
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

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOrder(order: ActivitySortOrder) {
        sortOrder.value = order
    }

    fun setDateRange(start: LocalDate?, end: LocalDate?) {
        dateRange.value = if (start == null && end == null) null else ActivityDateRange(start, end)
    }
}

private data class ActivityDateRange(
    val start: LocalDate?,
    val end: LocalDate?
)

internal fun filterAndSortActivities(
    activities: List<Activity>,
    type: ActivityType?,
    query: String,
    sortOrder: ActivitySortOrder,
    startDate: LocalDate?,
    endDate: LocalDate?,
    searchableTitle: (Activity) -> String
): List<Activity> {
    val normalizedQuery = query.trim()
    val matching = activities.filter { activity ->
        (type == null || activity.type == type) &&
            (normalizedQuery.isEmpty() ||
                searchableTitle(activity).contains(normalizedQuery, ignoreCase = true)) &&
            (startDate == null || activity.date.ad >= startDate) &&
            (endDate == null || activity.date.ad <= endDate)
    }
    return when (sortOrder) {
        ActivitySortOrder.NEWEST -> matching.sortedByDescending { it.startTime }
        ActivitySortOrder.OLDEST -> matching.sortedBy { it.startTime }
        ActivitySortOrder.LONGEST_DISTANCE -> matching.sortedWith(
            compareByDescending<Activity> { it.distanceMeters }.thenByDescending { it.startTime }
        )
        ActivitySortOrder.LONGEST_DURATION -> matching.sortedWith(
            compareByDescending<Activity> { it.elapsedMillis(0L) }.thenByDescending { it.startTime }
        )
    }
}
