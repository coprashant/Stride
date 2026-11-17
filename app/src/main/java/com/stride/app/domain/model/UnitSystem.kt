package com.stride.app.domain.model

enum class UnitSystem {
    METRIC,
    IMPERIAL;

    companion object {
        fun fromName(name: String?): UnitSystem = entries.firstOrNull { it.name == name } ?: METRIC
    }
}
