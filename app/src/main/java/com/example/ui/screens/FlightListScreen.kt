package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Aircraft
import com.example.data.model.AltitudeBand
import com.example.data.model.FlightSortOption
import com.example.data.model.GeoMath
import com.example.data.model.UnitSystem
import com.example.ui.theme.LocalRadarScopeColors
import com.example.ui.viewmodel.RadarUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FlightListScreen(
    uiState: RadarUiState,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (FlightSortOption) -> Unit,
    onAirborneOnlyToggle: (Boolean) -> Unit,
    onSelectFlight: (Aircraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val flights = uiState.filteredAndSortedFlights

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search & Filter Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.center.name} 空域航班",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.radar_targets_count, flights.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.flights_search_hint),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "清除搜索",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flight_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sort & Airborne Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.airborneOnly,
                        onClick = { onAirborneOnlyToggle(!uiState.airborneOnly) },
                        label = {
                            Text(
                                text = stringResource(R.string.flights_airborne_only),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("filter_airborne_chip")
                    )

                    val sortLabels = listOf(
                        FlightSortOption.DISTANCE to stringResource(R.string.flights_sort_distance),
                        FlightSortOption.ALTITUDE to stringResource(R.string.flights_sort_altitude),
                        FlightSortOption.SPEED to stringResource(R.string.flights_sort_speed),
                        FlightSortOption.CALLSIGN to stringResource(R.string.flights_sort_callsign)
                    )
                    sortLabels.forEach { (option, label) ->
                        FilterChip(
                            selected = uiState.sortOption == option,
                            onClick = { onSortOptionChange(option) },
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
                            modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Traffic List
        if (flights.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (uiState.searchQuery.isNotBlank()) {
                            stringResource(R.string.flights_no_matches)
                        } else {
                            stringResource(R.string.radar_empty_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("flight_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(flights, key = { it.icaoHex }) { aircraft ->
                    FlightRowCard(
                        aircraft = aircraft,
                        isSelected = aircraft.icaoHex == uiState.selectedIcaoHex,
                        unitSystem = uiState.unitSystem,
                        onClick = { onSelectFlight(aircraft) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlightRowCard(
    aircraft: Aircraft,
    isSelected: Boolean,
    unitSystem: UnitSystem,
    onClick: () -> Unit
) {
    val scopeColors = LocalRadarScopeColors.current
    val accentColor = when (aircraft.altitudeBand) {
        AltitudeBand.EMERGENCY -> scopeColors.emergency
        AltitudeBand.HIGH -> scopeColors.altitudeHigh
        AltitudeBand.MID -> scopeColors.altitudeMid
        AltitudeBand.LOW -> scopeColors.altitudeLow
        AltitudeBand.GROUND -> scopeColors.altitudeGround
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flight_row_${aircraft.icaoHex}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected) 1.2.dp else 0.75.dp,
            color = if (isSelected) scopeColors.targetLock else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Flight,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate((aircraft.trackDegrees ?: 0.0).toFloat())
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = aircraft.displayCallsign,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    aircraft.aircraftType?.let { type ->
                        Text(
                            text = type,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }
                val sub = buildList {
                    aircraft.airlineName?.let { add(it) }
                    add(
                        "${GeoMath.formatDistance(aircraft.distanceNm, unitSystem)} · " +
                            "${GeoMath.cardinalDirection(aircraft.bearingDegrees)} " +
                            String.format(Locale.US, "%03d°", aircraft.bearingDegrees.roundToInt() % 360)
                    )
                }.joinToString(" · ")
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${GeoMath.formatFullAltitude(aircraft, unitSystem)} ${GeoMath.verticalTrendSymbol(aircraft.verticalRateFpm)}".trim(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
                Text(
                    text = GeoMath.formatFullSpeed(aircraft, unitSystem),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
