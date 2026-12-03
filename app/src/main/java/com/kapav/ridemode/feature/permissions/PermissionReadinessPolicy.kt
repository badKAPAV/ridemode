package com.kapav.ridemode.feature.permissions

internal enum class RideAccess { LOCATION, NOTIFICATION_ACCESS, DIRECT_CALL, CALL_LOG, RIDE_NOTIFICATIONS }
internal data class AccessCheck(val access: RideAccess, val granted: Boolean, val approximateOnly: Boolean = false)
internal data class AccessProgress(val granted: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 1f else granted.toFloat() / total
}
internal fun accessProgress(checks: List<AccessCheck>) = AccessProgress(checks.count { it.granted }, checks.size)
internal fun showAccessSetup(checks: List<AccessCheck>, dismissedTask: String, currentTask: String) =
    checks.any { !it.granted } && dismissedTask != currentTask
internal fun permissionTaskKey(taskId: Int, bootCount: Int) = "$bootCount:$taskId"
