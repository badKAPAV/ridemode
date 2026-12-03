package com.kapav.ridemode

import com.kapav.ridemode.feature.widgets.IdleMapTracking
import com.kapav.ridemode.feature.widgets.acceptIdleMapFix
import org.junit.Assert.*
import org.junit.Test

class IdleMapLocationPolicyTest {
    @Test fun launchFollowsAndRepeatedBrowsingNeedsExplicitGpsAction() {
        val tracking = IdleMapTracking()
        assertTrue(tracking.following)
        repeat(3) {
            assertTrue(tracking.onCameraMoveStarted(idle = true, userGesture = true))
            assertFalse(tracking.following)
            // Repeated gestures and application camera updates never resume following.
            assertFalse(tracking.onCameraMoveStarted(idle = true, userGesture = true))
            assertFalse(tracking.onCameraMoveStarted(idle = true, userGesture = false))
            assertFalse(tracking.following)
            tracking.recenter()
            assertTrue(tracking.following)
        }
    }

    @Test fun programmaticCameraUpdatesAndActiveNavigationGesturesDoNotPauseIdleFollowing() {
        val tracking = IdleMapTracking()
        assertFalse(tracking.onCameraMoveStarted(idle = true, userGesture = false))
        assertFalse(tracking.onCameraMoveStarted(idle = false, userGesture = true))
        assertTrue(tracking.following)
    }

    @Test fun acceptsFreshAdvancingFixesIncludingStationaryUpdates() {
        assertTrue(acceptIdleMapFix(10, 10, -1))
        assertTrue(acceptIdleMapFix(20, 25, 10))
        assertTrue(acceptIdleMapFix(10, 30_000_000_010L, -1))
    }
    @Test fun rejectsDelayedDuplicateReorderedAndFutureFixes() {
        assertFalse(acceptIdleMapFix(10, 30_000_000_011L, -1))
        assertFalse(acceptIdleMapFix(10, 20, 10))
        assertFalse(acceptIdleMapFix(9, 20, 10))
        assertFalse(acceptIdleMapFix(21, 20, -1))
    }
}
