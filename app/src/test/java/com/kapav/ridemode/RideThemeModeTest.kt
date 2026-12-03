package com.kapav.ridemode

import com.kapav.ridemode.data.RideThemeMode
import org.junit.Assert.*
import org.junit.Test

class RideThemeModeTest {
    @Test fun explicitChoicesOverrideSystemAndSystemTracksBothPalettes() {
        for (systemDark in listOf(false, true)) {
            assertFalse(RideThemeMode.LIGHT.isDark(systemDark))
            assertTrue(RideThemeMode.DARK.isDark(systemDark))
            assertEquals(systemDark, RideThemeMode.SYSTEM.isDark(systemDark))
        }
    }

    @Test fun missingOrUnknownStoredChoicePreservesExistingDarkDashboard() {
        assertEquals(RideThemeMode.DARK, RideThemeMode.fromStored(null))
        assertEquals(RideThemeMode.DARK, RideThemeMode.fromStored("unknown"))
        for (mode in RideThemeMode.entries) {
            assertEquals(mode, RideThemeMode.fromStored(mode.name))
        }
    }
}
