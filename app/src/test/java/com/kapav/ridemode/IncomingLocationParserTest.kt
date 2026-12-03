package com.kapav.ridemode

import com.kapav.ridemode.feature.ride.IncomingDestination
import com.kapav.ridemode.feature.ride.IncomingLocationParser as Parser
import org.junit.Assert.*
import org.junit.Test
import java.net.URI

class IncomingLocationParserTest {
    private fun point(text: String) = Parser.parse(text) as IncomingDestination.Point
    private fun rejects(text: String) {
        assertTrue("Expected rejection: $text", runCatching { Parser.parse(text) }.isFailure)
    }
    @Test fun geoCoordinatesAndLabels() {
        assertEquals(IncomingDestination.Point(12.3, 77.4, "Meet here"), point("geo:0,0?q=12.3%2C77.4%28Meet%20here%29"))
        assertEquals(12.3, point("geo:12.3,77.4;u=20").latitude, 0.0)
        assertEquals(77.4, point("google.navigation:q=12.3%2C77.4&mode=b").longitude, 0.0)
    }
    @Test fun coordinateBoundsAndMalformedNumbers() {
        point("geo:-90,-180")
        point("geo:90,180")
        listOf("geo:91,0", "geo:0,181", "geo:NaN,0", "geo:1,Infinity", "geo:1,2?q=91,0", "geo:1,2?q=1,2,3",
            "geo:91,0?q=Market", "geo:1,2?q=%ZZ").forEach(::rejects)
    }
    @Test fun mapsDirectionsNeverUseOriginOrCamera() {
        val value = point("https://www.google.com/maps/dir/?api=1&origin=1,2&destination=12.3,77.4")
        assertEquals(12.3, value.latitude, 0.0)
        assertEquals(12.0, point("https://www.google.com/maps/dir/1,2/12,77/@3,4,12z").latitude, 0.0)
        rejects("https://www.google.com/maps/dir/1,2/@3,4,12z")
        rejects("https://www.google.com/maps/dir/1,2/3,4/5,6")
        rejects("https://www.google.com/maps/@12,77,14z")
        rejects("https://www.google.com/maps?center=12,77")
        rejects("https://www.google.com/maps?origin=12,77")
    }
    @Test fun actualWhatsAppCoordinateShareUsesSearchPath() {
        val destination = point("https://www.google.com/maps/search/22.702627,+88.466169?entry=tts&g_ep=EgoyMDI2MTEyMy4wIPu8ASoASAFQAw%3D%3D")
        assertEquals(22.702627, destination.latitude, 0.0)
        assertEquals(88.466169, destination.longitude, 0.0)
        assertEquals(IncomingDestination.Search("Central Market"), Parser.parse("https://www.google.com/maps/search/Central+Market"))
        assertEquals(12.0, point("geo:0,0?q=loc:12,77").latitude, 0.0)
        assertEquals(IncomingDestination.Place("ChIJ_123", "Shared place"), Parser.parse("https://maps.google.com/?q=place_id:ChIJ_123"))
    }
    @Test fun queryAndLegacyDestinationSupported() {
        assertEquals(12.0, point("https://maps.google.com/?q=12,77").latitude, 0.0)
        assertEquals(13.0, point("https://maps.google.com/maps?saddr=1,2&daddr=13,78").latitude, 0.0)
        assertEquals(IncomingDestination.Search("Central Market"), Parser.parse("https://www.google.co.in/maps/search/?api=1&query=Central+Market"))
    }
    @Test fun explicitPlaceIdWinsOverQuery() {
        assertEquals(IncomingDestination.Place("ChIJ_123", "Market"), Parser.parse("https://www.google.com/maps/search/?api=1&query=Market&query_place_id=ChIJ_123"))
        assertEquals(IncomingDestination.Place("ChIJ_123", "Shared place"), Parser.parse("https://www.google.com/maps/dir/?destination_place_id=ChIJ_123"))
        rejects("https://www.google.com/maps?query_place_id=bad%2Fid")
    }
    @Test fun placePointIsDifferentFromViewport() {
        val value = point("https://www.google.com/maps/place/Market/@1,2,10z/data=!4m2!3d12.3!4d77.4")
        assertEquals(12.3, value.latitude, 0.0)
        assertEquals(IncomingDestination.Search("Central Market"), Parser.parse("https://www.google.com/maps/place/Central+Market/@1,2,10z"))
        rejects("https://www.google.com/maps/place/Test/data=!3d1!4d2!3d3!4d4")
    }
    @Test fun sharedTextExtractsOneLinkWithoutUsingSurroundingText() {
        assertEquals(12.0, point("Meet here\nhttps://maps.google.com/?q=12,77\nSee you soon").latitude, 0.0)
        rejects("geo:1,2 geo:3,4")
        rejects("https://example.com/ geo:1,2")
        assertEquals(IncomingDestination.Search("Central Market Bengaluru"), Parser.parse("Central Market Bengaluru"))
        assertEquals(12.0, point("12,77").latitude, 0.0)
    }
    @Test fun hostileAndUnrelatedLinksNeverBecomeSearchText() {
        listOf("https://google.com.evil/maps?q=1,2", "https://www.google.com@evil.com/maps?q=1,2",
            "https://evil@www.google.com/maps?q=1,2", "https://www.google.com:444/maps?q=1,2",
            "https://www.google.com/search?q=1,2", "https://example.com/", "javascript:alert(1)",
            "file:///private/test", "https://goo.gl/other", "https://www.google.com/maps?q=1,2&q=3,4",
            "", "x".repeat(8193), "hello\u0000world").forEach(::rejects)
    }
    @Test fun shortLinksRequireAllowlistedHttps() {
        assertTrue(Parser.parse("https://maps.app.goo.gl/Abc") is IncomingDestination.ShortLink)
        assertTrue(Parser.parse("https://goo.gl/maps/Abc") is IncomingDestination.ShortLink)
        rejects("http://maps.app.goo.gl/Abc")
        assertFalse(Parser.allowedHttps(URI("https://127.0.0.1/maps")))
        assertFalse(Parser.allowedHttps(URI("https://maps.app.goo.gl.evil/Abc")))
        assertFalse(Parser.allowedHttps(URI("http://www.google.com/maps?q=1,2")))
    }
}
