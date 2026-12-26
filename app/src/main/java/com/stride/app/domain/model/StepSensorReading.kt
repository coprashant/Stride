package com.stride.app.domain.model

enum class StepSensorSource {
    COUNTER,
    DETECTOR,
    ACCELEROMETER
}

data class StepSensorReading(
    val source: StepSensorSource,
    val rawCounter: Long? = null,
    val incrementalSteps: Long = 0L,
    val bootedAtMillis: Long = 0L
) {
    companion object {
        fun counter(rawCounter: Long, bootedAtMillis: Long) =
            StepSensorReading(
                source = StepSensorSource.COUNTER,
                rawCounter = rawCounter.coerceAtLeast(0L),
                bootedAtMillis = bootedAtMillis
            )

        fun increment(source: StepSensorSource, steps: Long = 1L) =
            StepSensorReading(
                source = source,
                incrementalSteps = steps.coerceAtLeast(0L)
            )
    }
}
