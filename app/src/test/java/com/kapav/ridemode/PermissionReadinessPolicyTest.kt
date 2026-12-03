package com.kapav.ridemode

import com.kapav.ridemode.feature.permissions.*
import org.junit.Assert.*
import org.junit.Test

class PermissionReadinessPolicyTest {
    private val task = permissionTaskKey(42, 3)
    @Test fun allGrantedHidesAndRevocationShowsAgain() {
        val ready = RideAccess.entries.map { AccessCheck(it, true) }
        assertFalse(showAccessSetup(ready, "", task))
        assertEquals(1f, accessProgress(ready).fraction, 0f)
        val revoked = ready.map { if (it.access == RideAccess.DIRECT_CALL) it.copy(granted = false) else it }
        assertTrue(showAccessSetup(revoked, "", task))
        assertEquals(4, accessProgress(revoked).granted)
    }
    @Test fun blockedCallLogDoesNotBecomeFakeCompletion() {
        val checks = RideAccess.entries.map { AccessCheck(it, it != RideAccess.CALL_LOG) }
        assertEquals(0.8f, accessProgress(checks).fraction, 0.001f)
        assertTrue(showAccessSetup(checks, "", task))
    }
    @Test fun approximateLocationDoesNotClaimSpeedAndNavigationReady() {
        val checks = listOf(AccessCheck(RideAccess.LOCATION, false, approximateOnly = true))
        assertEquals(0, accessProgress(checks).granted)
        assertTrue(showAccessSetup(checks, "", task))
    }
    @Test fun dismissalSurvivesSameTaskButNotNewTaskOrReboot() {
        val missing = listOf(AccessCheck(RideAccess.LOCATION, false))
        assertFalse(showAccessSetup(missing, task, permissionTaskKey(42, 3)))
        assertTrue(showAccessSetup(missing, task, permissionTaskKey(43, 3)))
        assertTrue(showAccessSetup(missing, task, permissionTaskKey(42, 4)))
    }
    @Test fun unsupportedGroupsAreNotCountedAndEmptySetIsSafe() {
        val checks = listOf(AccessCheck(RideAccess.LOCATION, true), AccessCheck(RideAccess.NOTIFICATION_ACCESS, false))
        assertEquals(2, accessProgress(checks).total)
        assertEquals(0.5f, accessProgress(checks).fraction, 0f)
        assertFalse(showAccessSetup(emptyList(), "", task))
        assertEquals(1f, accessProgress(emptyList()).fraction, 0f)
    }
}
