package com.kapav.ridemode.feature.ride

/** Android 12+ owns Home-to-PiP; broad system requests must not manually shrink Ride. */
internal fun usesAutomaticRidePip(sdk: Int): Boolean = sdk >= 31

internal fun shouldEnterLegacyRidePip(
    sdk: Int,
    rideActive: Boolean,
    resumed: Boolean,
    focused: Boolean,
    alreadyInPip: Boolean,
    finishing: Boolean,
    changingConfigurations: Boolean
): Boolean = sdk in 26..30 && rideActive && resumed && focused &&
    !alreadyInPip && !finishing && !changingConfigurations
