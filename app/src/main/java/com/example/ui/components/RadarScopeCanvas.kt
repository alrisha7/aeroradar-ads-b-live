package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Aircraft
import com.example.data.model.AltitudeBand
import com.example.data.model.GeoMath
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadarScopeColors
import com.example.ui.theme.RadarScopeColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun RadarScopeCanvas(
    aircraft: List<Aircraft>,
    selectedIcaoHex: String?,
    rangeNm: Int,
    unitSystem: UnitSystem,
    tagMode: TagDisplayMode,
    showVectors: Boolean,
    isPaused: Boolean,
    onSelectAircraft: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val scopeColors = LocalRadarScopeColors.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Continuous smooth radar sweep angle (degrees clockwise from North = 0f), freezes cleanly when paused
    var sweepAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPaused) {
        if (!isPaused) {
            var lastFrameNs = 0L
            while (true) {
                withFrameNanos { frameNs ->
                    if (lastFrameNs != 0L) {
                        val deltaSec = (frameNs - lastFrameNs) / 1_000_000_000f
                        // 1 full 360-degree sweep every 4.5 seconds (80 deg/sec)
                        sweepAngle = (sweepAngle + deltaSec * 80f) % 360f
                    }
                    lastFrameNs = frameNs
                }
            }
        }
    }

    // Pulse animation for selected target lock reticle & emergency blips
    val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    val callsignStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 12.sp
        )
    }
    val telemetryStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 8.5.sp,
            lineHeight = 10.sp
        )
    }
    val ringLabelStyle = remember(scopeColors) {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            color = scopeColors.sweepLeading.copy(alpha = 0.65f)
        )
    }
    val compassLabelStyle = remember(scopeColors) {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = scopeColors.sweepLeading.copy(alpha = 0.85f)
        )
    }

    val hitRadiusPx = with(density) { 38.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("radar_scope_canvas")
            .semantics {
                contentDescription = "实时民航雷达扫描视图，当前显示 ${aircraft.size} 架航班"
            }
            .onSizeChanged { canvasSize = it }
            .pointerInput(aircraft, rangeNm, canvasSize) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                    val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    val radius = (min(canvasSize.width, canvasSize.height) / 2f) * 0.86f
                    val tapped = findNearestAircraft(
                        tap = tapOffset,
                        aircraft = aircraft,
                        center = center,
                        radarRadius = radius,
                        rangeNm = rangeNm,
                        maxHitPx = hitRadiusPx
                    )
                    onSelectAircraft(tapped?.icaoHex)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radarRadius = (min(size.width, size.height) / 2f) * 0.86f
            if (radarRadius <= 16f) return@Canvas

            // 1. Scope Background & Subtle Phosphor Vignette
            drawScopeBase(
                center = center,
                radius = radarRadius,
                colors = scopeColors
            )

            // 2. Concentric Range Rings, Crosshairs, Degree Ticks & Compass Labels
            drawRadarGrid(
                center = center,
                radius = radarRadius,
                rangeNm = rangeNm,
                unitSystem = unitSystem,
                colors = scopeColors,
                textMeasurer = textMeasurer,
                ringLabelStyle = ringLabelStyle,
                compassLabelStyle = compassLabelStyle
            )

            // 3. Rotating Phosphor Sweep Sector & Leading Beam
            drawSweepBeam(
                center = center,
                radius = radarRadius,
                sweepAngleDeg = sweepAngle,
                isPaused = isPaused,
                colors = scopeColors
            )

            // 4. Target Lock Range/Bearing Line (drawn beneath aircraft blips)
            val selected = selectedIcaoHex?.let { hex -> aircraft.firstOrNull { it.icaoHex == hex } }
            if (selected != null && selected.distanceNm <= rangeNm * 1.02) {
                val targetPos = aircraftOffset(selected, center, radarRadius, rangeNm)
                drawLine(
                    color = scopeColors.targetLock.copy(alpha = 0.65f),
                    start = center,
                    end = targetPos,
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            // 5. Aircraft Blips, Velocity Vectors & Phosphor Sweep Echoes
            val plottedTargets = ArrayList<PlottedAircraft>(aircraft.size)
            for (ac in aircraft) {
                if (ac.distanceNm > rangeNm * 1.02) continue
                val pos = aircraftOffset(ac, center, radarRadius, rangeNm)
                val isSelected = ac.icaoHex == selectedIcaoHex
                val blipColor = bandColor(ac.altitudeBand, scopeColors)

                // Phosphor hit glow when sweep beam just passed over this aircraft's bearing
                val angularLag = ((sweepAngle - ac.bearingDegrees.toFloat()) % 360f + 360f) % 360f
                val sweepGlow = if (!isPaused && angularLag < 55f) {
                    (1f - angularLag / 55f).coerceIn(0f, 1f)
                } else {
                    0f
                }

                drawAircraftTarget(
                    aircraft = ac,
                    pos = pos,
                    color = blipColor,
                    isSelected = isSelected,
                    sweepGlow = sweepGlow,
                    pulsePhase = pulsePhase,
                    showVector = showVectors,
                    colors = scopeColors
                )

                plottedTargets.add(PlottedAircraft(ac, pos, blipColor, isSelected))
            }

            // 6. ATC Callout Data Blocks (Callsign + Altitude + Speed) with Collision Avoidance
            drawDataTags(
                targets = plottedTargets,
                tagMode = tagMode,
                unitSystem = unitSystem,
                textMeasurer = textMeasurer,
                callsignStyle = callsignStyle,
                telemetryStyle = telemetryStyle,
                colors = scopeColors
            )

            // 7. Radar Station Center Crosshair Dot
            drawCircle(
                color = scopeColors.sweepLeading,
                radius = 3.5.dp.toPx(),
                center = center
            )
            drawCircle(
                color = scopeColors.scopeBackgroundEdge,
                radius = 1.5.dp.toPx(),
                center = center
            )
        }
    }
}

private data class PlottedAircraft(
    val aircraft: Aircraft,
    val pos: Offset,
    val color: Color,
    val isSelected: Boolean
)

private fun aircraftOffset(
    aircraft: Aircraft,
    center: Offset,
    radarRadius: Float,
    rangeNm: Int
): Offset {
    val normDist = (aircraft.distanceNm / rangeNm.toDouble()).toFloat().coerceIn(0f, 1f)
    val rad = Math.toRadians(aircraft.bearingDegrees)
    val dx = (radarRadius * normDist * sin(rad)).toFloat()
    val dy = (-radarRadius * normDist * cos(rad)).toFloat()
    return Offset(center.x + dx, center.y + dy)
}

private fun findNearestAircraft(
    tap: Offset,
    aircraft: List<Aircraft>,
    center: Offset,
    radarRadius: Float,
    rangeNm: Int,
    maxHitPx: Float
): Aircraft? {
    var best: Aircraft? = null
    var bestDist = maxHitPx
    for (ac in aircraft) {
        if (ac.distanceNm > rangeNm * 1.02) continue
        val pos = aircraftOffset(ac, center, radarRadius, rangeNm)
        val d = hypot(tap.x - pos.x, tap.y - pos.y)
        if (d < bestDist) {
            bestDist = d
            best = ac
        }
    }
    return best
}

private fun bandColor(band: AltitudeBand, colors: RadarScopeColors): Color = when (band) {
    AltitudeBand.EMERGENCY -> colors.emergency
    AltitudeBand.HIGH -> colors.altitudeHigh
    AltitudeBand.MID -> colors.altitudeMid
    AltitudeBand.LOW -> colors.altitudeLow
    AltitudeBand.GROUND -> colors.altitudeGround
}

private fun DrawScope.drawScopeBase(
    center: Offset,
    radius: Float,
    colors: RadarScopeColors
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                colors.scopeBackgroundCenter,
                colors.scopeBackgroundEdge
            ),
            center = center,
            radius = radius * 1.06f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawRadarGrid(
    center: Offset,
    radius: Float,
    rangeNm: Int,
    unitSystem: UnitSystem,
    colors: RadarScopeColors,
    textMeasurer: TextMeasurer,
    ringLabelStyle: TextStyle,
    compassLabelStyle: TextStyle
) {
    // Radial spokes every 30 degrees
    for (deg in 0 until 360 step 30) {
        val rad = Math.toRadians(deg.toDouble())
        val end = Offset(
            x = center.x + (radius * sin(rad)).toFloat(),
            y = center.y - (radius * cos(rad)).toFloat()
        )
        val isCardinal = deg % 90 == 0
        drawLine(
            color = if (isCardinal) colors.gridRing else colors.gridAxis,
            start = center,
            end = end,
            strokeWidth = if (isCardinal) 1.dp.toPx() else 0.75.dp.toPx()
        )
    }

    // 4 Concentric range rings (25%, 50%, 75%, 100%)
    val fractions = floatArrayOf(0.25f, 0.50f, 0.75f, 1.00f)
    for (fraction in fractions) {
        val ringR = radius * fraction
        val isOuter = fraction == 1.00f
        drawCircle(
            color = if (isOuter) colors.gridRingOuter else colors.gridRing,
            radius = ringR,
            center = center,
            style = Stroke(width = if (isOuter) 1.5.dp.toPx() else 1.dp.toPx())
        )

        // Range annotation near top-right of North axis
        val ringDistNm = rangeNm * fraction.toDouble()
        val label = GeoMath.formatRangeRingLabel(ringDistNm, unitSystem)
        val measured = textMeasurer.measure(label, ringLabelStyle)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                x = center.x + 4.dp.toPx(),
                y = center.y - ringR + 2.dp.toPx()
            )
        )
    }

    // Outer bezel compass ticks every 5 degrees
    val tickShort = 4.dp.toPx()
    val tickLong = 8.dp.toPx()
    for (deg in 0 until 360 step 5) {
        val rad = Math.toRadians(deg.toDouble())
        val isMajor = deg % 30 == 0
        val innerR = radius - if (isMajor) tickLong else tickShort
        val start = Offset(
            x = center.x + (innerR * sin(rad)).toFloat(),
            y = center.y - (innerR * cos(rad)).toFloat()
        )
        val end = Offset(
            x = center.x + (radius * sin(rad)).toFloat(),
            y = center.y - (radius * cos(rad)).toFloat()
        )
        drawLine(
            color = if (isMajor) colors.gridRingOuter else colors.gridRing,
            start = start,
            end = end,
            strokeWidth = if (isMajor) 1.3.dp.toPx() else 0.75.dp.toPx()
        )
    }

    // Cardinal direction labels (N / E / S / W) outside outer ring
    val labelOffsetR = radius + 12.dp.toPx()
    val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
    for ((deg, text) in cardinals) {
        val rad = Math.toRadians(deg.toDouble())
        val measured = textMeasurer.measure(text, compassLabelStyle)
        val tx = center.x + (labelOffsetR * sin(rad)).toFloat() - measured.size.width / 2f
        val ty = center.y - (labelOffsetR * cos(rad)).toFloat() - measured.size.height / 2f
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(tx, ty)
        )
    }
}

private fun DrawScope.drawSweepBeam(
    center: Offset,
    radius: Float,
    sweepAngleDeg: Float,
    isPaused: Boolean,
    colors: RadarScopeColors
) {
    val trailAlpha = if (isPaused) 0.14f else 0.34f
    val beamAlpha = if (isPaused) 0.45f else 0.92f

    // Trailing phosphor wake behind the rotating leading ray
    withTransform({
        rotate(degrees = sweepAngleDeg - 90f, pivot = center)
    }) {
        drawCircle(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.80f to Color.Transparent,
                    0.94f to colors.sweepLeading.copy(alpha = trailAlpha * 0.45f),
                    1.00f to colors.sweepLeading.copy(alpha = trailAlpha)
                ),
                center = center
            ),
            radius = radius,
            center = center
        )
    }

    // Razor-sharp leading scan line
    val rad = Math.toRadians(sweepAngleDeg.toDouble())
    val tip = Offset(
        x = center.x + (radius * sin(rad)).toFloat(),
        y = center.y - (radius * cos(rad)).toFloat()
    )
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                colors.sweepLeading.copy(alpha = beamAlpha * 0.25f),
                colors.sweepLeading.copy(alpha = beamAlpha)
            ),
            start = center,
            end = tip
        ),
        start = center,
        end = tip,
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawAircraftTarget(
    aircraft: Aircraft,
    pos: Offset,
    color: Color,
    isSelected: Boolean,
    sweepGlow: Float,
    pulsePhase: Float,
    showVector: Boolean,
    colors: RadarScopeColors
) {
    // Phosphor afterglow echo ring when beam passes over target
    if (sweepGlow > 0.02f) {
        val echoRadius = (5.dp + 10.dp * (1f - sweepGlow)).toPx()
        drawCircle(
            color = color.copy(alpha = sweepGlow * 0.48f),
            radius = echoRadius,
            center = pos,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }

    // Emergency pulsing ring
    if (aircraft.isEmergency) {
        val alertR = (8.dp + 12.dp * pulsePhase).toPx()
        drawCircle(
            color = colors.emergency.copy(alpha = (1f - pulsePhase) * 0.85f),
            radius = alertR,
            center = pos,
            style = Stroke(width = 1.8.dp.toPx())
        )
    }

    // Projected velocity / heading vector
    val track = aircraft.trackDegrees
    if (showVector && track != null && !aircraft.isOnGround) {
        val speedFactor = ((aircraft.groundSpeedKnots ?: 250.0) / 500.0).toFloat().coerceIn(0.35f, 1.25f)
        val vectorLen = (24.dp * speedFactor).toPx()
        val trackRad = Math.toRadians(track)
        val end = Offset(
            x = pos.x + (vectorLen * sin(trackRad)).toFloat(),
            y = pos.y - (vectorLen * cos(trackRad)).toFloat()
        )
        drawLine(
            color = color.copy(alpha = if (isSelected) 0.9f else 0.5f),
            start = pos,
            end = end,
            strokeWidth = if (isSelected) 1.5.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Aircraft silhouette (oriented to heading) or ground diamond
    val glyphColor = if (sweepGlow > 0.4f) Color.White else color
    if (aircraft.isOnGround || track == null) {
        val r = (if (isSelected) 4.8.dp else 3.6.dp).toPx()
        val diamond = Path().apply {
            moveTo(pos.x, pos.y - r)
            lineTo(pos.x + r, pos.y)
            lineTo(pos.x, pos.y + r)
            lineTo(pos.x - r, pos.y)
            close()
        }
        drawPath(diamond, color = glyphColor)
    } else {
        val s = (if (isSelected) 7.5.dp else 5.8.dp).toPx()
        rotate(degrees = track.toFloat(), pivot = pos) {
            val plane = Path().apply {
                // Sleek swept-wing civil jet icon pointing North (-Y)
                moveTo(pos.x, pos.y - s)                     // Nose
                lineTo(pos.x + s * 0.22f, pos.y - s * 0.22f)
                lineTo(pos.x + s * 0.95f, pos.y + s * 0.20f) // Right wingtip
                lineTo(pos.x + s * 0.95f, pos.y + s * 0.42f)
                lineTo(pos.x + s * 0.20f, pos.y + s * 0.18f)
                lineTo(pos.x + s * 0.16f, pos.y + s * 0.68f)
                lineTo(pos.x + s * 0.46f, pos.y + s * 0.92f) // Right tailplane
                lineTo(pos.x, pos.y + s * 0.78f)
                lineTo(pos.x - s * 0.46f, pos.y + s * 0.92f) // Left tailplane
                lineTo(pos.x - s * 0.16f, pos.y + s * 0.68f)
                lineTo(pos.x - s * 0.20f, pos.y + s * 0.18f)
                lineTo(pos.x - s * 0.95f, pos.y + s * 0.42f)
                lineTo(pos.x - s * 0.95f, pos.y + s * 0.20f) // Left wingtip
                lineTo(pos.x - s * 0.22f, pos.y - s * 0.22f)
                close()
            }
            drawPath(plane, color = glyphColor)
        }
    }

    // Selected Target Lock Corner Brackets
    if (isSelected) {
        val boxHalf = (13.dp + 2.dp * sin(pulsePhase * Math.PI).toFloat()).toPx()
        val arm = 5.dp.toPx()
        val strokeW = 1.8.dp.toPx()
        val lockColor = colors.targetLock

        // Top-left
        drawLine(lockColor, Offset(pos.x - boxHalf, pos.y - boxHalf), Offset(pos.x - boxHalf + arm, pos.y - boxHalf), strokeW)
        drawLine(lockColor, Offset(pos.x - boxHalf, pos.y - boxHalf), Offset(pos.x - boxHalf, pos.y - boxHalf + arm), strokeW)
        // Top-right
        drawLine(lockColor, Offset(pos.x + boxHalf, pos.y - boxHalf), Offset(pos.x + boxHalf - arm, pos.y - boxHalf), strokeW)
        drawLine(lockColor, Offset(pos.x + boxHalf, pos.y - boxHalf), Offset(pos.x + boxHalf, pos.y - boxHalf + arm), strokeW)
        // Bottom-left
        drawLine(lockColor, Offset(pos.x - boxHalf, pos.y + boxHalf), Offset(pos.x - boxHalf + arm, pos.y + boxHalf), strokeW)
        drawLine(lockColor, Offset(pos.x - boxHalf, pos.y + boxHalf), Offset(pos.x - boxHalf, pos.y + boxHalf - arm), strokeW)
        // Bottom-right
        drawLine(lockColor, Offset(pos.x + boxHalf, pos.y + boxHalf), Offset(pos.x + boxHalf - arm, pos.y + boxHalf), strokeW)
        drawLine(lockColor, Offset(pos.x + boxHalf, pos.y + boxHalf), Offset(pos.x + boxHalf, pos.y + boxHalf - arm), strokeW)
    }
}

private fun DrawScope.drawDataTags(
    targets: List<PlottedAircraft>,
    tagMode: TagDisplayMode,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    callsignStyle: TextStyle,
    telemetryStyle: TextStyle,
    colors: RadarScopeColors
) {
    if (targets.isEmpty()) return

    // Prioritize selected, then emergency, then nearest aircraft for label placement
    val prioritized = targets.sortedWith(
        compareByDescending<PlottedAircraft> { it.isSelected }
            .thenByDescending { it.aircraft.isEmergency }
            .thenBy { it.aircraft.distanceNm }
    )

    val occupiedRects = ArrayList<Rect>(prioritized.size)
    val padH = 5.dp.toPx()
    val padV = 3.dp.toPx()
    val gapX = 11.dp.toPx()
    val gapY = 9.dp.toPx()
    val lineGap = 1.dp.toPx()
    val margin = 4.dp.toPx()
    val cornerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())

    val maxSmartLabels = 24
    var drawnCount = 0

    for (target in prioritized) {
        if (tagMode == TagDisplayMode.SELECTED_ONLY && !target.isSelected && !target.aircraft.isEmergency) {
            continue
        }
        if (tagMode == TagDisplayMode.SMART && drawnCount >= maxSmartLabels && !target.isSelected && !target.aircraft.isEmergency) {
            continue
        }

        val ac = target.aircraft
        val line1Text = ac.displayCallsign
        val altStr = GeoMath.formatCompactAltitude(ac, unitSystem)
        val spdStr = GeoMath.formatCompactSpeed(ac, unitSystem)
        val line2Text = "$altStr $spdStr"

        val line1Layout = textMeasurer.measure(
            text = line1Text,
            style = callsignStyle.copy(
                color = if (target.isSelected) colors.targetLock else Color(0xFFEAF3F7)
            )
        )
        val line2Layout = textMeasurer.measure(
            text = line2Text,
            style = telemetryStyle.copy(
                color = target.color.copy(alpha = 0.95f)
            )
        )

        val boxW = maxOf(line1Layout.size.width, line2Layout.size.width) + padH * 2f
        val boxH = line1Layout.size.height + line2Layout.size.height + padV * 2f + lineGap

        // Candidate positions in 4 quadrants around the aircraft blip
        val candidates = listOf(
            Offset(target.pos.x + gapX, target.pos.y - gapY - boxH),       // Top-Right
            Offset(target.pos.x + gapX, target.pos.y + gapY),              // Bottom-Right
            Offset(target.pos.x - gapX - boxW, target.pos.y - gapY - boxH),// Top-Left
            Offset(target.pos.x - gapX - boxW, target.pos.y + gapY)        // Bottom-Left
        )

        var chosenRect: Rect? = null
        for (topLeft in candidates) {
            val clampedX = topLeft.x.coerceIn(margin, (size.width - boxW - margin).coerceAtLeast(margin))
            val clampedY = topLeft.y.coerceIn(margin, (size.height - boxH - margin).coerceAtLeast(margin))
            val rect = Rect(clampedX, clampedY, clampedX + boxW, clampedY + boxH)

            if (tagMode == TagDisplayMode.ALL || target.isSelected || target.aircraft.isEmergency) {
                chosenRect = rect
                break
            }
            val overlaps = occupiedRects.any { it.inflate(2f).overlaps(rect) }
            if (!overlaps) {
                chosenRect = rect
                break
            }
        }

        if (chosenRect == null) continue
        occupiedRects.add(chosenRect)
        drawnCount++

        // Thin leader line connecting aircraft blip to closest vertical edge of data block
        val anchorX = if (chosenRect.left >= target.pos.x) chosenRect.left else chosenRect.right
        val anchorY = chosenRect.center.y
        drawLine(
            color = (if (target.isSelected) colors.targetLock else target.color).copy(alpha = 0.65f),
            start = target.pos,
            end = Offset(anchorX, anchorY),
            strokeWidth = 0.9.dp.toPx()
        )

        // Data block pill background & accent hairline border
        drawRoundRect(
            color = colors.labelBackground,
            topLeft = chosenRect.topLeft,
            size = Size(chosenRect.width, chosenRect.height),
            cornerRadius = cornerR
        )
        drawRoundRect(
            color = if (target.isSelected) colors.targetLock else target.color.copy(alpha = 0.45f),
            topLeft = chosenRect.topLeft,
            size = Size(chosenRect.width, chosenRect.height),
            cornerRadius = cornerR,
            style = Stroke(width = if (target.isSelected) 1.2.dp.toPx() else 0.7.dp.toPx())
        )

        // Callsign & Altitude/Speed text
        drawText(
            textLayoutResult = line1Layout,
            topLeft = Offset(chosenRect.left + padH, chosenRect.top + padV)
        )
        drawText(
            textLayoutResult = line2Layout,
            topLeft = Offset(
                chosenRect.left + padH,
                chosenRect.top + padV + line1Layout.size.height + lineGap
            )
        )
    }
}
