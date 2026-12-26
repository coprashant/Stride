package com.stride.app.data.repository

import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.math.IntradayStepBucketCalculator
import com.stride.app.core.math.StepBaselineCalculator
import com.stride.app.core.math.StepState
import com.stride.app.core.math.StepUpdate
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.dao.IntradayStepBucketDao
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.data.mapper.toDomain
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.IntradayStepBucket
import com.stride.app.domain.model.StepSensorReading
import com.stride.app.domain.model.StepSensorSource
import com.stride.app.domain.repository.StepRepository
import java.time.LocalDate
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
    private val intradayStepBucketDao: IntradayStepBucketDao,
    private val sensorDataSource: StepSensorDataSource,
    private val preferences: StridePreferences,
    private val dateProvider: AdDateProvider,
    private val bsConverter: BsDateConverter,
    private val dispatchers: DispatcherProvider
) : StepRepository {

    private val writeMutex = Mutex()
    private var intradayTrackingStarted: Boolean? = null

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
    override fun observeTodayBuckets(): Flow<List<IntradayStepBucket>> {
        return dateProvider.observeToday().flatMapLatest { date ->
            intradayStepBucketDao.observeDay(date.toString()).map { buckets ->
                buckets.map { bucket ->
                    IntradayStepBucket(
                        startHour = bucket.startHour,
                        steps = bucket.steps
                    )
                }
            }
        }.distinctUntilChanged()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeLastDays(days: Int): Flow<List<DailySteps>> {
        val count = days.coerceAtLeast(1)
        return dateProvider.observeToday().flatMapLatest { today ->
            val from = today.minusDays(count - 1L)
            combine(dao.observeRange(from.toString(), today.toString()), preferences.goal) { rows, liveGoal ->
                val byDate = rows.associateBy { it.adDate }
                (0 until count).map { index ->
                    val date = from.plusDays(index.toLong())
                    val row = byDate[date.toString()]
                    when {
                        row == null -> DailySteps(bsConverter.toDualDate(date), 0, liveGoal)
                        // Today follows the live goal and past days keep their own goal
                        date == today -> row.toDomain(bsConverter).copy(goal = liveGoal)
                        else -> row.toDomain(bsConverter)
                    }
                }
            }
        }.flowOn(dispatchers.default)
    }

    // Rows are mapped away from the main thread and only the newest list is kept
    override fun observeHistory(): Flow<List<DailySteps>> {
        return combine(dao.observeAll(), dateProvider.observeToday(), preferences.goal) { rows, today, liveGoal ->
            rows.map { row ->
                val day = row.toDomain(bsConverter)
                if (day.date.ad == today) day.copy(goal = liveGoal) else day
            }
        }
            .conflate()
            .flowOn(dispatchers.default)
    }

    override suspend fun recordSensorReading(reading: StepSensorReading) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val today = dateProvider.today()
                val now = dateProvider.nowMillis()
                val zone = dateProvider.zone()
                // Saved count of today seeds the state when the state was lost
                val seed = dao.getDay(today.toString())?.steps?.toLong() ?: 0L
                var closed: List<Pair<LocalDate, Long>> = emptyList()
                var previousState: StepState? = null
                lateinit var update: StepUpdate
                val state = preferences.updateStepState { previous ->
                    previousState = previous
                    update = if (reading.source == StepSensorSource.COUNTER) {
                        StepBaselineCalculator.calculateWithCarry(
                            previous = previous,
                            rawCounter = requireNotNull(reading.rawCounter) {
                                "A counter reading must include the raw counter"
                            },
                            today = today,
                            nowMillis = now,
                            zone = zone,
                            seedSteps = seed,
                            bootCount = sensorDataSource.bootCount(),
                            bootedAtMillis = reading.bootedAtMillis,
                            sensorSource = reading.source
                        )
                    } else {
                        StepBaselineCalculator.calculateIncremental(
                            previous = previous,
                            incrementalSteps = reading.incrementalSteps,
                            today = today,
                            nowMillis = now,
                            sensorSource = reading.source,
                            seedSteps = seed,
                            bootCount = sensorDataSource.bootCount()
                        )
                    }
                    closed = update.closed
                    update.state
                }
                val goal = preferences.currentGoal()
                // Late steps go back to the days they belong to
                closed.forEach { (date, steps) -> saveDay(date, steps, goal, now, overwriteGoal = false) }
                saveDay(state.date, state.steps, goal, now, overwriteGoal = true)
                val collectIntradaySteps = intradayTrackingStarted
                    ?: intradayStepBucketDao.hasAnyBuckets().also { intradayTrackingStarted = it }
                IntradayStepBucketCalculator.forReading(
                    previous = previousState,
                    update = update,
                    today = today,
                    nowMillis = now,
                    zone = zone,
                    collectSteps = collectIntradaySteps
                ).forEach { bucket ->
                    intradayStepBucketDao.recordBucket(
                        adDate = today.toString(),
                        startHour = bucket.startHour,
                        steps = bucket.steps
                    )
                }
                intradayTrackingStarted = true
            }
        }
    }

    // Never lower a saved value because of a clock or timezone change
    private suspend fun saveDay(
        date: LocalDate,
        steps: Long,
        goal: Int,
        now: Long,
        overwriteGoal: Boolean
    ) {
        val key = date.toString()
        val existing = dao.getDay(key)
        val newSteps = steps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val wantedGoal = if (overwriteGoal) goal else existing?.goal ?: goal
        // Nothing new to save so skip the write and the observers stay quiet
        if (existing != null && existing.steps >= newSteps && existing.goal == wantedGoal) return
        dao.upsert(
            DailyStepEntity(
                adDate = key,
                bsDate = bsConverter.toDualDate(date).bsText,
                steps = max(existing?.steps ?: 0, newSteps),
                goal = wantedGoal,
                updatedAt = now
            )
        )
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
