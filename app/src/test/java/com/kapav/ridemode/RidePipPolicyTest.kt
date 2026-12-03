package com.kapav.ridemode

import com.kapav.ridemode.feature.ride.shouldEnterLegacyRidePip
import com.kapav.ridemode.feature.ride.usesAutomaticRidePip
import org.junit.Assert.*
import org.junit.Test

class RidePipPolicyTest {
    private fun legacy(sdk: Int = 30, active: Boolean = true, resumed: Boolean = true,
        focused: Boolean = true, pip: Boolean = false, finishing: Boolean = false,
        recreating: Boolean = false) = shouldEnterLegacyRidePip(
        sdk, active, resumed, focused, pip, finishing, recreating)

    @Test fun modernAndroidUsesAutomaticHomeEntryWithoutManualRequestEntry() {
        for (sdk in listOf(31, 33, 36)) {
            assertTrue(usesAutomaticRidePip(sdk))
            assertFalse(legacy(sdk = sdk))
        }
    }

    @Test fun legacyHomeDepartureCanStillEnterPip() {
        for (sdk in 26..30) {
            assertFalse(usesAutomaticRidePip(sdk))
            assertTrue(legacy(sdk = sdk))
        }
    }

    @Test fun backgroundOrInterruptedRideCannotBeShrunkByALegacyRequest() {
        assertFalse(legacy(resumed = false))
        assertFalse(legacy(focused = false))
        assertFalse(legacy(resumed = false, focused = false))
    }

    @Test fun inactiveUnsupportedPipAndTeardownRejectEntry() {
        assertFalse(legacy(sdk = 24))
        assertFalse(legacy(sdk = 25))
        assertFalse(legacy(active = false))
        assertFalse(legacy(pip = true))
        assertFalse(legacy(finishing = true))
        assertFalse(legacy(recreating = true))
    }
}
