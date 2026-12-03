package com.kapav.ridemode.feature.ride

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.kapav.ridemode.data.rect
import com.kapav.ridemode.core.database.PageWithWidgets
import com.kapav.ridemode.feature.widgets.MapStage
import androidx.lifecycle.ViewModel
import com.kapav.ridemode.feature.widgets.GoogleMapsController
import com.kapav.ridemode.feature.widgets.NavigationSdkSession
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject

/** Route/controller state survives Activity recreation; all Activity/View bindings are transient. */
@HiltViewModel
class RideNavigationViewModel @Inject constructor(@ApplicationContext private val context: Context,
    private val sdk: NavigationSdkSession, private val saved: SavedStateHandle) : ViewModel() {
    private val ride = sdk.beginRide()
    private val controllers = mutableMapOf<String, GoogleMapsController>()
    private var activity = WeakReference<Activity>(null)
    private var finished = false
    private val _incoming = MutableStateFlow(IncomingLocationState())
    internal val incoming = _incoming.asStateFlow()
    private val _incomingTarget = MutableStateFlow<Pair<String, Long>?>(null)
    internal val incomingTarget = _incomingTarget.asStateFlow()
    private var incomingJob: Job? = null
    private var targetJob: Job? = null
    private var generation = 0L
    private var requestId: String? = null
    private var rawInput: String? = null
    private var token: AutocompleteSessionToken? = null
    private val incomingPlaces = IncomingPlaces(context)
    private val resolver = IncomingLocationResolver()

    init {
        val raw = saved.get<String>("incoming_raw")
        val id = saved.get<String>("incoming_id")
        if (raw != null && id != null) receiveLocation(id, raw)
        else requestId = saved["incoming_id"]
    }

    internal fun receiveLocation(id: String, raw: String) {
        if (finished || id == requestId || raw.length > IncomingLocationParser.MAX_INPUT) return
        requestId = id
        rawInput = raw
        saved["incoming_id"] = id
        saved["incoming_raw"] = raw
        token = null
        resolveIncoming { resolver.resolve(raw) }
    }

    private fun resolveIncoming(resolve: suspend () -> IncomingDestination) {
        incomingJob?.cancel()
        val current = ++generation
        _incoming.value = IncomingLocationState(loading = true, request = current)
        incomingJob = viewModelScope.launch {
            try {
                withTimeout(20_000) {
                    val destination = resolve()
                    val resolved = when (destination) {
                        is IncomingDestination.Place -> incomingPlaces.point(destination, token)
                        else -> destination
                    }
                    if (current != generation || finished) return@withTimeout
                    if (resolved is IncomingDestination.Search) {
                        val session = AutocompleteSessionToken.newInstance().also { token = it }
                        val candidates = incomingPlaces.search(resolved.query, session)
                        if (current == generation && !finished) {
                            _incoming.value = IncomingLocationState(request = current, choices = candidates,
                                error = if (candidates.isEmpty()) "No places found. Search for the destination instead" else null)
                        }
                    } else _incoming.value = IncomingLocationState(request = current, destination = resolved)
                }
            } catch (_: TimeoutCancellationException) {
                if (current == generation && !finished) _incoming.value = IncomingLocationState(request = current,
                    error = "Opening this location timed out. Check your connection and try again")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: IncomingLocationFailure) {
                if (current == generation && !finished) _incoming.value = IncomingLocationState(request = current,
                    error = failure.message)
            }
            catch (_: Exception) {
                if (current == generation && !finished) _incoming.value = IncomingLocationState(request = current,
                    error = "Could not resolve this location. Check your connection or search for the destination")
            }
        }
    }

    internal fun chooseIncoming(place: IncomingDestination.Place) {
        if (place !in _incoming.value.choices) return
        resolveIncoming { place }
    }
    internal fun retryIncoming() {
        val raw = rawInput ?: return
        resolveIncoming { resolver.resolve(raw) }
    }
    internal fun searchIncomingInstead() {
        incomingJob?.cancel()
        _incoming.value = IncomingLocationState(request = ++generation, destination = IncomingDestination.Search(""))
    }
    internal fun dismissIncoming() {
        generation++
        incomingJob?.cancel()
        _incoming.value = IncomingLocationState()
        saved.remove<String>("incoming_raw")
        rawInput = null
    }

    /** The active route owner wins, even if its saved page is no longer visible. */
    internal fun presentIncoming(pages: List<PageWithWidgets>, currentWidget: String?, replace: Boolean = false) {
        val incoming = _incoming.value
        val destination = incoming.destination ?: return
        if (finished || incoming.error != null) return
        val owner = controllers.entries.firstOrNull { it.value.state.value.stage in
            listOf(MapStage.STARTING, MapStage.NAVIGATING, MapStage.STOPPING) }
        if (owner != null && !replace) {
            if (incoming.replaceDeadline == null) _incoming.value = incoming.copy(
                replaceDeadline = android.os.SystemClock.elapsedRealtime() + com.kapav.ridemode.core.util.CONFIRMATION_TIMEOUT_SECONDS * 1000L)
            return
        }
        if (owner != null) {
            val deadline = incoming.replaceDeadline ?: return
            if (android.os.SystemClock.elapsedRealtime() >= deadline) { dismissIncoming(); return }
            owner.value.stopNavigation()
            if (owner.value.state.value.stage == MapStage.STOPPING) {
                _incoming.value = incoming.copy(error = "Current navigation could not end. Keep it or retry replacement", replaceDeadline = null)
                return
            }
        }
        val maps = pages.filter { it.page.enabled }.mapNotNull { page ->
            page.widgets.firstOrNull { it.visible && it.typeId == "google_maps" }
        }.filter { com.kapav.ridemode.core.model.WidgetRegistry.valid(it.typeId,
            it.rect(), Int.MAX_VALUE) }
        val id = owner?.key ?: maps.firstOrNull { it.id == currentWidget }?.id ?: maps.firstOrNull()?.id ?: TEMPORARY_MAP_ID
        val target = controller(id)
        if (!target.importDestination(destination)) return
        _incomingTarget.value = id to incoming.request
        _incoming.value = IncomingLocationState()
        targetJob?.cancel()
        val deliveredId = requestId
        targetJob = viewModelScope.launch {
            target.state.collect { state ->
                if (requestId == deliveredId && (state.stage in listOf(MapStage.STARTING, MapStage.NAVIGATING) ||
                    (state.stage == MapStage.IDLE && !state.expanded))) {
                    saved.remove<String>("incoming_raw")
                    rawInput = null
                }
            }
        }
    }

    companion object { internal const val TEMPORARY_MAP_ID = "incoming-location-map" }

    fun bind(value: Activity) {
        activity = WeakReference(value)
        controllers.values.forEach { it.bindActivity(value) }
    }
    fun unbind(value: Activity) {
        controllers.values.forEach { it.unbindActivity(value) }
        if (activity.get() === value) activity.clear()
    }
    fun controller(id: String): GoogleMapsController = controllers.getOrPut(id) {
        check(!finished)
        GoogleMapsController(context, sdk, ride, id).also { controller -> activity.get()?.let(controller::bindActivity) }
    }
    fun refreshPermissions() = controllers.values.toList().forEach(GoogleMapsController::refreshPermission)
    fun pauseIdleLookups() = controllers.values.toList().forEach(GoogleMapsController::pauseIdleLocationLookup)
    fun saveViewStates() = controllers.values.toList().forEach(GoogleMapsController::saveViewState)
    fun configurationChanged(config: Configuration) = controllers.values.toList().forEach { it.configurationChanged(config) }
    fun trimMemory(level: Int) = controllers.values.toList().forEach { it.trimMemory(level) }
    fun finishRide() {
        if (finished) return
        finished = true
        incomingJob?.cancel()
        targetJob?.cancel()
        saved.remove<String>("incoming_raw")
        controllers.values.toList().forEach(GoogleMapsController::finishRide)
        controllers.clear()
        activity.clear()
        sdk.endRide(ride)
    }
    override fun onCleared() { finishRide() }
}

internal data class IncomingLocationState(
    val request: Long = 0,
    val loading: Boolean = false,
    val destination: IncomingDestination? = null,
    val choices: List<IncomingDestination.Place> = emptyList(),
    val error: String? = null,
    val replaceDeadline: Long? = null
) {
    val visible get() = loading || destination != null || choices.isNotEmpty() || error != null
}
