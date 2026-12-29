package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Aircraft
import com.example.data.model.GeoMath
import com.example.data.model.RadarRanges
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem
import com.example.ui.components.AircraftDetailCard
import com.example.ui.components.RadarScopeCanvas
import com.example.ui.theme.LocalRadarScopeColors
import com.example.ui.viewmodel.RadarUiState
import com.example.ui.viewmodel.ScanStatus
import kotlin.math.roundToInt

@Composable
fun RadarScreen(
    uiState: RadarUiState,
    onOpenStationPicker: () -> Unit,
    onRequestMyLocation: () -> Unit,
    onTogglePause: () -> Unit,
    onManualRefresh: () -> Unit,
    onSelectRangeNm: (Int) -> Unit,
    onCycleTagMode: () -> Unit,
    onSelectAircraft: (String?) -> Unit,
    onCenterOnAircraft: (Aircraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val scopeColors = LocalRadarScopeColors.current
    val visibleAircraft = uiState.visibleOnRadar
    val selectedAircraft = uiState.selectedAircraft

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Tactical HUD Header
        RadarHudHeader(
            uiState = uiState,
            targetCount = visibleAircraft.size,
            onOpenStationPicker = onOpenStationPicker,
            onRequestMyLocation = onRequestMyLocation,
            onTogglePause = onTogglePause,
            onManualRefresh = onManualRefresh
        )

        // Main Interactive PPI Radar Scope Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            RadarScopeCanvas(
                aircraft = visibleAircraft,
                selectedIcaoHex = uiState.selectedIcaoHex,
                rangeNm = uiState.rangeNm,
                unitSystem = uiState.unitSystem,
                tagMode = uiState.tagMode,
                showVectors = uiState.showVectors,
                isPaused = uiState.isPaused,
                onSelectAircraft = onSelectAircraft,
                modifier = Modifier.fillMaxSize()
            )

            // Center Status Overlay when initial loading, error with no aircraft, or empty airspace
            when (val status = uiState.scanStatus) {
                is ScanStatus.InitialLoading -> {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.radar_scanning_status),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is ScanStatus.Error -> {
                    if (visibleAircraft.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.radar_error_status),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onManualRefresh,
                                    modifier = Modifier.testTag("radar_retry_button")
                                ) {
                                    Text(stringResource(R.string.radar_retry))
                                }
                            }
                        }
                    }
                }

                is ScanStatus.Live -> {
                    if (visibleAircraft.isEmpty() && !uiState.isRefreshing) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.radar_empty_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.radar_empty_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Selected Flight Telemetry Card floating at bottom of radar scope
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedAircraft != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (selectedAircraft != null) {
                    AircraftDetailCard(
                        aircraft = selectedAircraft,
                        unitSystem = uiState.unitSystem,
                        onClose = { onSelectAircraft(null) },
                        onCenterOnAircraft = { onCenterOnAircraft(selectedAircraft) }
                    )
                }
            }
        }

        // Bottom Tactical Controls: Range Pills + Tag Mode + Altitude Band Legend
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadarRanges.optionsNm.forEach { rangeNm ->
                        val selected = uiState.rangeNm == rangeNm
                        val label = when (uiState.unitSystem) {
                            UnitSystem.AVIATION -> "${rangeNm}NM"
                            UnitSystem.METRIC -> "${GeoMath.nmToKm(rangeNm.toDouble()).roundToInt()}km"
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRangeNm(rangeNm) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("range_chip_$rangeNm")
                        )
                    }

                    val tagLabel = when (uiState.tagMode) {
                        TagDisplayMode.SMART -> stringResource(R.string.settings_tag_smart)
                        TagDisplayMode.ALL -> stringResource(R.string.settings_tag_all)
                        TagDisplayMode.SELECTED_ONLY -> stringResource(R.string.settings_tag_selected)
                    }
                    FilterChip(
                        selected = uiState.tagMode != TagDisplayMode.SELECTED_ONLY,
                        onClick = onCycleTagMode,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Label,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tagLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("tag_mode_chip")
                    )
                }

                // Altitude Color Legend Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = scopeColors.altitudeHigh, label = stringResource(R.string.legend_high))
                    LegendDot(color = scopeColors.altitudeMid, label = stringResource(R.string.legend_mid))
                    LegendDot(color = scopeColors.altitudeLow, label = stringResource(R.string.legend_low))
                    LegendDot(color = scopeColors.altitudeGround, label = stringResource(R.string.legend_ground))
                }
            }
        }
    }
}

@Composable
private fun RadarHudHeader(
    uiState: RadarUiState,
    targetCount: Int,
    onOpenStationPicker: () -> Unit,
    onRequestMyLocation: () -> Unit,
    onTogglePause: () -> Unit,
    onManualRefresh: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Station Selector Pill
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("station_selector_button")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenStationPicker() },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (uiState.center.isDeviceLocation) {
                                Icons.Default.MyLocation
                            } else {
                                Icons.Default.LocationOn
                            },
                            contentDescription = stringResource(R.string.radar_station_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = uiState.center.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.center.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = GeoMath.formatCoords(uiState.center.latitude, uiState.center.longitude),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onRequestMyLocation,
                    modifier = Modifier.testTag("quick_locate_button")
                ) {
                    if (uiState.isLocatingDevice) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = stringResource(R.string.radar_locate_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("pause_scan_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = stringResource(R.string.radar_pause_cd),
                        tint = if (uiState.isPaused) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onManualRefresh,
                    modifier = Modifier.testTag("manual_refresh_button")
                ) {
                    if (uiState.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.radar_refresh_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Live Telemetry Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val statusDotColor = when {
                    uiState.isPaused -> MaterialTheme.colorScheme.tertiary
                    uiState.scanStatus is ScanStatus.Error -> MaterialTheme.colorScheme.error
                    uiState.scanStatus is ScanStatus.Live -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.secondary
                }
                val statusLabel = when {
                    uiState.isPaused -> stringResource(R.string.radar_paused_status)
                    uiState.scanStatus is ScanStatus.Live -> {
                        val live = uiState.scanStatus
                        "${stringResource(R.string.radar_live_status)} · ${live.providerLabel} (${live.latencyMs}ms)"
                    }
                    uiState.scanStatus is ScanStatus.Error -> stringResource(R.string.radar_error_status)
                    else -> stringResource(R.string.radar_scanning_status)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(statusDotColor, CircleShape)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = stringResource(R.string.radar_targets_count, targetCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
