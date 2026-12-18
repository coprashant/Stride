package com.stride.app.ui.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.ui.common.IconBadge
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StatTile
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.displayTitle
import com.stride.app.ui.format.distanceUnitLabel
import com.stride.app.ui.format.icon
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.format.paceUnitLabel
import com.stride.app.ui.format.primaryMedium
import com.stride.app.ui.format.secondaryMedium
import com.stride.app.ui.format.speedUnitLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun ActivitiesScreen(
    onOpenActivity: (Long) -> Unit,
    viewModel: ActivitiesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val units = LocalUnitSystem.current
    val colors = MaterialTheme.colorScheme
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    val activeFilterCount = listOf(
        state.filter != null,
        state.sortOrder != ActivitySortOrder.NEWEST,
        state.startDate != null || state.endDate != null
    ).count { it }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = NoInsets,
        topBar = { StrideTopBar(title = stringResource(R.string.activities_title)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text(stringResource(R.string.activities_search)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.activities_search_clear)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeFilterCount > 0) colors.primaryContainer else colors.surfaceContainerLow
                ) {
                    BadgedBox(
                        badge = {
                            if (activeFilterCount > 0) {
                                Badge { Text(activeFilterCount.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { showFilters = true },
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = if (activeFilterCount > 0) {
                                    stringResource(R.string.activities_filter_open_active, activeFilterCount)
                                } else {
                                    stringResource(R.string.activities_filter_open)
                                },
                                tint = if (activeFilterCount > 0) colors.onPrimaryContainer else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (state.activities.isEmpty() && !state.isLoading) {
                EmptyState(hasAnyActivities = state.totalCount > 0)
            } else {
                Text(
                    text = LocalContext.current.resources.getQuantityString(
                        R.plurals.activities_summary,
                        state.activities.size,
                        state.activities.size,
                        Formatters.distanceValue(state.totalDistanceMeters, units) + " " + distanceUnitLabel()
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(state.activities, key = { _, activity -> activity.id }) { index, activity ->
                        Column {
                            ActivityCard(
                                activity = activity,
                                onClick = { onOpenActivity(activity.id) },
                                modifier = Modifier.animateItem()
                            )
                            if (index < state.activities.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 50.dp),
                                    color = colors.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        ActivityFiltersSheet(
            filter = state.filter,
            sortOrder = state.sortOrder,
            startDate = state.startDate,
            endDate = state.endDate,
            onDismiss = { showFilters = false },
            onFilterSelected = viewModel::setFilter,
            onSortSelected = viewModel::setSortOrder,
            onDateRangeClick = { showDateRangePicker = true },
            onClearDate = { viewModel.setDateRange(null, null) },
            onClearAll = {
                viewModel.setFilter(null)
                viewModel.setSortOrder(ActivitySortOrder.NEWEST)
                viewModel.setDateRange(null, null)
            }
        )
    }

    if (showDateRangePicker) {
        DateRangeFilterDialog(
            startDate = state.startDate,
            endDate = state.endDate,
            onDismiss = { showDateRangePicker = false },
            onApply = { start, end ->
                viewModel.setDateRange(start, end)
                showDateRangePicker = false
            },
            onClear = {
                viewModel.setDateRange(null, null)
                showDateRangePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityFiltersSheet(
    filter: ActivityType?,
    sortOrder: ActivitySortOrder,
    startDate: LocalDate?,
    endDate: LocalDate?,
    onDismiss: () -> Unit,
    onFilterSelected: (ActivityType?) -> Unit,
    onSortSelected: (ActivitySortOrder) -> Unit,
    onDateRangeClick: () -> Unit,
    onClearDate: () -> Unit,
    onClearAll: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val chipShape = RoundedCornerShape(12.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.activities_filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.activities_filter_type),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    val allSelected = filter == null
                    FilterChip(
                        selected = allSelected,
                        onClick = { onFilterSelected(null) },
                        shape = chipShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryContainer,
                            selectedLabelColor = colors.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = allSelected,
                            borderColor = colors.outlineVariant,
                            selectedBorderColor = colors.primary
                        ),
                        label = {
                            Text(
                                text = stringResource(R.string.activities_filter_all),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                    ActivityType.entries.forEach { type ->
                        val isSelected = filter == type
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFilterSelected(type) },
                            shape = chipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.onPrimaryContainer,
                                selectedLeadingIconColor = colors.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = colors.outlineVariant,
                                selectedBorderColor = colors.primary
                            ),
                            label = {
                                Text(
                                    text = stringResource(type.labelRes()),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = type.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.activities_filter_sort),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                ActivitySortOrder.entries.forEach { order ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = sortOrder == order,
                                onClick = { onSortSelected(order) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = sortOrder == order,
                            onClick = null
                        )
                        Text(
                            text = stringResource(order.labelRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.activities_date_range),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurfaceVariant
                )
                val hasDateRange = startDate != null || endDate != null
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(chipShape)
                        .clickable(onClick = onDateRangeClick),
                    shape = chipShape,
                    color = if (hasDateRange) colors.primaryContainer else colors.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasDateRange) colors.primary else colors.surfaceContainerHigh
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = if (hasDateRange) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(20.dp)
                            )
                        }
                        Text(
                            text = if (hasDateRange) {
                                dateRangeLabel(
                                    start = startDate,
                                    end = endDate,
                                    locale = LocalConfiguration.current.locales[0]
                                )
                            } else {
                                stringResource(R.string.activities_date_select)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (hasDateRange) FontWeight.Medium else FontWeight.Normal,
                            color = if (hasDateRange) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hasDateRange) {
                            IconButton(onClick = onClearDate) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.activities_date_clear),
                                    tint = colors.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.activities_date_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            if (
                filter != null ||
                sortOrder != ActivitySortOrder.NEWEST ||
                startDate != null ||
                endDate != null
            ) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(stringResource(R.string.activities_filter_clear_all))
                }
            }
        }
    }
}

@Composable
private fun EmptyState(hasAnyActivities: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconBadge(
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            tint = colors.onPrimaryContainer,
            background = colors.primaryContainer,
            size = 68.dp
        )
        Text(
            text = stringResource(
                if (hasAnyActivities) R.string.activities_no_matches_title
                else R.string.activities_empty_title
            ),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(
                if (hasAnyActivities) R.string.activities_no_matches
                else R.string.activities_empty
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

private fun ActivitySortOrder.labelRes(): Int = when (this) {
    ActivitySortOrder.NEWEST -> R.string.activities_sort_newest
    ActivitySortOrder.OLDEST -> R.string.activities_sort_oldest
    ActivitySortOrder.LONGEST_DISTANCE -> R.string.activities_sort_distance
    ActivitySortOrder.LONGEST_DURATION -> R.string.activities_sort_duration
}

@Composable
private fun dateRangeLabel(start: LocalDate?, end: LocalDate?, locale: Locale): String {
    val formatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    return when {
        start != null && end != null -> stringResource(
            R.string.activities_date_between,
            start.format(formatter),
            end.format(formatter)
        )
        start != null -> stringResource(R.string.activities_date_from, start.format(formatter))
        end != null -> stringResource(R.string.activities_date_until, end.format(formatter))
        else -> stringResource(R.string.activities_date_range)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeFilterDialog(
    startDate: LocalDate?,
    endDate: LocalDate?,
    onDismiss: () -> Unit,
    onApply: (LocalDate?, LocalDate?) -> Unit,
    onClear: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val colors = MaterialTheme.colorScheme
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = startDate?.toEpochMillis(),
        initialSelectedEndDateMillis = endDate?.toEpochMillis()
    )
    val hasSelection = pickerState.selectedStartDateMillis != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (configuration.screenHeightDp - 32).coerceAtLeast(420).dp)
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.activities_date_range),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.activities_date_picker_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }

                DateRangePicker(
                    state = pickerState,
                    title = null,
                    showModeToggle = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasSelection || startDate != null || endDate != null) {
                        TextButton(onClick = onClear) {
                            Text(stringResource(R.string.activities_date_clear))
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            onApply(
                                pickerState.selectedStartDateMillis?.toLocalDate(),
                                pickerState.selectedEndDateMillis?.toLocalDate()
                            )
                        },
                        enabled = hasSelection
                    ) {
                        Text(stringResource(R.string.activities_date_apply))
                    }
                }
            }
        }
    }
}

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
private fun ActivityCard(activity: Activity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val units = LocalUnitSystem.current
    val mode = LocalCalendarMode.current
    val locale = Locale.getDefault()
    val colors = MaterialTheme.colorScheme
    val primary = activity.date.primaryMedium(mode, locale)
    val secondary = activity.date.secondaryMedium(mode, locale)

    StrideCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = activity.type.icon(),
                    tint = colors.onPrimaryContainer,
                    background = colors.primaryContainer,
                    size = 38.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activity.displayTitle(context),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface
                    )
                    Text(
                        text = if (secondary != null) "$primary  |  $secondary" else primary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.label_distance),
                    value = Formatters.distanceValue(activity.distanceMeters, units),
                    unit = distanceUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_time),
                    value = Formatters.duration(activity.elapsedMillis(0L)),
                    modifier = Modifier.weight(1f)
                )
                if (activity.type.usesPace) {
                    StatTile(
                        label = stringResource(R.string.label_pace),
                        value = Formatters.paceValue(activity.avgPaceSecPerKm, units),
                        unit = paceUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StatTile(
                        label = stringResource(R.string.label_speed),
                        value = Formatters.speedValue(activity.avgSpeedMps, units),
                        unit = speedUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}