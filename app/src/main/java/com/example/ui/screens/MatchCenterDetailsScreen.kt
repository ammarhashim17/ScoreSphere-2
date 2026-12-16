package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.AnalyticsControlsHeaderCard
import com.example.ui.components.CricketPitchMapView
import com.example.ui.components.CricketWagonWheelView
import com.example.ui.components.GraphicScorecardShareDialog
import com.example.ui.components.MatchMomentumCard
import com.example.ui.components.ModernWormProgressionCard
import com.example.ui.components.PartnershipAnalyticsCard
import com.example.ui.components.RunRateComparisonCard
import com.example.ui.components.ScoringDistributionCard
import com.example.ui.components.ScoringPhaseComparisonCard
import com.example.ui.components.WicketTimelineCard
import com.example.ui.theme.*

@Composable
fun MatchCenterDetailsScreen(
    match: CricketMatch,
    battingScorecardInn1: List<BatterScorecardItem>,
    bowlingScorecardInn1: List<BowlerScorecardItem>,
    fowInn1: List<FallOfWicket>,
    battingScorecardInn2: List<BatterScorecardItem>,
    bowlingScorecardInn2: List<BowlerScorecardItem>,
    fowInn2: List<FallOfWicket>,
    deliveriesInn1: List<Delivery>,
    deliveriesInn2: List<Delivery>,
    playerNames: Map<String, String> = emptyMap(),
    isLoadingAnalytics: Boolean = false,
    onBack: () -> Unit,
    onNavigateToScoring: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Scorecard") } // "Scorecard", "Wagon Wheel", "Commentary", "Worm & Stats"
    var selectedInningsIndex by remember { mutableStateOf(1) }
    var comparisonFilter by remember { mutableStateOf(TeamComparisonFilter.BOTH) }
    var showShareGraphicDialog by remember { mutableStateOf(false) }

    val resolvedPlayerNames = remember(
        playerNames,
        battingScorecardInn1,
        bowlingScorecardInn1,
        battingScorecardInn2,
        bowlingScorecardInn2
    ) {
        buildMap {
            battingScorecardInn1.forEach { if (it.playerId.isNotBlank() && it.name.isNotBlank()) put(it.playerId, it.name) }
            bowlingScorecardInn1.forEach { if (it.playerId.isNotBlank() && it.name.isNotBlank()) put(it.playerId, it.name) }
            battingScorecardInn2.forEach { if (it.playerId.isNotBlank() && it.name.isNotBlank()) put(it.playerId, it.name) }
            bowlingScorecardInn2.forEach { if (it.playerId.isNotBlank() && it.name.isNotBlank()) put(it.playerId, it.name) }
            putAll(playerNames)
        }
    }

    val analyticsDashboard = remember(match, deliveriesInn1, deliveriesInn2, resolvedPlayerNames) {
        computeMatchAnalyticsDashboard(
            match = match,
            deliveriesInn1 = deliveriesInn1,
            deliveriesInn2 = deliveriesInn2,
            playerNameLookup = { id -> resolvedPlayerNames[id] ?: "" }
        )
    }

    val inn1BatTeamId = match.innings1.battingTeamId
    val inn1IsTeamA = inn1BatTeamId.isBlank() || inn1BatTeamId == match.teamAId
    val inn1TeamName = if (inn1IsTeamA) match.teamAName else match.teamBName
    val inn1TeamShort = if (inn1IsTeamA) (match.teamAShort.ifBlank { match.teamAName.take(3).uppercase() }) else (match.teamBShort.ifBlank { match.teamBName.take(3).uppercase() })

    val inn2TeamName = if (inn1IsTeamA) match.teamBName else match.teamAName
    val inn2TeamShort = if (inn1IsTeamA) (match.teamBShort.ifBlank { match.teamBName.take(3).uppercase() }) else (match.teamAShort.ifBlank { match.teamAName.take(3).uppercase() })

    val activeBatting = if (selectedInningsIndex == 1) battingScorecardInn1 else battingScorecardInn2
    val activeBowling = if (selectedInningsIndex == 1) bowlingScorecardInn1 else bowlingScorecardInn2
    val activeFow = if (selectedInningsIndex == 1) fowInn1 else fowInn2
    val activeDeliveries = if (selectedInningsIndex == 1) deliveriesInn1 else deliveriesInn2
    val activeInnings = if (selectedInningsIndex == 1) match.innings1 else match.innings2
    val activeBatTeam = if (selectedInningsIndex == 1) inn1TeamName else inn2TeamName
    val activeBatShort = if (selectedInningsIndex == 1) inn1TeamShort else inn2TeamShort
    val activeBowlTeam = if (selectedInningsIndex == 1) inn2TeamName else inn1TeamName

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, SportCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("scorecard_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextDark
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Match Scorecard",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = TextDark,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "SCORESPHERE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 9.sp
                                ),
                                color = TextMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val badgeBg = when (match.status) {
                            MatchStatus.LIVE -> StatusLiveBg
                            MatchStatus.INNINGS_BREAK -> Color(0xFFFEF3C7)
                            MatchStatus.COMPLETED -> Color(0xFFDCFCE7)
                            MatchStatus.UPCOMING -> Color(0xFFF1F5F9)
                        }
                        val badgeBorder = when (match.status) {
                            MatchStatus.LIVE -> Color(0xFFFED7AA)
                            MatchStatus.INNINGS_BREAK -> Color(0xFFFDE68A)
                            MatchStatus.COMPLETED -> Color(0xFF86EFAC)
                            MatchStatus.UPCOMING -> SportCardBorder
                        }
                        val badgeDot = when (match.status) {
                            MatchStatus.LIVE -> StatusLiveDot
                            MatchStatus.INNINGS_BREAK -> Color(0xFFD97706)
                            MatchStatus.COMPLETED -> ScoreSphereEmerald
                            MatchStatus.UPCOMING -> Color(0xFF64748B)
                        }
                        val badgeLabel = when (match.status) {
                            MatchStatus.LIVE -> "LIVE MATCH"
                            MatchStatus.INNINGS_BREAK -> "INNINGS BREAK"
                            MatchStatus.COMPLETED -> "COMPLETED"
                            MatchStatus.UPCOMING -> "UPCOMING"
                        }
                        val badgeTextColor = when (match.status) {
                            MatchStatus.LIVE -> StatusLiveText
                            MatchStatus.INNINGS_BREAK -> Color(0xFFB45309)
                            MatchStatus.COMPLETED -> Color(0xFF065F46)
                            MatchStatus.UPCOMING -> TextDark
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .scale(if (match.status == MatchStatus.LIVE) pulseScale else 1f)
                                        .clip(CircleShape)
                                        .background(badgeDot)
                                )
                                Text(
                                    text = badgeLabel,
                                    color = badgeTextColor,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        IconButton(
                            onClick = { showShareGraphicDialog = true },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0))
                                .border(1.2.dp, ScoreSphereEmerald, CircleShape)
                                .testTag("scorecard_share_icon_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Graphic Scorecard",
                                tint = ScoreSphereEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            // Full Width Export PDF / Share Scorecard Button (Matching Screenshot 3)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, SportCardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = { showShareGraphicDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("export_share_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScoreSphereEmerald,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Share Graphic Scorecard & Stats",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        containerColor = SportCanvasBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. EMERALD RESULT BANNER (Matching Screenshot 3)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0D4E38), Color(0xFF083626))
                            )
                        )
                        .padding(16.dp)
                        .testTag("result_banner")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tourHeader = listOfNotNull(
                                match.tournamentName.takeIf { it.isNotBlank() }?.uppercase(),
                                match.displayDate
                            ).joinToString(" • ")
                            Text(
                                text = tourHeader.ifBlank { match.displayDate },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = Color(0xFFA7F3D0),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x33FFFFFF)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFBBF24))
                                    )
                                    val bannerStatus = when (match.status) {
                                        MatchStatus.COMPLETED -> "MATCH COMPLETED"
                                        MatchStatus.INNINGS_BREAK -> "INNINGS BREAK"
                                        MatchStatus.LIVE -> "IN PROGRESS"
                                        MatchStatus.UPCOMING -> "UPCOMING"
                                    }
                                    Text(
                                        text = bannerStatus,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Trophy + Win / Tie Result
                        val resultSummary = match.computeMatchResultSummary()
                        if (match.status == MatchStatus.COMPLETED) {
                            if (!resultSummary.isTied && resultSummary.winnerTeamName != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "CONGRATULATIONS!",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = Color(0xFFFDE047)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("🏆", fontSize = 22.sp)
                                        Text(
                                            text = resultSummary.fullDescription,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "MATCH TIED",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Both teams scored the same number of runs.",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🏆", fontSize = 20.sp)
                                Text(
                                    text = match.resultText,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        // Venue subtext
                        val venueDateSubtext = listOfNotNull(
                            match.venue.takeIf { it.isNotBlank() },
                            match.displayDate
                        ).joinToString(" • ")
                        Text(
                            text = venueDateSubtext.ifBlank { match.displayDate },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA7F3D0)
                        )

                        // DLS Result Banner if applied
                        if (match.isDlsApplied) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x333B82F6),
                                border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("🌧️", fontSize = 16.sp)
                                    Column {
                                        Text(
                                            text = "DLS METHOD: Revised Target ${match.dlsRevisedTarget} in ${match.dlsRevisedOvers} overs",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                        if (match.dlsNotes.isNotBlank()) {
                                            Text(
                                                text = match.dlsNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFDBEAFE)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Two team score mini-cards side by side inside banner
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Innings 1 Team Card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x22FFFFFF),
                                border = BorderStroke(1.dp, Color(0x33FFFFFF))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF86EFAC)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = inn1TeamShort.take(3),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = Color(0xFF14532D)
                                            )
                                        }
                                        Text(
                                            text = inn1TeamName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    val t1Runs = match.innings1.totalRuns
                                    val t1Wickets = match.innings1.totalWickets
                                    val t1Balls = match.innings1.totalBalls
                                    val t1Overs = match.innings1.oversString
                                    val t1RR = if (t1Balls > 0) String.format(java.util.Locale.US, "%.2f", (t1Runs * 6.0) / t1Balls) else "0.00"

                                    Text(
                                        text = "$t1Runs/$t1Wickets",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "$t1Overs ov • RR $t1RR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Innings 2 Team Card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x22FFFFFF),
                                border = BorderStroke(1.dp, Color(0x33FFFFFF))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFBFDBFE)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = inn2TeamShort.take(3),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = Color(0xFF1E3A8A)
                                            )
                                        }
                                        Text(
                                            text = inn2TeamName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    val t2Runs = match.innings2.totalRuns
                                    val t2Wickets = match.innings2.totalWickets
                                    val t2Balls = match.innings2.totalBalls
                                    val t2Overs = match.innings2.oversString
                                    val t2RR = if (t2Balls > 0) String.format(java.util.Locale.US, "%.2f", (t2Runs * 6.0) / t2Balls) else "0.00"

                                    Text(
                                        text = "$t2Runs/$t2Wickets",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "$t2Overs ov • RR $t2RR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. TABS ROW: [Scorecard] [Wagon Wheel] [Commentary] [Worm & Stats]
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val tabMinWidth = ((maxWidth - 18.dp) / 4f).coerceAtLeast(86.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Scorecard", "Wagon Wheel", "Commentary", "Worm & Stats").forEach { tab ->
                                val isSelected = selectedTab == tab
                                Surface(
                                    modifier = Modifier
                                        .widthIn(min = tabMinWidth)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedTab = tab },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shadowElevation = if (isSelected) 2.dp else 0.dp
                                ) {
                                    Text(
                                        text = tab,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) TextDark else TextMedium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. ACTIVE INNINGS SELECTOR PILL
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedInningsIndex = if (selectedInningsIndex == 1) 2 else 1
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SportCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ScoreSphereEmerald)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ACTIVE INNINGS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = TextMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                val innName = if (selectedInningsIndex == 1) {
                                    "Innings 1: $inn1TeamName (${match.innings1.totalRuns}/${match.innings1.totalWickets}, ${match.innings1.oversString} ov)"
                                } else {
                                    "Innings 2: $inn2TeamName (${match.innings2.totalRuns}/${match.innings2.totalWickets}, ${match.innings2.oversString} ov)"
                                }
                                Text(
                                    text = innName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Switch Innings",
                                tint = TextDark
                            )
                        }
                    }
                }
            }

            // 3.5 WAGON WHEEL & PITCH MAP SECTION
            if (selectedTab == "Wagon Wheel") {
                item {
                    MatchWagonWheelSection(
                        deliveries = activeDeliveries,
                        battingScorecard = activeBatting,
                        inningsTotalRuns = activeInnings.totalRuns
                    )
                }
            }

            // 4. BATTING SCORECARD CARD (Matching Screenshot 3)
            if (selectedTab == "Scorecard") {
                item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(16.dp))
                        .testTag("batting_scorecard_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SportCardBorder)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        val metrics = computeResponsiveMetrics(maxWidth.value)
                        val statColWidth = metrics.statColumnWidthDp.dp
                        val srColWidth = metrics.statWideColumnWidthDp.dp
                        val statGap = metrics.statColumnGapDp.dp

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Header: icon "Batting Scorecard" + pill "1ST INNINGS"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsCricket,
                                        contentDescription = null,
                                        tint = ScoreSphereEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Batting Scorecard",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ScoreSphereEmeraldMint
                                ) {
                                    Text(
                                        text = if (selectedInningsIndex == 1) "1ST INNINGS ($inn1TeamShort)" else "2ND INNINGS ($inn2TeamShort)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreSphereEmeraldMintText,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Table Columns: BATTER  |  R  B  4S  6S  SR
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BATTER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    softWrap = false
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(statGap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("R", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("B", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("4S", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("6S", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("SR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(srColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                }
                            }

                            val batters = activeBatting

                            if (batters.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No batting records yet for this innings",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMedium
                                    )
                                }
                            } else {
                                batters.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (item.isNotOut) Modifier.border(BorderStroke(0.dp, Color.Transparent)) else Modifier
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp)
                                        ) {
                                            if (item.isNotOut) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .height(28.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(ScoreSphereEmerald)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = TextDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.displayDismissal,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(statGap),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${item.runs}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextDark, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${item.balls}", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${item.fours}", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${item.sixes}", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text(String.format(java.util.Locale.US, "%.1f", item.strikeRate), style = MaterialTheme.typography.bodyMedium, color = TextDark, modifier = Modifier.width(srColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = SportCardBorder)

                            // Extras Row (Authoritatively derived from activeInnings)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Extras",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextDark,
                                    modifier = Modifier.padding(end = 8.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                val extrasBreakdown = "${activeInnings.totalExtras} (w ${activeInnings.wides}, nb ${activeInnings.noBalls}, b ${activeInnings.byes}, lb ${activeInnings.legByes})"
                                Text(
                                    text = extrasBreakdown,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMedium,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Total Innings Row (Authoritatively derived)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "Total Innings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    val rrFormatted = String.format(java.util.Locale.US, "%.2f", activeInnings.currentRunRate)
                                    Text(
                                        text = "${activeInnings.oversString} Overs • RR $rrFormatted",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "${activeInnings.totalRuns}/${activeInnings.wickets}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                    color = TextDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 5. FALL OF WICKETS (Authoritatively derived from activeFow)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FALL OF WICKETS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = TextMedium
                        )
                        Text(
                            text = "${activeFow.size} wickets down",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMedium
                        )
                    }

                    if (activeFow.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SportCardBorder)
                        ) {
                            Text(
                                text = "No wickets fell in this innings",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(activeFow.size) { idx ->
                                val fow = activeFow[idx]
                                FowCard(score = "${fow.score}-${fow.wicketNumber}", batter = fow.batterName, over = fow.oversString)
                            }
                        }
                    }
                }
            }
            }

            // 6. MODERN WORM & STATS ANALYTICS DASHBOARD
            if (selectedTab == "Worm & Stats") {
                item {
                    AnalyticsControlsHeaderCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter,
                        onComparisonFilterChange = { comparisonFilter = it },
                        isLoading = isLoadingAnalytics
                    )
                }
                item {
                    ModernWormProgressionCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    RunRateComparisonCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    WicketTimelineCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    ScoringPhaseComparisonCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    PartnershipAnalyticsCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    ScoringDistributionCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
                item {
                    MatchMomentumCard(
                        dashboard = analyticsDashboard,
                        comparisonFilter = comparisonFilter
                    )
                }
            }

            // 7. BOWLING FIGURES CARD (Matching Screenshot 3)
            if (selectedTab == "Scorecard") {
                item {
                    Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(16.dp))
                        .testTag("bowling_figures_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SportCardBorder)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        val metrics = computeResponsiveMetrics(maxWidth.value)
                        val isCompactTier = metrics.tier == WidthTier.ULTRA_COMPACT || metrics.tier == WidthTier.COMPACT
                        val overColWidth = if (metrics.tier == WidthTier.ULTRA_COMPACT) 22.dp else if (isCompactTier) 24.dp else 28.dp
                        val smallColWidth = metrics.statColumnWidthDp.dp
                        val econColWidth = metrics.statWideColumnWidthDp.dp
                        val statGap = metrics.statColumnGapDp.dp

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsBaseball,
                                        contentDescription = null,
                                        tint = ScoreSphereEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bowling Figures",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${activeBowlTeam.uppercase()} ATTACK",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            color = TextMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Table Columns: BOWLER  |  O  M  R  W  ECON
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BOWLER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    softWrap = false
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(statGap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("O", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(overColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("M", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("R", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("W", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                    Text("ECON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMedium, modifier = Modifier.width(econColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                }
                            }

                            val bowlers = activeBowling

                            if (bowlers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No bowling figures recorded yet for this innings",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMedium
                                    )
                                }
                            } else {
                                bowlers.forEach { b ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp)
                                        ) {
                                            Text(
                                                text = b.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = TextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = b.bowlingStyle.ifBlank { "Right-arm seam" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(statGap),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(b.oversString, style = MaterialTheme.typography.bodyMedium, color = TextDark, modifier = Modifier.width(overColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${b.maidens}", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${b.runsConceded}", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text("${b.wicketsTaken}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextDark, modifier = Modifier.width(smallColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                            Text(String.format(java.util.Locale.US, "%.2f", b.economyRate), style = MaterialTheme.typography.bodyMedium, color = TextDark, modifier = Modifier.width(econColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. PLAYER OF THE MATCH CARD (Authoritatively derived from participants)
            item {
                data class MvpCandidate(
                    val playerId: String,
                    val name: String,
                    val teamName: String,
                    val runs: Int,
                    val balls: Int,
                    val fours: Int,
                    val sixes: Int,
                    val wicketsTaken: Int,
                    val runsConceded: Int,
                    val oversString: String,
                    val impactPoints: Double
                )

                val candidateMap = mutableMapOf<String, MvpCandidate>()

                (battingScorecardInn1 + battingScorecardInn2).forEach { b ->
                    if (b.balls > 0 || b.runs > 0) {
                        val pts = (b.runs * 1.0) + (b.fours * 1.0) + (b.sixes * 2.0)
                        val tName = if (b.playerId in battingScorecardInn1.map { it.playerId }) inn1TeamName else inn2TeamName
                        candidateMap[b.playerId] = MvpCandidate(
                            playerId = b.playerId,
                            name = b.name,
                            teamName = tName,
                            runs = b.runs,
                            balls = b.balls,
                            fours = b.fours,
                            sixes = b.sixes,
                            wicketsTaken = 0,
                            runsConceded = 0,
                            oversString = "0.0",
                            impactPoints = pts
                        )
                    }
                }

                (bowlingScorecardInn1 + bowlingScorecardInn2).forEach { bw ->
                    if (bw.legalBallsBowled > 0) {
                        val bowlPts = (bw.wicketsTaken * 25.0) - (bw.runsConceded * 0.5)
                        val tName = if (bw.playerId in bowlingScorecardInn1.map { it.playerId }) inn2TeamName else inn1TeamName
                        val existing = candidateMap[bw.playerId]
                        if (existing != null) {
                            candidateMap[bw.playerId] = existing.copy(
                                wicketsTaken = bw.wicketsTaken,
                                runsConceded = bw.runsConceded,
                                oversString = bw.oversString,
                                impactPoints = existing.impactPoints + bowlPts
                            )
                        } else {
                            candidateMap[bw.playerId] = MvpCandidate(
                                playerId = bw.playerId,
                                name = bw.name,
                                teamName = tName,
                                runs = 0,
                                balls = 0,
                                fours = 0,
                                sixes = 0,
                                wicketsTaken = bw.wicketsTaken,
                                runsConceded = bw.runsConceded,
                                oversString = bw.oversString,
                                impactPoints = bowlPts
                            )
                        }
                    }
                }

                val topPlayer = candidateMap.values.maxByOrNull { it.impactPoints }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(16.dp))
                        .testTag("player_of_match_card"),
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
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = "★ PLAYER OF THE MATCH",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFB45309),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            val ratingText = if (topPlayer != null && (topPlayer.runs > 0 || topPlayer.wicketsTaken > 0)) {
                                val rating = (7.2 + (topPlayer.impactPoints / 25.0)).coerceIn(7.0, 9.8)
                                "Match Rating ${String.format(java.util.Locale.US, "%.1f", rating)}"
                            } else {
                                "Status: Pending"
                            }

                            Text(
                                text = ratingText,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = TextDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = ScoreSphereEmerald,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                if (topPlayer != null && (topPlayer.runs > 0 || topPlayer.wicketsTaken > 0)) {
                                    Text(
                                        text = topPlayer.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statLine = when {
                                        topPlayer.runs > 0 && topPlayer.wicketsTaken > 0 ->
                                            "${topPlayer.runs} (${topPlayer.balls}b) & ${topPlayer.wicketsTaken}/${topPlayer.runsConceded} (${topPlayer.oversString} ov)"
                                        topPlayer.runs > 0 ->
                                            "${topPlayer.runs} runs (${topPlayer.balls}b, ${topPlayer.fours}x4, ${topPlayer.sixes}x6)"
                                        else ->
                                            "${topPlayer.wicketsTaken}/${topPlayer.runsConceded} (${topPlayer.oversString} ov)"
                                    }
                                    Text(
                                        text = statLine,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ScoreSphereEmerald
                                    )
                                    Text(
                                        text = "Top performer for ${topPlayer.teamName} with decisive contribution to match records.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 2
                                    )
                                } else {
                                    Text(
                                        text = "Unassigned",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark
                                    )
                                    Text(
                                        text = "Awaiting decisive performances",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextMedium
                                    )
                                    Text(
                                        text = "Player of the Match is calculated exclusively from official match delivery statistics.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            // 9. COMMENTARY SECTION
            if (selectedTab == "Commentary") {
                item {
                    MatchCommentarySection(
                        deliveries = activeDeliveries,
                        battingScorecard = activeBatting,
                        bowlingScorecard = activeBowling
                    )
                }
            }
        }
    }

    if (showShareGraphicDialog) {
        GraphicScorecardShareDialog(
            match = match,
            battingScorecardInn1 = battingScorecardInn1,
            bowlingScorecardInn1 = bowlingScorecardInn1,
            battingScorecardInn2 = battingScorecardInn2,
            bowlingScorecardInn2 = bowlingScorecardInn2,
            onDismiss = { showShareGraphicDialog = false }
        )
    }
}

@Composable
fun FowCard(score: String, batter: String, over: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = score,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFFB91C1C)
            )
            Text(
                text = "$batter • $over",
                fontSize = 11.sp,
                color = TextMedium
            )
        }
    }
}

@Composable
fun MatchCommentarySection(
    deliveries: List<Delivery>,
    battingScorecard: List<BatterScorecardItem> = emptyList(),
    bowlingScorecard: List<BowlerScorecardItem> = emptyList()
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("match_commentary_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = ScoreSphereEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ball-by-Ball Commentary",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Text(
                        text = "${deliveries.size} Balls Logged",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (deliveries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No deliveries recorded in this innings yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMedium
                    )
                }
            } else {
                // Show latest balls first
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    deliveries.reversed().forEach { delivery ->
                        val striker = battingScorecard.find { it.playerId == delivery.strikerId }?.name ?: "Striker"
                        val bowler = bowlingScorecard.find { it.playerId == delivery.bowlerId }?.name ?: "Bowler"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, SportCardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Over ball tag (e.g. 14.3)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFE2E8F0),
                                    modifier = Modifier.width(42.dp)
                                ) {
                                    Text(
                                        text = "${delivery.overNumber}.${delivery.ballInOver}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TextDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 3.dp)
                                    )
                                }

                                // Outcome Pill Badge
                                val badgeColor = when {
                                    delivery.isWicket -> Color(0xFFDC2626)
                                    delivery.runsOffBat == 6 -> Color(0xFF7C3AED)
                                    delivery.runsOffBat == 4 -> Color(0xFF059669)
                                    delivery.extraType != ExtraType.NONE -> Color(0xFFD97706)
                                    delivery.runsOffBat == 0 -> Color(0xFF94A3B8)
                                    else -> Color(0xFF2563EB)
                                }
                                val badgeText = when {
                                    delivery.isWicket -> "W"
                                    delivery.extraType == ExtraType.WIDE -> "Wd${if (delivery.extraRuns > 1) "+${delivery.extraRuns - 1}" else ""}"
                                    delivery.extraType == ExtraType.NO_BALL -> "Nb${if (delivery.extraRuns > 1) "+${delivery.extraRuns - 1}" else ""}"
                                    delivery.extraType == ExtraType.BYE -> "B${delivery.extraRuns}"
                                    delivery.extraType == ExtraType.LEG_BYE -> "Lb${delivery.extraRuns}"
                                    delivery.runsOffBat == 0 -> "•"
                                    else -> "${delivery.runsOffBat}"
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = badgeColor,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badgeText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }

                                // Ball text / description
                                Column(modifier = Modifier.weight(1f)) {
                                    val desc = when {
                                        delivery.isWicket -> "OUT! ${delivery.wicketType?.label ?: "Wicket"} - $bowler strikes!"
                                        delivery.runsOffBat == 6 -> "SIX! Smacked over the ropes! (${delivery.runsOffBat} runs)"
                                        delivery.runsOffBat == 4 -> "FOUR! Driven crisply to the fence! (4 runs)"
                                        delivery.extraType == ExtraType.WIDE -> "Wide ball conceded by $bowler"
                                        delivery.extraType == ExtraType.NO_BALL -> "No Ball! Free hit coming up!"
                                        delivery.runsOffBat == 0 -> "$bowler bowls a dot to $striker"
                                        else -> "${delivery.runsOffBat} run(s) taken by $striker"
                                    }
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextDark
                                    )
                                    Text(
                                        text = "$bowler to $striker",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMedium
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

@Composable
fun MatchWagonWheelSection(
    deliveries: List<Delivery>,
    battingScorecard: List<BatterScorecardItem>,
    inningsTotalRuns: Int = deliveries.sumOf { it.totalRunsThisBall }
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var selectedViewMode by remember { mutableStateOf("WHEEL") }

    val wagonSummary = remember(deliveries, selectedFilter, inningsTotalRuns) {
        computeWagonWheelSummary(
            inningsDeliveries = deliveries,
            filterKey = selectedFilter,
            inningsTotalRuns = inningsTotalRuns
        )
    }

    val pitchSummary = remember(deliveries, selectedFilter) {
        computePitchMapSummary(
            inningsDeliveries = deliveries,
            filterKey = selectedFilter
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .testTag("wagon_wheel_section_card"),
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
            // Header: Title + Toggle (Wheel vs Pitch)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsCricket,
                        contentDescription = null,
                        tint = ScoreSphereEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (selectedViewMode == "WHEEL") "360° Wagon Wheel" else "22-Yard Pitch Map",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedViewMode == "WHEEL") ScoreSphereEmerald else Color.Transparent,
                            modifier = Modifier
                                .clickable { selectedViewMode = "WHEEL" }
                                .testTag("telemetry_mode_wheel_btn")
                        ) {
                            Text(
                                text = "Wheel",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedViewMode == "WHEEL") Color.White else TextDark,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedViewMode == "PITCH") ScoreSphereEmerald else Color.Transparent,
                            modifier = Modifier
                                .clickable { selectedViewMode = "PITCH" }
                                .testTag("telemetry_mode_pitch_btn")
                        ) {
                            Text(
                                text = "Pitch",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedViewMode == "PITCH") Color.White else TextDark,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Shot Type Filters Row: [All] [4s] [6s] [1-3] [Dots] [Wickets]
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val filterList = listOf(
                    "ALL" to "All",
                    "4S" to "4s (Fours)",
                    "6S" to "6s (Sixes)",
                    "1-3" to "Singles/2s",
                    "DOTS" to "Dots",
                    "WICKETS" to "Wickets"
                )
                items(filterList) { (key, label) ->
                    val isSel = selectedFilter == key
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, if (isSel) Color(0xFF0F172A) else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .clickable { selectedFilter = key }
                            .testTag("telemetry_filter_${key.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) Color.White else TextDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (selectedViewMode == "WHEEL") {
                if (!wagonSummary.hasAnyShotData) {
                    // Empty Wagon Wheel canvas (0 plotted shots) + clear empty state
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CricketWagonWheelView(
                            modifier = Modifier.size(240.dp),
                            deliveries = emptyList(),
                            isInteractive = false
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wagon_wheel_empty_state"),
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
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "No shot data available.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextDark
                                )
                                Text(
                                    text = "Shot locations have not been recorded for this innings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMedium
                                )
                            }
                        }
                    }
                } else {
                    // Coverage breakdown clearly distinguishing total innings runs vs mapped telemetry
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wagon_wheel_coverage_summary"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "INNINGS TOTAL",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMedium
                                )
                                Text(
                                    text = "${wagonSummary.totalInningsRuns} runs",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextDark
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "MAPPED SHOT RUNS",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMedium
                                )
                                Text(
                                    text = "${wagonSummary.totalMappedRuns} runs",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ScoreSphereEmerald
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "MAPPED BALLS",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMedium
                                )
                                Text(
                                    text = "${wagonSummary.totalMappedDeliveries}/${wagonSummary.totalInningsDeliveries}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextDark
                                )
                            }
                        }
                    }

                    // Directional Split Bar (only when filtered mapped runs > 0)
                    if (wagonSummary.offSideRuns + wagonSummary.legSideRuns > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wagon_wheel_side_split"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Off Side: ${wagonSummary.offSideRuns} runs (${wagonSummary.offSidePercent}%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7)
                                )
                                Text(
                                    text = "Leg Side: ${wagonSummary.legSideRuns} runs (${wagonSummary.legSidePercent}%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                            }
                            Text(
                                text = "Percentages reflect ${wagonSummary.filteredDeliveries.size} mapped deliveries (${wagonSummary.filteredMappedRuns} runs).",
                                fontSize = 10.sp,
                                color = TextMedium
                            )
                        }
                    }

                    // 360 Wagon Wheel Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CricketWagonWheelView(
                            modifier = Modifier.size(260.dp),
                            deliveries = wagonSummary.filteredDeliveries,
                            isInteractive = false
                        )
                    }

                    if (!wagonSummary.hasFilteredShotData) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wagon_wheel_filter_empty_state"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "No recorded shots match this filter.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = "${wagonSummary.totalMappedDeliveries} shot(s) recorded in this innings; try another filter.",
                                    fontSize = 11.sp,
                                    color = TextMedium
                                )
                            }
                        }
                    } else {
                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF34D399)))
                                Text("4s", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFC084FC)))
                                Text("6s", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                                Text("1s/2s", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                                Text("Wicket", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                        }
                    }
                }
            } else {
                // Pitch Map (strictly validated pitchLength + pitchLine deliveries)
                if (pitchSummary.hasAnyPitchData) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pitch_map_coverage_summary"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recorded Pitch Telemetry",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMedium
                            )
                            Text(
                                text = "${pitchSummary.totalMappedDeliveries}/${pitchSummary.totalInningsDeliveries} balls",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = TextDark
                            )
                        }
                    }
                }

                CricketPitchMapView(
                    modifier = Modifier.fillMaxWidth(),
                    isInteractive = false,
                    deliveries = pitchSummary.filteredDeliveries,
                    emptyTitle = if (pitchSummary.hasAnyPitchData) {
                        "No recorded pitch data matches this filter."
                    } else {
                        "No pitch map data recorded."
                    },
                    emptySubtitle = if (pitchSummary.hasAnyPitchData) {
                        "${pitchSummary.totalMappedDeliveries} ball(s) have pitch telemetry in this innings; try another filter."
                    } else {
                        "Bowling length and line data have not been recorded for this innings."
                    }
                )
            }
        }
    }
}
