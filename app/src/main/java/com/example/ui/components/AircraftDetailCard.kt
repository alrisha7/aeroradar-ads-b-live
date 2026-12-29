package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Aircraft
import com.example.data.model.AltitudeBand
import com.example.data.model.GeoMath
import com.example.data.model.UnitSystem
import com.example.ui.theme.LocalRadarScopeColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AircraftDetailCard(
    aircraft: Aircraft,
    unitSystem: UnitSystem,
    onClose: () -> Unit,
    onCenterOnAircraft: () -> Unit,
    modifier: Modifier = Modifier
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
        modifier = modifier
            .fillMaxWidth()
            .testTag("aircraft_detail_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (aircraft.isEmergency) scopeColors.emergency else accentColor.copy(alpha = 0.55f)
        ),
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row: Callsign, Airline, Type badge, Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Flight,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate((aircraft.trackDegrees ?: 0.0).toFloat())
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = aircraft.displayCallsign,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        aircraft.aircraftType?.let { type ->
                            BadgePill(text = type, color = accentColor)
                        }
                        if (aircraft.isEmergency) {
                            BadgePill(
                                text = stringResource(R.string.detail_emergency_badge),
                                color = scopeColors.emergency,
                                icon = Icons.Default.Warning
                            )
                        }
                    }

                    val subtitleParts = buildList {
                        aircraft.airlineName?.let { add(it) }
                        aircraft.registration?.let { add(it) }
                        add("ICAO ${aircraft.icaoHex.uppercase(Locale.US)}")
                    }
                    Text(
                        text = subtitleParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_aircraft_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.detail_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Primary 2x2 Telemetry Grid: Altitude, Speed, Track, Relative Position
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    icon = Icons.Default.Height,
                    label = stringResource(R.string.detail_altitude),
                    primaryValue = "${GeoMath.formatFullAltitude(aircraft, unitSystem)} ${GeoMath.verticalTrendSymbol(aircraft.verticalRateFpm)}".trim(),
                    secondaryValue = GeoMath.formatSecondaryAltitude(aircraft, unitSystem),
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    icon = Icons.Default.Speed,
                    label = stringResource(R.string.detail_speed),
                    primaryValue = GeoMath.formatFullSpeed(aircraft, unitSystem),
                    secondaryValue = GeoMath.formatSecondarySpeed(aircraft, unitSystem),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val bearingStr = String.format(
                    Locale.US,
                    "%03d° %s",
                    aircraft.bearingDegrees.roundToInt() % 360,
                    GeoMath.cardinalDirection(aircraft.bearingDegrees)
                )
                TelemetryTile(
                    icon = Icons.Default.MyLocation,
                    label = stringResource(R.string.detail_relative),
                    primaryValue = GeoMath.formatDistance(aircraft.distanceNm, unitSystem),
                    secondaryValue = "方位 $bearingStr",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                val trackStr = aircraft.trackDegrees?.let {
                    String.format(Locale.US, "%03d° %s", it.roundToInt() % 360, GeoMath.cardinalDirection(it))
                } ?: stringResource(R.string.detail_unknown)
                val vRateStr = GeoMath.formatVerticalRate(aircraft.verticalRateFpm, unitSystem)
                TelemetryTile(
                    icon = Icons.Default.Explore,
                    label = stringResource(R.string.detail_track),
                    primaryValue = trackStr,
                    secondaryValue = "升降 $vRateStr",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Metadata + Center Here Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val squawk = aircraft.squawk ?: stringResource(R.string.detail_unknown)
                    Text(
                        text = "${stringResource(R.string.detail_squawk)} $squawk · ${aircraft.sourceProvider}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = GeoMath.formatCoords(aircraft.latitude, aircraft.longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onCenterOnAircraft,
                    modifier = Modifier.testTag("center_on_aircraft_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.detail_center_here),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    primaryValue: String,
    secondaryValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondaryValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    color: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
