package com.stride.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.core.locale.AppLocale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.BuildConfig
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.domain.model.AccentColor
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.AppFont
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DashboardMetric
import com.stride.app.domain.model.MapStyle
import com.stride.app.domain.model.ThemeMode
import com.stride.app.domain.model.TodayMetricsDefaultView
import com.stride.app.domain.model.UnitSystem
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.icon
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.onboarding.BodySummary
import com.stride.app.ui.theme.Palette
import java.time.DayOfWeek
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class SettingsDestination(@androidx.annotation.StringRes val titleRes: Int, val icon: ImageVector) {
    OVERVIEW(R.string.settings_title, Icons.Filled.Settings),
    PROFILE(R.string.settings_section_profile, Icons.Filled.Person),
    APPEARANCE(R.string.settings_section_appearance, Icons.Filled.Palette),
    DASHBOARD(R.string.settings_dashboard_metrics, Icons.Filled.Dashboard),
    CALENDAR(R.string.settings_section_calendar, Icons.Filled.CalendarMonth),
    RECORDING(R.string.settings_section_recording, Icons.Filled.Route),
    NOTIFICATIONS(R.string.settings_section_notifications, Icons.Filled.Notifications),
    LANGUAGE(R.string.settings_language, Icons.Filled.Translate),
    DATA(R.string.settings_section_data, Icons.Filled.Backup),
    ABOUT(R.string.settings_section_about, Icons.Filled.Info)
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenKeepRunning: () -> Unit,
    onOpenLegal: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val loaded by viewModel.settings.collectAsStateWithLifecycle()
    var showReset by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableStateOf(SettingsDestination.OVERVIEW) }
    val pageScrollState = rememberScrollState()
    var overviewScrollPosition by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(currentPage) {
        if (currentPage == SettingsDestination.OVERVIEW) {
            pageScrollState.scrollTo(overviewScrollPosition)
        } else {
            overviewScrollPosition = pageScrollState.value
            pageScrollState.scrollTo(0)
        }
    }
    BackHandler(enabled = currentPage != SettingsDestination.OVERVIEW) {
        currentPage = SettingsDestination.OVERVIEW
    }
    // Active locale check including system default language
    val activeLanguage = LocalConfiguration.current.locales[0].language
    val selectedLanguage = when (activeLanguage) {
        "zh" -> "zh-CN"
        "en", "ne", "hi", "es" -> activeLanguage
        else -> "en"
    }
    val dynamicSupported = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()
    val healthConnectState by viewModel.healthConnectState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportTo(uri) }
    // Any file type is offered because some file managers label a json file as plain binary
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importFrom(uri) }

    val exportFailedText = stringResource(R.string.backup_export_failed)
    val importFailedText = stringResource(R.string.backup_import_failed)
    val importNothingText = stringResource(R.string.backup_import_nothing)
    val resources = LocalContext.current.resources
    LaunchedEffect(viewModel) {
        viewModel.backupEvents.collect { event ->
            val message = when (event) {
                is BackupEvent.Exported -> resources.getString(
                    R.string.backup_export_done,
                    Formatters.number(event.summary.days),
                    Formatters.number(event.summary.activities)
                )
                BackupEvent.ExportFailed -> exportFailedText
                BackupEvent.ImportFailed -> importFailedText
                is BackupEvent.Imported -> {
                    val done = event.summary
                    when {
                        done.days == 0 && done.activities == 0 && done.invalid == 0 -> importNothingText
                        done.invalid > 0 -> resources.getString(
                            R.string.backup_import_partial,
                            Formatters.number(done.days),
                            Formatters.number(done.activities),
                            Formatters.number(done.invalid)
                        )
                        else -> resources.getString(
                            R.string.backup_import_done,
                            Formatters.number(done.days),
                            Formatters.number(done.activities)
                        )
                    }
                }
            }
            snackbar.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            StrideTopBar(
                title = stringResource(currentPage.titleRes),
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentPage == SettingsDestination.OVERVIEW) onBack()
                        else currentPage = SettingsDestination.OVERVIEW
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        // Wait for persisted settings before initializing fields
        val settings = loaded ?: return@Scaffold
        val imperial = settings.units == UnitSystem.IMPERIAL
        val actionShape = RoundedCornerShape(14.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(pageScrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(
                if (currentPage == SettingsDestination.OVERVIEW) 6.dp else 12.dp
            )
        ) {
            if (currentPage == SettingsDestination.OVERVIEW) {
                SettingsDestination.entries
                    .filter { it != SettingsDestination.OVERVIEW }
                    .forEach { destination ->
                        SettingsDestinationRow(
                            title = stringResource(destination.titleRes),
                            icon = destination.icon,
                            onClick = { currentPage = destination }
                        )
                    }
                CreatorCreditCard()
            }

            if (currentPage == SettingsDestination.PROFILE) {
                SettingsSection(stringResource(R.string.settings_section_profile), Icons.Filled.Person) {
                    NameField(
                        initial = settings.displayName,
                        onSave = { name -> viewModel.update { it.copy(displayName = name) } }
                    )
                    SliderRow(
                        title = stringResource(R.string.settings_goal),
                        valueText = {
                            stringResource(
                                R.string.settings_goal_value,
                                Formatters.groupedNumber(it.toLong())
                            )
                        },
                        value = settings.goal,
                        range = 2_000..30_000,
                        step = 500,
                        onSave = { value -> viewModel.update { it.copy(goal = value) } }
                    )
                    SliderRow(
                        title = stringResource(R.string.settings_height),
                        valueText = { cm ->
                            if (imperial) {
                                val inches = (cm / 2.54).roundToInt()
                                stringResource(
                                    R.string.profile_height_imperial,
                                    Formatters.number(inches / 12),
                                    Formatters.number(inches % 12)
                                )
                            } else {
                                stringResource(R.string.settings_height_value, Formatters.number(cm))
                            }
                        },
                        value = settings.heightCm,
                        range = Constants.MIN_HEIGHT_CM..Constants.MAX_HEIGHT_CM,
                        step = 1,
                        onSave = { value -> viewModel.update { it.copy(heightCm = value) } }
                    )
                    SliderRow(
                        title = stringResource(R.string.settings_weight),
                        valueText = { kg ->
                            if (imperial) {
                                stringResource(
                                    R.string.profile_weight_lb,
                                    Formatters.number((kg * 2.2046226).roundToInt())
                                )
                            } else {
                                stringResource(R.string.settings_weight_value, Formatters.number(kg))
                            }
                        },
                        value = settings.weightKg,
                        range = 30..200,
                        step = 1,
                        onSave = { value -> viewModel.update { it.copy(weightKg = value) } }
                    )
                    BodySummary(
                        heightCm = settings.heightCm,
                        weightKg = settings.weightKg,
                        units = settings.units
                    )
                }
            }

            if (currentPage == SettingsDestination.APPEARANCE) {
                SettingsSection(stringResource(R.string.settings_section_appearance), Icons.Filled.Palette) {
                    SettingLabel(stringResource(R.string.settings_theme))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(ThemeMode.SYSTEM, stringResource(R.string.theme_system), Icons.Filled.BrightnessAuto),
                            ChoiceOption(ThemeMode.LIGHT, stringResource(R.string.theme_light), Icons.Filled.LightMode),
                            ChoiceOption(ThemeMode.DARK, stringResource(R.string.theme_dark), Icons.Filled.DarkMode)
                        ),
                        selected = settings.themeMode,
                        onSelect = { mode -> viewModel.update { it.copy(themeMode = mode) } }
                    )

                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic),
                        subtitle = stringResource(R.string.settings_dynamic_desc),
                        checked = settings.dynamicColor && dynamicSupported,
                        enabled = dynamicSupported,
                        onCheckedChange = { value -> viewModel.update { it.copy(dynamicColor = value) } }
                    )

                    SettingLabel(stringResource(R.string.settings_accent))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AccentColor.entries.forEach { accent ->
                            SwatchChoice(
                                color = Palette.swatch(accent),
                                selected = settings.accent == accent,
                                label = stringResource(accentLabel(accent)),
                                enabled = !(settings.dynamicColor && dynamicSupported),
                                onClick = { viewModel.update { it.copy(accent = accent) } }
                            )
                        }
                    }

                    SwitchRow(
                        title = stringResource(R.string.settings_amoled),
                        subtitle = stringResource(R.string.settings_amoled_desc),
                        checked = settings.amoled,
                        onCheckedChange = { value -> viewModel.update { it.copy(amoled = value) } }
                    )

                    SettingLabel(stringResource(R.string.settings_font))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(AppFont.STRIDE, stringResource(R.string.font_stride)),
                            ChoiceOption(AppFont.SYSTEM, stringResource(R.string.font_system))
                        ),
                        selected = settings.font,
                        onSelect = { font -> viewModel.update { it.copy(font = font) } }
                    )

                    SwitchRow(
                        title = stringResource(R.string.settings_large_text),
                        subtitle = stringResource(R.string.settings_large_text_desc),
                        checked = settings.largeText,
                        onCheckedChange = { value -> viewModel.update { it.copy(largeText = value) } }
                    )
                    SwitchRow(
                        title = stringResource(R.string.settings_high_contrast),
                        subtitle = stringResource(R.string.settings_high_contrast_desc),
                        checked = settings.highContrast,
                        onCheckedChange = { value -> viewModel.update { it.copy(highContrast = value) } }
                    )
                }
            }

            if (currentPage == SettingsDestination.DASHBOARD) {
                SettingsSection(stringResource(R.string.settings_dashboard_metrics), Icons.Filled.Dashboard) {
                    Text(
                        text = stringResource(R.string.settings_dashboard_metrics_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingLabel(stringResource(R.string.settings_default_today_view))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(
                                TodayMetricsDefaultView.LAST_7_DAYS,
                                stringResource(R.string.weekly_title)
                            ),
                            ChoiceOption(
                                TodayMetricsDefaultView.STEPS_TODAY,
                                stringResource(R.string.intraday_steps_title)
                            )
                        ),
                        selected = settings.todayMetricsDefaultView,
                        onSelect = { view ->
                            viewModel.update { it.copy(todayMetricsDefaultView = view) }
                        }
                    )
                    val order = (settings.dashboardMetricOrder + DashboardMetric.entries).distinct()
                    order.forEachIndexed { index, metric ->
                        val title = stringResource(
                            when (metric) {
                                DashboardMetric.DISTANCE -> R.string.stat_distance
                                DashboardMetric.CALORIES -> R.string.stat_calories
                                DashboardMetric.REMAINING -> R.string.stat_remaining
                            }
                        )
                        DashboardMetricRow(
                            title = title,
                            subtitle = stringResource(
                                if (metric in settings.dashboardVisibleMetrics) {
                                    R.string.settings_metric_shown
                                } else {
                                    R.string.settings_metric_hidden
                                }
                            ),
                            visible = metric in settings.dashboardVisibleMetrics,
                            visibilityEnabled = metric in settings.dashboardVisibleMetrics ||
                                settings.dashboardVisibleMetrics.size > 1,
                            canMoveUp = index > 0,
                            canMoveDown = index < order.lastIndex,
                            moveUpLabel = stringResource(R.string.settings_metric_move_up, title),
                            moveDownLabel = stringResource(R.string.settings_metric_move_down, title),
                            onMoveUp = {
                                viewModel.update { current ->
                                    val currentOrder = (current.dashboardMetricOrder + DashboardMetric.entries).distinct()
                                    val moved = currentOrder.toMutableList()
                                    val from = moved.indexOf(metric)
                                    if (from > 0) {
                                        val item = moved.removeAt(from)
                                        moved.add(from - 1, item)
                                    }
                                    current.copy(dashboardMetricOrder = moved)
                                }
                            },
                            onMoveDown = {
                                viewModel.update { current ->
                                    val currentOrder = (current.dashboardMetricOrder + DashboardMetric.entries).distinct()
                                    val moved = currentOrder.toMutableList()
                                    val from = moved.indexOf(metric)
                                    if (from >= 0 && from < moved.lastIndex) {
                                        val item = moved.removeAt(from)
                                        moved.add(from + 1, item)
                                    }
                                    current.copy(dashboardMetricOrder = moved)
                                }
                            },
                            onVisibilityChange = { visible ->
                                viewModel.update { current ->
                                    val updated = if (visible) {
                                        current.dashboardVisibleMetrics + metric
                                    } else {
                                        current.dashboardVisibleMetrics - metric
                                    }
                                    if (updated.isEmpty()) current
                                    else current.copy(dashboardVisibleMetrics = updated)
                                }
                            }
                        )
                    }
                }
            }

            if (currentPage == SettingsDestination.CALENDAR) {
                SettingsSection(stringResource(R.string.settings_section_calendar), Icons.Filled.CalendarMonth) {
                    SettingLabel(
                        title = stringResource(R.string.settings_calendar),
                        subtitle = stringResource(R.string.settings_calendar_desc)
                    )
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(CalendarMode.BS, stringResource(R.string.date_bs)),
                            ChoiceOption(CalendarMode.AD, stringResource(R.string.date_ad))
                        ),
                        selected = settings.calendarMode,
                        onSelect = { mode -> viewModel.update { it.copy(calendarMode = mode) } },
                        enabled = viewModel.bsAvailable
                    )

                    SettingLabel(stringResource(R.string.settings_week_start))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(DayOfWeek.SUNDAY, stringResource(R.string.day_sunday)),
                            ChoiceOption(DayOfWeek.MONDAY, stringResource(R.string.day_monday)),
                            ChoiceOption(DayOfWeek.SATURDAY, stringResource(R.string.day_saturday))
                        ),
                        selected = settings.firstDayOfWeek,
                        onSelect = { day -> viewModel.update { it.copy(firstDayOfWeek = day) } }
                    )

                    SettingLabel(stringResource(R.string.settings_units))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(UnitSystem.METRIC, stringResource(R.string.units_metric)),
                            ChoiceOption(UnitSystem.IMPERIAL, stringResource(R.string.units_imperial))
                        ),
                        selected = settings.units,
                        onSelect = { units -> viewModel.update { it.copy(units = units) } }
                    )
                }
            }

            if (currentPage == SettingsDestination.RECORDING) {
                SettingsSection(stringResource(R.string.settings_section_recording), Icons.Filled.Route) {
                    SettingLabel(stringResource(R.string.settings_default_activity))
                    ChoiceChips(
                        options = ActivityType.entries.map {
                            ChoiceOption(it, stringResource(it.labelRes()), it.icon())
                        },
                        selected = settings.defaultActivity,
                        onSelect = { type -> viewModel.update { it.copy(defaultActivity = type) } }
                    )

                    SwitchRow(
                        title = stringResource(R.string.settings_keep_screen),
                        checked = settings.keepScreenOn,
                        onCheckedChange = { value -> viewModel.update { it.copy(keepScreenOn = value) } }
                    )

                    SettingLabel(stringResource(R.string.settings_map_style))
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption(MapStyle.STANDARD, stringResource(R.string.map_standard)),
                            ChoiceOption(MapStyle.TOPOGRAPHIC, stringResource(R.string.map_topo))
                        ),
                        selected = settings.mapStyle,
                        onSelect = { style -> viewModel.update { it.copy(mapStyle = style) } }
                    )

                    SwitchRow(
                        title = stringResource(R.string.settings_dark_map),
                        checked = settings.darkMap,
                        onCheckedChange = { value -> viewModel.update { it.copy(darkMap = value) } }
                    )
                }
                SettingsSection(stringResource(R.string.keep_settings_section), Icons.Filled.BatteryChargingFull) {
                    Text(
                        text = stringResource(R.string.keep_settings_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenKeepRunning,
                        shape = actionShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.keep_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            if (currentPage == SettingsDestination.NOTIFICATIONS) {
                SettingsSection(stringResource(R.string.settings_section_notifications), Icons.Filled.Notifications) {
                    SwitchRow(
                        title = stringResource(R.string.settings_goal_alert),
                        subtitle = stringResource(R.string.settings_goal_alert_desc),
                        checked = settings.goalAlert,
                        onCheckedChange = { value -> viewModel.update { it.copy(goalAlert = value) } }
                    )
                }
            }

            if (currentPage == SettingsDestination.LANGUAGE) {
                SettingsSection(stringResource(R.string.settings_language), Icons.Filled.Translate) {
                    val languageContext = LocalContext.current
                    ChoiceChips(
                        options = listOf(
                            ChoiceOption("en", stringResource(R.string.language_english)),
                            ChoiceOption("ne", stringResource(R.string.language_nepali)),
                            ChoiceOption("hi", stringResource(R.string.language_hindi)),
                            ChoiceOption("es", stringResource(R.string.language_spanish)),
                            ChoiceOption("zh-CN", stringResource(R.string.language_chinese))
                        ),
                        selected = selectedLanguage,
                        onSelect = { tag -> AppLocale.apply(languageContext, tag) },
                        wrap = true
                    )
                }
            }

            if (currentPage == SettingsDestination.DATA) {
                SettingsSection(stringResource(R.string.settings_section_data), Icons.Filled.Backup) {
                    Text(
                        text = stringResource(R.string.settings_data_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                exportLauncher.launch("stride-backup-" + java.time.LocalDate.now() + ".json")
                            },
                            enabled = !backupBusy,
                            shape = actionShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.settings_export))
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            enabled = !backupBusy,
                            shape = actionShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.settings_import))
                        }
                    }
                    if (backupBusy) {
                        Text(
                            text = stringResource(R.string.backup_working),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HealthConnectSection(
                    state = healthConnectState,
                    snackbar = snackbar,
                    onPermissionsResult = viewModel::onHealthPermissionsResult,
                    onDisable = viewModel::disableHealthConnect,
                    onResume = viewModel::refreshHealthConnect
                )
            }

            if (currentPage == SettingsDestination.ABOUT) {
                SettingsSection(stringResource(R.string.settings_section_about), Icons.Filled.Info) {
                    Text(
                        text = stringResource(R.string.app_name) + "  " +
                                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = stringResource(R.string.settings_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenLegal,
                        shape = actionShape,
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = androidx.compose.ui.graphics.SolidColor(
                                MaterialTheme.colorScheme.outlineVariant
                            )
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.settings_legal_button),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::replayIntro,
                        shape = actionShape,
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = androidx.compose.ui.graphics.SolidColor(
                                MaterialTheme.colorScheme.outlineVariant
                            )
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.settings_replay_intro))
                    }
                    OutlinedButton(
                        onClick = { showReset = true },
                        shape = actionShape,
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = androidx.compose.ui.graphics.SolidColor(
                                MaterialTheme.colorScheme.error
                            )
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.settings_reset))
                    }
                }
            }

            Spacer(modifier = Modifier.navigationBarsPadding().height(28.dp))
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text(text = stringResource(R.string.settings_reset_title)) },
            text = { Text(text = stringResource(R.string.settings_reset_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showReset = false
                    viewModel.resetPreferences()
                }) {
                    Text(text = stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsDestinationRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun accentLabel(accent: AccentColor): Int = when (accent) {
    AccentColor.TEAL -> R.string.accent_teal
    AccentColor.BLUE -> R.string.accent_blue
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.ROSE -> R.string.accent_rose
    AccentColor.GREEN -> R.string.accent_green
}

@Composable
private fun NameField(initial: String, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    LaunchedEffect(text) {
        if (text != initial) {
            delay(600)
            onSave(text)
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(30) },
        label = { Text(text = stringResource(R.string.settings_name)) },
        supportingText = { Text(text = stringResource(R.string.settings_name_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}