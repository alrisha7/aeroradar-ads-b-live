package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdsbProvider
import com.example.data.model.Aircraft
import com.example.data.model.FlightSortOption
import com.example.data.model.GeoMath
import com.example.data.model.RadarCenter
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem
import com.example.data.repository.AdsbRepository
import com.example.data.repository.DeviceLocationProvider
import com.example.data.repository.RadarPreferencesRepository
import com.example.data.repository.RadarScanResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RadarViewModel(application: Application) : AndroidViewModel(application) {

    private val adsbRepository = AdsbRepository()
    private val preferencesRepository = RadarPreferencesRepository(application.applicationContext)
    private val locationProvider = DeviceLocationProvider(application.applicationContext)

    private val _uiState = MutableStateFlow(RadarUiState())
    val uiState: StateFlow<RadarUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var scanJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = preferencesRepository.preferencesFlow.first()
            _uiState.update {
                it.copy(
                    center = saved.center,
                    rangeNm = saved.rangeNm,
                    unitSystem = saved.unitSystem,
                    preferredProvider = saved.provider,
                    tagMode = saved.tagMode,
                    showVectors = saved.showVectors,
                    refreshIntervalSec = saved.refreshIntervalSec
                )
            }
            startPollingLoop()
        }
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                if (!_uiState.value.isPaused) {
                    performScanInternal()
                }
                val intervalSec = _uiState.value.refreshIntervalSec
                if (intervalSec <= 0) {
                    // Manual mode: wait until user changes interval or taps refresh
                    delay(1_500L)
                    while (isActive && _uiState.value.refreshIntervalSec <= 0) {
                        delay(1_000L)
                    }
                } else {
                    delay(intervalSec * 1_000L)
                }
            }
        }
    }

    private suspend fun performScanInternal() {
        val snapshot = _uiState.value
        _uiState.update { it.copy(isRefreshing = true) }

        when (val result = adsbRepository.scanAirspace(snapshot.center, snapshot.rangeNm, snapshot.preferredProvider)) {
            is RadarScanResult.Success -> {
                _uiState.update { current ->
                    val selectedStillExists = current.selectedIcaoHex != null &&
                        result.aircraft.any { it.icaoHex == current.selectedIcaoHex }
                    current.copy(
                        aircraft = result.aircraft,
                        isRefreshing = false,
                        scanStatus = ScanStatus.Live(
                            providerLabel = result.activeProvider,
                            latencyMs = result.latencyMs,
                            lastUpdatedMs = result.timestampMs
                        ),
                        selectedIcaoHex = if (selectedStillExists) current.selectedIcaoHex else null
                    )
                }
            }
            is RadarScanResult.Error -> {
                _uiState.update { current ->
                    current.copy(
                        isRefreshing = false,
                        scanStatus = if (current.aircraft.isEmpty()) {
                            ScanStatus.Error(result.message)
                        } else {
                            // Keep last known aircraft on screen while showing transient warning
                            ScanStatus.Error(result.message)
                        }
                    )
                }
            }
        }
    }

    fun triggerManualRefresh() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            performScanInternal()
        }
    }

    fun selectTab(tab: RadarTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectAircraft(icaoHex: String?) {
        _uiState.update { it.copy(selectedIcaoHex = icaoHex) }
    }

    fun focusAircraftOnRadar(aircraft: Aircraft) {
        _uiState.update {
            it.copy(
                selectedIcaoHex = aircraft.icaoHex,
                currentTab = RadarTab.RADAR
            )
        }
    }

    fun centerOnAircraft(aircraft: Aircraft) {
        val newCenter = RadarCenter(
            code = aircraft.displayCallsign.take(6),
            name = "${aircraft.displayCallsign} 附近",
            subtitle = GeoMath.formatCoords(aircraft.latitude, aircraft.longitude),
            latitude = aircraft.latitude,
            longitude = aircraft.longitude,
            isDeviceLocation = false
        )
        selectRadarCenter(newCenter)
    }

    fun togglePause() {
        val nowPaused = !_uiState.value.isPaused
        _uiState.update { it.copy(isPaused = nowPaused) }
        if (!nowPaused) {
            triggerManualRefresh()
        }
    }

    fun setRangeNm(rangeNm: Int) {
        if (_uiState.value.rangeNm == rangeNm) return
        _uiState.update { it.copy(rangeNm = rangeNm) }
        viewModelScope.launch { preferencesRepository.setRangeNm(rangeNm) }
        triggerManualRefresh()
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        _uiState.update { it.copy(unitSystem = unitSystem) }
        viewModelScope.launch { preferencesRepository.setUnitSystem(unitSystem) }
    }

    fun setProvider(provider: AdsbProvider) {
        _uiState.update { it.copy(preferredProvider = provider) }
        viewModelScope.launch { preferencesRepository.setProvider(provider) }
        triggerManualRefresh()
    }

    fun setTagMode(mode: TagDisplayMode) {
        _uiState.update { it.copy(tagMode = mode) }
        viewModelScope.launch { preferencesRepository.setTagMode(mode) }
    }

    fun cycleTagMode() {
        val next = when (_uiState.value.tagMode) {
            TagDisplayMode.SMART -> TagDisplayMode.ALL
            TagDisplayMode.ALL -> TagDisplayMode.SELECTED_ONLY
            TagDisplayMode.SELECTED_ONLY -> TagDisplayMode.SMART
        }
        setTagMode(next)
    }

    fun setShowVectors(show: Boolean) {
        _uiState.update { it.copy(showVectors = show) }
        viewModelScope.launch { preferencesRepository.setShowVectors(show) }
    }

    fun setRefreshIntervalSec(seconds: Int) {
        _uiState.update { it.copy(refreshIntervalSec = seconds) }
        viewModelScope.launch { preferencesRepository.setRefreshIntervalSec(seconds) }
        startPollingLoop()
    }

    fun setAirborneOnly(airborneOnly: Boolean) {
        _uiState.update { it.copy(airborneOnly = airborneOnly) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSortOption(option: FlightSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun setStationPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showStationPicker = visible) }
    }

    fun selectRadarCenter(center: RadarCenter) {
        _uiState.update {
            it.copy(
                center = center,
                showStationPicker = false,
                selectedIcaoHex = null,
                aircraft = emptyList(),
                scanStatus = ScanStatus.InitialLoading
            )
        }
        viewModelScope.launch { preferencesRepository.setRadarCenter(center) }
        triggerManualRefresh()
    }

    fun applyCustomCoordinates(lat: Double, lon: Double) {
        val customCenter = RadarCenter(
            code = "CUSTOM",
            name = "自定义空域",
            subtitle = GeoMath.formatCoords(lat, lon),
            latitude = lat,
            longitude = lon,
            isDeviceLocation = false
        )
        selectRadarCenter(customCenter)
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasCoarseLocationPermission()

    fun centerOnDeviceLocation(unavailableMsg: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocatingDevice = true) }
            val coords = locationProvider.getCoarseLocation()
            _uiState.update { it.copy(isLocatingDevice = false) }
            if (coords != null) {
                val deviceCenter = RadarCenter(
                    code = "GPS",
                    name = "我的当前位置",
                    subtitle = GeoMath.formatCoords(coords.latitude, coords.longitude),
                    latitude = coords.latitude,
                    longitude = coords.longitude,
                    isDeviceLocation = true
                )
                selectRadarCenter(deviceCenter)
            } else {
                showMessage(unavailableMsg)
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(transientMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(transientMessage = null) }
    }
}
