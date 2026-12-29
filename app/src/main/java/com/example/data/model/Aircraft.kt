package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class Aircraft(
    val icaoHex: String,
    val callsign: String,
    val registration: String?,
    val aircraftType: String?,
    val airlineName: String?,
    val latitude: Double,
    val longitude: Double,
    val altitudeFeet: Int?,
    val isOnGround: Boolean,
    val groundSpeedKnots: Double?,
    val trackDegrees: Double?,
    val verticalRateFpm: Int?,
    val squawk: String?,
    val category: String?,
    val emergency: String?,
    val seenSecondsAgo: Double?,
    val distanceNm: Double,
    val bearingDegrees: Double,
    val sourceProvider: String
) {
    val displayCallsign: String
        get() = callsign.ifBlank { icaoHex.uppercase() }

    val isEmergency: Boolean
        get() = squawk in EMERGENCY_SQUAWKS ||
            (!emergency.isNullOrBlank() && !emergency.equals("none", ignoreCase = true))

    val altitudeBand: AltitudeBand
        get() = when {
            isEmergency -> AltitudeBand.EMERGENCY
            isOnGround || (altitudeFeet != null && altitudeFeet <= 150) -> AltitudeBand.GROUND
            altitudeFeet == null -> AltitudeBand.MID
            altitudeFeet < 10_000 -> AltitudeBand.LOW
            altitudeFeet < 28_000 -> AltitudeBand.MID
            else -> AltitudeBand.HIGH
        }

    companion object {
        private val EMERGENCY_SQUAWKS = setOf("7700", "7600", "7500")
    }
}

enum class AltitudeBand {
    EMERGENCY,
    HIGH,
    MID,
    LOW,
    GROUND
}

@Immutable
data class RadarCenter(
    val code: String,
    val name: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val isDeviceLocation: Boolean = false
)

object AviationHubs {
    val presets: List<RadarCenter> = listOf(
        RadarCenter("HKG", "香港国际", "VHHH · 珠三角繁忙空域", 22.3080, 113.9185),
        RadarCenter("PVG", "上海浦东", "ZSPD · 长三角进近区", 31.1443, 121.8083),
        RadarCenter("PEK", "北京首都", "ZBAA · 华北核心航路", 40.0799, 116.6031),
        RadarCenter("CAN", "广州白云", "ZGGG · 华南干线枢纽", 23.3924, 113.2988),
        RadarCenter("HND", "东京羽田", "RJTT · 关东密集空域", 35.5494, 139.7798),
        RadarCenter("SIN", "新加坡樟宜", "WSSS · 东南亚十字枢纽", 1.3644, 103.9915),
        RadarCenter("LHR", "伦敦希思罗", "EGLL · 欧洲高频雷达区", 51.4700, -0.4543),
        RadarCenter("JFK", "纽约肯尼迪", "KJFK · 北美东岸走廊", 40.6413, -73.7781),
        RadarCenter("SFO", "旧金山国际", "KSFO · 太平洋门户", 37.6213, -122.3790)
    )

    val defaultHub: RadarCenter = presets.first()

    fun findByCode(code: String): RadarCenter? =
        presets.firstOrNull { it.code.equals(code, ignoreCase = true) }
}

enum class UnitSystem(val id: String) {
    AVIATION("aviation"),
    METRIC("metric");

    companion object {
        fun fromId(id: String?): UnitSystem =
            entries.firstOrNull { it.id == id } ?: METRIC
    }
}

enum class AdsbProvider(val id: String, val shortLabel: String) {
    AUTO("auto", "AUTO"),
    ADSB_FI("adsb_fi", "ADSB.fi"),
    ADSB_LOL("adsb_lol", "ADSB.lol"),
    OPENSKY("opensky", "OpenSky");

    companion object {
        fun fromId(id: String?): AdsbProvider =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class TagDisplayMode(val id: String) {
    SMART("smart"),
    ALL("all"),
    SELECTED_ONLY("selected");

    companion object {
        fun fromId(id: String?): TagDisplayMode =
            entries.firstOrNull { it.id == id } ?: SMART
    }
}

enum class FlightSortOption {
    DISTANCE,
    ALTITUDE,
    SPEED,
    CALLSIGN
}

object RadarRanges {
    val optionsNm: List<Int> = listOf(25, 50, 100, 150, 250)
}
