package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.StationPickerSheet
import com.example.ui.screens.FlightListScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.RadarTab
import com.example.ui.viewmodel.RadarViewModel

@Composable
fun SkyScopeApp(
    viewModel: RadarViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val deniedMessage = stringResource(R.string.station_location_denied)
    val unavailableMessage = stringResource(R.string.station_location_unavailable)

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.centerOnDeviceLocation(unavailableMessage)
        } else {
            viewModel.showMessage(deniedMessage)
        }
    }

    val requestDeviceLocation: () -> Unit = {
        if (viewModel.hasLocationPermission()) {
            viewModel.centerOnDeviceLocation(unavailableMessage)
        } else {
            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(uiState.transientMessage) {
        val msg = uiState.transientMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    // Back handling: close selected flight or return to Radar tab from secondary tabs
    BackHandler(enabled = uiState.currentTab != RadarTab.RADAR || uiState.selectedIcaoHex != null) {
        if (uiState.currentTab != RadarTab.RADAR) {
            viewModel.selectTab(RadarTab.RADAR)
        } else if (uiState.selectedIcaoHex != null) {
            viewModel.selectAircraft(null)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        NavigationBarItem(
                            selected = uiState.currentTab == RadarTab.RADAR,
                            onClick = { viewModel.selectTab(RadarTab.RADAR) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.currentTab == RadarTab.RADAR) {
                                        Icons.Filled.Radar
                                    } else {
                                        Icons.Outlined.Radar
                                    },
                                    contentDescription = stringResource(R.string.nav_radar)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_radar)) },
                            modifier = Modifier.testTag("nav_tab_radar")
                        )
                        NavigationBarItem(
                            selected = uiState.currentTab == RadarTab.FLIGHTS,
                            onClick = { viewModel.selectTab(RadarTab.FLIGHTS) },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = stringResource(R.string.nav_flights)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_flights)) },
                            modifier = Modifier.testTag("nav_tab_flights")
                        )
                        NavigationBarItem(
                            selected = uiState.currentTab == RadarTab.SETTINGS,
                            onClick = { viewModel.selectTab(RadarTab.SETTINGS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.currentTab == RadarTab.SETTINGS) {
                                        Icons.Filled.Tune
                                    } else {
                                        Icons.Outlined.Tune
                                    },
                                    contentDescription = stringResource(R.string.nav_settings)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_settings)) },
                            modifier = Modifier.testTag("nav_tab_settings")
                        )
                    }
                }
            }
        ) { innerPadding ->
            if (isExpanded) {
                // Canonical Tablet / Foldable Layout: NavigationRail + Side-by-Side Radar & Traffic List
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationRailItem(
                            selected = uiState.currentTab != RadarTab.SETTINGS,
                            onClick = { viewModel.selectTab(RadarTab.RADAR) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = stringResource(R.string.nav_radar)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_radar)) },
                            modifier = Modifier.testTag("rail_tab_radar")
                        )
                        NavigationRailItem(
                            selected = uiState.currentTab == RadarTab.SETTINGS,
                            onClick = { viewModel.selectTab(RadarTab.SETTINGS) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = stringResource(R.string.nav_settings)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_settings)) },
                            modifier = Modifier.testTag("rail_tab_settings")
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (uiState.currentTab == RadarTab.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onUnitSystemChange = viewModel::setUnitSystem,
                            onProviderChange = viewModel::setProvider,
                            onTagModeChange = viewModel::setTagMode,
                            onShowVectorsChange = viewModel::setShowVectors,
                            onRefreshIntervalChange = viewModel::setRefreshIntervalSec,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        RadarScreen(
                            uiState = uiState,
                            onOpenStationPicker = { viewModel.setStationPickerVisible(true) },
                            onRequestMyLocation = requestDeviceLocation,
                            onTogglePause = viewModel::togglePause,
                            onManualRefresh = viewModel::triggerManualRefresh,
                            onSelectRangeNm = viewModel::setRangeNm,
                            onCycleTagMode = viewModel::cycleTagMode,
                            onSelectAircraft = viewModel::selectAircraft,
                            onCenterOnAircraft = viewModel::centerOnAircraft,
                            modifier = Modifier
                                .weight(1.25f)
                                .fillMaxHeight()
                        )
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FlightListScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSortOptionChange = viewModel::setSortOption,
                            onAirborneOnlyToggle = viewModel::setAirborneOnly,
                            onSelectFlight = viewModel::focusAircraftOnRadar,
                            modifier = Modifier
                                .width(360.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                // Compact & Medium Handheld Layout
                val contentModifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)

                when (uiState.currentTab) {
                    RadarTab.RADAR -> RadarScreen(
                        uiState = uiState,
                        onOpenStationPicker = { viewModel.setStationPickerVisible(true) },
                        onRequestMyLocation = requestDeviceLocation,
                        onTogglePause = viewModel::togglePause,
                        onManualRefresh = viewModel::triggerManualRefresh,
                        onSelectRangeNm = viewModel::setRangeNm,
                        onCycleTagMode = viewModel::cycleTagMode,
                        onSelectAircraft = viewModel::selectAircraft,
                        onCenterOnAircraft = viewModel::centerOnAircraft,
                        modifier = contentModifier
                    )

                    RadarTab.FLIGHTS -> FlightListScreen(
                        uiState = uiState,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onSortOptionChange = viewModel::setSortOption,
                        onAirborneOnlyToggle = viewModel::setAirborneOnly,
                        onSelectFlight = viewModel::focusAircraftOnRadar,
                        modifier = contentModifier
                    )

                    RadarTab.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        onUnitSystemChange = viewModel::setUnitSystem,
                        onProviderChange = viewModel::setProvider,
                        onTagModeChange = viewModel::setTagMode,
                        onShowVectorsChange = viewModel::setShowVectors,
                        onRefreshIntervalChange = viewModel::setRefreshIntervalSec,
                        modifier = contentModifier
                    )
                }
            }
        }
    }

    if (uiState.showStationPicker) {
        StationPickerSheet(
            currentCenter = uiState.center,
            isLocatingDevice = uiState.isLocatingDevice,
            onDismiss = { viewModel.setStationPickerVisible(false) },
            onRequestDeviceLocation = requestDeviceLocation,
            onSelectHub = viewModel::selectRadarCenter,
            onApplyCustomCoords = viewModel::applyCustomCoordinates
        )
    }
}
