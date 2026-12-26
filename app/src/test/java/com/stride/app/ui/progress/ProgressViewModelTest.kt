package com.stride.app.ui.progress

import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.domain.logic.CalendarMonthBuilder
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.model.StepSensorReading
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.repository.StepRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = TestSettingsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun calendarFollowsGlobalSettingUntilLocallySelected() = runTest(dispatcher) {
        val viewModel = observeViewModel()
        assertEquals(CalendarMode.BS, viewModel.uiState.value.calendarMode)

        viewModel.previousMonth()
        advanceUntilIdle()
        settings.settings.value = AppSettings(calendarMode = CalendarMode.AD)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CalendarMode.AD, state.calendarMode)
        assertEquals(CalendarMode.AD, state.calendar?.mode)
        assertEquals(11, state.calendar?.month)
    }

    @Test
    fun localToggleResetsMonthWithoutChangingGlobalSetting() = runTest(dispatcher) {
        val viewModel = observeViewModel()
        viewModel.previousMonth()
        advanceUntilIdle()

        viewModel.setMode(CalendarMode.AD)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CalendarMode.AD, state.calendarMode)
        assertEquals(CalendarMode.AD, state.calendar?.mode)
        assertEquals(2026, state.calendar?.year)
        assertEquals(11, state.calendar?.month)
        assertEquals(CalendarMode.BS, settings.settings.value.calendarMode)
        assertEquals(0, settings.updateCount)

        viewModel.previousMonth()
        advanceUntilIdle()
        assertEquals(10, viewModel.uiState.value.calendar?.month)
        viewModel.nextMonth()
        advanceUntilIdle()
        assertEquals(11, viewModel.uiState.value.calendar?.month)

        viewModel.setMode(CalendarMode.BS)
        advanceUntilIdle()
        assertEquals(CalendarMode.BS, viewModel.uiState.value.calendar?.mode)
        assertEquals(0, settings.updateCount)
    }

    @Test
    fun localOverrideStaysInSectionAndNewScreenUsesGlobalDefault() = runTest(dispatcher) {
        settings.settings.value = AppSettings(calendarMode = CalendarMode.AD)
        val viewModel = observeViewModel()
        viewModel.setMode(CalendarMode.BS)
        advanceUntilIdle()

        settings.settings.value = AppSettings(calendarMode = CalendarMode.BS)
        advanceUntilIdle()
        settings.settings.value = AppSettings(calendarMode = CalendarMode.AD)
        advanceUntilIdle()

        assertEquals(CalendarMode.BS, viewModel.uiState.value.calendarMode)
        assertEquals(CalendarMode.AD, observeViewModel().uiState.value.calendarMode)
        assertEquals(0, settings.updateCount)
    }

    @Test
    fun unavailableBsCalendarFallsBackToAd() = runTest(dispatcher) {
        val viewModel = observeViewModel("2200-01-15T12:00:00Z")
        val state = viewModel.uiState.value

        assertFalse(state.bsAvailable)
        assertEquals(CalendarMode.AD, state.calendarMode)
        assertEquals(CalendarMode.AD, state.calendar?.mode)
        assertEquals(2200, state.calendar?.year)
        assertEquals(CalendarMode.BS, settings.settings.value.calendarMode)
    }

    private fun TestScope.observeViewModel(
        instant: String = "2026-11-15T12:00:00Z"
    ): ProgressViewModel {
        val converter = BsDateConverter()
        val viewModel = ProgressViewModel(
            activityRepository = EmptyActivities,
            stepRepository = EmptySteps,
            settingsRepository = settings,
            calendarBuilder = CalendarMonthBuilder(converter),
            converter = converter,
            dateProvider = AdDateProvider(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC)),
            dispatchers = object : DispatcherProvider {
                override val io = dispatcher
                override val default = dispatcher
                override val main = dispatcher
            }
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
        return viewModel
    }

    private class TestSettingsRepository : SettingsRepository {
        override val settings = MutableStateFlow(AppSettings(calendarMode = CalendarMode.BS))
        override val goal = settings.map { it.goal }
        override val profile = settings.map { it.profile }
        override val units = settings.map { it.units }
        var updateCount = 0

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            updateCount++
            settings.value = transform(settings.value)
        }
    }

    private object EmptySteps : StepRepository {
        override fun observeHistory() = flowOf(emptyList<DailySteps>())
        override fun observeToday() = error("Unused in calendar tests")
        override fun observeTodayBuckets() = error("Unused in calendar tests")
        override fun observeLastDays(days: Int) = error("Unused in calendar tests")
        override suspend fun recordSensorReading(reading: StepSensorReading) =
            error("Unused in calendar tests")
        override suspend fun ensureTodayRow() = error("Unused in calendar tests")
    }

    private object EmptyActivities : ActivityRepository {
        override fun observeFinished() = flowOf(emptyList<Activity>())
        override fun observeActive() = error("Unused in calendar tests")
        override fun observeActivity(id: Long) = error("Unused in calendar tests")
        override fun observePoints(id: Long) = error("Unused in calendar tests")
        override suspend fun getActive() = error("Unused in calendar tests")
        override suspend fun getActivity(id: Long) = error("Unused in calendar tests")
        override suspend fun getPoints(id: Long) = error("Unused in calendar tests")
        override suspend fun getLastPointTime(id: Long) = error("Unused in calendar tests")
        override suspend fun start(type: ActivityType) = error("Unused in calendar tests")
        override suspend fun addPoint(id: Long, point: RoutePoint) = error("Unused in calendar tests")
        override suspend fun pause(id: Long) = error("Unused in calendar tests")
        override suspend fun resume(id: Long) = error("Unused in calendar tests")
        override suspend fun resumeAfterInterruption(id: Long) = error("Unused in calendar tests")
        override suspend fun finish(id: Long, weightKg: Int, endTimeOverride: Long?) =
            error("Unused in calendar tests")
        override suspend fun rename(id: Long, title: String) = error("Unused in calendar tests")
        override suspend fun delete(id: Long) = error("Unused in calendar tests")
    }
}
