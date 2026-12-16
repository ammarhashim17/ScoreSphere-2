package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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

/**
 * 4. Format-Aware Scoring Phase Comparison (Powerplay, Middle, Death)
 */
@Composable
fun ScoringPhaseComparisonCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter
) {
    val showInn1 = comparisonFilter != TeamComparisonFilter.INNINGS_2 && dashboard.innings1.hasData
    val showInn2 = comparisonFilter != TeamComparisonFilter.INNINGS_1 && dashboard.innings2.hasData

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("phase_comparison_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Scoring Phase Comparison",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val boundarySummary = dashboard.phaseBoundaries.joinToString(" • ") { it.labelWithRange }
                    Text(
                        text = "${dashboard.format.label}: $boundarySummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showInn1) ChartLegendItem(color = Team1ChartColor, label = dashboard.innings1.teamShort)
                    if (showInn2) ChartLegendItem(color = Team2ChartColor, label = dashboard.innings2.teamShort)
                }
            }

            if (!showInn1 && !showInn2) {
                AnalyticsEmptyStateBox(
                    title = "No phase data recorded yet.",
                    subtitle = "Scoring phases populate as overs are bowled.",
                    testTag = "phase_comparison_empty_state"
                )
            } else {
                val maxPhaseRuns = maxOf(
                    10,
                    if (showInn1) dashboard.innings1.phaseStats.maxOfOrNull { it.runs } ?: 0 else 0,
                    if (showInn2) dashboard.innings2.phaseStats.maxOfOrNull { it.runs } ?: 0 else 0
                )

                // Grouped Bar Chart across Phases
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dashboard.phaseBoundaries.forEachIndexed { idx, boundary ->
                        val p1 = dashboard.innings1.phaseStats.getOrNull(idx)
                        val p2 = dashboard.innings2.phaseStats.getOrNull(idx)

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Row(
                                modifier = Modifier.height(82.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (showInn1) {
                                    PhaseBarColumn(
                                        runs = p1?.runs ?: 0,
                                        hasStarted = p1?.hasStarted == true,
                                        maxRuns = maxPhaseRuns,
                                        color = Team1ChartColor
                                    )
                                }
                                if (showInn2) {
                                    PhaseBarColumn(
                                        runs = p2?.runs ?: 0,
                                        hasStarted = p2?.hasStarted == true,
                                        maxRuns = maxPhaseRuns,
                                        color = Team2ChartColor
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = boundary.type.shortLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                maxLines = 1
                            )
                            Text(
                                text = "Ov ${boundary.startOver}-${boundary.endOver}",
                                fontSize = 9.sp,
                                color = TextMedium,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Detailed Phase Breakdown Rows
                dashboard.phaseBoundaries.forEachIndexed { idx, boundary ->
                    val p1 = dashboard.innings1.phaseStats.getOrNull(idx)
                    val p2 = dashboard.innings2.phaseStats.getOrNull(idx)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${boundary.type.label} (Overs ${boundary.startOver}-${boundary.endOver})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = TextDark
                            )
                            if (showInn1 && p1 != null) {
                                PhaseMetricRow(
                                    teamShort = dashboard.innings1.teamShort,
                                    accentColor = Team1ChartColor,
                                    stats = p1
                                )
                            }
                            if (showInn2 && p2 != null) {
                                PhaseMetricRow(
                                    teamShort = dashboard.innings2.teamShort,
                                    accentColor = Team2ChartColor,
                                    stats = p2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseBarColumn(
    runs: Int,
    hasStarted: Boolean,
    maxRuns: Int,
    color: Color
) {
    val fraction = if (hasStarted) (runs.toFloat() / maxRuns.toFloat()).coerceIn(0.08f, 1f) else 0.04f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier.fillMaxHeight()
    ) {
        Text(
            text = if (hasStarted) "$runs" else "—",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (hasStarted) TextDark else TextMedium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(fraction * 0.78f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                .background(if (hasStarted) color else Color(0xFFCBD5E1))
        )
    }
}

@Composable
private fun PhaseMetricRow(
    teamShort: String,
    accentColor: Color,
    stats: ScoringPhaseStats
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.widthIn(min = 52.dp).padding(end = 8.dp)
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accentColor))
            Text(teamShort, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentColor, maxLines = 1, softWrap = false)
        }

        if (!stats.hasStarted) {
            Text(
                text = "Phase not started yet",
                fontSize = 10.sp,
                color = TextMedium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            val rrText = stats.runRate?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
            val dotText = stats.dotBallPercent?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: "—"
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("${stats.runs}/${stats.wickets}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1, softWrap = false)
                Text("RR $rrText", fontSize = 10.sp, color = TextMedium, maxLines = 1, softWrap = false)
                Text("${stats.fours}x4 • ${stats.sixes}x6", fontSize = 10.sp, color = TextMedium, maxLines = 1, softWrap = false)
                Text("Dot $dotText", fontSize = 10.sp, color = TextMedium, maxLines = 1, softWrap = false)
            }
        }
    }
}

/**
 * 5. Partnership Comparison Card (Interactive Bar Chart + Detail Card)
 */
@Composable
fun PartnershipAnalyticsCard(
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
    val series = if (selectedInnings == 1) dashboard.innings1 else dashboard.innings2
    var selectedPartnershipNum by remember(dashboard.matchId, selectedInnings) {
        mutableStateOf(series.partnerships.firstOrNull()?.partnershipNumber)
    }
    val focusedPartnership = series.partnerships.find { it.partnershipNumber == selectedPartnershipNum }
        ?: series.partnerships.firstOrNull()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("partnership_analytics_card"),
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
                        text = "Partnership Comparison",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap any partnership bar for full breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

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
                                    .testTag("partnership_inn_$idx")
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

            if (series.partnerships.isEmpty()) {
                AnalyticsEmptyStateBox(
                    title = "No partnerships recorded in ${series.teamName}'s innings yet.",
                    subtitle = "Partnership bars appear once deliveries are scored.",
                    testTag = "partnership_empty_state"
                )
            } else {
                val maxRuns = series.partnerships.maxOfOrNull { it.runs }?.coerceAtLeast(1) ?: 1

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    series.partnerships.forEach { p ->
                        val isSelected = focusedPartnership?.partnershipNumber == p.partnershipNumber
                        val barFraction = (p.runs.toFloat() / maxRuns.toFloat()).coerceIn(0.05f, 1f)
                        val barColor = if (selectedInnings == 1) Team1ChartColor else Team2ChartColor

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPartnershipNum = p.partnershipNumber }
                                .testTag("partnership_bar_${p.partnershipNumber}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ScoreSphereEmerald else Color(0xFFE2E8F0)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val pairText = if (p.batterBName.isNotBlank()) {
                                        "#${p.partnershipNumber} ${p.batterAName} & ${p.batterBName}"
                                    } else {
                                        "#${p.partnershipNumber} ${p.batterAName}"
                                    }
                                    Text(
                                        text = pairText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (p.milestoneLabel != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFFEF3C7)
                                        ) {
                                            Text(
                                                text = p.milestoneLabel,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = "${p.runs}${if (p.isUnbroken) "*" else ""} (${p.balls}b)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = barColor
                                    )
                                }

                                // Horizontal Interactive Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }

                // Focused Partnership Details Panel
                focusedPartnership?.let { fp ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partnership_detail_panel"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0F172A)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Partnership #${fp.partnershipNumber}${if (fp.isUnbroken) " (Unbroken)" else ""}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF86EFAC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                if (fp.durationMinutes != null) {
                                    Text(
                                        text = "Duration: ${fp.durationMinutes} min",
                                        fontSize = 10.sp,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            val batterSplit = if (fp.batterBName.isNotBlank()) {
                                "${fp.batterAName}: ${fp.batterARuns} • ${fp.batterBName}: ${fp.batterBRuns}"
                            } else {
                                "${fp.batterAName}: ${fp.batterARuns}"
                            }
                            Text(
                                text = batterSplit,
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Boundaries: ${fp.fours}x4, ${fp.sixes}x6 • Extras: ${fp.extras}",
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 6. Scoring Distribution Donut & Stacked Breakdown Card
 */
@Composable
fun ScoringDistributionCard(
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
    val series = if (selectedInnings == 1) dashboard.innings1 else dashboard.innings2
    val dist = series.distribution

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("scoring_distribution_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Scoring Distribution",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bat runs separated from extras (no double-counting)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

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
                                    .testTag("distribution_inn_$idx")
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

            if (!dist.hasData) {
                AnalyticsEmptyStateBox(
                    title = "No scoring breakdown available for ${series.teamName}.",
                    subtitle = "Deliveries scored will populate dots, 1s, 2s, 3s, 4s, 6s, and extras.",
                    testTag = "scoring_distribution_empty_state"
                )
            } else {
                // Segments representing total runs (bat run buckets + extras) and delivery counts
                data class DistSegment(
                    val label: String,
                    val countText: String,
                    val runs: Int,
                    val color: Color
                )

                val runSegments = listOf(
                    DistSegment("Singles (1s)", "${dist.singlesCount} balls", dist.singlesRuns, Color(0xFF38BDF8)),
                    DistSegment("Twos (2s)", "${dist.twosCount} balls", dist.twosRuns, Color(0xFF2563EB)),
                    DistSegment("Threes (3s)", "${dist.threesCount} balls", dist.threesRuns, Color(0xFF0284C7)),
                    DistSegment("Fours (4s)", "${dist.foursCount} balls", dist.foursRuns, Color(0xFF10B981)),
                    DistSegment("Sixes (6s)", "${dist.sixesCount} balls", dist.sixesRuns, Color(0xFF8B5CF6)),
                    DistSegment("Extras", "${dist.extrasDeliveriesCount} balls", dist.extrasRuns, Color(0xFFF59E0B))
                ).let { list ->
                    if (dist.otherBatRuns > 0) {
                        list + DistSegment("Other Bat", "overthrows", dist.otherBatRuns, Color(0xFF0D9488))
                    } else list
                }

                // Donut Chart + Central Summary (responsive ring size for compact widths)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isNarrow = maxWidth < 330.dp
                    val donutSize = if (isNarrow) 102.dp else 124.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 10.dp else 14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(donutSize),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                val totalR = dist.totalRuns.coerceAtLeast(0)
                                val strokeW = if (isNarrow) 18f else 22f
                                if (totalR == 0) {
                                    drawArc(
                                        color = Color(0xFF94A3B8),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeW)
                                    )
                                } else {
                                    var startAngle = -90f
                                    runSegments.filter { it.runs > 0 }.forEach { seg ->
                                        val sweep = (seg.runs.toFloat() / totalR.toFloat()) * 360f
                                        drawArc(
                                            color = seg.color,
                                            startAngle = startAngle,
                                            sweepAngle = sweep.coerceAtLeast(2f),
                                            useCenter = false,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                        )
                                        startAngle += sweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${dist.totalRuns}",
                                    fontSize = if (isNarrow) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextDark,
                                    maxLines = 1
                                )
                                Text(
                                    text = "TOTAL RUNS",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMedium,
                                    maxLines = 1
                                )
                            }
                        }

                        // Legend Items Column
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Dot balls row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                ) {
                                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF94A3B8)))
                                    Text(
                                        text = "Dot Balls (0)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("${dist.dotBallsCount} balls", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMedium, maxLines = 1, softWrap = false)
                            }

                            runSegments.forEach { seg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(seg.color))
                                        Text(
                                            text = seg.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${seg.runs}r (${seg.countText.substringBefore(" ")})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Bat Runs vs Extras Reconciliation Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Bat Runs: ${dist.batRuns}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ScoreSphereEmerald,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "Extras: ${dist.extrasRuns} (Wd ${dist.widesRuns}, Nb ${dist.noBallsRuns}, B ${dist.byesRuns}, Lb ${dist.legByesRuns})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD97706),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * 7. Match Momentum Card (Scoring acceleration, wickets, and chase lead changes — zero fake win probabilities)
 */
@Composable
fun MatchMomentumCard(
    dashboard: MatchAnalyticsDashboardState,
    comparisonFilter: TeamComparisonFilter
) {
    val momentumList = dashboard.momentumOvers
    var selectedOver by remember(dashboard.matchId, comparisonFilter) {
        mutableStateOf(momentumList.lastOrNull()?.overNumber)
    }
    val hasChaseDiff = comparisonFilter == TeamComparisonFilter.BOTH &&
        momentumList.any { it.chaseLeadRuns != null }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("match_momentum_card"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Match Momentum",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark
                    )
                    Text(
                        text = if (hasChaseDiff) {
                            "Over-by-over scoring surge, wickets & chase lead swings"
                        } else {
                            "Over-by-over scoring acceleration & wicket impact"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium
                    )
                }
            }

            if (momentumList.isEmpty()) {
                AnalyticsEmptyStateBox(
                    title = "No momentum data available yet.",
                    subtitle = "Momentum bars appear once overs are scored.",
                    testTag = "match_momentum_empty_state"
                )
            } else {
                val maxOverRuns = momentumList.maxOfOrNull {
                    maxOf(it.inn1RunsInOver ?: 0, it.inn2RunsInOver ?: 0)
                }?.coerceAtLeast(6) ?: 6

                val maxAbsLead = momentumList.mapNotNull { it.chaseLeadRuns?.let(::abs) }
                    .maxOrNull()?.coerceAtLeast(5) ?: 5

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (comparisonFilter != TeamComparisonFilter.INNINGS_2 && dashboard.innings1.hasData) {
                        ChartLegendItem(color = Team1ChartColor, label = "${dashboard.innings1.teamShort} Runs/Ov")
                    }
                    if (comparisonFilter != TeamComparisonFilter.INNINGS_1 && dashboard.innings2.hasData) {
                        ChartLegendItem(color = Team2ChartColor, label = "${dashboard.innings2.teamShort} Runs/Ov")
                    }
                    ChartLegendItem(color = WicketMarkerColor, label = "Wicket Over")
                }

                // Interactive Over-by-Over Bars Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(momentumList, dashboard.matchId) {
                                detectTapGestures { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val idx = ((offset.x / w) * momentumList.size)
                                        .toInt()
                                        .coerceIn(0, momentumList.lastIndex)
                                    selectedOver = momentumList[idx].overNumber
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val bottomY = h * 0.90f
                        val plotH = h * 0.78f
                        val count = momentumList.size.coerceAtLeast(1)
                        val groupW = w / count
                        val showBoth = comparisonFilter == TeamComparisonFilter.BOTH &&
                            dashboard.innings1.hasData && dashboard.innings2.hasData

                        // Baseline
                        drawLine(Color(0xFFCBD5E1), Offset(0f, bottomY), Offset(w, bottomY), strokeWidth = 1f)

                        momentumList.forEachIndexed { idx, pt ->
                            val xStart = idx * groupW
                            val isSelected = selectedOver == pt.overNumber
                            if (isSelected) {
                                drawRect(
                                    color = Color(0xFFE2E8F0).copy(alpha = 0.7f),
                                    topLeft = Offset(xStart, 0f),
                                    size = Size(groupW, h)
                                )
                            }

                            if (showBoth) {
                                val barW = (groupW * 0.34f).coerceIn(4f, 18f)
                                val gap = 2f
                                val center = xStart + groupW / 2f

                                pt.inn1RunsInOver?.let { r1 ->
                                    val bh = ((r1.toFloat() / maxOverRuns) * plotH).coerceAtLeast(2f)
                                    drawRoundRect(
                                        color = Team1ChartColor,
                                        topLeft = Offset(center - barW - gap / 2f, bottomY - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                }
                                pt.inn2RunsInOver?.let { r2 ->
                                    val bh = ((r2.toFloat() / maxOverRuns) * plotH).coerceAtLeast(2f)
                                    drawRoundRect(
                                        color = Team2ChartColor,
                                        topLeft = Offset(center + gap / 2f, bottomY - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                }
                            } else {
                                val singleRuns = if (comparisonFilter == TeamComparisonFilter.INNINGS_2 || !dashboard.innings1.hasData) {
                                    pt.inn2RunsInOver
                                } else {
                                    pt.inn1RunsInOver
                                }
                                val singleColor = if (comparisonFilter == TeamComparisonFilter.INNINGS_2 || !dashboard.innings1.hasData) {
                                    Team2ChartColor
                                } else {
                                    Team1ChartColor
                                }
                                singleRuns?.let { r ->
                                    val barW = (groupW * 0.52f).coerceIn(5f, 24f)
                                    val bh = ((r.toFloat() / maxOverRuns) * plotH).coerceAtLeast(2f)
                                    drawRoundRect(
                                        color = singleColor,
                                        topLeft = Offset(xStart + (groupW - barW) / 2f, bottomY - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }

                            // Wicket marker dot above over column
                            val hasWicketInView = when (comparisonFilter) {
                                TeamComparisonFilter.INNINGS_1 -> pt.inn1WicketsInOver > 0
                                TeamComparisonFilter.INNINGS_2 -> pt.inn2WicketsInOver > 0
                                TeamComparisonFilter.BOTH -> pt.inn1WicketsInOver > 0 || pt.inn2WicketsInOver > 0
                            }
                            if (hasWicketInView) {
                                drawCircle(
                                    color = WicketMarkerColor,
                                    radius = 4.5f,
                                    center = Offset(xStart + groupW / 2f, 8f)
                                )
                            }
                        }
                    }
                }

                // Chase Lead Comparison Strip (when both innings have reached matching overs)
                if (hasChaseDiff) {
                    Text(
                        text = "Chase Lead Comparison (${dashboard.innings2.teamShort} vs ${dashboard.innings1.teamShort} at same over)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMedium
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val midY = h / 2f
                            val halfH = h * 0.42f
                            val count = momentumList.size.coerceAtLeast(1)
                            val groupW = w / count

                            drawLine(Color(0xFF94A3B8), Offset(0f, midY), Offset(w, midY), strokeWidth = 1f)

                            momentumList.forEachIndexed { idx, pt ->
                                val lead = pt.chaseLeadRuns ?: return@forEachIndexed
                                val barW = (groupW * 0.5f).coerceIn(4f, 18f)
                                val x = idx * groupW + (groupW - barW) / 2f
                                val barH = ((abs(lead).toFloat() / maxAbsLead) * halfH).coerceAtLeast(2f)
                                val isChasingAhead = lead >= 0
                                drawRoundRect(
                                    color = if (isChasingAhead) Team2ChartColor else Team1ChartColor,
                                    topLeft = Offset(x, if (isChasingAhead) midY - barH else midY),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }
                    }
                }

                // Focused Over Detail
                val focusedPoint = momentumList.find { it.overNumber == selectedOver } ?: momentumList.lastOrNull()
                AnimatedVisibility(visible = focusedPoint != null) {
                    focusedPoint?.let { pt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("momentum_tooltip"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0F172A)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Over ${pt.overNumber} Momentum",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF86EFAC),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    pt.chaseLeadRuns?.let { lead ->
                                        val leadDesc = when {
                                            lead > 0 -> "${dashboard.innings2.teamShort} +$lead ahead"
                                            lead < 0 -> "${dashboard.innings1.teamShort} +${abs(lead)} ahead"
                                            else -> "Scores level at Ov ${pt.overNumber}"
                                        }
                                        Text(leadDesc, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFDBA74), maxLines = 1, softWrap = false)
                                    }
                                }
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (pt.inn1RunsInOver != null && comparisonFilter != TeamComparisonFilter.INNINGS_2) {
                                        val rr = pt.inn1OverRunRate?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
                                        Text(
                                            text = "${dashboard.innings1.teamShort}: ${pt.inn1RunsInOver}r, ${pt.inn1WicketsInOver}w (RR $rr)",
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    if (pt.inn2RunsInOver != null && comparisonFilter != TeamComparisonFilter.INNINGS_1) {
                                        val rr = pt.inn2OverRunRate?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
                                        Text(
                                            text = "${dashboard.innings2.teamShort}: ${pt.inn2RunsInOver}r, ${pt.inn2WicketsInOver}w (RR $rr)",
                                            fontSize = 10.sp,
                                            color = Color(0xFFFDBA74),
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
    }
}
