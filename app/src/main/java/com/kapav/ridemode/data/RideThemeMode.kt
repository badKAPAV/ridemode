package com.kapav.ridemode.data

/** Presentation only; OLED idle and native provider styling keep their own contracts. */
enum class RideThemeMode {
    LIGHT, DARK, SYSTEM;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemDark
    }

    companion object {
        fun fromStored(value: String?): RideThemeMode =
            entries.firstOrNull { it.name == value } ?: DARK
    }
}
