package com.kapav.ridemode.feature.ride

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.places.api.net.PlacesStatusCodes
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.gms.tasks.Task
import com.kapav.ridemode.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Explicit shared-address lookup; same India filter and minimal Details fields as widget search. */
internal class IncomingPlaces(private val context: Context) {
    private fun client(): com.google.android.libraries.places.api.net.PlacesClient {
        if (BuildConfig.PLACES_API_KEY.isBlank()) throw IncomingLocationFailure("Places key is missing. Configure Maps to open this place")
        if (!Places.isInitialized()) Places.initializeWithNewPlacesApiEnabled(context, BuildConfig.PLACES_API_KEY)
        return Places.createClient(context)
    }
    suspend fun search(query: String, token: AutocompleteSessionToken): List<IncomingDestination.Place> {
        require(query.length >= 3) { "Search with at least three characters" }
        val request = FindAutocompletePredictionsRequest.builder().setQuery(query).setCountries("IN")
            .setSessionToken(token).build()
        return client().findAutocompletePredictions(request).awaitIncoming().autocompletePredictions.map {
            IncomingDestination.Place(it.placeId, it.getFullText(null).toString().take(240))
        }
    }
    suspend fun point(place: IncomingDestination.Place, token: AutocompleteSessionToken?): IncomingDestination.Point {
        val request = FetchPlaceRequest.builder(place.id, listOf(Place.Field.LOCATION))
            .apply { if (token != null) setSessionToken(token) }.build()
        val location = client().fetchPlace(request).awaitIncoming().place.location
            ?: throw IllegalArgumentException("This place has no usable location")
        return IncomingDestination.Point(location.latitude, location.longitude, place.label)
    }
}

private suspend fun <T> Task<T>.awaitIncoming(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { failure ->
        val code = (failure as? ApiException)?.statusCode
        android.util.Log.w("RidemodeIncoming", "Places request failed (status $code)")
        val message = when (code) {
            PlacesStatusCodes.REQUEST_DENIED -> "Places access is not authorized. Check the Places API setup and key restrictions"
            PlacesStatusCodes.OVER_QUERY_LIMIT -> "Places quota or billing is unavailable. Try again later or choose a point on the map"
            PlacesStatusCodes.NETWORK_ERROR -> "Places search needs a connection. Try again or choose a point on the map"
            PlacesStatusCodes.NOT_FOUND -> "This place could not be found. Search for another destination"
            PlacesStatusCodes.INVALID_REQUEST -> "This location could not be looked up. Search for another destination"
            else -> "Places lookup is unavailable. Try again or choose a point on the map"
        }
        if (continuation.isActive) continuation.resumeWithException(IncomingLocationFailure(message))
    }
    addOnCanceledListener { continuation.cancel() }
}

internal class IncomingLocationFailure(message: String) : Exception(message)
