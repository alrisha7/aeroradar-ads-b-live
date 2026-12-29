package com.example

import com.example.data.model.AltitudeBand
import com.example.data.model.GeoMath
import com.example.data.model.RadarCenter
import com.example.data.remote.AdsbJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdsbRadarUnitTest {

    private val hkgCenter = RadarCenter(
        code = "HKG",
        name = "香港国际",
        subtitle = "VHHH",
        latitude = 22.3080,
        longitude = 113.9185
    )

    @Test
    fun `geodetic bearing and distance compute relative position accurately`() {
        // Point due North by 1 degree latitude (~60 NM)
        val distNm = GeoMath.distanceNm(22.0, 114.0, 23.0, 114.0)
        val bearing = GeoMath.bearingDegrees(22.0, 114.0, 23.0, 114.0)
        assertEquals(60.0, distNm, 0.5)
        assertEquals(0.0, bearing, 0.5)

        // Point due East
        val eastBearing = GeoMath.bearingDegrees(0.0, 100.0, 0.0, 101.0)
        assertEquals(90.0, eastBearing, 0.5)
    }

    @Test
    fun `parseReadsbJson handles numeric altitude, ground string, and airline lookup`() {
        val sampleJson = """
            {
              "now": 1735300000000,
              "ac": [
                {
                  "hex": "780a1b",
                  "flight": "CCA1501 ",
                  "r": "B-1234",
                  "t": "A359",
                  "lat": 22.8080,
                  "lon": 114.2185,
                  "alt_baro": 34000,
                  "gs": 462.5,
                  "track": 185.0,
                  "baro_rate": 1200,
                  "squawk": "2145"
                },
                {
                  "hex": "780c2d",
                  "flight": "CPA888  ",
                  "lat": 22.3100,
                  "lon": 113.9200,
                  "alt_baro": "ground",
                  "gs": 14.0,
                  "track": 70.0
                }
              ]
            }
        """.trimIndent()

        val parsed = AdsbJsonParser.parseReadsbJson(sampleJson, hkgCenter, 100, "ADSB.fi")
        assertEquals(2, parsed.size)

        // Sorted by nearest distance first: CPA888 is closest
        val grounded = parsed[0]
        assertEquals("CPA888", grounded.displayCallsign)
        assertEquals("国泰航空", grounded.airlineName)
        assertTrue(grounded.isOnGround)
        assertEquals(AltitudeBand.GROUND, grounded.altitudeBand)

        val cruising = parsed[1]
        assertEquals("CCA1501", cruising.displayCallsign)
        assertEquals("中国国际航空", cruising.airlineName)
        assertEquals("A359", cruising.aircraftType)
        assertEquals(34000, cruising.altitudeFeet)
        assertFalse(cruising.isOnGround)
        assertEquals(AltitudeBand.HIGH, cruising.altitudeBand)
        assertTrue(cruising.distanceNm in 30.0..40.0)
        assertTrue(cruising.bearingDegrees in 20.0..40.0)
    }

    @Test
    fun `parseOpenSkyJson converts metric SI fields cleanly`() {
        val openSkyJson = """
            {
              "time": 1735300000,
              "states": [
                ["781234", "CES5102 ", "China", 1735300000, 1735300000, 114.0, 22.5, 10000.0, false, 230.0, 45.0, 5.0, null, 10100.0, "3412", false, 0]
              ]
            }
        """.trimIndent()

        val parsed = AdsbJsonParser.parseOpenSkyJson(openSkyJson, hkgCenter, 100)
        assertEquals(1, parsed.size)
        val ac = parsed.first()
        assertEquals("CES5102", ac.displayCallsign)
        assertEquals("中国东方航空", ac.airlineName)
        assertEquals(32808, ac.altitudeFeet)
        assertEquals(447.0, ac.groundSpeedKnots ?: 0.0, 1.0)
        assertEquals("OpenSky", ac.sourceProvider)
    }
}
