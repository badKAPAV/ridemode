package com.kapav.ridemode

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kapav.ridemode.core.database.PageWithWidgets
import com.kapav.ridemode.core.database.RidePage
import com.kapav.ridemode.core.database.WidgetInstance
import com.kapav.ridemode.feature.ride.*
import com.kapav.ridemode.feature.widgets.MapStage
import com.kapav.ridemode.feature.widgets.NavigationSdkSession
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android delivery/lifecycle checks. Never grants permissions or requests a navigation route. */
@RunWith(AndroidJUnit4::class)
class IncomingLocationIntegrationTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun await(condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 10_000
        var ready = false
        while (!ready && SystemClock.elapsedRealtime() < end) {
            main { ready = condition() }
            if (!ready) SystemClock.sleep(30)
        }
        assertTrue("Incoming location did not reach expected state", ready)
    }
    private fun map(id: String, visible: Boolean = true) = WidgetInstance(id, "page", "google_maps", 0, 0, 6, 4, 4, 4, true, visible = visible)
    private fun page(widgets: List<WidgetInstance>, enabled: Boolean = true) = PageWithWidgets(RidePage("page", "Map", 0, enabled), widgets)

    @Test fun manifestReceivesLocationsAndTextWithoutClaimingUnrelatedWebsites() {
        val pm = context.packageManager
        fun receives(intent: Intent): Boolean = pm.queryIntentActivities(intent.setPackage(context.packageName), PackageManager.MATCH_DEFAULT_ONLY)
            .any { it.activityInfo.name.endsWith("IncomingLocationActivity") }
        assertTrue(receives(Intent(Intent.ACTION_VIEW, Uri.parse("geo:12,77"))))
        assertTrue(receives(Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=12,77"))))
        assertTrue(receives(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.app.goo.gl/test"))))
        assertTrue(receives(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps?q=12,77"))))
        assertTrue(receives(Intent(Intent.ACTION_SEND).setType("text/plain")))
        assertFalse(receives(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/"))))
        assertFalse(receives(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=test"))))
        assertFalse(receives(Intent(Intent.ACTION_SEND).setType("image/png")))
        assertFalse(pm.getActivityInfo(android.content.ComponentName(context, RideActivity::class.java), 0).exported)
    }

    @Test fun suppliedWhatsAppShortLinkResolvesOnRealDeviceWithoutStartingRoute() {
        val link = InstrumentationRegistry.getArguments().getString("incomingLink")
        org.junit.Assume.assumeNotNull(link)
        lateinit var model: RideNavigationViewModel
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), SavedStateHandle())
            model.receiveLocation("real-shared-link", link!!)
        }
        try {
            val deadline = SystemClock.elapsedRealtime() + 30_000
            var done = false
            while (!done && SystemClock.elapsedRealtime() < deadline) {
                main { done = !model.incoming.value.loading }
                if (!done) SystemClock.sleep(50)
            }
            main {
                assertNull(model.incoming.value.error)
                assertTrue("The supplied coordinate share must resolve to a point", model.incoming.value.destination is IncomingDestination.Point)
                val point = model.incoming.value.destination as IncomingDestination.Point
                assertEquals(22.702627, point.latitude, 0.000001)
                assertEquals(88.466169, point.longitude, 0.000001)
                model.presentIncoming(emptyList(), null)
                assertEquals(MapStage.SELECTED, model.controller(RideNavigationViewModel.TEMPORARY_MAP_ID).state.value.stage)
            }
        } finally { main { model.finishRide() } }
    }

    @Test fun explicitAddressShareOffersPlacesSelectionOrAnActionableProviderError() {
        lateinit var model: RideNavigationViewModel
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), SavedStateHandle())
            model.receiveLocation("address", "Howrah railway station")
        }
        try {
            val deadline = SystemClock.elapsedRealtime() + 30_000
            var done = false
            while (!done && SystemClock.elapsedRealtime() < deadline) {
                main { done = !model.incoming.value.loading }
                if (!done) SystemClock.sleep(50)
            }
            main {
                val state = model.incoming.value
                assertFalse("Address lookup must terminate", state.loading)
                assertNull("Address must not silently select the first place", state.destination)
                assertNull("Address lookup must not change Maps before explicit selection", model.incomingTarget.value)
                assertTrue("Expected choices or actionable provider feedback", state.choices.isNotEmpty() || state.error != null)
                state.error?.let { assertTrue(it.contains("Places") || it.contains("timed out") || it.contains("No places")) }
            }
        } finally { main { model.finishRide() } }
    }

    @Test fun boundaryRejectsUnsupportedActionsTypesAndOversizedPayloads() {
        assertNull(incomingLocationText(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_TEXT, "geo:1,2")))
        assertNull(incomingLocationText(Intent(Intent.ACTION_MAIN).putExtra(Intent.EXTRA_TEXT, "geo:1,2")))
        assertNull(incomingLocationText(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "x".repeat(8193))))
        assertEquals("geo:1,2", incomingLocationText(Intent(Intent.ACTION_VIEW, Uri.parse("geo:1,2"))))
    }

    @Test fun latestRequestWinsAndDuplicatesCannotReplaceDestination() {
        lateinit var model: RideNavigationViewModel
        val saved = SavedStateHandle()
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), saved)
            model.receiveLocation("old", "geo:1,2")
            model.receiveLocation("new", "geo:12,77")
            model.receiveLocation("new", "geo:3,4")
        }
        try {
            await { model.incoming.value.destination is IncomingDestination.Point }
            main {
                assertEquals(12.0, (model.incoming.value.destination as IncomingDestination.Point).latitude, 0.0)
                model.presentIncoming(listOf(page(listOf(map("saved-map")))), "saved-map")
                assertEquals("saved-map", model.incomingTarget.value?.first)
                assertEquals(MapStage.SELECTED, model.controller("saved-map").state.value.stage)
                assertTrue(model.controller("saved-map").state.value.expanded)
                assertFalse(model.incoming.value.visible)
                model.receiveLocation("new", "geo:3,4")
                assertFalse(model.incoming.value.visible)
                model.controller("saved-map").collapse()
            }
        } finally { main { model.finishRide() } }
    }

    @Test fun hiddenOrDisabledMapsUseTemporaryWidgetWithoutChangingSavedPages() {
        lateinit var model: RideNavigationViewModel
        val original = listOf(page(listOf(map("hidden", false))), page(listOf(map("disabled")), false))
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), SavedStateHandle())
            model.receiveLocation("temporary", "geo:12,77")
        }
        try {
            await { model.incoming.value.destination != null }
            main {
                model.presentIncoming(original, null)
                assertEquals(RideNavigationViewModel.TEMPORARY_MAP_ID, model.incomingTarget.value?.first)
                assertEquals(MapStage.SELECTED, model.controller(RideNavigationViewModel.TEMPORARY_MAP_ID).state.value.stage)
                assertFalse(original[0].widgets[0].visible)
                assertFalse(original[1].page.enabled)
            }
        } finally { main { model.finishRide() } }
    }

    @Test fun cancelledRequestCannotDeliverAndDraftRestorationNeverStartsRoute() {
        lateinit var model: RideNavigationViewModel
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), SavedStateHandle())
            model.receiveLocation("cancelled", "geo:1,2")
            model.dismissIncoming()
        }
        try {
            SystemClock.sleep(100)
            main { assertFalse(model.incoming.value.visible); assertNull(model.incomingTarget.value) }
        } finally { main { model.finishRide() } }
        main {
            model = RideNavigationViewModel(context, NavigationSdkSession(), SavedStateHandle(mapOf(
                "incoming_id" to "restored", "incoming_raw" to "geo:12,77")))
        }
        try {
            await { model.incoming.value.destination != null }
            main {
                model.presentIncoming(emptyList(), null)
                assertEquals(MapStage.SELECTED, model.controller(RideNavigationViewModel.TEMPORARY_MAP_ID).state.value.stage)
            }
        } finally { main { model.finishRide() } }
    }

    @Test fun originalLocationActionRedeliveredByTaskReuseIsValidatedAndNormalizedOnce() {
        try {
            ActivityScenario.launch<RideActivity>(Intent(context, RideActivity::class.java)).use { scenario ->
                lateinit var model: RideNavigationViewModel
                scenario.onActivity { activity ->
                    model = ViewModelProvider(activity)[RideNavigationViewModel::class.java]
                    instrumentation.callActivityOnNewIntent(activity, Intent(Intent.ACTION_VIEW, Uri.parse("geo:12,77")))
                }
                await { model.incomingTarget.value != null }
                var delivered: Pair<String, Long>? = null
                scenario.onActivity { activity ->
                    delivered = model.incomingTarget.value
                    assertNotNull(activity.intent.getStringExtra(IncomingLocationActivity.EXTRA_REQUEST_ID))
                    assertNull(activity.intent.action)
                    assertEquals(MapStage.SELECTED, model.controller(delivered!!.first).state.value.stage)
                }
                scenario.recreate()
                scenario.onActivity { activity ->
                    assertSame(model, ViewModelProvider(activity)[RideNavigationViewModel::class.java])
                    assertEquals(delivered, model.incomingTarget.value)
                    instrumentation.callActivityOnNewIntent(activity, Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")))
                    assertEquals(delivered, model.incomingTarget.value)
                }
            }
        } finally { main { RideSession.end(context) } }
    }

    @Test fun externalColdAndWarmDeliveryAndRecreationReuseRide() {
        try {
            ActivityScenario.launch<RideActivity>(Intent(context, RideActivity::class.java)).use { scenario ->
                lateinit var original: RideNavigationViewModel
                scenario.onActivity { original = ViewModelProvider(it)[RideNavigationViewModel::class.java] }
                context.startActivity(Intent(context, IncomingLocationActivity::class.java)
                    .setAction(Intent.ACTION_VIEW).setData(Uri.parse("geo:12,77"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                await { original.incomingTarget.value != null }
                main {
                    val state = original.controller(original.incomingTarget.value!!.first).state.value
                    assertEquals(MapStage.SELECTED, state.stage)
                    assertEquals(12.0, state.destination!!.location!!.latitude, 0.0)
                }
                scenario.recreate()
                scenario.onActivity { assertSame(original, ViewModelProvider(it)[RideNavigationViewModel::class.java]) }
                context.startActivity(Intent(context, IncomingLocationActivity::class.java)
                    .setAction(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "geo:13,78").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                await {
                    original.incomingTarget.value?.first?.let { original.controller(it).state.value.destination?.location?.latitude == 13.0 } == true
                }
                main { assertEquals(MapStage.SELECTED, original.controller(original.incomingTarget.value!!.first).state.value.stage) }
            }
            // A fresh external launch exercises the exported boundary without a pre-existing Ride.
            val monitor = instrumentation.addMonitor(RideActivity::class.java.name, null, false)
            try {
                context.startActivity(Intent(context, IncomingLocationActivity::class.java)
                    .setAction(Intent.ACTION_VIEW).setData(Uri.parse("geo:14,79"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                val launched = instrumentation.waitForMonitorWithTimeout(monitor, 10_000) as? RideActivity
                assertNotNull("Exported location entry did not launch Ride", launched)
                lateinit var coldModel: RideNavigationViewModel
                main { coldModel = ViewModelProvider(launched!!)[RideNavigationViewModel::class.java] }
                await {
                    coldModel.incomingTarget.value?.first?.let {
                        coldModel.controller(it).state.value.destination?.location?.latitude == 14.0
                    } == true
                }
                main { assertEquals(MapStage.SELECTED, coldModel.controller(coldModel.incomingTarget.value!!.first).state.value.stage) }
            } finally { instrumentation.removeMonitor(monitor) }
        } finally {
            context.sendBroadcast(Intent(context, RideNotificationReceiver::class.java).setAction(RideNotificationReceiver.ACTION_END_RIDE))
        }
    }
}
