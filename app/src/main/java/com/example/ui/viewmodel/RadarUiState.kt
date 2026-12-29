package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.model.AdsbProvider
import com.example.data.model.Aircraft
import com.example.data.model.AviationHubs
import com.example.data.model.FlightSortOption
import com.example.data.model.RadarCenter
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem

enum class RadarTab {
    RADAR,
    FLIGHTS,
    SETTINGS
}

sealed interface ScanStatus {
    data object InitialLoading : ScanStatus
    data class Live(
        val providerLabel: String,
        val latencyMs: Long,
        val lastUpdatedMs: Long
    ) : ScanStatus
    data class Error(val message: String) : ScanStatus
}

@Immutable
data class RadarUiState(
    val currentTab: RadarTab = RadarTab.RADAR,
    val center: RadarCenter = AviationHubs.defaultHub,
    val rangeNm: Int = 100,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val preferredProvider: AdsbProvider = AdsbProvider.AUTO,
    val tagMode: TagDisplayMode = TagDisplayMode.SMART,
    val showVectors: Boolean = true,
    val refreshIntervalSec: Int = 8,
    val isPaused: Boolean = false,
    val isRefreshing: Boolean = false,
    val scanStatus: ScanStatus = ScanStatus.InitialLoading,
    val aircraft: List<Aircraft> = emptyList(),
    val selectedIcaoHex: String? = null,
    val searchQuery: String = "",
    val sortOption: FlightSortOption = FlightSortOption.DISTANCE,
    val airborneOnly: Boolean = false,
    val showStationPicker: Boolean = false,
    val isLocatingDevice: Boolean = false,
    val transientMessage: String? = null
) {
    val selectedAircraft: Aircraft?
        get() = selectedIcaoHex?.let { hex -> aircraft.firstOrNull { it.icaoHex == hex } }

    val visibleOnRadar: List<Aircraft>
        get() = if (airborneOnly) aircraft.filter { !it.isOnGround } else aircraft

    val filteredAndSortedFlights: List<Aircraft>
        get() {
            val query = searchQuery.trim().lowercase()
            val base = aircraft.filter { ac ->
                if (airborneOnly && ac.isOnGround) return@filter false
                if (query.isEmpty()) return@filter true
                ac.displayCallsign.lowercase().contains(query) ||
                    ac.icaoHex.lowercase().contains(query) ||
                    (ac.registration?.lowercase()?.contains(query) == true) ||
                    (ac.aircraftType?.lowercase()?.contains(query) == true) ||
                    (ac.airlineName?.lowercase()?.contains(query) == true) ||
                    (ac.squawk?.contains(query) == true)
            }
            return when (sortOption) {
                FlightSortOption.DISTANCE -> base.sortedBy { it.distanceNm }
                FlightSortOption.ALTITUDE -> base.sortedByDescending { it.altitudeFeet ?: -1 }
                FlightSortOption.SPEED -> base.sortedByDescending { it.groundSpeedKnots ?: -1.0 }
                FlightSortOption.CALLSIGN -> base.sortedBy { it.displayCallsign }
            }
        }
}
