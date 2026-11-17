package com.stride.app.domain.model

data class DailySteps(
    val date: DualDate,
    val steps: Int,
    val goal: Int
)
