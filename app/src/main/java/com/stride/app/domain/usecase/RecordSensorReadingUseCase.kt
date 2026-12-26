package com.stride.app.domain.usecase

import com.stride.app.domain.repository.StepRepository
import com.stride.app.domain.model.StepSensorReading
import javax.inject.Inject

class RecordSensorReadingUseCase @Inject constructor(
    private val stepRepository: StepRepository
) {
    suspend operator fun invoke(reading: StepSensorReading) = stepRepository.recordSensorReading(reading)
}
