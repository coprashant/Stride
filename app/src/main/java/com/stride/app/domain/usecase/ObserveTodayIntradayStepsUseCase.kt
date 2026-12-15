package com.stride.app.domain.usecase

import com.stride.app.domain.model.IntradayStepBucket
import com.stride.app.domain.repository.StepRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveTodayIntradayStepsUseCase @Inject constructor(
    private val stepRepository: StepRepository
) {
    operator fun invoke(): Flow<List<IntradayStepBucket>> = stepRepository.observeTodayBuckets()
}
