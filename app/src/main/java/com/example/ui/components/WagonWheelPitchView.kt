package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Delivery
import com.example.model.ExtraType
import com.example.model.VALID_PITCH_LENGTHS
import com.example.model.VALID_PITCH_LINES
import com.example.model.canonicalPitchLength
import com.example.model.canonicalPitchLine
import com.example.model.hasValidPitchData
import com.example.model.hasValidShotData
import com.example.model.normalizeValidPitchLength
import com.example.model.normalizeValidPitchLine
import kotlin.math.*

/**
 * Calculates human-readable cricket shot zone name from angle in degrees (0 to 360)
 * 0° / 360° is Straight (towards bowler/sight screen)
 * 90° is Cover / Off side
 * 180° is Behind the batter / Third Man / Fine Leg
 * 270° is Mid-wicket / Leg side
 */
fun getCricketShotZone(angleDeg: Float): String {
    val normalized = ((angleDeg % 360) + 360) % 360
    return when {
        normalized in 337.5f..360f || normalized in 0f..22.5f -> "Straight Drive"
        normalized in 22.5f..67.5f -> "Cover Drive"
        normalized in 67.5f..112.5f -> "Square Cut / Point"
        normalized in 112.5f..157.5f -> "Third Man / Edge"
        normalized in 157.5f..202.5f -> "Fine Leg / Glance"
        normalized in 202.5f..247.5f -> "Pull / Square Leg"
        normalized in 247.5f..292.5f -> "Mid Wicket / Flick"
        else -> "Long On / Lofted"
    }
}

/**
 * 360° Wagon Wheel Cricket Ground Diagram
 * Can run in Interactive Plotting Mode (allows tapping to set shotAngle & shotDistance)
 * Or in Viewer Mode (renders strictly deliveries with valid, explicit shot telemetry).
 */
@Composable
fun CricketWagonWheelView(
    modifier: Modifier = Modifier,
    deliveries: List<Delivery> = emptyList(),
    selectedAngle: Float? = null,
    selectedDistance: Float? = null,
    isInteractive: Boolean = false,
    onShotPlotted: ((angle: Float, distance: Float, zone: String) -> Unit)? = null
) {
    var plotAngle by remember(selectedAngle) { mutableStateOf(selectedAngle) }
    var plotDist by remember(selectedDistance) { mutableStateOf(selectedDistance) }
    val validDeliveries = remember(deliveries) {
        deliveries.filter { it.hasValidShotData() }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(0xFF0F3826)) // Deep cricket outfield emerald
            .border(2.dp, Color(0xFF34D399), CircleShape)
            .then(
                if (isInteractive) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val dx = offset.x - centerX
                            val dy = offset.y - centerY
                            val distancePx = sqrt(dx * dx + dy * dy)
                            val maxRadius = min(centerX, centerY) * 0.92f
                            val normalizedDist = (distancePx / maxRadius).coerceIn(0.1f, 1.0f)

                            // Angle calculation where 0 rad is up (straight down the ground)
                            var rad = atan2(dx, -dy)
                            if (rad < 0) rad += (2 * Math.PI).toFloat()
                            val deg = Math.toDegrees(rad.toDouble()).toFloat()

                            plotAngle = deg
                            plotDist = normalizedDist
                            val zoneName = getCricketShotZone(deg)
                            onShotPlotted?.invoke(deg, normalizedDist, zoneName)
                        }
                    }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = min(size.width, size.height) / 2f * 0.92f
            val innerRingRadius = outerRadius * 0.58f // 30-yard circle

            // Outer boundary rope ring
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // 30-yard inner circle (dashed)
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = innerRingRadius,
                center = center,
                style = Stroke(
                    width = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )

            // Radial sector divider lines (8 cricket zones)
            for (i in 0 until 8) {
                val rad = Math.toRadians((i * 45.0) - 22.5)
                val lineEnd = Offset(
                    (center.x + outerRadius * sin(rad)).toFloat(),
                    (center.y - outerRadius * cos(rad)).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.15f),
                    start = center,
                    end = lineEnd,
                    strokeWidth = 1f
                )
            }

            // Central 22-yard pitch rectangle
            val pitchWidth = outerRadius * 0.14f
            val pitchHeight = outerRadius * 0.28f
            drawRect(
                color = Color(0xFFD4A373), // Pitch clay beige
                topLeft = Offset(center.x - pitchWidth / 2f, center.y - pitchHeight / 2f),
                size = Size(pitchWidth, pitchHeight)
            )

            // Crease lines & stumps
            drawLine(
                color = Color.White,
                start = Offset(center.x - pitchWidth / 2f, center.y + pitchHeight * 0.35f),
                end = Offset(center.x + pitchWidth / 2f, center.y + pitchHeight * 0.35f),
                strokeWidth = 1.5f
            )

            // Render strictly validated plotted deliveries (never infer missing/invalid coordinates)
            validDeliveries.forEach { deliv ->
                val angle = deliv.shotAngle ?: return@forEach
                val dist = deliv.shotDistance ?: return@forEach
                val rad = Math.toRadians(angle.toDouble())
                val shotRadius = outerRadius * dist
                val shotEnd = Offset(
                    (center.x + shotRadius * sin(rad)).toFloat(),
                    (center.y - shotRadius * cos(rad)).toFloat()
                )

                val color = when {
                    deliv.isWicket -> Color(0xFFEF4444) // Red
                    deliv.runsOffBat == 6 -> Color(0xFFC084FC) // Purple
                    deliv.runsOffBat == 4 -> Color(0xFF34D399) // Emerald
                    deliv.runsOffBat > 0 -> Color(0xFF38BDF8) // Light blue
                    else -> Color(0xFF94A3B8).copy(alpha = 0.65f) // Dot ball grey
                }

                // Shot trajectory line from striker crease
                drawLine(
                    color = color.copy(alpha = 0.85f),
                    start = Offset(center.x, center.y + pitchHeight * 0.35f),
                    end = shotEnd,
                    strokeWidth = if (deliv.runsOffBat >= 4 || deliv.isWicket) 2.5f else 1.5f
                )

                // Landing spot circle
                drawCircle(
                    color = color,
                    radius = if (deliv.runsOffBat >= 4) 4.5f else 3f,
                    center = shotEnd
                )
            }

            // Render active plotted point (Interactive Mode only)
            val activeA = plotAngle
            val activeD = plotDist
            if (isInteractive && activeA != null && activeD != null && activeA.isFinite() && activeD.isFinite()) {
                val rad = Math.toRadians(activeA.toDouble())
                val shotRadius = outerRadius * activeD.coerceIn(0.05f, 1.0f)
                val shotEnd = Offset(
                    (center.x + shotRadius * sin(rad)).toFloat(),
                    (center.y - shotRadius * cos(rad)).toFloat()
                )

                // Highlighting ray
                drawLine(
                    color = Color(0xFFFBBF24), // Gold
                    start = Offset(center.x, center.y + pitchHeight * 0.35f),
                    end = shotEnd,
                    strokeWidth = 3f
                )

                // Glowing target ring
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = 0.4f),
                    radius = 9f,
                    center = shotEnd
                )
                drawCircle(
                    color = Color(0xFFFBBF24),
                    radius = 5f,
                    center = shotEnd
                )
            }
        }
    }
}

/**
 * 22-Yard Pitch Length & Line Map
 * Displays Pitch zones: Yorker, Full, Good Length, Short, Bouncer
 * Viewer mode only plots and counts deliveries that have explicit valid pitchLength AND pitchLine.
 */
@Composable
fun CricketPitchMapView(
    modifier: Modifier = Modifier,
    selectedLength: String? = null,
    selectedLine: String? = null,
    isInteractive: Boolean = false,
    deliveries: List<Delivery> = emptyList(),
    emptyTitle: String = "No pitch map data recorded.",
    emptySubtitle: String = "Bowling length and line data have not been recorded for this innings.",
    onPitchSpotSelected: ((length: String, line: String) -> Unit)? = null
) {
    val lengths = VALID_PITCH_LENGTHS
    val lines = VALID_PITCH_LINES

    var activeLength by remember(selectedLength) { mutableStateOf(normalizeValidPitchLength(selectedLength)) }
    var activeLine by remember(selectedLine) { mutableStateOf(normalizeValidPitchLine(selectedLine)) }

    val validDeliveries = remember(deliveries) {
        deliveries.filter { it.hasValidPitchData() }
    }

    val statusPillText = if (isInteractive) {
        when {
            activeLength != null && activeLine != null -> "$activeLength • $activeLine"
            activeLength != null -> "$activeLength • Pick Line"
            activeLine != null -> "Pick Length • $activeLine"
            else -> "Optional • Tap Spot"
        }
    } else {
        if (validDeliveries.isEmpty()) {
            "No Pitch Data"
        } else {
            "${validDeliveries.size} Mapped ${if (validDeliveries.size == 1) "Ball" else "Balls"}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PITCH MAP • BOWLING LENGTH",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = Color(0xFF475569),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (!isInteractive && validDeliveries.isEmpty()) Color(0xFFF1F5F9) else Color(0xFFE2E8F0)
            ) {
                Text(
                    text = statusPillText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (!isInteractive && validDeliveries.isEmpty()) Color(0xFF64748B) else Color(0xFF1E293B),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Pitch diagram with length zones
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE5D5C5)) // Natural wicket clay
                .border(1.dp, Color(0xFFB08968), RoundedCornerShape(8.dp))
        ) {
            // Striker End Wicket Stump indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF9C6644))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "BATTER CREASE & STUMPS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            lengths.forEach { len ->
                val countInZone = if (isInteractive) 0 else validDeliveries.count { it.canonicalPitchLength() == len }
                val isSelected = if (isInteractive) activeLength == len else countInZone > 0
                val zoneColor = when (len) {
                    "Yorker" -> Color(0xFFDC2626) // Red
                    "Full" -> Color(0xFFEA580C) // Orange
                    "Good Length" -> Color(0xFF16A34A) // Green
                    "Short" -> Color(0xFF2563EB) // Blue
                    else -> Color(0xFF7C3AED) // Bouncer purple
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clickable(enabled = isInteractive) {
                            activeLength = len
                            val chosenLine = activeLine
                            if (chosenLine != null) {
                                onPitchSpotSelected?.invoke(len, chosenLine)
                            }
                        },
                    color = when {
                        isInteractive && activeLength == len -> zoneColor.copy(alpha = 0.28f)
                        !isInteractive && countInZone > 0 -> zoneColor.copy(alpha = 0.16f)
                        else -> Color.Transparent
                    },
                    border = BorderStroke(
                        0.5.dp,
                        if (isSelected) zoneColor else Color(0xFFD5BDAF)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) zoneColor else zoneColor.copy(alpha = 0.45f))
                            )
                            Text(
                                text = len.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                color = if (isSelected) Color(0xFF1E293B) else Color(0xFF4A3B32)
                            )
                        }

                        if (!isInteractive && countInZone > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = zoneColor
                            ) {
                                Text(
                                    text = "$countInZone ${if (countInZone == 1) "ball" else "balls"}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bowler End indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF9C6644))
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "BOWLER'S RELEASE END",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5EBE0)
                )
            }
        }

        if (isInteractive) {
            Text(
                text = "Bowling Line Channel (select length + line):",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF334155)
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                lines.forEach { line ->
                    val isLineSelected = activeLine == line
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                activeLine = line
                                val chosenLen = activeLength
                                if (chosenLen != null) {
                                    onPitchSpotSelected?.invoke(chosenLen, line)
                                }
                            },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isLineSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                    ) {
                        Text(
                            text = line,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLineSelected) Color.White else Color(0xFF334155),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
        } else if (validDeliveries.isEmpty()) {
            // Honest empty state in Viewer Mode when no pitch length & line exist
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pitch_map_empty_state"),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = emptyTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = emptySubtitle,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        } else {
            // Line breakdown strictly from validated pitch deliveries
            Text(
                text = "Bowling Line Distribution (Mapped Deliveries)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF475569)
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                lines.forEach { line ->
                    val countForLine = validDeliveries.count { it.canonicalPitchLine() == line }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (countForLine > 0) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = line,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (countForLine > 0) Color.White else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "$countForLine",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (countForLine > 0) Color(0xFF34D399) else Color(0xFF94A3B8),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Dialog for Plotting Shot & Pitch during or after scoring.
 * Never pre-fills synthetic default coordinates; scorers only submit what they explicitly plot.
 */
@Composable
fun PlotShotDialog(
    runsScored: Int,
    isExtra: Boolean = false,
    extraType: ExtraType = ExtraType.NONE,
    batterName: String,
    bowlerName: String,
    onDismiss: () -> Unit,
    onConfirmPlot: (
        angle: Float?,
        distance: Float?,
        zone: String?,
        pitchLength: String?,
        pitchLine: String?
    ) -> Unit
) {
    var angle by remember { mutableStateOf<Float?>(null) }
    var distance by remember { mutableStateOf<Float?>(null) }
    var zone by remember { mutableStateOf<String?>(null) }
    var pitchLength by remember { mutableStateOf<String?>(null) }
    var pitchLine by remember { mutableStateOf<String?>(null) }

    val hasShotSelection = angle != null && distance != null
    val hasPitchSelection = pitchLength != null && pitchLine != null
    val canSaveTelemetry = hasShotSelection || hasPitchSelection

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Plot Shot & Pitch Map",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$batterName vs $bowlerName • ${if (isExtra) extraType.name else "$runsScored Runs"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Detected Shot Zone Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasShotSelection) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, if (hasShotSelection) Color(0xFF6EE7B7) else Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SHOT DIRECTION",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (hasShotSelection) Color(0xFF065F46) else Color(0xFF475569),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = zone ?: "Not set (optional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasShotSelection) Color(0xFF047857) else Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 360 Wagon Wheel interactive field
                CricketWagonWheelView(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .padding(vertical = 4.dp),
                    selectedAngle = angle,
                    selectedDistance = distance,
                    isInteractive = true,
                    onShotPlotted = { a, d, z ->
                        angle = a
                        distance = d
                        zone = z
                    }
                )

                Text(
                    text = "Tap on the ground to set shot direction (optional)",
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )

                // Quick Pitch Length & Line selector
                CricketPitchMapView(
                    modifier = Modifier.fillMaxWidth(),
                    selectedLength = pitchLength,
                    selectedLine = pitchLine,
                    isInteractive = true,
                    onPitchSpotSelected = { len, lin ->
                        pitchLength = len
                        pitchLine = lin
                    }
                )

                // Confirm plotted telemetry button
                Button(
                    onClick = {
                        onConfirmPlot(
                            if (hasShotSelection) angle else null,
                            if (hasShotSelection) distance else null,
                            if (hasShotSelection) zone else null,
                            if (hasPitchSelection) pitchLength else null,
                            if (hasPitchSelection) pitchLine else null
                        )
                        onDismiss()
                    },
                    enabled = canSaveTelemetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_plot_shot_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                ) {
                    Text(
                        text = "Save Shot & Telemetry",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (runsScored > 0 || isExtra) {
                    TextButton(
                        onClick = {
                            onConfirmPlot(null, null, null, null, null)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("skip_telemetry_btn")
                    ) {
                        Text(
                            text = "Record Delivery Without Telemetry",
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
