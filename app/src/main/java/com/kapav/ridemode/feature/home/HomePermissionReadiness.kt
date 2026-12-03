package com.kapav.ridemode.feature.home

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.ArrowRight
import com.adamglin.phosphoricons.fill.CheckCircle
import com.adamglin.phosphoricons.regular.X
import com.kapav.ridemode.core.ui.components.RideActionButton
import com.kapav.ridemode.core.ui.theme.RideUiTokens
import com.kapav.ridemode.feature.permissions.*
import com.kapav.ridemode.feature.ride.RideViewModel

@Composable
internal fun HomePermissionReadiness(viewModel: RideViewModel, taskKey: String) {
    val context = LocalContext.current
    val activity = LocalActivity.current ?: return
    val lifecycle = LocalLifecycleOwner.current
    val setup by viewModel.permissionSetup.collectAsState(initial = null)
    var checks by remember { mutableStateOf(readRideAccess(context, viewModel.hasNotificationAccess())) }
    var localDismissed by remember(taskKey) { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<RideAccess?>(null) }
    fun refresh() { checks = readRideAccess(context, viewModel.hasNotificationAccess()) }
    DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        lifecycle.lifecycle.addObserver(observer)
        refresh()
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val saved = setup ?: return
    val visible = !localDismissed && showAccessSetup(checks, saved.dismissedTask, taskKey)
    LaunchedEffect(visible) { if (!visible) selected = null }
    if (!visible) return
    val progress = accessProgress(checks)
    val pager = rememberPagerState(initialPage = checks.indexOfFirst { !it.granted }.coerceAtLeast(0), pageCount = { checks.size })
    Surface(shape = RoundedCornerShape(RideUiTokens.panelCorner), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(RideUiTokens.nonRideCardPadding),
            verticalArrangement = Arrangement.spacedBy(RideUiTokens.widgetPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Grant these permissions to make the most out of Ridemode",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    localDismissed = true
                    selected = null
                    viewModel.dismissPermissionSetup(taskKey)
                }, modifier = Modifier.size(RideUiTokens.minimumTouchTarget)) {
                    Icon(PhosphorIcons.Regular.X, "Dismiss setup until the app is removed from Recents and reopened")
                }
            }
            HorizontalPager(state = pager, pageSpacing = RideUiTokens.nonRideSectionGap,
                modifier = Modifier.fillMaxWidth().height(RideUiTokens.permissionTileHeight * LocalDensity.current.fontScale.coerceAtLeast(1f))) { index ->
                val check = checks[index]
                Surface(onClick = { selected = check.access },
                    shape = RoundedCornerShape(RideUiTokens.widgetCardCorner),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxSize().semantics {
                        contentDescription = "${check.access.title()}, ${check.status()}, permission ${index + 1} of ${checks.size}"
                    }) {
                    Row(Modifier.fillMaxSize().padding(horizontal = RideUiTokens.nonRideCardPadding),
                        horizontalArrangement = Arrangement.spacedBy(RideUiTokens.widgetPadding),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())
                            .padding(vertical = RideUiTokens.widgetPadding),
                            verticalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailItemGap)) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailItemGap)) {
                                Text(check.access.title(), style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f, fill = false))
                                if (check.granted) Icon(PhosphorIcons.Fill.CheckCircle, "Granted",
                                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(RideUiTokens.nonRideBackIcon))
                            }
                            Text(check.access.features(), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(Modifier.size(RideUiTokens.featureIconSize).semantics(mergeDescendants = true) {
                            contentDescription = "${progress.granted} of ${progress.total} access groups granted"
                        }, contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxSize(),
                                strokeWidth = RideUiTokens.selectionStroke)
                            Text("${progress.granted}/${progress.total}", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { selected = check.access }, modifier = Modifier.size(RideUiTokens.minimumTouchTarget)) {
                            Icon(PhosphorIcons.Fill.ArrowRight, "Review ${check.access.title()} permission")
                        }
                    }
                }
            }
        }
    }
    selected?.let { access ->
        val check = checks.firstOrNull { it.access == access } ?: return@let
        Dialog(onDismissRequest = { selected = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(RideUiTokens.nonRideHorizontalPadding),
                contentAlignment = Alignment.Center) {
                Surface(Modifier.widthIn(max = RideUiTokens.permissionDialogMaxWidth).fillMaxWidth().heightIn(max = maxHeight),
                    shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(RideUiTokens.panelContentPadding),
                        verticalArrangement = Arrangement.spacedBy(RideUiTokens.nonRideSectionGap)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(access.title(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { selected = null }, modifier = Modifier.size(RideUiTokens.minimumTouchTarget)) {
                                Icon(PhosphorIcons.Regular.X, "Close permission details")
                            }
                        }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(RideUiTokens.widgetPadding)) {
                            Text(check.status(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(access.features(), style = MaterialTheme.typography.bodyMedium)
                            Text(access.explanation(), style = MaterialTheme.typography.bodyMedium)
                            Text("Your data and controls", style = MaterialTheme.typography.titleSmall)
                            Text(access.dataUse(), style = MaterialTheme.typography.bodyMedium)
                            Text("If you don't allow it", style = MaterialTheme.typography.titleSmall)
                            Text(access.fallback(), style = MaterialTheme.typography.bodyMedium)
                            Text("Access is optional. Android controls the grant; in app settings, choose Permissions if needed. A grant does not place a call or start a ride, or guarantee GPS, network or compatible app data.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        // Outside the scroll owner: the action stays visible on small screens and large text.
                        RideActionButton(label = if (check.granted) "Manage permission" else "Grant permission",
                            onClick = { openRideAccessSettings(activity, access) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

private fun AccessCheck.status() = when {
    granted -> "Granted"
    approximateOnly -> "Approximate only — precise location is still needed"
    access == RideAccess.CALL_LOG -> "Not granted — Android or the installer may restrict this"
    else -> "Not granted"
}
private fun RideAccess.title() = when (this) {
    RideAccess.LOCATION -> "Precise location"
    RideAccess.NOTIFICATION_ACCESS -> "Notification access"
    RideAccess.DIRECT_CALL -> "Direct calling"
    RideAccess.CALL_LOG -> "Call history"
    RideAccess.RIDE_NOTIFICATIONS -> "Ride notifications"
}
private fun RideAccess.features() = when (this) {
    RideAccess.LOCATION -> "Speedometer, Google Maps, Weather"
    RideAccess.NOTIFICATION_ACCESS -> "Music controls, Messages, Turn guidance"
    RideAccess.DIRECT_CALL -> "SOS contacts, Recent-call redial"
    RideAccess.CALL_LOG -> "Recent calls"
    RideAccess.RIDE_NOTIFICATIONS -> "Ongoing Ride status, Open Ride, End Ride"
}
private fun RideAccess.explanation() = when (this) {
    RideAccess.LOCATION -> "Precise foreground location lets Speedometer read GPS speed and Google Maps follow your position and navigate. Approximate location is enough for Weather, but not speed or in-app navigation. Choose While using the app and enable Precise location."
    RideAccess.NOTIFICATION_ACCESS -> "Android notification access lets Ridemode find active media sessions, control supported music players, display current messages, and read available navigation cues from Google Maps notifications. Android grants this special access in Settings; some sideloaded installs first require Allow restricted settings in app details."
    RideAccess.DIRECT_CALL -> "Call permission lets SOS contacts and Recent calls place an ordinary phone call after you explicitly confirm it. It does not bypass confirmation, answer incoming calls, or automatically call from a notification."
    RideAccess.CALL_LOG -> "Call history lets the Calls widget show the five newest system call records. This permission can be hard restricted by Android. Sideloading an APK alone is not enough: the installer must also allowlist the permission, and device policies may still prevent a grant. App settings may not offer an Allow option."
    RideAccess.RIDE_NOTIFICATIONS -> "Ride notifications show ongoing Ride status and Open/End Ride actions outside the dashboard. On Android 13 and newer, Android may show a notification permission prompt. If notifications or the Ride channel are turned off, use Android settings to enable them."
}
private fun RideAccess.dataUse() = when (this) {
    RideAccess.LOCATION -> "Ridemode does not store a speed or coordinate history. Weather sends rounded approximate coordinates to Open-Meteo; Maps uses Google services for maps, search and routes. No background-location grant is requested here."
    RideAccess.NOTIFICATION_ACCESS -> "Notification access is broad: Android can expose notification contents, including private messages. Ridemode processes its bounded feed and navigation cues locally; Privacy mode masks message text. You can revoke access at any time. Music providers and Maps control the information they expose."
    RideAccess.DIRECT_CALL -> "Only the number you selected and confirmed is sent to Android's call flow. Emergency numbers always use the system dialer. Android owns incoming calls and may restrict direct calls. Selecting SOS contacts uses the system picker, without permission to scan your entire address book."
    RideAccess.CALL_LOG -> "Ridemode reads recent system records while Ride or the editor is visible and keeps no separate saved call history. Existing selected SOS contacts are independent of call-log access. Grant this only if you want the Recent calls widget."
    RideAccess.RIDE_NOTIFICATIONS -> "This allows Ridemode to post its own Ride status; it does not give access to other apps' notifications. Android decides how notifications appear, and notification controls follow the existing explicit End Ride action."
}
private fun RideAccess.fallback() = when (this) {
    RideAccess.LOCATION -> "With approximate access, Weather can still work. Without precise location, Speedometer and in-app navigation cannot provide their live location features. Other widgets remain available."
    RideAccess.NOTIFICATION_ACCESS -> "Music session controls, the message feed and notification-derived Turn guidance show unavailable/access-needed states. Clock, Battery and other independent widgets still work."
    RideAccess.DIRECT_CALL -> "Confirmed contact actions open the system dialer instead of calling directly. Calls still require you to complete the action in the phone app."
    RideAccess.CALL_LOG -> "The Calls widget shows unavailable. You can still use selected SOS contacts and the phone app. This card remains not granted if Android cannot allow access; dismiss the setup panel if you choose to continue without it."
    RideAccess.RIDE_NOTIFICATIONS -> "Ride still works in the app, but its notification-based status and return controls may be unavailable. Return using the app or system task switcher."
}
