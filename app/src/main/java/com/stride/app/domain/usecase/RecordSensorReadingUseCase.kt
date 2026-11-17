package com.stride.app.domain.usecase

import com.stride.app.domain.repository.StepRepository
import javax.inject.Inject

class RecordSensorReadingUseCase @Inject constructor(
    private val stepRepository: StepRepository
) {
    suspend operator fun invoke(rawCounter: Long) = stepRepository.recordSensorReading(rawCounter)
}
