package com.kapav.ridemode.data

/** Only onboarding choices are persisted; permission grants always come from Android. */
internal data class PermissionSetupState(val dismissedTask: String = "")
