package com.example.data.remote

import com.example.data.model.Aircraft
import com.example.data.model.GeoMath
import com.example.data.model.RadarCenter
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

object AdsbJsonParser {

    private const val METERS_TO_FEET = 3.28084
    private const val MPS_TO_KNOTS = 1.943844
    private const val MPS_TO_FPM = 196.8504

    /**
     * Parses readsb / ADSBExchange v2 & v3 compatible payloads (used by ADSB.fi and ADSB.lol).
     */
    fun parseReadsbJson(
        rawJson: String,
        center: RadarCenter,
        maxRadiusNm: Int,
        providerLabel: String
    ): List<Aircraft> {
        val root = JSONObject(rawJson)
        val array: JSONArray = root.optJSONArray("ac")
            ?: root.optJSONArray("aircraft")
            ?: return emptyList()

        val result = ArrayList<Aircraft>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val lat = item.optDoubleOrNull("lat") ?: continue
            val lon = item.optDoubleOrNull("lon") ?: continue
            val hex = item.optString("hex").trim()
            if (hex.isEmpty()) continue

            val dist = GeoMath.distanceNm(center.latitude, center.longitude, lat, lon)
            if (dist > maxRadiusNm * 1.05) continue

            val bearing = GeoMath.bearingDegrees(center.latitude, center.longitude, lat, lon)
            val callsign = item.optString("flight").trim()

            var isOnGround = false
            val altBaroRaw = item.opt("alt_baro")
            val altBaroFt: Int? = when (altBaroRaw) {
                is Number -> altBaroRaw.toDouble().roundToInt()
                is String -> {
                    if (altBaroRaw.equals("ground", ignoreCase = true)) {
                        isOnGround = true
                        0
                    } else {
                        altBaroRaw.toDoubleOrNull()?.roundToInt()
                    }
                }
                else -> null
            }
            val altGeomFt = item.optDoubleOrNull("alt_geom")?.roundToInt()
            val altitudeFeet = altBaroFt ?: altGeomFt

            val groundSpeed = item.optDoubleOrNull("gs")
            val track = item.optDoubleOrNull("track")
                ?: item.optDoubleOrNull("true_heading")
                ?: item.optDoubleOrNull("mag_heading")
            val vRate = item.optDoubleOrNull("baro_rate")?.roundToInt()
                ?: item.optDoubleOrNull("geom_rate")?.roundToInt()
            val reg = item.optNonBlankString("r")
            val type = item.optNonBlankString("t")
            val squawk = item.optNonBlankString("squawk")
            val category = item.optNonBlankString("category")
            val emergency = item.optNonBlankString("emergency")
            val seenPos = item.optDoubleOrNull("seen_pos") ?: item.optDoubleOrNull("seen")

            result.add(
                Aircraft(
                    icaoHex = hex,
                    callsign = callsign,
                    registration = reg,
                    aircraftType = type,
                    airlineName = GeoMath.lookupAirlineName(callsign),
                    latitude = lat,
                    longitude = lon,
                    altitudeFeet = altitudeFeet,
                    isOnGround = isOnGround,
                    groundSpeedKnots = groundSpeed,
                    trackDegrees = track,
                    verticalRateFpm = vRate,
                    squawk = squawk,
                    category = category,
                    emergency = emergency,
                    seenSecondsAgo = seenPos,
                    distanceNm = dist,
                    bearingDegrees = bearing,
                    sourceProvider = providerLabel
                )
            )
        }
        return result.sortedBy { it.distanceNm }
    }

    /**
     * Parses OpenSky Network /api/states/all JSON payload.
     */
    fun parseOpenSkyJson(
        rawJson: String,
        center: RadarCenter,
        maxRadiusNm: Int
    ): List<Aircraft> {
        val root = JSONObject(rawJson)
        val states = root.optJSONArray("states") ?: return emptyList()

        val result = ArrayList<Aircraft>(states.length())
        for (i in 0 until states.length()) {
            val row = states.optJSONArray(i) ?: continue
            if (row.length() < 12) continue

            val hex = row.optString(0).trim()
            if (hex.isEmpty()) continue
            val lon = row.optDoubleAtOrNull(5) ?: continue
            val lat = row.optDoubleAtOrNull(6) ?: continue

            val dist = GeoMath.distanceNm(center.latitude, center.longitude, lat, lon)
            if (dist > maxRadiusNm * 1.05) continue

            val bearing = GeoMath.bearingDegrees(center.latitude, center.longitude, lat, lon)
            val callsign = if (row.isNull(1)) "" else row.optString(1).trim()
            val baroMeters = row.optDoubleAtOrNull(7)
            val geoMeters = if (row.length() > 13) row.optDoubleAtOrNull(13) else null
            val onGround = !row.isNull(8) && row.optBoolean(8, false)
            val altMeters = baroMeters ?: geoMeters
            val altitudeFeet = if (onGround) 0 else altMeters?.let { (it * METERS_TO_FEET).roundToInt() }

            val speedMps = row.optDoubleAtOrNull(9)
            val speedKnots = speedMps?.let { it * MPS_TO_KNOTS }
            val track = row.optDoubleAtOrNull(10)
            val vRateMps = row.optDoubleAtOrNull(11)
            val vRateFpm = vRateMps?.let { (it * MPS_TO_FPM).roundToInt() }
            val squawk = if (row.length() > 14 && !row.isNull(14)) row.optString(14).trim().ifEmpty { null } else null

            result.add(
                Aircraft(
                    icaoHex = hex,
                    callsign = callsign,
                    registration = null,
                    aircraftType = null,
                    airlineName = GeoMath.lookupAirlineName(callsign),
                    latitude = lat,
                    longitude = lon,
                    altitudeFeet = altitudeFeet,
                    isOnGround = onGround,
                    groundSpeedKnots = speedKnots,
                    trackDegrees = track,
                    verticalRateFpm = vRateFpm,
                    squawk = squawk,
                    category = null,
                    emergency = null,
                    seenSecondsAgo = null,
                    distanceNm = dist,
                    bearingDegrees = bearing,
                    sourceProvider = "OpenSky"
                )
            )
        }
        return result.sortedBy { it.distanceNm }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    private fun JSONObject.optNonBlankString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().ifEmpty { null }
    }

    private fun JSONArray.optDoubleAtOrNull(index: Int): Double? {
        if (index >= length() || isNull(index)) return null
        val v = optDouble(index, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }
}
