package com.stride.app.ui

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stride.app.R
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.CalendarMode
import com.stride.app.ui.activities.ActivitiesScreen
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.dashboard.DashboardScreen
import com.stride.app.ui.detail.ActivityDetailScreen
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.LocalIsDark
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.keeprunning.KeepRunningScreen
import com.stride.app.ui.legal.LegalDocumentScreen
import com.stride.app.ui.legal.LegalHubScreen
import com.stride.app.ui.legal.LegalKind
import com.stride.app.ui.onboarding.OnboardingScreen
import com.stride.app.ui.progress.ProgressScreen
import com.stride.app.ui.recovery.RecoveryDialog
import com.stride.app.ui.record.RecordScreen
import com.stride.app.ui.settings.SettingsScreen
import com.stride.app.ui.share.ShareCardScreen

private const val ROUTE_TODAY = "today"
private const val ROUTE_RECORD = "record"
private const val ROUTE_ACTIVITIES = "activities"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_DETAIL = "activity/{id}"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SHARE_CARD = "activity/{id}/card"
private const val ROUTE_KEEP_RUNNING = "keep_running"
private const val ROUTE_LEGAL = "legal"
private const val ROUTE_LEGAL_DOC = "legal/{kind}"

private fun legalRoute(kind: LegalKind) = "legal/${kind.name}"

private fun detailRoute(id: Long) = "activity/$id"

private fun shareCardRoute(id: Long) = "activity/$id/card"

private data class BottomItem(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomItems = listOf(
    BottomItem(ROUTE_TODAY, R.string.nav_today, NavIcons.Today, NavIcons.TodaySelected),
    BottomItem(ROUTE_RECORD, R.string.nav_record, NavIcons.Record, NavIcons.RecordSelected),
    BottomItem(ROUTE_ACTIVITIES, R.string.nav_activities, NavIcons.Activities, NavIcons.ActivitiesSelected),
    BottomItem(ROUTE_PROGRESS, R.string.nav_progress, NavIcons.Progress, NavIcons.ProgressSelected)
)

private const val PAGE_MILLIS = 300
private const val FADE_MILLIS = 220

@Composable
fun StrideApp(
    settings: AppSettings,
    darkTheme: Boolean,
    bsAvailable: Boolean,
    openRecordFromWidget: Boolean = false,
    onWidgetActionHandled: () -> Unit = {}
) {
    // fall back to AD without BS data
    val calendarMode = if (settings.calendarMode == CalendarMode.BS && bsAvailable) CalendarMode.BS else CalendarMode.AD

    CompositionLocalProvider(
        LocalAppSettings provides settings,
        LocalUnitSystem provides settings.units,
        LocalCalendarMode provides calendarMode,
        LocalIsDark provides darkTheme
    ) {
        // onboarding first
        Crossfade(targetState = settings.onboardingDone, animationSpec = tween(350), label = "onboardingGate") { done ->
            if (done) MainContent(openRecordFromWidget, onWidgetActionHandled) else OnboardingScreen()
        }
    }
}

@Composable
private fun MainContent(
    openRecordFromWidget: Boolean,
    onWidgetActionHandled: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomItems.any { it.route == currentRoute }

    LaunchedEffect(openRecordFromWidget) {
        if (openRecordFromWidget) {
            navController.navigate(ROUTE_RECORD) {
                popUpTo(ROUTE_TODAY) { inclusive = false }
                launchSingleTop = true
            }
            onWidgetActionHandled()
        }
    }

    RecoveryDialog()

    run {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = NoInsets,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = androidx.compose.ui.unit.Dp.Hairline
                    ) {
                        bottomItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    // filled when selected
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(text = stringResource(item.label)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = ROUTE_TODAY,
                modifier = Modifier.padding(padding),
                // tabs fade with small drift
                enterTransition = { fadeIn(tween(FADE_MILLIS)) + slideInVertically(tween(FADE_MILLIS)) { it / 24 } },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(FADE_MILLIS)) },
                popExitTransition = { fadeOut(tween(120)) }
            ) {
                composable(ROUTE_TODAY) {
                    DashboardScreen(
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onOpenKeepRunning = { navController.navigate(ROUTE_KEEP_RUNNING) }
                    )
                }
                composable(ROUTE_RECORD) {
                    RecordScreen(onActivitySaved = { id -> navController.navigate(detailRoute(id)) })
                }
                composable(ROUTE_ACTIVITIES) {
                    ActivitiesScreen(onOpenActivity = { id -> navController.navigate(detailRoute(id)) })
                }
                composable(ROUTE_PROGRESS) { ProgressScreen() }
                composable(
                    route = ROUTE_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) {
                    ActivityDetailScreen(
                        onBack = { navController.popBackStack() },
                        onOpenShareCard = { id -> navController.navigate(shareCardRoute(id)) }
                    )
                }
                composable(
                    route = ROUTE_SETTINGS,
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenKeepRunning = { navController.navigate(ROUTE_KEEP_RUNNING) },
                        onOpenLegal = { navController.navigate(ROUTE_LEGAL) }
                    )
                }
                composable(
                    route = ROUTE_LEGAL,
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) {
                    LegalHubScreen(
                        onBack = { navController.popBackStack() },
                        onOpen = { kind -> navController.navigate(legalRoute(kind)) }
                    )
                }
                composable(
                    route = ROUTE_LEGAL_DOC,
                    arguments = listOf(navArgument("kind") { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) { entry ->
                    val kind = LegalKind.entries.firstOrNull { it.name == entry.arguments?.getString("kind") }
                        ?: LegalKind.PRIVACY
                    LegalDocumentScreen(kind = kind, onBack = { navController.popBackStack() })
                }
                composable(
                    route = ROUTE_SHARE_CARD,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) {
                    ShareCardScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = ROUTE_KEEP_RUNNING,
                    enterTransition = { slideInHorizontally(tween(PAGE_MILLIS)) { it } + fadeIn(tween(PAGE_MILLIS)) },
                    popExitTransition = { slideOutHorizontally(tween(PAGE_MILLIS)) { it } + fadeOut(tween(PAGE_MILLIS)) }
                ) {
                    KeepRunningScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}