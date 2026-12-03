package com.kapav.ridemode.feature.widgets

/** Ignore delayed/out-of-order fixes rather than moving the idle camera backwards. */
internal fun acceptIdleMapFix(fixNanos: Long, nowNanos: Long, newestNanos: Long): Boolean =
    fixNanos > newestNanos && nowNanos >= fixNanos && nowNanos - fixNanos <= 30_000_000_000L

/** Retained by the widget controller; lifecycle restarts must not undo manual browsing. */
internal class IdleMapTracking {
    var following: Boolean = true
        private set

    fun onCameraMoveStarted(idle: Boolean, userGesture: Boolean): Boolean {
        if (!idle || !userGesture || !following) return false
        following = false
        return true
    }

    fun recenter() { following = true }
}
