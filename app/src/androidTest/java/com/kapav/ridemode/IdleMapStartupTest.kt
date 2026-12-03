package com.kapav.ridemode

import android.app.Notification
import android.app.NotificationManager
import android.os.SystemClock
import android.widget.FrameLayout
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.google.android.gms.maps.GoogleMap
import com.google.android.libraries.navigation.NavigationView
import com.google.android.libraries.navigation.OnNavigationUiChangedListener
import com.kapav.ridemode.feature.ride.RideActivity
import com.kapav.ridemode.feature.ride.RideNavigationViewModel
import com.kapav.ridemode.feature.ride.RideSession
import com.kapav.ridemode.feature.widgets.GoogleMapsController
import com.kapav.ridemode.feature.widgets.MapStage
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean

/** Real SDK initialization regression; requires configured keys, location and notification access.
 * Uses a temporary native surface without editing saved pages, requesting a route or granting access.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 26)
class IdleMapStartupTest {
    @Test fun freshIdleAndRetainedViewRecreationNeverEnterDrivingMode() {
        ActivityScenario.launch(RideActivity::class.java).use { scenario ->
            lateinit var owner: RideNavigationViewModel
            lateinit var controller: GoogleMapsController
            lateinit var root: FrameLayout
            lateinit var view: NavigationView
            var map: GoogleMap? = null
            val ready = AtomicBoolean(false)
            val unexpectedlyEnabled = AtomicBoolean(false)
            lateinit var listener: OnNavigationUiChangedListener
            scenario.onActivity { activity ->
                owner = ViewModelProvider(activity)[RideNavigationViewModel::class.java]
                root = FrameLayout(activity)
                activity.setContentView(root)
                controller = owner.controller("idle-startup-regression")
                assertTrue("Precise location must already be granted", controller.state.value.hasPreciseLocation)
                assertTrue("Notifications must already be enabled",
                    activity.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
            }
            fun mount() {
                ready.set(false)
                scenario.onActivity { activity ->
                    val mountedView = NavigationView(activity)
                    view = mountedView
                    listener = OnNavigationUiChangedListener { enabled ->
                        if (enabled) unexpectedlyEnabled.set(true)
                        controller.onNavigationUiChanged(mountedView, enabled)
                    }
                    view.addOnNavigationUiChangedListener(listener)
                    controller.attachNavigationView(view)
                    view.onCreate(controller.takeViewState())
                    view.setEtaCardEnabled(false)
                    root.addView(view)
                    view.getMapAsync {
                        map = it
                        controller.attachMap(mountedView, it)
                        ready.set(true)
                    }
                    view.onStart()
                    view.onResume()
                }
                val deadline = SystemClock.elapsedRealtime() + 20_000
                while (!ready.get() && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(50)
                assertTrue("Native map did not become ready", ready.get())
                // Catch delayed SDK defaults/services, not just the pre-ready false property.
                val observationEnd = SystemClock.elapsedRealtime() + 3_000
                while (SystemClock.elapsedRealtime() < observationEnd) {
                    scenario.onActivity { activity ->
                        assertFalse("SDK entered navigation-ready mode during idle", unexpectedlyEnabled.get())
                        assertFalse(view.isNavigationUiEnabled)
                        assertEquals(MapStage.IDLE, controller.state.value.stage)
                        val notifications = activity.getSystemService(NotificationManager::class.java).activeNotifications
                        assertFalse("Idle map posted an SDK navigation notification",
                            notifications.any { it.notification.category == Notification.CATEGORY_NAVIGATION })
                        assertTrue("Ride status notification was lost or overwritten",
                            notifications.any { it.notification.channelId == RideSession.NOTIFICATION_CHANNEL_ID })
                    }
                    SystemClock.sleep(100)
                }
            }
            fun unmount() {
                scenario.onActivity {
                    controller.saveViewState()
                    view.removeOnNavigationUiChangedListener(listener)
                    map?.let(controller::detachMap)
                    controller.detachNavigationView(view)
                    view.onPause()
                    view.onStop()
                    root.removeView(view)
                    view.onDestroy()
                    map = null
                }
            }
            try {
                repeat(3) {
                    mount()
                    val old = view
                    unmount()
                    // A late old-view notification must not act on its retained controller.
                    scenario.onActivity { controller.onNavigationUiChanged(old, true) }
                }
            } finally {
                if (view.parent != null) unmount()
                scenario.onActivity { activity ->
                    owner.finishRide()
                    RideSession.end(activity)
                }
            }
        }
    }
}
