package com.kapav.ridemode.feature.ride

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** Never fetch arbitrary shared URLs or follow a redirect without validating its host. */
internal class IncomingLocationResolver(
    private val redirect: (URI) -> String = ::readMapsRedirect
) {
    suspend fun resolve(input: String): IncomingDestination = withContext(Dispatchers.IO) {
        withTimeout(15_000) {
            var result = IncomingLocationParser.parse(input)
            val visited = mutableSetOf<String>()
            repeat(5) {
                coroutineContext.ensureActive()
                val short = result as? IncomingDestination.ShortLink ?: return@withTimeout result
                check(visited.add(short.url)) { "Maps link redirects in a loop" }
                val uri = URI(short.url)
                require(IncomingLocationParser.allowedHttps(uri)) { "Unsupported Maps redirect" }
                val next = uri.resolve(redirect(uri))
                require(next.toString().length <= IncomingLocationParser.MAX_INPUT && IncomingLocationParser.allowedHttps(next)) {
                    "Unsupported Maps redirect"
                }
                result = IncomingLocationParser.parse(next.toASCIIString())
            }
            check(result !is IncomingDestination.ShortLink) { "Maps link has too many redirects" }
            result
        }
    }
}

private fun readMapsRedirect(uri: URI): String {
    val connection = uri.toURL().openConnection() as HttpURLConnection
    return try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 4_000
        connection.readTimeout = 4_000
        connection.setRequestProperty("User-Agent", "Ridemode/1.0")
        require(connection.responseCode in listOf(301, 302, 303, 307, 308)) {
            "Could not resolve this Maps link. Check your connection or search for the destination"
        }
        connection.getHeaderField("Location")?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Maps link has no destination redirect")
    } finally { connection.disconnect() }
}
