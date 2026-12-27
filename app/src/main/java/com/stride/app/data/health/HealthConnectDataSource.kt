package com.stride.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

// Stride only writes to Health Connect and never reads from it
object HealthConnectPermissions {
    val steps: String = HealthPermission.getWritePermission(StepsRecord::class)
    val exercise: String = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    val distance: String = HealthPermission.getWritePermission(DistanceRecord::class)
    val calories: String = HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class)
    val route: String = HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE

    val all: Set<String> = setOf(steps, exercise, distance, calories, route)
}

enum class HealthConnectAvailability { AVAILABLE, NOT_INSTALLED, UPDATE_REQUIRED }

// Thin wrapper so the rest of the app never touches the client directly
@Singleton
class HealthConnectDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    fun availability(): HealthConnectAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
        else -> HealthConnectAvailability.NOT_INSTALLED
    }

    // Only permissions that Stride asks for are returned
    suspend fun grantedPermissions(): Set<String> =
        client.permissionController.getGrantedPermissions().intersect(HealthConnectPermissions.all)

    suspend fun insert(records: List<Record>) {
        if (records.isNotEmpty()) client.insertRecords(records)
    }

    suspend fun deleteByClientIds(type: KClass<out Record>, clientRecordIds: List<String>) {
        if (clientRecordIds.isNotEmpty()) {
            client.deleteRecords(type, recordIdsList = emptyList(), clientRecordIdsList = clientRecordIds)
        }
    }
}
