package com.kapav.ridemode.feature.ride

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import android.os.SystemClock
import com.kapav.ridemode.core.ui.components.RideConfirmation
import com.kapav.ridemode.core.ui.components.FadeRideConfirmation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.adamglin.phosphoricons.fill.Power
import com.kapav.ridemode.core.util.CONFIRMATION_TIMEOUT_SECONDS
import com.kapav.ridemode.core.util.confirmationSecondsRemaining
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kapav.ridemode.core.database.PageWithWidgets
import com.kapav.ridemode.core.ui.theme.RideUiTokens
import com.kapav.ridemode.data.RidePreferences
import com.kapav.ridemode.data.MusicAction
import com.kapav.ridemode.data.MusicSessionState
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.fill.MapPin
import com.adamglin.phosphoricons.fill.Microphone
import com.adamglin.phosphoricons.fill.GridFour
import com.kapav.ridemode.feature.widgets.MapStage
import com.kapav.ridemode.feature.widgets.GoogleMapsController
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.bold.X
import com.adamglin.phosphoricons.regular.X
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RideDashboard(
    pages: List<PageWithWidgets>,
    preferences: RidePreferences,
    music: MusicSessionState,
    onMusicAction: (MusicAction) -> Unit,
    volume: com.kapav.ridemode.data.VolumeState,
    onVolumeChange: (Float) -> Boolean,
    weather: com.kapav.ridemode.data.WeatherState,
    notifications: com.kapav.ridemode.data.NotificationFeedState,
    calls: com.kapav.ridemode.data.CallHistoryState,
    guidance: com.kapav.ridemode.data.TurnGuidanceState,
    maxRows: Int,
    maxColumns: Int,
    inPip: Boolean = false,
    resumeCounter: Int,
    mapControllerFor: (String) -> GoogleMapsController,
    onRequestMapLocation: () -> Unit,
    incomingTarget: Pair<String, Long>? = null,
    incomingBusy: Boolean = false,
    pagesLoaded: Boolean = true,
    incomingRequest: Long? = null,
    onPresentIncoming: (String?) -> Unit = {},
    onSaverChange: (Boolean) -> Unit,
    onEndRide: () -> Unit
) {
    val savedPages = remember(pages) { pages.filter { it.page.enabled } }
    val importedId = incomingTarget?.first
    val importedController = importedId?.let(mapControllerFor)
    val importedState = importedController?.state?.collectAsState()?.value
    val temporaryPage = importedId != null && savedPages.none { page -> page.widgets.firstOrNull {
        it.visible && it.typeId == "google_maps" }?.id == importedId } &&
        (importedState?.expanded == true || importedState?.stage in listOf(MapStage.STARTING, MapStage.NAVIGATING, MapStage.STOPPING))
    val enabledPages = if (temporaryPage) savedPages + com.kapav.ridemode.core.database.PageWithWidgets(
        com.kapav.ridemode.core.database.RidePage("incoming-location-page", "Shared location", Int.MAX_VALUE, true),
        listOf(com.kapav.ridemode.core.database.WidgetInstance(importedId!!, "incoming-location-page", "google_maps",
            0, 0, maxColumns, minOf(maxRows, 24), 4, 4, true))) else savedPages
    val pager = rememberPagerState(pageCount = { enabledPages.size.coerceAtLeast(1) })
    val pagerScope = rememberCoroutineScope()
    val currentMapWidget = enabledPages.getOrNull(pager.settledPage)?.widgets
        ?.firstOrNull { it.visible && it.typeId == "google_maps" }
    val currentMapController = remember(currentMapWidget?.id) {
        currentMapWidget?.id?.let(mapControllerFor)
    }
    LaunchedEffect(incomingRequest, pages, pagesLoaded) {
        if (incomingRequest != null && pagesLoaded) onPresentIncoming(currentMapWidget?.id)
    }
    LaunchedEffect(incomingTarget, enabledPages.map { it.page.id }) {
        incomingTarget?.first?.let { id ->
            val index = enabledPages.indexOfFirst { page -> page.widgets.any { it.id == id && it.visible && it.typeId == "google_maps" } }
            if (index >= 0) pager.scrollToPage(index)
            else if (pager.currentPage >= enabledPages.size && enabledPages.isNotEmpty()) pager.scrollToPage(enabledPages.lastIndex)
        }
    }
    val currentMapState = currentMapController?.state?.collectAsState()?.value
    val mapExpanded = currentMapState?.expanded == true
    val mapSearchOpen = incomingBusy || currentMapState?.stage == MapStage.SEARCH || currentMapState?.stage == MapStage.RESOLVING ||
        currentMapState?.stopConfirmationSeconds != null || currentMapState?.stage == MapStage.STOPPING
    BackHandler(mapExpanded || currentMapState?.stopConfirmationSeconds != null) { currentMapController?.back() }
    var saver by remember { mutableStateOf(false) }
    var interactionCount by remember { mutableIntStateOf(0) }
    var endRideDeadline by remember { mutableStateOf<Long?>(null) }
    var endRideAfterFade by remember { mutableStateOf(false) }
    // PiP replaces the dashboard UI; a previously accepted End Ride must still complete.
    LaunchedEffect(inPip, endRideAfterFade) {
        if (inPip && endRideAfterFade) {
            endRideAfterFade = false
            onEndRide()
        }
    }
    val context = LocalContext.current
    BackHandler(endRideDeadline != null) { endRideDeadline = null }
    LaunchedEffect(resumeCounter, inPip, incomingTarget, incomingBusy) {
        saver = false
        interactionCount++
        endRideDeadline = null
    }
    LaunchedEffect(endRideDeadline) {
        val deadline = endRideDeadline ?: return@LaunchedEffect
        while (true) {
            val left = confirmationSecondsRemaining(deadline, SystemClock.elapsedRealtime())
            if (left == 0) { endRideDeadline = null; break }
            delay(1_000)
        }
    }
    LaunchedEffect(preferences.saverEnabled, preferences.saverDelaySeconds, interactionCount, inPip, resumeCounter, mapSearchOpen, endRideDeadline) {
        if (preferences.saverEnabled && !inPip && !mapSearchOpen && endRideDeadline == null) {
            delay(preferences.saverDelaySeconds * 1000L)
            saver = true
        } else saver = false
    }
    LaunchedEffect(saver, preferences.reduceBrightness, resumeCounter, inPip) {
        onSaverChange(saver)
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        if (inPip) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ride in progress", style = MaterialTheme.typography.titleLarge)
            }
            return@Surface
        }
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.pressed && !it.previousPressed } && !saver) {
                        interactionCount++
                    }
                }
            }
        }) {
            Column(
                modifier = Modifier.fillMaxSize().padding(
                    horizontal = RideUiTokens.rideSidePadding,
                    vertical = RideUiTokens.rideScreenPadding),
                verticalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailGap)
            ) {
                HorizontalPager(state = pager, key = { index -> enabledPages.getOrNull(index)?.page?.id ?: index }, userScrollEnabled = !mapExpanded && endRideDeadline == null,
                    modifier = Modifier.fillMaxWidth().weight(1f)) { index ->
                    val page = enabledPages.getOrNull(index)
                    if (page != null) {
                        val pageMapId = page.widgets.firstOrNull { it.visible && it.typeId == "google_maps" }?.id
                        val pageMapController = remember(pageMapId) { pageMapId?.let(mapControllerFor) }
                        FixedRideCanvas(page.widgets, maxRows, maxColumns, music, onMusicAction, volume, onVolumeChange,
                            weather, notifications, preferences.privacyMode, calls, guidance,
                            mapsController = pageMapController,
                            onRequestMapLocation = onRequestMapLocation, reducedMotion = preferences.reducedMotion,
                            initializeMap = !pager.isScrollInProgress && index == pager.settledPage)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No enabled page")
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val density = LocalDensity.current
                    val viewportWidth = with(density) { maxWidth.roundToPx() }
                    val gap = with(density) { RideUiTokens.rideRailGroupGap.roundToPx() }
                    val minimumPages = with(density) { RideUiTokens.minimumTouchTarget.roundToPx() }
                    androidx.compose.ui.layout.Layout(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).height(RideUiTokens.rideRailHeight),
                        content = {
                            RidePageIndicators(enabledPages, pager.settledPage, !mapExpanded,
                                preferences.reducedMotion) { index ->
                                pagerScope.launch { pager.animateScrollToPage(index) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailGroupGap),
                                verticalAlignment = Alignment.CenterVertically) {
                                RideRailTimeDate()
                                RideRailBattery()
                                if (mapExpanded) RideIconRailButton(PhosphorIcons.Fill.GridFour, null,
                                    contentDescription = "Restore widget grid",
                                    onClick = { currentMapController?.collapse() })
                                if (preferences.showMapsShortcut) RideIconRailButton(PhosphorIcons.Fill.MapPin, "Maps",
                                    onClick = { openExternalMaps(context) }, contentDescription = "Open Google Maps app")
                                RideIconRailButton(PhosphorIcons.Fill.Microphone, null,
                                    contentDescription = "Assistant unavailable",
                                    secondary = true, enabled = false,
                                    onClick = {})
                                RideEndButton(onClick = {
                                    if (endRideDeadline == null) {
                                        endRideDeadline = SystemClock.elapsedRealtime() + CONFIRMATION_TIMEOUT_SECONDS * 1_000L
                                    }
                                })
                            }
                        }
                    ) { children, constraints ->
                        // Measure controls first; the capsule receives every remaining pixel.
                        val trailing = children[1].measure(constraints.copy(minWidth = 0,
                            maxWidth = androidx.compose.ui.unit.Constraints.Infinity))
                        val width = maxOf(viewportWidth, trailing.width + gap + minimumPages)
                        val capsule = children[0].measure(androidx.compose.ui.unit.Constraints.fixed(
                            width - trailing.width - gap, constraints.maxHeight))
                        layout(width, constraints.maxHeight) {
                            capsule.placeRelative(0, 0)
                            trailing.placeRelative(width - trailing.width, (constraints.maxHeight - trailing.height) / 2)
                        }
                    }
                }
            }
            AnimatedVisibility(visible = saver,
                enter = fadeIn(tween(if (preferences.reducedMotion) 0 else RideUiTokens.oledTransitionMillis)),
                exit = fadeOut(tween(if (preferences.reducedMotion) 0 else RideUiTokens.oledTransitionMillis))) {
                Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        saver = false
                        interactionCount++
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                }) {
                    Box(Modifier.fillMaxSize().alpha(oledContentOpacity(preferences.reduceBrightness))) {
                        OledSaverContent(preferences, music, weather)
                    }
                }
            }
            FadeRideConfirmation(endRideDeadline, preferences.reducedMotion, onHidden = {
                if (endRideAfterFade) {
                    endRideAfterFade = false
                    onEndRide()
                }
            }) { shownDeadline, opacity, interactive ->
                RideEndConfirmation(shownDeadline, opacity, interactive,
                    onKeep = { endRideDeadline = null }, onConfirm = {
                        val deadline = endRideDeadline
                        if (deadline != null && confirmationSecondsRemaining(deadline, SystemClock.elapsedRealtime()) > 0) {
                            endRideAfterFade = true
                        }
                        endRideDeadline = null
                    })
            }
        }
    }
}

@Composable
private fun RideIconRailButton(
    icon: ImageVector, label: String?, onClick: () -> Unit,
    enabled: Boolean = true, secondary: Boolean = false, contentDescription: String = label ?: ""
) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier.height(RideUiTokens.rideRailHeight)
            .then(if (label == null) Modifier.size(RideUiTokens.rideRailHeight) else Modifier)
            .semantics { this.contentDescription = contentDescription },
        shape = RoundedCornerShape(RideUiTokens.rideButtonCorner),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = if (secondary) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = RideUiTokens.disabledRailContentOpacity)
        ),
        contentPadding = PaddingValues(horizontal = RideUiTokens.contentGap, vertical = 0.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(RideUiTokens.iconSize))
        if (label != null) {
            Spacer(Modifier.size(RideUiTokens.widgetPadding))
            Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun RideEndButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick,
        modifier = Modifier.height(RideUiTokens.rideRailHeight)
            .semantics { contentDescription = "End ride" },
        shape = RoundedCornerShape(RideUiTokens.rideButtonCorner),
        contentPadding = PaddingValues(horizontal = RideUiTokens.widgetPadding, vertical = 0.dp)) {
        Icon(PhosphorIcons.Regular.X, contentDescription = null,
            modifier = Modifier.size(RideUiTokens.iconSize))
        Spacer(Modifier.size(RideUiTokens.widgetPadding))
        Text("END", style = rideRailTextStyle(), maxLines = 1, softWrap = false)
    }
}

@Composable
fun RideRailButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(RideUiTokens.rideRailHeight),
        shape = RoundedCornerShape(RideUiTokens.rideButtonCorner),
        contentPadding = PaddingValues(horizontal = RideUiTokens.rideScreenPadding, vertical = 0.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1)
    }
}

@Composable
private fun RideEndConfirmation(deadline: Long, opacity: Float, interactive: Boolean, onKeep: () -> Unit, onConfirm: () -> Unit) {
    Surface(Modifier.fillMaxSize().graphicsLayer { alpha = opacity }
        .then(if (interactive) Modifier else Modifier.clearAndSetSemantics { })
        .pointerInput(Unit) { detectTapGestures { } },
        color = RideUiTokens.confirmationScrimColor, contentColor = RideUiTokens.confirmationContentColor) {
        Box(Modifier.fillMaxSize().padding(RideUiTokens.screenPadding), contentAlignment = Alignment.Center) {
            RideConfirmation("End this ride?", "", deadline, "End ride", PhosphorIcons.Bold.X,
                onDismiss = { if (interactive) onKeep() }, onConfirm = onConfirm,
                dismissLabel = "Keep riding", destructive = true, enabled = interactive,
                modifier = Modifier.widthIn(max = RideUiTokens.confirmationMaxWidth))
        }
    }
}
