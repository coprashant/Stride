package com.stride.app.ui.permission

enum class AccessState {
    Granted,
    Denied,
    PermanentlyDenied
}

// resultCount goes up each time the system dialog returns a result
data class PermissionInfo(
    val status: AccessState,
    val resultCount: Int,
    val request: () -> Unit
)

data class StridePermissions(
    val activityRecognition: PermissionInfo,
    val notifications: PermissionInfo,
    val location: PermissionInfo
)
