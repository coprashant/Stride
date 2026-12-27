package com.stride.app.domain.repository

// Asks for a Health Connect sync after new data was saved and does nothing when sync is off
interface HealthSyncTrigger {
    suspend fun syncSoonIfEnabled()
}
