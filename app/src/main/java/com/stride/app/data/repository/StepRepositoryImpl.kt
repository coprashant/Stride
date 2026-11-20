package com.stride.app.data.repository

import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.math.StepBaselineCalculator
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.data.mapper.toDomain
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.repository.StepRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class StepRepositoryImpl @Inject constructor(
    private val dao: DailyStepDao,
    private val preferences: StridePreferences,
    private val dateProvider: AdDateProvider,
    private val bsConverter: BsDateConverter,
    private val dispatchers: DispatcherProvider
) : StepRepository {

    private val writeMutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeToday(): Flow<DailySteps> {
        return dateProvider.observeToday().flatMapLatest { date ->
            combine(dao.observeDay(date.toString()), preferences.goal) { entity, goal ->
                DailySteps(
                    date = bsConverter.toDualDate(date),
                    steps = entity?.steps ?: 0,
                    goal = goal
                )
            }
        }.distinctUntilChanged()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeLastDays(days: Int): Flow<List<DailySteps>> {
        val count = days.coerceAtLeast(1)
        return dateProvider.observeToday().flatMapLatest { today ->
            val from = today.minusDays(count - 1L)
            dao.observeRange(from.toString(), today.toString()).map { rows ->
                val byDate = rows.associateBy { it.adDate }
                (0 until count).map { index ->
                    val date = from.plusDays(index.toLong())
                    val row = byDate[date.toString()]
                    row?.toDomain(bsConverter) ?: DailySteps(
                        date = bsConverter.toDualDate(date),
                        steps = 0,
                        goal = Constants.DEFAULT_GOAL
                    )
                }
            }
        }.flowOn(dispatchers.default)
    }

    // Rows are mapped away from the main thread and only the newest list is kept
    override fun observeHistory(): Flow<List<DailySteps>> {
        return dao.observeAll()
            .map { rows -> rows.map { it.toDomain(bsConverter) } }
            .conflate()
            .flowOn(dispatchers.default)
    }

    override suspend fun recordSensorReading(rawCounter: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val today = dateProvider.today()
                val state = preferences.updateStepState { previous ->
                    StepBaselineCalculator.calculate(previous, rawCounter, today)
                }
                val key = state.date.toString()
                val existing = dao.getDay(key)
                val newSteps = state.steps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                dao.upsert(
                    DailyStepEntity(
                        adDate = key,
                        bsDate = bsConverter.toDualDate(state.date).bsText,
                        // Never lower a saved value because of a clock or timezone change
                        steps = max(existing?.steps ?: 0, newSteps),
                        goal = preferences.currentGoal(),
                        updatedAt = dateProvider.nowMillis()
                    )
                )
            }
        }
    }

    override suspend fun ensureTodayRow() {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val today = dateProvider.today()
                val key = today.toString()
                if (dao.getDay(key) != null) return@withContext

                val state = preferences.currentStepState()
                val steps = if (state?.date == today) {
                    state.steps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                } else {
                    0
                }
                dao.upsert(
                    DailyStepEntity(
                        adDate = key,
                        bsDate = bsConverter.toDualDate(today).bsText,
                        steps = steps,
                        goal = preferences.currentGoal(),
                        updatedAt = dateProvider.nowMillis()
                    )
                )
            }
        }
    }
}
