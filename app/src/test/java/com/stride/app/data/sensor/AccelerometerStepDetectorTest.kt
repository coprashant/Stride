package com.stride.app.data.sensor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccelerometerStepDetectorTest {

    @Test
    fun detectsSeparatedWalkingPeaks() {
        val detector = AccelerometerStepDetector()

        assertFalse(detector.onSample(0f, 0f, 9.8f, 0L))
        assertTrue(detector.onSample(0f, 0f, 13f, 300_000_000L))
        assertFalse(detector.onSample(0f, 0f, 9.8f, 400_000_000L))
        assertFalse(detector.onSample(0f, 0f, 13f, 500_000_000L))
        assertTrue(detector.onSample(0f, 0f, 13f, 700_000_000L))
    }

    @Test
    fun ignoresSmallAccelerationNoise() {
        val detector = AccelerometerStepDetector()
        assertFalse(detector.onSample(0f, 0f, 9.8f, 0L))
        assertFalse(detector.onSample(0f, 0f, 10.0f, 100_000_000L))
        assertFalse(detector.onSample(0f, 0f, 10.1f, 200_000_000L))
    }
}
