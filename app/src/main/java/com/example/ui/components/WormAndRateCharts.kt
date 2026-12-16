package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

internal val Team1ChartColor = Color(0xFF0D4E38)
internal val Team2ChartColor = Color(0xFFEA580C)
internal val RequiredRateColor = Color(0xFF2563EB)
internal val WicketMarkerColor = Color(0xFFDC2626)

@Composable
fun AnalyticsControlsHeaderCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter,
    onComparisonFilterChange: (TeamComparisonFilter) -> Unit,
    isLoading: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("analytics_controls_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .testTag("analytics_loading_indicator"),
                    color = ScoreSphereEmerald,
                    trackColor = Color(0xFFE2E8F0)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFECFDF5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = null,
                            tint = ScoreSphereEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Match Analytics Suite",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${dashboard.format.label} • ${dashboard.effectiveOvers} Overs",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (dashboard.hasTarget && dashboard.targetScore != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Text(
                            text = "Target ${dashboard.targetScore}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Comparison Filter Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TeamComparisonFilter.entries.forEach { option ->
                    val isSelected = comparisonFilter == option
                    val label = when (option) {
                        TeamComparisonFilter.BOTH -> "Both Teams"
                        TeamComparisonFilter.INNINGS_1 -> dashboard.innings1.teamShort
                        TeamComparisonFilter.INNINGS_2 -> dashboard.innings2.teamShort
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onComparisonFilterChange(option) }
                            .testTag("analytics_filter_${option.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) ScoreSphereEmerald else Color(0xFFF1F5F9),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ScoreSphereEmerald else Color(0xFFE2E8F0)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsEmptyStateBox(
    title: String,
    subtitle: String,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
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
                tint = TextMedium,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextMedium
                )
            }
        }
    }
}

@Composable
internal fun ChartLegendItem(
    color: Color,
    label: String,
    isDashed: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isDashed) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(modifier = Modifier.size(5.dp, 2.5.dp).background(color))
                Box(modifier = Modifier.size(5.dp, 2.5.dp).background(color))
            }
        } else {
            Box(
                modifier = Modifier
                    .size(11.dp, 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            maxLines = 1
        )
    }
}

/**
 * 1. Modern Run Progression & Worm Graph
 */
@Composable
fun ModernWormProgressionCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter
) {
    val showInn1 = comparisonFilter != TeamComparisonFilter.INNINGS_2 && dashboard.innings1.hasData
    val showInn2 = comparisonFilter != TeamComparisonFilter.INNINGS_1 && dashboard.innings2.hasData

    var selectedOver by remember(dashboard.matchId, comparisonFilter) { mutableStateOf<Int?>(null) }
    var selectedWicket by remember(dashboard.matchId, comparisonFilter) {
        mutableStateOf<Pair<String, WicketEventDetail>?>(null)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("worm_chart_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Run Progression & Worm",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Cumulative runs by over • Tap chart to inspect",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comparisonFilter != TeamComparisonFilter.INNINGS_2) {
                        ChartLegendItem(color = Team1ChartColor, label = dashboard.innings1.teamShort)
                    }
                    if (comparisonFilter != TeamComparisonFilter.INNINGS_1) {
                        ChartLegendItem(color = Team2ChartColor, label = dashboard.innings2.teamShort)
                    }
                }
            }

            if (!showInn1 && !showInn2) {
                AnalyticsEmptyStateBox(
                    title = "No ball-by-ball progression recorded yet.",
                    subtitle = "Start scoring deliveries to see cumulative run curves and wicket markers.",
                    testTag = "worm_chart_empty_state"
                )
            } else {
                val maxOvers = dashboard.maxPlotOvers.coerceAtLeast(1)
                val maxBalls = maxOvers * 6
                val yMaxRuns = ((maxOf(
                    if (showInn1) dashboard.innings1.totalRuns else 0,
                    if (showInn2) dashboard.innings2.totalRuns else 0,
                    if (dashboard.hasTarget && showInn2) (dashboard.targetScore ?: 0) else 0,
                    10
                ) * 1.15f).let { ceil(it / 10.0) * 10 }).toInt().coerceAtLeast(10)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // Y-Axis Labels
                    Column(
                        modifier = Modifier
                            .width(30.dp)
                            .height(172.dp)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("$yMaxRuns", fontSize = 9.sp, color = TextMedium, fontWeight = FontWeight.SemiBold)
                        Text("${(yMaxRuns * 2) / 3}", fontSize = 9.sp, color = TextMedium)
                        Text("${yMaxRuns / 3}", fontSize = 9.sp, color = TextMedium)
                        Text("0", fontSize = 9.sp, color = TextMedium)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Interactive Worm Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(172.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(dashboard, showInn1, showInn2, maxOvers, yMaxRuns) {
                                    detectTapGestures { offset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val bottomY = h * 0.94f
                                        val plotH = h * 0.86f

                                        // First check if user tapped near a wicket marker
                                        val wicketCandidates = mutableListOf<Triple<String, WicketEventDetail, Offset>>()
                                        if (showInn1) {
                                            dashboard.innings1.wicketEvents.forEach { wkt ->
                                                val wx = (wkt.cumulativeLegalBalls.toFloat() / maxBalls) * w
                                                val wy = bottomY - (wkt.scoreAtDismissal.toFloat() / yMaxRuns) * plotH
                                                wicketCandidates.add(Triple(dashboard.innings1.teamShort, wkt, Offset(wx, wy)))
                                            }
                                        }
                                        if (showInn2) {
                                            dashboard.innings2.wicketEvents.forEach { wkt ->
                                                val wx = (wkt.cumulativeLegalBalls.toFloat() / maxBalls) * w
                                                val wy = bottomY - (wkt.scoreAtDismissal.toFloat() / yMaxRuns) * plotH
                                                wicketCandidates.add(Triple(dashboard.innings2.teamShort, wkt, Offset(wx, wy)))
                                            }
                                        }

                                        val hitWicket = wicketCandidates.minByOrNull { (_, _, pt) ->
                                            abs(pt.x - offset.x) + abs(pt.y - offset.y)
                                        }?.takeIf { (_, _, pt) ->
                                            abs(pt.x - offset.x) < 28f && abs(pt.y - offset.y) < 28f
                                        }

                                        if (hitWicket != null) {
                                            selectedWicket = hitWicket.first to hitWicket.second
                                            selectedOver = hitWicket.second.overNumber + 1
                                        } else {
                                            selectedWicket = null
                                            val tappedOver = (((offset.x / w) * maxOvers) + 0.5f)
                                                .toInt()
                                                .coerceIn(1, maxOvers)
                                            selectedOver = tappedOver
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val bottomY = h * 0.94f
                            val plotH = h * 0.86f

                            // Horizontal grid lines
                            for (i in 0..3) {
                                val gy = bottomY - (plotH * i / 3f)
                                drawLine(
                                    color = Color(0xFFE2E8F0),
                                    start = Offset(0f, gy),
                                    end = Offset(w, gy),
                                    strokeWidth = 1f
                                )
                            }

                            // Target reference line if chasing & Team 2 shown
                            if (dashboard.hasTarget && dashboard.targetScore != null && showInn2) {
                                val ty = (bottomY - (dashboard.targetScore.toFloat() / yMaxRuns) * plotH)
                                    .coerceIn(2f, bottomY)
                                drawLine(
                                    color = RequiredRateColor.copy(alpha = 0.55f),
                                    start = Offset(0f, ty),
                                    end = Offset(w, ty),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                            }

                            // Selected over vertical indicator
                            selectedOver?.let { selOv ->
                                val sx = ((selOv * 6f) / maxBalls) * w
                                drawLine(
                                    color = Color(0xFF94A3B8).copy(alpha = 0.65f),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx, bottomY),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                                )
                            }

                            fun buildPoints(series: InningsAnalyticsSeries): Pair<List<Offset>, List<Offset>> {
                                val pts = mutableListOf(Offset(0f, bottomY))
                                val wkts = mutableListOf<Offset>()
                                series.deliveryPoints.forEach { dp ->
                                    val x = ((dp.cumulativeLegalBalls.toFloat() / maxBalls) * w).coerceIn(0f, w)
                                    val y = (bottomY - (dp.cumulativeRuns.toFloat() / yMaxRuns) * plotH).coerceIn(2f, bottomY)
                                    val pt = Offset(x, y)
                                    pts.add(pt)
                                    if (dp.isWicket) wkts.add(pt)
                                }
                                return pts to wkts
                            }

                            if (showInn1) {
                                val (pts1, wkts1) = buildPoints(dashboard.innings1)
                                if (pts1.size > 1) {
                                    val fillPath = Path().apply {
                                        moveTo(pts1.first().x, bottomY)
                                        pts1.forEach { lineTo(it.x, it.y) }
                                        lineTo(pts1.last().x, bottomY)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Team1ChartColor.copy(alpha = 0.18f), Color.Transparent)
                                        )
                                    )
                                    val linePath = Path().apply {
                                        moveTo(pts1.first().x, pts1.first().y)
                                        pts1.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    drawPath(
                                        path = linePath,
                                        color = Team1ChartColor,
                                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                wkts1.forEach { pt ->
                                    drawCircle(color = Color.White, radius = 6f, center = pt)
                                    drawCircle(color = WicketMarkerColor, radius = 4.2f, center = pt)
                                }
                            }

                            if (showInn2) {
                                val (pts2, wkts2) = buildPoints(dashboard.innings2)
                                if (pts2.size > 1) {
                                    val linePath = Path().apply {
                                        moveTo(pts2.first().x, pts2.first().y)
                                        pts2.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    drawPath(
                                        path = linePath,
                                        color = Team2ChartColor,
                                        style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                wkts2.forEach { pt ->
                                    drawCircle(color = Color.White, radius = 6f, center = pt)
                                    drawCircle(color = WicketMarkerColor, radius = 4.2f, center = pt)
                                }
                            }
                        }
                    }
                }

                // X-Axis Labels (Overs)
                val step = (maxOvers / 4).coerceAtLeast(1)
                val xTicks = (0..maxOvers step step).toList().let { list ->
                    if (list.lastOrNull() != maxOvers) list + maxOvers else list
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    xTicks.forEach { ov ->
                        Text("${ov}ov", fontSize = 9.sp, color = TextMedium, fontWeight = FontWeight.Medium)
                    }
                }

                // Interactive Tooltip Card
                AnimatedVisibility(visible = selectedOver != null || selectedWicket != null) {
                    val wktPair = selectedWicket
                    val ovNum = selectedOver
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worm_chart_tooltip"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0F172A)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (wktPair != null) {
                                val (teamShort, wkt) = wktPair
                                Text(
                                    text = "$teamShort Wicket #${wkt.wicketNumber} • ${wkt.overBallLabel}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFCA5A5)
                                )
                                Text(
                                    text = "${wkt.dismissedBatterName} (${wkt.dismissalText}) • Score ${wkt.scoreAtDismissal}/${wkt.wicketNumber}",
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            } else if (ovNum != null) {
                                val p1 = dashboard.innings1.overPoints.find { it.overNumber == ovNum }
                                val p2 = dashboard.innings2.overPoints.find { it.overNumber == ovNum }
                                Text(
                                    text = "End of Over $ovNum",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF86EFAC)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (showInn1) {
                                        Text(
                                            text = if (p1 != null) {
                                                "${dashboard.innings1.teamShort}: ${p1.cumulativeRuns}/${p1.cumulativeWickets} (+${p1.runsInOver})"
                                            } else {
                                                "${dashboard.innings1.teamShort}: No data for ov $ovNum"
                                            },
                                            fontSize = 11.sp,
                                            color = Color.White
                                        )
                                    }
                                    if (showInn2) {
                                        Text(
                                            text = if (p2 != null) {
                                                "${dashboard.innings2.teamShort}: ${p2.cumulativeRuns}/${p2.cumulativeWickets} (+${p2.runsInOver})"
                                            } else {
                                                "${dashboard.innings2.teamShort}: Not reached"
                                            },
                                            fontSize = 11.sp,
                                            color = Color(0xFFFDBA74)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Red dots mark wickets • Tap any over or wicket",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    val summaryNote = if (dashboard.hasTarget && dashboard.targetScore != null) {
                        "Target ${dashboard.targetScore}"
                    } else {
                        "${dashboard.innings1.teamShort} ${dashboard.innings1.totalRuns}/${dashboard.innings1.wickets}"
                    }
                    Text(
                        text = summaryNote,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ScoreSphereEmerald,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * 2. Run Rate Comparison Card
 */
@Composable
fun RunRateComparisonCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter
) {
    val showInn1 = comparisonFilter != TeamComparisonFilter.INNINGS_2 && dashboard.innings1.overPoints.isNotEmpty()
    val showInn2 = comparisonFilter != TeamComparisonFilter.INNINGS_1 && dashboard.innings2.overPoints.isNotEmpty()
    val showRrr = dashboard.hasTarget &&
        comparisonFilter != TeamComparisonFilter.INNINGS_1 &&
        (dashboard.innings2.overPoints.any { it.requiredRunRateAfterOver != null } || dashboard.currentRequiredRunRate != null)

    var tappedOver by remember(dashboard.matchId, comparisonFilter) { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("run_rate_comparison_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Run Rate Comparison",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )

            // Current & Required Run Rate KPI Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (comparisonFilter != TeamComparisonFilter.INNINGS_2) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("${dashboard.innings1.teamShort} CRR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Team1ChartColor)
                            Text(
                                text = if (dashboard.innings1.legalBalls > 0) String.format(Locale.US, "%.2f", dashboard.innings1.currentRunRate) else "—",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = Team1ChartColor
                            )
                        }
                    }
                }
                if (comparisonFilter != TeamComparisonFilter.INNINGS_1) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF7ED),
                        border = BorderStroke(1.dp, Color(0xFFFED7AA))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("${dashboard.innings2.teamShort} CRR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Team2ChartColor)
                            Text(
                                text = if (dashboard.innings2.legalBalls > 0) String.format(Locale.US, "%.2f", dashboard.innings2.currentRunRate) else "—",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = Team2ChartColor
                            )
                        }
                    }
                }
                // Show Required Run Rate ONLY when chasing with a valid target
                if (dashboard.hasTarget && dashboard.currentRequiredRunRate != null && comparisonFilter != TeamComparisonFilter.INNINGS_1) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("required_run_rate_kpi"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("REQ RR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = RequiredRateColor)
                            Text(
                                text = String.format(Locale.US, "%.2f", dashboard.currentRequiredRunRate),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = RequiredRateColor
                            )
                        }
                    }
                }
            }

            // Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showInn1) ChartLegendItem(color = Team1ChartColor, label = "${dashboard.innings1.teamShort} RR")
                if (showInn2) ChartLegendItem(color = Team2ChartColor, label = "${dashboard.innings2.teamShort} RR")
                if (showRrr) ChartLegendItem(color = RequiredRateColor, label = "Required RR", isDashed = true)
            }

            if (!showInn1 && !showInn2) {
                AnalyticsEmptyStateBox(
                    title = "Run rate progression unavailable.",
                    subtitle = "No completed or partial overs recorded for this selection.",
                    testTag = "run_rate_empty_state"
                )
            } else {
                val maxOvers = maxOf(
                    if (showInn1) dashboard.innings1.overPoints.maxOfOrNull { it.overNumber } ?: 1 else 1,
                    if (showInn2) dashboard.innings2.overPoints.maxOfOrNull { it.overNumber } ?: 1 else 1
                ).coerceAtLeast(1)

                val peakRate = maxOf(
                    12.0,
                    if (showInn1) dashboard.innings1.overPoints.maxOfOrNull { it.runRateAfterOver } ?: 0.0 else 0.0,
                    if (showInn2) dashboard.innings2.overPoints.maxOfOrNull { it.runRateAfterOver } ?: 0.0 else 0.0,
                    if (showRrr) dashboard.innings2.overPoints.mapNotNull { it.requiredRunRateAfterOver }.maxOrNull() ?: 0.0 else 0.0
                )
                val yMaxRate = (ceil(peakRate / 2.0) * 2.0).coerceAtLeast(6.0).toFloat()

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(
                        modifier = Modifier
                            .width(30.dp)
                            .height(140.dp)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(String.format(Locale.US, "%.0f", yMaxRate), fontSize = 9.sp, color = TextMedium)
                        Text(String.format(Locale.US, "%.0f", yMaxRate / 2f), fontSize = 9.sp, color = TextMedium)
                        Text("0", fontSize = 9.sp, color = TextMedium)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(maxOvers, dashboard.matchId) {
                                    detectTapGestures { offset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        tappedOver = (((offset.x / w) * (maxOvers - 1).coerceAtLeast(1)) + 1.5f)
                                            .toInt()
                                            .coerceIn(1, maxOvers)
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val bottomY = h * 0.92f
                            val plotH = h * 0.84f

                            for (i in 0..2) {
                                val gy = bottomY - (plotH * i / 2f)
                                drawLine(Color(0xFFE2E8F0), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                            }

                            fun xForOver(ov: Int): Float {
                                return if (maxOvers <= 1) w * 0.5f else ((ov - 1).toFloat() / (maxOvers - 1)) * w
                            }

                            fun yForRate(r: Double): Float {
                                return (bottomY - (r.toFloat() / yMaxRate) * plotH).coerceIn(2f, bottomY)
                            }

                            tappedOver?.let { selOv ->
                                val sx = xForOver(selOv)
                                drawLine(
                                    color = Color(0xFF94A3B8).copy(alpha = 0.6f),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx, bottomY),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                                )
                            }

                            fun drawRatePath(points: List<Pair<Int, Double>>, color: Color, dashed: Boolean) {
                                if (points.isEmpty()) return
                                if (points.size == 1) {
                                    val c = Offset(xForOver(points[0].first), yForRate(points[0].second))
                                    drawCircle(color, radius = 5f, center = c)
                                    return
                                }
                                val path = Path().apply {
                                    moveTo(xForOver(points[0].first), yForRate(points[0].second))
                                    points.drop(1).forEach { (ov, rr) ->
                                        lineTo(xForOver(ov), yForRate(rr))
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = color,
                                    style = Stroke(
                                        width = if (dashed) 2.5f else 3.2f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) else null
                                    )
                                )
                            }

                            if (showInn1) {
                                drawRatePath(
                                    dashboard.innings1.overPoints.map { it.overNumber to it.runRateAfterOver },
                                    Team1ChartColor,
                                    dashed = false
                                )
                            }
                            if (showInn2) {
                                drawRatePath(
                                    dashboard.innings2.overPoints.map { it.overNumber to it.runRateAfterOver },
                                    Team2ChartColor,
                                    dashed = false
                                )
                            }
                            if (showRrr) {
                                val rrrPts = dashboard.innings2.overPoints.mapNotNull { pt ->
                                    pt.requiredRunRateAfterOver?.let { pt.overNumber to it }
                                }
                                drawRatePath(rrrPts, RequiredRateColor, dashed = true)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = tappedOver != null) {
                    val ov = tappedOver ?: 1
                    val p1 = dashboard.innings1.overPoints.find { it.overNumber == ov }
                    val p2 = dashboard.innings2.overPoints.find { it.overNumber == ov }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_rate_tooltip"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0F172A)
                    ) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Over $ov", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF86EFAC), maxLines = 1, softWrap = false)
                            if (showInn1) {
                                Text(
                                    text = "${dashboard.innings1.teamShort}: ${p1?.let { String.format(Locale.US, "%.2f", it.runRateAfterOver) } ?: "—"}",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (showInn2) {
                                Text(
                                    text = "${dashboard.innings2.teamShort}: ${p2?.let { String.format(Locale.US, "%.2f", it.runRateAfterOver) } ?: "—"}",
                                    fontSize = 11.sp,
                                    color = Color(0xFFFDBA74),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (showRrr && p2?.requiredRunRateAfterOver != null) {
                                Text(
                                    text = "RRR: ${String.format(Locale.US, "%.2f", p2.requiredRunRateAfterOver)}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF93C5FD),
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
}

/**
 * 3. Interactive Wicket Timeline
 */
@Composable
fun WicketTimelineCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter
) {
    var selectedInnings by remember(dashboard.matchId, comparisonFilter) {
        mutableIntStateOf(
            when (comparisonFilter) {
                TeamComparisonFilter.INNINGS_2 -> 2
                else -> 1
            }
        )
    }

    val activeSeries = if (selectedInnings == 1) dashboard.innings1 else dashboard.innings2
    var selectedWicketNum by remember(dashboard.matchId, selectedInnings) {
        mutableStateOf(activeSeries.wicketEvents.firstOrNull()?.wicketNumber)
    }
    val selectedEvent = activeSeries.wicketEvents.find { it.wicketNumber == selectedWicketNum }
        ?: activeSeries.wicketEvents.firstOrNull()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("wicket_timeline_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Wicket Timeline",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeSeries.wicketEvents.size} wicket(s) • Tap a marker for dismissal details",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Innings switcher inside card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        listOf(1 to dashboard.innings1.teamShort, 2 to dashboard.innings2.teamShort).forEach { (idx, short) ->
                            val isSel = selectedInnings == idx
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) ScoreSphereEmerald else Color.Transparent,
                                modifier = Modifier
                                    .clickable { selectedInnings = idx }
                                    .testTag("wicket_timeline_inn_$idx")
                            ) {
                                Text(
                                    text = short,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else TextDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeSeries.wicketEvents.isEmpty()) {
                AnalyticsEmptyStateBox(
                    title = if (activeSeries.hasData) "No wickets lost in ${activeSeries.teamName}'s innings." else "No innings deliveries recorded yet.",
                    subtitle = if (activeSeries.hasData) "Wicket markers will appear on this timeline when a dismissal occurs." else "Score deliveries to track the wicket timeline.",
                    testTag = "wicket_timeline_empty_state"
                )
            } else {
                // Interactive horizontal wicket markers strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeSeries.wicketEvents.forEach { wkt ->
                        val isSel = selectedEvent?.wicketNumber == wkt.wicketNumber
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedWicketNum = wkt.wicketNumber }
                                .testTag("wicket_marker_${wkt.wicketNumber}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                1.5.dp,
                                if (isSel) WicketMarkerColor else Color(0xFFE2E8F0)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSel) WicketMarkerColor else Color(0xFFDC2626).copy(alpha = 0.8f),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "W${wkt.wicketNumber}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "${wkt.scoreAtDismissal}/${wkt.wicketNumber}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = wkt.overBallLabel,
                                    fontSize = 9.sp,
                                    color = TextMedium
                                )
                            }
                        }
                    }
                }

                // Selected Wicket Detail Card
                selectedEvent?.let { ev ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wicket_detail_panel"),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, Color(0xFFFECACA))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Wicket #${ev.wicketNumber} • ${ev.dismissedBatterName}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF991B1B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = "${ev.scoreAtDismissal}/${ev.wicketNumber} (${ev.overBallLabel})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB91C1C),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "${ev.wicketType?.label ?: "Dismissed"}: ${ev.dismissalText}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                        }
                    }
                }
            }
        }
    }
}
