package com.kapav.ridemode

import com.kapav.ridemode.feature.ride.IncomingDestination
import com.kapav.ridemode.feature.ride.IncomingLocationResolver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class IncomingLocationResolverTest {
    @Test fun coordinatesNeedNoNetwork() = runBlocking {
        val result = IncomingLocationResolver { error("Must not fetch coordinates") }.resolve("geo:12,77")
        assertTrue(result is IncomingDestination.Point)
    }
    @Test fun shortLinkResolvesDestinationThroughAllowlistedRedirects() = runBlocking {
        var hops = 0
        val result = IncomingLocationResolver {
            hops++
            if (hops == 1) "https://goo.gl/maps/next" else "https://www.google.com/maps?query=12,77"
        }.resolve("https://maps.app.goo.gl/first")
        assertEquals(2, hops)
        assertEquals(12.0, (result as IncomingDestination.Point).latitude, 0.0)
    }
    @Test fun arbitraryHostsDowngradesAndCredentialsAreRejectedBeforeFetch() = runBlocking {
        listOf("https://evil.com/maps", "https://127.0.0.1/maps", "http://www.google.com/maps?q=1,2",
            "https://user@www.google.com/maps?q=1,2", "https://www.google.com:444/maps?q=1,2").forEach { next ->
            var count = 0
            val resolver = IncomingLocationResolver { count++; next }
            assertTrue(runCatching { resolver.resolve("https://maps.app.goo.gl/first") }.isFailure)
            assertEquals(1, count)
        }
    }
    @Test fun loopsAndExcessiveRedirectsAreBounded() = runBlocking {
        assertTrue(runCatching { IncomingLocationResolver { it.toString() }.resolve("https://maps.app.goo.gl/loop") }.isFailure)
        var count = 0
        assertTrue(runCatching { IncomingLocationResolver { "https://maps.app.goo.gl/${++count}" }
            .resolve("https://maps.app.goo.gl/first") }.isFailure)
        assertEquals(5, count)
    }
    @Test fun networkFailureNeverProducesGuessedDestination() = runBlocking {
        assertTrue(runCatching { IncomingLocationResolver { throw java.io.IOException("offline") }
            .resolve("https://maps.app.goo.gl/first") }.isFailure)
    }
}
