package com.example.data.model

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class BoundingBox(
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double
)

object GeoMath {
    private const val EARTH_RADIUS_NM = 3440.065
    private const val NM_TO_KM = 1.852
    private const val FEET_TO_METERS = 0.3048
    private const val KNOTS_TO_KMH = 1.852
    private const val FPM_TO_MPS = 0.00508

    fun distanceNm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaPhi = Math.toRadians(lat2 - lat1)
        val deltaLambda = Math.toRadians(lon2 - lon1)

        val sinDPhi = sin(deltaPhi / 2.0)
        val sinDLambda = sin(deltaLambda / 2.0)
        val a = sinDPhi * sinDPhi + cos(phi1) * cos(phi2) * sinDLambda * sinDLambda
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_NM * c
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaLambda = Math.toRadians(lon2 - lon1)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun boundingBox(centerLat: Double, centerLon: Double, radiusNm: Int): BoundingBox {
        val latDelta = radiusNm / 60.0
        val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.15)
        val lonDelta = radiusNm / (60.0 * cosLat)
        return BoundingBox(
            minLat = (centerLat - latDelta).coerceIn(-89.9, 89.9),
            minLon = (centerLon - lonDelta).coerceIn(-180.0, 180.0),
            maxLat = (centerLat + latDelta).coerceIn(-89.9, 89.9),
            maxLon = (centerLon + lonDelta).coerceIn(-180.0, 180.0)
        )
    }

    fun nmToKm(nm: Double): Double = nm * NM_TO_KM
    fun feetToMeters(feet: Int): Int = (feet * FEET_TO_METERS).roundToInt()
    fun knotsToKmh(knots: Double): Int = (knots * KNOTS_TO_KMH).roundToInt()
    fun fpmToMps(fpm: Int): Double = fpm * FPM_TO_MPS

    fun cardinalDirection(bearingDeg: Double): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((bearingDeg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
        return dirs[index]
    }

    fun formatCompactAltitude(aircraft: Aircraft, unitSystem: UnitSystem): String {
        if (aircraft.isOnGround) return "GND"
        val altFt = aircraft.altitudeFeet ?: return "--"
        val trend = verticalTrendSymbol(aircraft.verticalRateFpm)
        return when (unitSystem) {
            UnitSystem.AVIATION -> {
                if (altFt >= 18_000) {
                    "FL${(altFt / 100.0).roundToInt()}$trend"
                } else {
                    "${altFt}ft$trend"
                }
            }
            UnitSystem.METRIC -> {
                val meters = feetToMeters(altFt)
                if (meters >= 1000) {
                    String.format(Locale.US, "%.1fkm%s", meters / 1000.0, trend)
                } else {
                    "${meters}m$trend"
                }
            }
        }
    }

    fun formatFullAltitude(aircraft: Aircraft, unitSystem: UnitSystem): String {
        if (aircraft.isOnGround) return "地面"
        val altFt = aircraft.altitudeFeet ?: return "--"
        return when (unitSystem) {
            UnitSystem.AVIATION -> String.format(Locale.US, "%,d ft", altFt)
            UnitSystem.METRIC -> String.format(Locale.US, "%,d m", feetToMeters(altFt))
        }
    }

    fun formatSecondaryAltitude(aircraft: Aircraft, unitSystem: UnitSystem): String {
        if (aircraft.isOnGround) return "0 ft / 0 m"
        val altFt = aircraft.altitudeFeet ?: return "--"
        return when (unitSystem) {
            UnitSystem.AVIATION -> String.format(Locale.US, "≈ %,d m", feetToMeters(altFt))
            UnitSystem.METRIC -> {
                val fl = if (altFt >= 18_000) "FL${(altFt / 100.0).roundToInt()} · " else ""
                String.format(Locale.US, "%s%,d ft", fl, altFt)
            }
        }
    }

    fun formatCompactSpeed(aircraft: Aircraft, unitSystem: UnitSystem): String {
        val gs = aircraft.groundSpeedKnots ?: return "--"
        return when (unitSystem) {
            UnitSystem.AVIATION -> "${gs.roundToInt()}kt"
            UnitSystem.METRIC -> "${knotsToKmh(gs)}km/h"
        }
    }

    fun formatFullSpeed(aircraft: Aircraft, unitSystem: UnitSystem): String {
        val gs = aircraft.groundSpeedKnots ?: return "--"
        return when (unitSystem) {
            UnitSystem.AVIATION -> "${gs.roundToInt()} kt"
            UnitSystem.METRIC -> "${knotsToKmh(gs)} km/h"
        }
    }

    fun formatSecondarySpeed(aircraft: Aircraft, unitSystem: UnitSystem): String {
        val gs = aircraft.groundSpeedKnots ?: return "--"
        return when (unitSystem) {
            UnitSystem.AVIATION -> "≈ ${knotsToKmh(gs)} km/h"
            UnitSystem.METRIC -> "≈ ${gs.roundToInt()} kt"
        }
    }

    fun formatDistance(distanceNm: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.AVIATION -> String.format(Locale.US, "%.1f NM", distanceNm)
            UnitSystem.METRIC -> String.format(Locale.US, "%.1f km", nmToKm(distanceNm))
        }
    }

    fun formatRangeRingLabel(ringNm: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.AVIATION -> "${ringNm.roundToInt()}NM"
            UnitSystem.METRIC -> "${nmToKm(ringNm).roundToInt()}km"
        }
    }

    fun formatVerticalRate(fpm: Int?, unitSystem: UnitSystem): String {
        if (fpm == null) return "--"
        val sign = if (fpm > 0) "+" else ""
        return when (unitSystem) {
            UnitSystem.AVIATION -> "$sign$fpm fpm"
            UnitSystem.METRIC -> String.format(Locale.US, "%s%.1f m/s", sign, fpmToMps(fpm))
        }
    }

    fun formatCoords(lat: Double, lon: Double): String {
        val ns = if (lat >= 0) "N" else "S"
        val ew = if (lon >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.2f°%s  %.2f°%s",
            kotlin.math.abs(lat),
            ns,
            kotlin.math.abs(lon),
            ew
        )
    }

    fun verticalTrendSymbol(fpm: Int?): String = when {
        fpm == null -> ""
        fpm >= 250 -> "↑"
        fpm <= -250 -> "↓"
        else -> ""
    }

    fun lookupAirlineName(callsign: String): String? {
        if (callsign.length < 3) return null
        val prefix = callsign.substring(0, 3).uppercase(Locale.US)
        return AIRLINE_PREFIX_MAP[prefix]
    }

    private val AIRLINE_PREFIX_MAP = mapOf(
        "CCA" to "中国国际航空",
        "CES" to "中国东方航空",
        "CSN" to "中国南方航空",
        "CHH" to "海南航空",
        "CSZ" to "深圳航空",
        "CXA" to "厦门航空",
        "CSC" to "四川航空",
        "DKH" to "吉祥航空",
        "CQH" to "春秋航空",
        "CDG" to "山东航空",
        "CSH" to "上海航空",
        "CQN" to "重庆航空",
        "GCR" to "天津航空",
        "CBJ" to "首都航空",
        "CPA" to "国泰航空",
        "HKE" to "香港快运",
        "CRK" to "香港航空",
        "GBA" to "大湾区航空",
        "AMU" to "澳门航空",
        "CAL" to "中华航空",
        "EVA" to "长荣航空",
        "SJX" to "星宇航空",
        "ANA" to "全日空",
        "JAL" to "日本航空",
        "APJ" to "乐桃航空",
        "KAL" to "大韩航空",
        "AAR" to "韩亚航空",
        "SIA" to "新加坡航空",
        "TGW" to "酷航",
        "THA" to "泰国国际航空",
        "MAS" to "马来西亚航空",
        "AXM" to "亚洲航空",
        "VJC" to "越捷航空",
        "HVN" to "越南航空",
        "PAL" to "菲律宾航空",
        "QFA" to "澳洲航空",
        "ANZ" to "新西兰航空",
        "BAW" to "英国航空",
        "VIR" to "维珍航空",
        "EZY" to "易捷航空",
        "RYR" to "瑞安航空",
        "DLH" to "汉莎航空",
        "AFR" to "法国航空",
        "KLM" to "荷兰皇家航空",
        "SWR" to "瑞士国际航空",
        "THY" to "土耳其航空",
        "UAE" to "阿联酋航空",
        "QTR" to "卡塔尔航空",
        "ETD" to "阿提哈德航空",
        "UAL" to "美国联合航空",
        "DAL" to "达美航空",
        "AAL" to "美国航空",
        "SWA" to "西南航空",
        "JBU" to "捷蓝航空",
        "ACA" to "加拿大航空",
        "FDX" to "联邦快递货运",
        "UPS" to "UPS 货运",
        "CLX" to "卢森堡货运",
        "CKK" to "中国货运航空",
        "CAO" to "国货航",
        "CSS" to "顺丰航空"
    )
}
