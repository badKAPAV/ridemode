package com.kapav.ridemode.feature.ride

import java.net.URI
import java.net.URLDecoder

/** Pure destination interpretation. Camera centers and route origins are never destinations. */
internal sealed interface IncomingDestination {
    data class Point(val latitude: Double, val longitude: Double, val label: String) : IncomingDestination
    data class Place(val id: String, val label: String) : IncomingDestination
    data class Search(val query: String) : IncomingDestination
    data class ShortLink(val url: String) : IncomingDestination
}

internal object IncomingLocationParser {
    const val MAX_INPUT = 8192
    private val links = Regex("(?i)(?:https?://|geo:|google.navigation:)[^\\s<>]+")
    private val pair = Regex("^([+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)),\\s*([+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+))(?:\\s*\\(([^()]*)\\))?$")
    private val longHosts = setOf("google.com", "www.google.com", "maps.google.com", "google.co.in", "www.google.co.in", "maps.google.co.in")
    private val shortHosts = setOf("maps.app.goo.gl", "goo.gl")

    fun parse(input: String): IncomingDestination {
        require(input.isNotBlank() && input.length <= MAX_INPUT) { "Share one location or Maps link" }
        require(input.none { it == '\u0000' }) { "Invalid location" }
        val matches = links.findAll(input).map { it.value }.toList()
        require(matches.size <= 1) { "Share one location at a time" }
        val value = (matches.singleOrNull() ?: input).trim()
        if (matches.isEmpty()) {
            require(!value.contains(Regex("[/:]")) && value.length <= 120 && value.any(Char::isLetterOrDigit)) {
                "This text does not contain a supported location"
            }
            return pointOrSearch(value)
        }
        val uri = URI(value)
        return when (uri.scheme.lowercase()) {
            "geo" -> {
                val body = uri.rawSchemeSpecificPart
                val params = parameters(body.substringAfter('?', ""))
                val coordinates = body.substringBefore('?').substringBefore(';')
                // Validate the geo anchor even when q supplies the destination.
                point(coordinates)
                params["q"]?.let(::pointOrSearch) ?: point(coordinates)
            }
            "google.navigation" -> pointOrSearch(parameters(uri.rawSchemeSpecificPart.substringAfter('?', uri.rawSchemeSpecificPart))["q"]
                ?: throw IllegalArgumentException("Navigation link has no destination"))
            "https", "http" -> parseWeb(uri)
            else -> throw IllegalArgumentException("Unsupported location link")
        }
    }

    fun allowedHttps(uri: URI): Boolean = uri.scheme == "https" && uri.rawUserInfo == null &&
        (uri.port == -1 || uri.port == 443) && recognizedHost(uri)

    private fun recognizedHost(uri: URI): Boolean {
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path.orEmpty()
        return when (host) {
            "maps.app.goo.gl" -> path.length > 1
            "goo.gl" -> path.startsWith("/maps/")
            in longHosts -> host.startsWith("maps.") || path == "/maps" || path.startsWith("/maps/")
            else -> false
        }
    }

    private fun parseWeb(uri: URI): IncomingDestination {
        require(uri.rawUserInfo == null && (uri.port == -1 || uri.port == 443 || (uri.scheme == "http" && uri.port == 80)) && recognizedHost(uri)) {
            "Unsupported Maps link"
        }
        if (uri.host.lowercase() in shortHosts) {
            require(uri.scheme == "https") { "Short Maps links must use HTTPS" }
            return IncomingDestination.ShortLink(uri.toASCIIString())
        }
        val params = parameters(uri.rawQuery.orEmpty())
        val directions = uri.path == "/maps/dir" || uri.path.orEmpty().startsWith("/maps/dir/") ||
            params.containsKey("destination") || params.containsKey("daddr")
        val query = if (directions) params["destination"] ?: params["daddr"] else params["query"] ?: params["q"]
        val id = if (directions) params["destination_place_id"] else params["query_place_id"]
        if (!id.isNullOrBlank()) {
            require(id.length <= 256 && id.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid place identifier" }
            return IncomingDestination.Place(id, query?.take(120)?.ifBlank { null } ?: "Shared place")
        }
        if (!query.isNullOrBlank()) return pointOrSearch(query)
        // Maps shares also put a search destination in the path, without a query parameter.
        if (!directions && uri.rawPath.orEmpty().startsWith("/maps/search/")) {
            val search = decode(uri.rawPath.substringAfter("/maps/search/").substringBefore('/'))
            if (search.isNotBlank()) return pointOrSearch(search)
        }
        // Path directions are accepted only when both endpoint slots are explicit. Ignore
        // optional camera/data suffixes; reject multi-stop/partial routes rather than guess.
        if (directions && uri.rawPath.orEmpty().startsWith("/maps/dir/")) {
            val endpoints = uri.rawPath.substringAfter("/maps/dir/").split('/').toMutableList()
            while (endpoints.lastOrNull().isNullOrEmpty() && endpoints.isNotEmpty()) endpoints.removeAt(endpoints.lastIndex)
            val stop = endpoints.indexOfFirst { it.startsWith("@") || it.startsWith("data=") }
            val path = if (stop >= 0) endpoints.take(stop) else endpoints
            if (path.size == 2 && path[1].isNotBlank()) return pointOrSearch(decode(path[1]))
        }
        // Modern place URLs encode the selected point as !3d/!4d. Do not use @ viewport.
        if (!directions && uri.path.orEmpty().startsWith("/maps/place/")) {
            val points = Regex("!3d([+-]?[0-9.]+)!4d([+-]?[0-9.]+)").findAll(uri.toString()).toList()
            require(points.size <= 1) { "Maps link contains multiple locations" }
            points.singleOrNull()?.let { return point("${it.groupValues[1]},${it.groupValues[2]}") }
            val name = uri.path.substringAfter("/maps/place/").substringBefore('/').replace('+', ' ')
            if (name.isNotBlank()) return pointOrSearch(name)
        }
        throw IllegalArgumentException("This Maps link has no clear destination. Share a place or search for it")
    }

    private fun parameters(query: String): Map<String, String> {
        val pairs = query.split('&').filter { it.isNotBlank() }.map {
            decode(it.substringBefore('=')) to decode(it.substringAfter('=', ""))
        }
        require(pairs.map { it.first }.distinct().size == pairs.size) { "Ambiguous location parameters" }
        return pairs.toMap()
    }
    private fun decode(value: String) = URLDecoder.decode(value, "UTF-8")
    private fun point(value: String): IncomingDestination.Point {
        val match = pair.matchEntire(value.trim()) ?: throw IllegalArgumentException("Invalid location coordinates")
        val lat = match.groupValues[1].toDouble()
        val lon = match.groupValues[2].toDouble()
        require(lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0) { "Location coordinates are out of range" }
        return IncomingDestination.Point(lat, lon, match.groupValues[3].ifBlank { "$lat, $lon" }.take(120))
    }
    private fun pointOrSearch(value: String): IncomingDestination {
        val clean = value.trim().removePrefix("loc:")
        if (clean.startsWith("place_id:")) {
            val id = clean.removePrefix("place_id:")
            require(id.length in 1..256 && id.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid place identifier" }
            return IncomingDestination.Place(id, "Shared place")
        }
        require(clean.isNotBlank() && clean.length <= 120 && clean.none(Char::isISOControl)) { "Invalid destination" }
        if (pair.matches(clean)) return point(clean)
        require(!clean.matches(Regex("^[+\\-\\d.,\\s]+$"))) { "Invalid location coordinates" }
        return IncomingDestination.Search(clean)
    }
}
