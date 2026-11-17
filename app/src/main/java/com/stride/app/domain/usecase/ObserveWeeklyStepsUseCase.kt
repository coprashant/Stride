package com.stride.app.domain.usecase

import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.repository.StepRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveWeeklyStepsUseCase @Inject constructor(
    private val stepRepository: StepRepository
) {
    operator fun invoke(days: Int = 7): Flow<List<DailySteps>> = stepRepository.observeLastDays(days)
}
