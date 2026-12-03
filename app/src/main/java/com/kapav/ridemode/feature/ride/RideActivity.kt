package com.kapav.ridemode.feature.ride

import android.content.Intent
import android.app.PictureInPictureParams
import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.kapav.ridemode.feature.widgets.LocalSpeedState
import com.kapav.ridemode.feature.widgets.LocalSpeedRefresh
import com.kapav.ridemode.feature.widgets.LocalSpeedUnit
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.kapav.ridemode.core.ui.components.LocalRideReducedMotion
import com.kapav.ridemode.core.ui.theme.RideTheme
import com.kapav.ridemode.data.RidePreferences
import com.kapav.ridemode.feature.widgets.GoogleMapsController
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RideActivity : ComponentActivity() {
    private val viewModel: RideViewModel by viewModels()
    private val navigation: RideNavigationViewModel by viewModels()
    private val inPip = mutableStateOf(false)
    private val introInterrupted = mutableStateOf(false)
    private val resumeCounter = mutableIntStateOf(0)
    private var keepAwake = true
    private var resumed = false
    private val mapLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) {
        navigation.refreshPermissions()
    }

    private fun mapControllerFor(id: String): GoogleMapsController =
        navigation.controller(id)

    private fun finishMapSessions() {
        navigation.finishRide()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        navigation.bind(this)
        receiveIncomingLocation(intent)
        if (Build.VERSION.SDK_INT >= 26) inPip.value = isInPictureInPictureMode
        volumeControlStream = AudioManager.STREAM_MUSIC
        val freshStart = savedInstanceState == null &&
            !RideSession.active.value && !intent.hasExtra(RideSession.EXTRA_STARTED_AT) &&
            !intent.hasExtra(IncomingLocationActivity.EXTRA_LOCATION)
        RideSession.start(this, intent.getLongExtra(RideSession.EXTRA_STARTED_AT, System.currentTimeMillis()))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        updateRidePipParams()
        setContent {
            val preferences by viewModel.preferences.collectAsState()
            val dark = preferences.themeMode.isDark(isSystemInDarkTheme())
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            RideTheme(darkTheme = dark) {
                val pages by viewModel.pages.collectAsState()
                val pagesLoaded by viewModel.pagesLoaded.collectAsState()
                val incoming by navigation.incoming.collectAsState()
                val incomingTarget by navigation.incomingTarget.collectAsState()
                val music by viewModel.music.collectAsState()
                val volume by viewModel.volume.collectAsState()
                val weather by viewModel.weather.collectAsState()
                val notifications by viewModel.notifications.collectAsState()
                val calls by viewModel.calls.collectAsState()
                val guidance by viewModel.guidance.collectAsState()
                val maxRows by viewModel.maxRows.collectAsState()
                val maxColumns by viewModel.maxColumns.collectAsState()
                LaunchedEffect(pages) {
                    viewModel.setSpeedEnabled(pages.any { it.page.enabled && it.widgets.any { widget ->
                        widget.visible && widget.typeId == "speedometer" } })
                }
                val active = RideSession.active.value
                val startupPreferences by produceState<RidePreferences?>(initialValue = null) {
                    value = viewModel.readPreferences()
                }
                var introFinished by rememberSaveable { mutableStateOf(!freshStart) }
                LaunchedEffect(active) { if (!active) finish() }
                LaunchedEffect(inPip.value) {
                    if (inPip.value) introFinished = true
                }
                SideEffect {
                    keepAwake = preferences.keepAwake
                    if (keepAwake && !inPip.value) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                CompositionLocalProvider(LocalSpeedState provides viewModel.speed,
                    LocalSpeedRefresh provides viewModel::refreshSpeed, LocalRideReducedMotion provides preferences.reducedMotion, LocalSpeedUnit provides preferences.speedUnit) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        val startup = startupPreferences
                        if (startup != null) {
                            RideDashboard(
                                pages = pages,
                                preferences = preferences,
                                music = music,
                                onMusicAction = viewModel::controlMusic,
                                volume = volume,
                                onVolumeChange = { viewModel.setVolume(it) },
                                weather = weather,
                                notifications = notifications,
                                calls = calls,
                                guidance = guidance,
                                maxRows = maxRows,
                                maxColumns = maxColumns,
                                inPip = inPip.value,
                                resumeCounter = resumeCounter.intValue,
                                mapControllerFor = ::mapControllerFor,
                                incomingTarget = incomingTarget,
                                incomingBusy = incoming.visible,
                                pagesLoaded = pagesLoaded,
                                incomingRequest = if (incoming.error == null && incoming.replaceDeadline == null && incoming.destination != null) incoming.request else null,
                                onPresentIncoming = { navigation.presentIncoming(pages, it) },
                                onRequestMapLocation = { mapLocationPermission.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION)) },
                                onSaverChange = { enabled ->
                                    window.attributes = window.attributes.apply {
                                        screenBrightness = oledWindowBrightness(enabled, resumed,
                                            inPip.value, preferences.reduceBrightness)
                                    }
                                },
                                onEndRide = { finishMapSessions(); RideSession.end(this@RideActivity); finish() }
                            )
                            IncomingLocationUi(incoming, navigation::dismissIncoming,
                                navigation::retryIncoming, navigation::searchIncomingInstead,
                                navigation::chooseIncoming,
                                { navigation.presentIncoming(pages, null, replace = true) })
                            if (freshStart && !introFinished && !introInterrupted.value && !inPip.value &&
                                startup.rideStartAnimation && !startup.reducedMotion) {
                                RideStartupAnimation { introFinished = true }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun receiveIncomingLocation(value: Intent) {
        // Android task reuse can deliver the original external action to this private
        // Activity. Validate it through the same boundary and normalize it once, so
        // recreation retains the generated ID instead of importing it again.
        val external = value.action == Intent.ACTION_VIEW || value.action == Intent.ACTION_SEND
        val raw = if (external) incomingLocationText(value)
            else value.getStringExtra(IncomingLocationActivity.EXTRA_LOCATION)
        if (raw == null) return
        val id = if (external) java.util.UUID.randomUUID().toString()
            else value.getStringExtra(IncomingLocationActivity.EXTRA_REQUEST_ID) ?: return
        if (external) setIntent(Intent(this, RideActivity::class.java)
            .putExtra(IncomingLocationActivity.EXTRA_REQUEST_ID, id)
            .putExtra(IncomingLocationActivity.EXTRA_LOCATION, raw))
        else setIntent(value)
        introInterrupted.value = true
        navigation.receiveLocation(id, raw)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveIncomingLocation(intent)
    }

    private fun supportsRidePip(): Boolean = Build.VERSION.SDK_INT >= 26 &&
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private fun updateRidePipParams(allowAutomaticEntry: Boolean = true) {
        if (Build.VERSION.SDK_INT < 26 || !supportsRidePip()) return
        val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= 31) {
            params.setSeamlessResizeEnabled(false)
                .setAutoEnterEnabled(allowAutomaticEntry && RideSession.active.value &&
                    !isFinishing && !isChangingConfigurations)
        }
        setPictureInPictureParams(params.build())
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= 26 && supportsRidePip() && shouldEnterLegacyRidePip(Build.VERSION.SDK_INT,
                RideSession.active.value, resumed, hasWindowFocus(), isInPictureInPictureMode,
                isFinishing, isChangingConfigurations)) {
            // Older Android requires explicit entry; system interruptions are not a user departure.
            runCatching { enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
                .onFailure { android.util.Log.w("RidemodePip", "PiP entry unavailable", it) }
        }
    }

    override fun onPictureInPictureRequested(): Boolean {
        // This callback also covers unsolicited system transitions. Android 12+ handles
        // intentional Home minimization via auto-enter; acknowledge without manual entry.
        // Android 11 uses the guarded legacy onUserLeaveHint fallback when false is returned.
        return usesAutomaticRidePip(Build.VERSION.SDK_INT)
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip.value = isInPictureInPictureMode
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        updateRidePipParams()
        viewModel.setSpeedForeground(true)
        viewModel.refreshMusic()
        viewModel.refreshNotifications()
        viewModel.refreshGuidance()
        viewModel.refreshVolume()
        navigation.refreshPermissions()
        viewModel.startWeather("ride")
        viewModel.startCalls("ride")
        resumeCounter.intValue++
        if (keepAwake && !inPip.value) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onPause() {
        resumed = false
        viewModel.setSpeedForeground(false)
        navigation.pauseIdleLookups()
        viewModel.stopWeather("ride")
        viewModel.stopCalls("ride")
        introInterrupted.value = true
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        super.onPause()
    }

    override fun onStop() {
        // A fully stopped Ride must not become eligible again due to a background call transition.
        updateRidePipParams(allowAutomaticEntry = false)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        navigation.saveViewStates()
        super.onSaveInstanceState(outState)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        navigation.configurationChanged(newConfig)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        navigation.trimMemory(level)
    }

    override fun onDestroy() {
        viewModel.setSpeedForeground(false)
        navigation.unbind(this)
        if (!isChangingConfigurations) finishMapSessions()
        super.onDestroy()
    }
}
