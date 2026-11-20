package com.stride.app.core.math

import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.UserProfile
import kotlin.math.roundToInt

enum class BmiCategory { UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESE }

object FitnessEstimator {
    private const val KCAL_PER_KG_PER_KM = 0.57

    fun distanceMeters(steps: Int, profile: UserProfile): Double {
        return steps * profile.strideLengthMeters
    }

    fun distanceKm(steps: Int, profile: UserProfile): Double {
        return distanceMeters(steps, profile) / 1000.0
    }

    fun calories(steps: Int, profile: UserProfile): Int {
        return (distanceKm(steps, profile) * profile.weightKg * KCAL_PER_KG_PER_KM).roundToInt()
    }

    // Body mass index from height and weight
    fun bmi(profile: UserProfile): Double {
        val meters = profile.heightCm.coerceAtLeast(1) / 100.0
        return profile.weightKg / (meters * meters)
    }

    fun bmiCategory(bmi: Double): BmiCategory = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 25.0 -> BmiCategory.NORMAL
        bmi < 30.0 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESE
    }

    // Calories from MET values which are a standard way to estimate effort
    fun activityCalories(type: ActivityType, avgSpeedKmh: Double, movingMillis: Long, weightKg: Int): Int {
        val hours = movingMillis / 3_600_000.0
        return (met(type, avgSpeedKmh) * weightKg * hours).roundToInt()
    }

    fun met(type: ActivityType, speedKmh: Double): Double = when (type) {
        ActivityType.WALK -> when {
            speedKmh < 3.2 -> 2.8
            speedKmh < 4.8 -> 3.5
            speedKmh < 6.4 -> 4.8
            else -> 6.3
        }
        ActivityType.HIKE -> 6.0
        // Running effort in MET is close to the speed in km per hour
        ActivityType.RUN -> speedKmh.coerceIn(6.0, 18.0)
        ActivityType.RIDE -> when {
            speedKmh < 16.0 -> 6.8
            speedKmh < 19.0 -> 8.0
            speedKmh < 22.0 -> 10.0
            speedKmh < 26.0 -> 12.0
            else -> 15.8
        }
    }
}
