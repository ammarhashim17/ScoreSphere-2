package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.components.CricketPitchMapView
import com.example.ui.components.CricketWagonWheelView
import com.example.ui.components.DlsCalculatorDialog
import com.example.ui.components.PlotShotDialog
import com.example.ui.theme.*
import com.example.util.CricketFeedbackHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScoringConsoleScreen(
    match: CricketMatch,
    deliveries: List<Delivery>,
    battingSquad: List<Player>,
    bowlingSquad: List<Player>,
    isOffline: Boolean,
    showWicketDialog: Boolean,
    showBowlerDialog: Boolean,
    soundEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onToggleHaptic: () -> Unit = {},
    onBack: () -> Unit,
    onRecordRun: (Int) -> Unit,
    onRecordExtra: (ExtraType, Int) -> Unit,
    onOpenWicketDialog: () -> Unit,
    onCloseWicketDialog: () -> Unit,
    onConfirmWicket: (WicketType, String, String?, String?) -> Unit,
    onConfirmWicketWithName: ((WicketType, String, String?, String?, String?) -> Unit)? = null,
    onSwapStrike: () -> Unit,
    onOpenBowlerDialog: () -> Unit,
    onCloseBowlerDialog: () -> Unit,
    onChangeBowler: (String) -> Unit,
    onChangeBowlerByName: ((String) -> Unit)? = null,
    onUndoLastBall: () -> Unit,
    onEditLastBall: ((runsOffBat: Int, extraType: ExtraType, extraRuns: Int, isWicket: Boolean, wicketType: WicketType?, angle: Float?, dist: Float?, zone: String?, pitchLength: String?, pitchLine: String?) -> Unit)? = null,
    onViewScorecard: () -> Unit,
    onUpdatePlayerName: ((String, String) -> Unit)? = null,
    onAddPlayerToTeam: ((String, String) -> Unit)? = null,
    onRecordDeliveryWithTelemetry: ((runsOffBat: Int, extraType: ExtraType, extraRuns: Int, isWicket: Boolean, wicketType: WicketType?, dismissedPlayerId: String?, fielderId: String?, nextBatterId: String?, angle: Float?, dist: Float?, zone: String?, pitchLength: String?, pitchLine: String?) -> Unit)? = null,
    onApplyDls: ((revisedOvers: Int, revisedTarget: Int, notes: String) -> Unit)? = null,
    onRecordPenaltyRuns: ((toBattingTeam: Boolean) -> Unit)? = null,
    onRetireBatter: ((batterId: String, isHurt: Boolean, nextBatterId: String?, nextBatterName: String?) -> Unit)? = null,
    onStartInnings: ((strikerId: String, nonStrikerId: String, bowlerId: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val feedbackHelper = remember { CricketFeedbackHelper(context) }
    DisposableEffect(Unit) {
        onDispose {
            feedbackHelper.shutdown()
        }
    }

    val currentInnings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
    val striker = battingSquad.find { it.id == currentInnings.strikerId }
    val nonStriker = battingSquad.find { it.id == currentInnings.nonStrikerId }
    val bowler = bowlingSquad.find { it.id == currentInnings.currentBowlerId }

    // Live batter stats from deliveries
    val strikerBalls = deliveries.filter { it.strikerId == currentInnings.strikerId && it.extraType != ExtraType.WIDE }
    val strikerRuns = strikerBalls.sumOf { it.runsOffBat }
    val strikerFours = strikerBalls.count { it.runsOffBat == 4 }
    val strikerSixes = strikerBalls.count { it.runsOffBat == 6 }
    val strikerSR = if (strikerBalls.isEmpty()) 0.0 else (strikerRuns.toDouble() * 100.0) / strikerBalls.size.toDouble()

    val nonStrikerBalls = deliveries.filter { it.strikerId == currentInnings.nonStrikerId && it.extraType != ExtraType.WIDE }
    val nonStrikerRuns = nonStrikerBalls.sumOf { it.runsOffBat }
    val nonStrikerFours = nonStrikerBalls.count { it.runsOffBat == 4 }
    val nonStrikerSixes = nonStrikerBalls.count { it.runsOffBat == 6 }
    val nonStrikerSR = if (nonStrikerBalls.isEmpty()) 0.0 else (nonStrikerRuns.toDouble() * 100.0) / nonStrikerBalls.size.toDouble()

    // Bowler figures
    val bowlerBalls = deliveries.filter { it.bowlerId == currentInnings.currentBowlerId && it.isLegal }
    val bowlerRunsConceded = deliveries.filter { it.bowlerId == currentInnings.currentBowlerId }
        .sumOf { it.runsOffBat + if (it.extraType == ExtraType.WIDE || it.extraType == ExtraType.NO_BALL) it.extraRuns else 0 }
    val bowlerWickets = deliveries.filter { it.bowlerId == currentInnings.currentBowlerId && it.isWicket && it.wicketType != WicketType.RUN_OUT }
    val bowlerEcon = if (bowlerBalls.isEmpty()) 0.0 else (bowlerRunsConceded.toDouble() * 6.0) / bowlerBalls.size.toDouble()

    // Over number and recent deliveries in current over
    val totalLegalBalls = currentInnings.legalBalls
    val currentOverNum = (totalLegalBalls / 6) + 1
    val ballsThisOver = currentInnings.ballsInCurrentOver.takeIf { it > 0 } ?: if (totalLegalBalls > 0 && totalLegalBalls % 6 == 0) 6 else 0
    val currentOverDeliveries = if (deliveries.isNotEmpty()) {
        deliveries.takeLast((ballsThisOver + deliveries.takeLast(8).count { !it.isLegal }).coerceIn(1, 10))
    } else emptyList()
    val overRuns = currentOverDeliveries.sumOf { it.runsOffBat + it.extraRuns }

    // Dialog state for renaming a player
    var playerToRename by remember { mutableStateOf<Player?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var showSquadDialog by remember { mutableStateOf(false) }

    // Enhanced Features Dialog States
    var showDlsDialog by remember { mutableStateOf(false) }
    var showPlotShotDialog by remember { mutableStateOf(false) }
    var pendingPlotRuns by remember { mutableStateOf(0) }
    var showPenaltyDialog by remember { mutableStateOf(false) }
    var showRetireDialog by remember { mutableStateOf(false) }
    var autoPlotEnabled by remember { mutableStateOf(false) }
    var showEditDeliveryDialog by remember { mutableStateOf(false) }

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

    val scrollState = rememberScrollState()

    // Guard actions when match/innings completed or consecutive over rule requires a new bowler
    val handleRecordRun: (Int) -> Unit = { runs ->
        if (match.status != MatchStatus.LIVE || currentInnings.isCompleted) {
            Unit
        } else if (currentInnings.mustChangeBowler) {
            onOpenBowlerDialog()
        } else {
            when (runs) {
                4 -> feedbackHelper.triggerBoundaryFour(hapticEnabled)
                6 -> feedbackHelper.triggerBoundarySix(hapticEnabled)
                else -> feedbackHelper.triggerGenericTap(hapticEnabled)
            }
            feedbackHelper.announceDelivery(
                runsOffBat = runs,
                extraType = null,
                isWicket = false,
                wicketTypeLabel = null,
                batterName = striker?.name,
                isFreeHitNext = false,
                batterScore = strikerRuns + runs,
                isSoundEnabled = soundEnabled
            )

            if (autoPlotEnabled && runs > 0) {
                pendingPlotRuns = runs
                showPlotShotDialog = true
            } else {
                onRecordRun(runs)
            }
        }
    }
    val handleRecordExtra: (ExtraType, Int) -> Unit = { extraType, runs ->
        if (match.status != MatchStatus.LIVE || currentInnings.isCompleted) {
            Unit
        } else if (currentInnings.mustChangeBowler) {
            onOpenBowlerDialog()
        } else {
            if (extraType == ExtraType.NO_BALL) {
                feedbackHelper.triggerNoBall(hapticEnabled)
                feedbackHelper.announceDelivery(
                    runsOffBat = runs,
                    extraType = "NO_BALL",
                    isWicket = false,
                    wicketTypeLabel = null,
                    batterName = striker?.name,
                    isFreeHitNext = true,
                    batterScore = strikerRuns + runs,
                    isSoundEnabled = soundEnabled
                )
            } else {
                feedbackHelper.triggerGenericTap(hapticEnabled)
                feedbackHelper.announceDelivery(
                    runsOffBat = runs,
                    extraType = extraType.name,
                    isWicket = false,
                    wicketTypeLabel = null,
                    batterName = striker?.name,
                    isFreeHitNext = false,
                    batterScore = strikerRuns + runs,
                    isSoundEnabled = soundEnabled
                )
            }
            onRecordExtra(extraType, runs)
        }
    }
    val handleOpenWicket: () -> Unit = {
        if (match.status != MatchStatus.LIVE || currentInnings.isCompleted) {
            Unit
        } else if (currentInnings.mustChangeBowler) {
            onOpenBowlerDialog()
        } else {
            onOpenWicketDialog()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, SportCardBorder)
            ) {
                var showOverflowMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Back button with proper touch target + Compact App Title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextDark
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (match.status == MatchStatus.COMPLETED) "Match Result" else "Live Scoring",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    fontSize = 15.sp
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
                                    letterSpacing = 1.sp,
                                    fontSize = 8.5.sp
                                ),
                                color = TextMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right: Match Status Badge + Scorecard Button + Overflow Menu
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val badgeLabel = when (match.status) {
                            MatchStatus.LIVE -> "LIVE"
                            MatchStatus.INNINGS_BREAK -> "BREAK"
                            MatchStatus.COMPLETED -> "COMPLETED"
                            MatchStatus.UPCOMING -> "UPCOMING"
                        }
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
                        val badgeText = when (match.status) {
                            MatchStatus.LIVE -> StatusLiveText
                            MatchStatus.INNINGS_BREAK -> Color(0xFFB45309)
                            MatchStatus.COMPLETED -> Color(0xFF065F46)
                            MatchStatus.UPCOMING -> TextDark
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder),
                            modifier = Modifier.testTag("match_status_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                    color = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Prominent Scorecard Button
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ScoreSphereEmeraldMint,
                            modifier = Modifier
                                .clickable { onViewScorecard() }
                                .testTag("scorecard_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Assessment,
                                    contentDescription = "Scorecard",
                                    tint = ScoreSphereEmeraldMintText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Scorecard",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreSphereEmeraldMintText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Responsive Overflow Menu (contains Audio, Haptics, DLS)
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("header_overflow_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Options",
                                    tint = TextDark
                                )
                            }

                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                                contentDescription = null,
                                                tint = if (soundEnabled) ScoreSphereEmerald else Color(0xFF94A3B8),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(if (soundEnabled) "Voice Commentary: ON" else "Voice Commentary: OFF")
                                        }
                                    },
                                    onClick = {
                                        onToggleSound()
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Vibration,
                                                contentDescription = null,
                                                tint = if (hapticEnabled) ScoreSphereEmerald else Color(0xFF94A3B8),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(if (hapticEnabled) "Haptics: ON" else "Haptics: OFF")
                                        }
                                    },
                                    onClick = {
                                        onToggleHaptic()
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Thunderstorm,
                                                contentDescription = null,
                                                tint = if (match.isDlsApplied) Color(0xFF2563EB) else Color(0xFF64748B),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text("DLS Rain Calculator")
                                        }
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDlsDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = SportCanvasBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. EMERALD SCORE HEADER BANNER (Matching Screenshot 2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0D4E38), Color(0xFF083626))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("live_score_banner")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Matchup Name + Offline / Local Pill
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
                                tint = Color(0xFFA7F3D0),
                                modifier = Modifier.size(16.dp)
                            )
                            val matchTitle = "${match.team1.name} vs ${match.team2.name}"
                            Text(
                                text = matchTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Local • Offline Ready pill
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
                                        .background(Color(0xFF4ADE80))
                                )
                                Text(
                                    text = if (isOffline) "Local • Offline" else "Local • Offline Ready",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Toss Winner & Decision Strip (High contrast gold/white on translucent emerald)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x33000000),
                        border = BorderStroke(1.dp, Color(0x4DFFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text("🪙", fontSize = 13.sp)
                                Text(
                                    text = match.tossDecisionSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = Color(0xFFFEF08A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0x33FFFFFF)
                            ) {
                                Text(
                                    text = "${match.totalOvers} OV MATCH",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Main Score & Overs Digits (Responsive single-line figures)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isNarrow = maxWidth < 340.dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "${currentInnings.totalRuns}/${currentInnings.totalWickets}",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = if (isNarrow) 36.sp else 44.sp,
                                        letterSpacing = (-1.5).sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                    Text(
                                        text = "Overs ${currentInnings.oversString} / ${match.effectiveOvers}.0",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isNarrow) 14.sp else 16.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "CRR: ${String.format("%.2f", currentInnings.currentRunRate)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFA7F3D0),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "INNINGS ${match.currentInningsIndex}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (match.isSecondInnings) {
                                    Text(
                                        text = "Target ${match.targetRuns}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = if (isNarrow) 14.sp else 16.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Target / Equation Sub-Banner (Dark Translucent Strip)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x26000000)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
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
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                val remainingRuns = if (match.isSecondInnings) match.requiredRuns else (match.effectiveOvers * 8 - currentInnings.totalRuns).coerceAtLeast(0)
                                val remainingBalls = if (match.isSecondInnings) match.remainingBalls else (match.effectiveOvers * 6 - currentInnings.legalBalls).coerceAtLeast(0)
                                val stripSummary = match.computeMatchResultSummary()
                                val stripText = when {
                                    match.status == MatchStatus.COMPLETED -> stripSummary.fullDescription
                                    match.status == MatchStatus.INNINGS_BREAK -> "Innings Break • Target ${match.targetRuns}"
                                    match.isSecondInnings -> "Need $remainingRuns runs from $remainingBalls balls"
                                    else -> "First Innings in progress"
                                }
                                Text(
                                    text = stripText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val crr = String.format(java.util.Locale.US, "%.2f", currentInnings.currentRunRate)
                            val rrr = if (match.isSecondInnings) String.format(java.util.Locale.US, "%.2f", match.requiredRunRate) else ""
                            Text(
                                text = if (match.isSecondInnings && match.status != MatchStatus.COMPLETED) "CRR $crr  •  RRR $rrr" else "CRR $crr",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFDE047),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // FREE HIT ACTIVE BANNER (Law 21.18)
            if (match.isFreeHit && match.status == MatchStatus.LIVE) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(3.dp, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEF08A),
                    border = BorderStroke(2.dp, Color(0xFFEAB308))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFCA8A04)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⚡", fontSize = 18.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FREE HIT DELIVERY ACTIVE!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF713F12)
                            )
                            Text(
                                text = "Striker cannot be dismissed Bowled, Caught, LBW, or Stumped (Law 21.18). Only Run Out applies!",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF854D0E)
                            )
                        }
                    }
                }
            }

            // DLS REVISED TARGET BANNER
            if (match.isDlsApplied) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { showDlsDialog = true }
                        .shadow(2.dp, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.5.dp, Color(0xFF3B82F6))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDBEAFE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Thunderstorm,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DLS REVISED TARGET: ${match.dlsRevisedTarget} IN ${match.dlsRevisedOvers} OVERS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF1D4ED8)
                            )
                            Text(
                                text = match.dlsNotes.ifBlank { "Duckworth-Lewis-Stern rain revision applied." },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1E40AF)
                            )
                        }
                        Text("Edit", color = Color(0xFF2563EB), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (match.status == MatchStatus.COMPLETED) {
                MatchCompletedResultView(
                    match = match,
                    onViewScorecard = onViewScorecard,
                    onUndoLastBall = onUndoLastBall,
                    onBackToMatches = onBack
                )
            } else {
            // QUICK ACTIONS BAR: [🎯 Plot Shot] [🌧️ DLS Rule] [⚖️ Penalty] [🩹 Retire]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showPlotShotDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("🎯", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Plot Shot",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDlsDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("🌧️", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "DLS Rule",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showPenaltyDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("⚖️", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Penalty",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFF1F2),
                    border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRetireDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("🩹", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Retire",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFBE123C),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 2. BATTING & BOWLING WHITE CARD (Responsive metric widths)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(1.5.dp, RoundedCornerShape(16.dp))
                    .testTag("batting_bowling_card"),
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
                        // Table Header: BATTING  |  R  B  4S  6S  SR
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BATTING",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                ),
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

                        // Striker Row
                        val sName = striker?.name ?: "Striker 1"
                        val sRuns = strikerRuns
                        val sBalls = strikerBalls.size
                        val s4s = strikerFours
                        val s6s = strikerSixes
                        val sSR = if (strikerBalls.isNotEmpty()) String.format("%.1f", strikerSR) else "0.0"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playerToRename = striker
                                    renameInput = sName
                                },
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
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ScoreSphereEmeraldLight)
                                )
                                Text(
                                    text = sName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Default.SportsCricket,
                                    contentDescription = "Striker",
                                    tint = ScoreSphereEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(statGap),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$sRuns", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextDark, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$sBalls", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$s4s", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$s6s", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text(sSR, style = MaterialTheme.typography.bodyMedium, color = TextDark, modifier = Modifier.width(srColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                            }
                        }

                        // Non-Striker Row
                        val nsName = nonStriker?.name ?: "Striker 2"
                        val nsRuns = nonStrikerRuns
                        val nsBalls = nonStrikerBalls.size
                        val ns4s = nonStrikerFours
                        val ns6s = nonStrikerSixes
                        val nsSR = if (nonStrikerBalls.isNotEmpty()) String.format("%.1f", nonStrikerSR) else "0.0"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playerToRename = nonStriker
                                    renameInput = nsName
                                },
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
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFCBD5E1))
                                )
                                Text(
                                    text = nsName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(statGap),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$nsRuns", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextDark, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$nsBalls", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$ns4s", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text("$ns6s", style = MaterialTheme.typography.bodyMedium, color = TextMedium, modifier = Modifier.width(statColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                                Text(nsSR, style = MaterialTheme.typography.bodyMedium, color = TextDark, modifier = Modifier.width(srColWidth), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
                            }
                        }

                        // Partnership Box
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF1F5F9)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val partRuns = sRuns + nsRuns
                                val partBalls = sBalls + nsBalls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Partnership $partRuns runs ($partBalls balls)",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sName.substringBefore(" ")} $sRuns • ${nsName.substringBefore(" ")} $nsRuns",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Dual colored progress bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                ) {
                                    val weightStriker = (sRuns.toFloat() / (partRuns.coerceAtLeast(1))).coerceIn(0.1f, 0.9f)
                                    Box(
                                        modifier = Modifier
                                            .weight(weightStriker)
                                            .fillMaxHeight()
                                            .background(ScoreSphereEmerald)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f - weightStriker)
                                            .fillMaxHeight()
                                            .background(Color(0xFFEA580C))
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = SportCardBorder)

                        // Bowler Row
                        val bName = bowler?.name ?: "Select Bowler"
                        val bOvers = "${bowlerBalls.size / 6}.${bowlerBalls.size % 6}"
                        val bRuns = bowlerRunsConceded
                        val bWickets = bowlerWickets.size
                        val bEcon = if (bowlerBalls.isNotEmpty()) String.format("%.2f", bowlerEcon) else "0.00"

                        val bowlerMaidens = run {
                            val bDels = deliveries.filter { it.bowlerId == currentInnings.currentBowlerId }
                            bDels.groupBy { it.overNumber }.count { (_, overDels) ->
                                val legalCount = overDels.count { it.isLegal }
                                val runsConceded = overDels.sumOf {
                                    it.runsOffBat + if (it.extraType == ExtraType.WIDE || it.extraType == ExtraType.NO_BALL) it.extraRuns else 0
                                }
                                legalCount == 6 && runsConceded == 0
                            }
                        }
                        val bowlerSubtitle = bowler?.bowlingStyle?.takeIf { it.isNotBlank() }?.uppercase()
                            ?: bowler?.role?.label?.uppercase()
                            ?: "BOWLER"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBowlerDialog() },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEFF6FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsHandball,
                                        contentDescription = null,
                                        tint = Color(0xFF1D4ED8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bowlerSubtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = TextMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$bOvers - $bowlerMaidens - $bRuns - $bWickets",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Econ $bEcon",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 3. CURRENT OVER CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(1.dp, RoundedCornerShape(14.dp))
                    .testTag("current_over_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SportCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.padding(end = 10.dp)) {
                        Text(
                            text = "OVER $currentOverNum",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = TextMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "$overRuns Runs",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Balls row (scrollable so long overs never clip OVER X)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentOverDeliveries.isEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(6) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, SportCardBorder),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("•", color = Color(0xFF94A3B8), fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            currentOverDeliveries.forEach { deliv ->
                                val text = when {
                                    deliv.isWicket -> "W"
                                    deliv.extraType == ExtraType.WIDE -> "Wd+${deliv.extraRuns}"
                                    deliv.extraType == ExtraType.NO_BALL -> "Nb+${deliv.extraRuns}"
                                    deliv.runsOffBat == 0 && deliv.extraRuns == 0 -> "dot"
                                    deliv.runsOffBat == 4 -> "4"
                                    deliv.runsOffBat == 6 -> "6"
                                    else -> "${deliv.runsOffBat + deliv.extraRuns}"
                                }
                                BallIndicator(ballType = text)
                            }
                        }
                    }
                }
            }

            // 4. SCORING KEYPAD GRID (Matching Screenshot 2 EXACTLY)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Bowler Change Required Alert Banner (MCC Law: No consecutive overs by same bowler)
                if (currentInnings.mustChangeBowler) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBowlerDialog() }
                            .testTag("bowler_change_required_banner"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                        border = BorderStroke(1.5.dp, Color(0xFFF59E0B))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsCricket,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BOWLER CHANGE REQUIRED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color(0xFF92400E)
                                )
                                Text(
                                    text = "Over complete! Consecutive overs by the same bowler are not allowed. Tap to select new bowler.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF78350F)
                                )
                            }
                            Button(
                                onClick = onOpenBowlerDialog,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Select", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                // Row 1: [0 Dot] [1] [2] [3]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeypadCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "0",
                        subText = "Dot",
                        onClick = { handleRecordRun(0) },
                        testTag = "keypad_btn_0"
                    )
                    KeypadCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "1",
                        onClick = { handleRecordRun(1) },
                        testTag = "keypad_btn_1"
                    )
                    KeypadCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "2",
                        onClick = { handleRecordRun(2) },
                        testTag = "keypad_btn_2"
                    )
                    KeypadCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "3",
                        onClick = { handleRecordRun(3) },
                        testTag = "keypad_btn_3"
                    )
                }

                // Row 2: [4 BOUNDARY (Emerald)] [6 MAXIMUM (Purple)] [5]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 4 BOUNDARY (Emerald Green)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { handleRecordRun(4) }
                            .testTag("keypad_btn_4"),
                        shape = RoundedCornerShape(12.dp),
                        color = ScoreSphereEmerald,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "4",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "BOUNDARY",
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.4.sp,
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // 6 MAXIMUM (Purple)
                    Surface(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { handleRecordRun(6) }
                            .testTag("keypad_btn_6"),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF581C87),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "6",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "MAXIMUM",
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.4.sp,
                                color = Color(0xFFE9D5FF),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // 5
                    KeypadCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "5",
                        onClick = { handleRecordRun(5) },
                        testTag = "keypad_btn_5"
                    )
                }

                // Row 3: Extras [Wd +1] [Nb +1] [Bye] [Leg Bye] (All Warm Peach)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExtraCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "Wd +1",
                        subText = "WIDE",
                        onClick = { handleRecordExtra(ExtraType.WIDE, 1) },
                        testTag = "keypad_btn_wide"
                    )
                    ExtraCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "Nb +1",
                        subText = "NO BALL",
                        onClick = { handleRecordExtra(ExtraType.NO_BALL, 1) },
                        testTag = "keypad_btn_noball"
                    )
                    ExtraCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "Bye",
                        subText = "EXTRA",
                        onClick = { handleRecordExtra(ExtraType.BYE, 1) },
                        testTag = "keypad_btn_bye"
                    )
                    ExtraCardButton(
                        modifier = Modifier.weight(1f),
                        mainText = "Leg Bye",
                        subText = "EXTRA",
                        onClick = { handleRecordExtra(ExtraType.LEG_BYE, 1) },
                        testTag = "keypad_btn_legbye"
                    )
                }

                // Big Red Button: [ ⚑ OUT / WICKET ]
                Button(
                    onClick = handleOpenWicket,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("keypad_btn_wicket"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "OUT / WICKET",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }

                // Row 4: Controls [ ↺ Undo ] [ ✏️ Edit Ball ] [ ⇄ Swap ] [ End Over ❯ ]
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoRows = maxWidth < 360.dp
                    val undoButton: @Composable (Modifier) -> Unit = { mod ->
                        Button(
                            onClick = onUndoLastBall,
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .testTag("btn_undo"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEFF6FF),
                                contentColor = Color(0xFF1D4ED8)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Undo,
                                    contentDescription = "Undo",
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Undo",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    val editBallButton: @Composable (Modifier) -> Unit = { mod ->
                        Button(
                            onClick = {
                                if (deliveries.isEmpty()) {
                                    android.widget.Toast.makeText(context, "No delivery to edit yet", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    showEditDeliveryDialog = true
                                }
                            },
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .testTag("btn_edit_last_ball"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFEF3C7),
                                contentColor = Color(0xFF92400E)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Last Ball",
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Edit Ball",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    val swapButton: @Composable (Modifier) -> Unit = { mod ->
                        Button(
                            onClick = onSwapStrike,
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .testTag("btn_swap_strike"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEFF6FF),
                                contentColor = Color(0xFF1D4ED8)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Swap",
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Swap",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    val endOverButton: @Composable (Modifier) -> Unit = { mod ->
                        Button(
                            onClick = onOpenBowlerDialog,
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .testTag("btn_end_over"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScoreSphereEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "End Over",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (useTwoRows) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                undoButton(Modifier.weight(1f))
                                editBallButton(Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                swapButton(Modifier.weight(1f))
                                endOverButton(Modifier.weight(1f))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            undoButton(Modifier.weight(1f))
                            editBallButton(Modifier.weight(1.1f))
                            swapButton(Modifier.weight(1f))
                            endOverButton(Modifier.weight(1.15f))
                        }
                    }
                }
            }

            // Quick Squad & Players Manager Bar (Preserving local player add/rename feature)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showSquadDialog = true },
                shape = RoundedCornerShape(12.dp),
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
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = ScoreSphereEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Manage & Add Local Players",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Edit Roster ➔",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ScoreSphereEmerald,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            }
        }
    }

    // --- DIALOGS ---

    // 1. Rename Player Dialog
    if (playerToRename != null) {
        AlertDialog(
            onDismissRequest = { playerToRename = null },
            title = {
                Text("Rename Player", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter custom name for this player:", style = MaterialTheme.typography.bodyMedium, color = TextMedium)
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("e.g. Alex Smith") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = playerToRename
                        if (p != null && renameInput.isNotBlank()) {
                            onUpdatePlayerName?.invoke(p.id, renameInput.trim())
                        }
                        playerToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
                ) {
                    Text("Save Name")
                }
            },
            dismissButton = {
                TextButton(onClick = { playerToRename = null }) {
                    Text("Cancel", color = TextMedium)
                }
            }
        )
    }

    // 2. Wicket Modal
    if (showWicketDialog) {
        var selectedWicketType by remember { mutableStateOf(WicketType.BOWLED) }
        var selectedOutBatterId by remember { mutableStateOf(currentInnings.strikerId) }
        var selectedNextBatterId by remember { mutableStateOf<String?>(null) }
        var newBatterNameInput by remember { mutableStateOf("") }

        val availableNextBatters = battingSquad.filter { it.id != currentInnings.strikerId && it.id != currentInnings.nonStrikerId }
        val isAllOut = currentInnings.wickets + 1 >= 10
        val isBatterPlaceholder = newBatterNameInput.trim().matches(Regex("^(Batter|Player)\\s*\\d+$", RegexOption.IGNORE_CASE))
        val isNextBatterValid = isAllOut || selectedNextBatterId != null || (newBatterNameInput.isNotBlank() && !isBatterPlaceholder)

        AlertDialog(
            onDismissRequest = onCloseWicketDialog,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Flag, contentDescription = null, tint = Color(0xFFB91C1C))
                    Text("Confirm Wicket", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (match.isFreeHit) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("⚡", fontSize = 16.sp)
                                Text(
                                    text = "FREE HIT IN EFFECT: Striker cannot be dismissed Bowled, Caught, LBW, or Stumped (Law 21.18). Only RUN OUT is permitted!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    Text("Dismissal Type:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    val allowedWicketTypes = if (match.isFreeHit) {
                        listOf(WicketType.RUN_OUT, WicketType.OBSTRUCTING_FIELD)
                    } else {
                        listOf(WicketType.BOWLED, WicketType.CAUGHT, WicketType.LBW, WicketType.RUN_OUT, WicketType.STUMPED, WicketType.HIT_WICKET)
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedWicketTypes.forEach { wType ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedWicketType == wType) Color(0xFFB91C1C) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedWicketType = wType }
                            ) {
                                Text(
                                    text = wType.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedWicketType == wType) Color.White else TextDark,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (!isAllOut) {
                        Text("Next Batter (Required):", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = newBatterNameInput,
                            onValueChange = {
                                newBatterNameInput = it
                                selectedNextBatterId = availableNextBatters.find { p -> p.name.equals(it.trim(), ignoreCase = true) }?.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter Batter Name on-the-fly") },
                            singleLine = true,
                            isError = newBatterNameInput.isNotBlank() && isBatterPlaceholder
                        )

                        if (newBatterNameInput.isNotBlank() && isBatterPlaceholder) {
                            Text(
                                text = "Generic placeholders (e.g. 'Batter 1') are prohibited. Please provide a real player name.",
                                color = Color(0xFFDC2626),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (availableNextBatters.isNotEmpty()) {
                            Text("Or select from squad:", style = MaterialTheme.typography.bodySmall, color = TextMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableNextBatters.take(6).forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selectedNextBatterId == p.id) ScoreSphereEmerald else Color(0xFFF1F5F9),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedNextBatterId = p.id
                                                newBatterNameInput = p.name
                                            }
                                    ) {
                                        Text(
                                            text = p.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedNextBatterId == p.id) Color.White else TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEE2E2),
                            border = BorderStroke(1.dp, Color(0xFFF87171)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "All out! This wicket will conclude the innings.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFB91C1C),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        feedbackHelper.triggerWicket(hapticEnabled)
                        feedbackHelper.announceDelivery(
                            runsOffBat = 0,
                            extraType = null,
                            isWicket = true,
                            wicketTypeLabel = selectedWicketType.name.replace("_", " "),
                            batterName = striker?.name,
                            isFreeHitNext = false,
                            isSoundEnabled = soundEnabled
                        )

                        val nextName = if (isAllOut) null else if (newBatterNameInput.isNotBlank()) newBatterNameInput.trim() else availableNextBatters.find { it.id == selectedNextBatterId }?.name
                        onConfirmWicketWithName?.invoke(
                            selectedWicketType,
                            selectedOutBatterId,
                            bowler?.id,
                            selectedNextBatterId,
                            nextName
                        ) ?: onConfirmWicket(selectedWicketType, selectedOutBatterId, bowler?.id, selectedNextBatterId)
                    },
                    enabled = isNextBatterValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        disabledContainerColor = Color(0xFFCBD5E1)
                    )
                ) {
                    Text("Confirm Out")
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseWicketDialog) {
                    Text("Cancel", color = TextMedium)
                }
            }
        )
    }

    // DLS Calculator Dialog
    if (showDlsDialog) {
        DlsCalculatorDialog(
            match = match,
            onDismiss = { showDlsDialog = false },
            onApplyDls = { revisedOvers, revisedTarget, notes ->
                onApplyDls?.invoke(revisedOvers, revisedTarget, notes)
                feedbackHelper.speak("DLS revision applied. Target is now $revisedTarget runs in $revisedOvers overs.", soundEnabled)
            }
        )
    }

    // Interactive Wagon Wheel Plot Shot Dialog
    if (showPlotShotDialog) {
        PlotShotDialog(
            runsScored = pendingPlotRuns,
            batterName = striker?.name ?: "Batter",
            bowlerName = bowler?.name ?: "Bowler",
            onDismiss = {
                showPlotShotDialog = false
                pendingPlotRuns = 0
            },
            onConfirmPlot = { angle, dist, zone, pitchLen, pitchLin ->
                val r = pendingPlotRuns
                pendingPlotRuns = 0
                if (onRecordDeliveryWithTelemetry != null) {
                    onRecordDeliveryWithTelemetry(
                        r,
                        ExtraType.NONE,
                        0,
                        false,
                        null,
                        null,
                        null,
                        null,
                        angle,
                        dist,
                        zone,
                        pitchLen,
                        pitchLin
                    )
                } else {
                    onRecordRun(r)
                }
                val announcement = if (zone != null) "$r runs plotted to $zone." else "$r runs recorded."
                feedbackHelper.speak(announcement, soundEnabled)
            }
        )
    }

    // Penalty Runs Dialog (+5 runs to batting or fielding side)
    if (showPenaltyDialog) {
        AlertDialog(
            onDismissRequest = { showPenaltyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚖️", fontSize = 20.sp)
                    Text("Award 5 Penalty Runs", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Under MCC Law 41 / 42, penalty runs of 5 runs are awarded for unfair play, ball hitting helmet on ground, or pitch tampering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569)
                    )
                    Button(
                        onClick = {
                            onRecordPenaltyRuns?.invoke(true)
                            showPenaltyDialog = false
                            feedbackHelper.triggerGenericTap(hapticEnabled)
                            feedbackHelper.speak("Five penalty runs awarded to batting team.", soundEnabled)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
                    ) {
                        Text(
                            "+5 Runs to Batting (${match.battingTeamName})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            onRecordPenaltyRuns?.invoke(false)
                            showPenaltyDialog = false
                            feedbackHelper.triggerGenericTap(hapticEnabled)
                            feedbackHelper.speak("Five penalty runs awarded to fielding team.", soundEnabled)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                    ) {
                        Text(
                            "+5 Runs to Fielding (${match.bowlingTeamName})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPenaltyDialog = false }) {
                    Text("Cancel", color = TextMedium)
                }
            }
        )
    }

    // Retire Batter Dialog
    if (showRetireDialog) {
        var retireHurt by remember { mutableStateOf(true) }
        var nextBatterInput by remember { mutableStateOf("") }
        var selectedNextId by remember { mutableStateOf<String?>(null) }
        val availableBatters = battingSquad.filter { it.id != currentInnings.strikerId && it.id != currentInnings.nonStrikerId }

        AlertDialog(
            onDismissRequest = { showRetireDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🩹", fontSize = 20.sp)
                    Text("Retire Batter", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Retiring Batter: ${striker?.name ?: "Striker"}", fontWeight = FontWeight.Bold, color = TextDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (retireHurt) Color(0xFF0284C7) else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { retireHurt = true }
                        ) {
                            Text(
                                text = "Retire Hurt\n(Not Out)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (retireHurt) Color.White else TextDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (!retireHurt) Color(0xFFDC2626) else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { retireHurt = false }
                        ) {
                            Text(
                                text = "Retire Out\n(Wicket +1)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!retireHurt) Color.White else TextDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    Text("Next Incoming Batter:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(
                        value = nextBatterInput,
                        onValueChange = { nextBatterInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter batter name") },
                        singleLine = true
                    )

                    if (availableBatters.isNotEmpty()) {
                        Text("Or select from squad:", style = MaterialTheme.typography.bodySmall, color = TextMedium)
                        availableBatters.take(3).forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedNextId == p.id) ScoreSphereEmerald else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedNextId = p.id
                                        nextBatterInput = p.name
                                    }
                            ) {
                                Text(
                                    text = p.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedNextId == p.id) Color.White else TextDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = nextBatterInput.trim().ifBlank { "Batter ${currentInnings.totalWickets + 3}" }
                        onRetireBatter?.invoke(currentInnings.strikerId, retireHurt, selectedNextId, finalName)
                        showRetireDialog = false
                        feedbackHelper.triggerGenericTap(hapticEnabled)
                        val status = if (retireHurt) "retired hurt" else "retired out"
                        feedbackHelper.speak("${striker?.name} has $status.", soundEnabled)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (retireHurt) Color(0xFF0284C7) else Color(0xFFDC2626))
                ) {
                    Text("Confirm Retirement")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRetireDialog = false }) {
                    Text("Cancel", color = TextMedium)
                }
            }
        )
    }

    // 3. Bowler Modal
    if (showBowlerDialog) {
        var customBowlerName by remember { mutableStateOf("") }
        val lastBowler = bowlingSquad.find { it.id == currentInnings.lastOverBowlerId }
        val isTryingSameBowler = currentInnings.mustChangeBowler && customBowlerName.trim().isNotBlank() &&
                (customBowlerName.trim().equals(lastBowler?.name, ignoreCase = true) ||
                 customBowlerName.trim().equals(bowler?.name, ignoreCase = true))

        AlertDialog(
            onDismissRequest = {
                // If bowler must be changed, only allow closing if there is a valid non-consecutive bowler
                onCloseBowlerDialog()
            },
            title = {
                Text("Select / Enter Bowler", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentInnings.mustChangeBowler) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsCricket,
                                    contentDescription = null,
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Over complete! Under cricket rules, consecutive overs by the same bowler are not allowed. Please choose a new bowler.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    Text("Enter bowler name on-the-fly:", style = MaterialTheme.typography.bodySmall, color = TextMedium)
                    OutlinedTextField(
                        value = customBowlerName,
                        onValueChange = { customBowlerName = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. Bowler 2 or J. Anderson") },
                        singleLine = true,
                        isError = isTryingSameBowler
                    )

                    if (isTryingSameBowler) {
                        Text(
                            text = "Cannot bowl consecutive overs! Please enter a different bowler.",
                            color = Color(0xFFDC2626),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Button(
                        onClick = {
                            if (customBowlerName.isNotBlank() && !isTryingSameBowler) {
                                onChangeBowlerByName?.invoke(customBowlerName.trim())
                            }
                        },
                        enabled = customBowlerName.isNotBlank() && !isTryingSameBowler,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScoreSphereEmerald,
                            disabledContainerColor = Color(0xFFCBD5E1)
                        )
                    ) {
                        Text("Set This Bowler")
                    }

                    HorizontalDivider(color = SportCardBorder)

                    Text("Or choose from bowling squad:", style = MaterialTheme.typography.bodySmall, color = TextMedium)
                    bowlingSquad.filter { it.id != currentInnings.currentBowlerId }.forEach { p ->
                        val isPreviousOverBowler = (p.id == currentInnings.lastOverBowlerId) && currentInnings.mustChangeBowler
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isPreviousOverBowler) { onChangeBowler(p.id) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isPreviousOverBowler) Color(0xFFF1F5F9) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, if (isPreviousOverBowler) Color(0xFFE2E8F0) else SportCardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = p.name,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isPreviousOverBowler) Color(0xFF94A3B8) else TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isPreviousOverBowler) {
                                        Text(
                                            text = "Bowled last over (Consecutive disallowed)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFDC2626),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!isPreviousOverBowler) {
                                    Text("Select", color = ScoreSphereEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                                } else {
                                    Text("Resting", color = Color(0xFF94A3B8), fontWeight = FontWeight.Medium, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCloseBowlerDialog) {
                    Text("Close", color = TextMedium)
                }
            }
        )
    }

    // 4. Squad & Local Players Manager Dialog
    if (showSquadDialog) {
        var newPlayerName by remember { mutableStateOf("") }
        val activeBatTeamId = if (match.currentInningsIndex == 1) match.innings1.battingTeamId else match.innings2.battingTeamId

        AlertDialog(
            onDismissRequest = { showSquadDialog = false },
            title = {
                Text("Manage Match Players", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Add player to batting team roster:", style = MaterialTheme.typography.bodySmall, color = TextMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPlayerName,
                            onValueChange = { newPlayerName = it },
                            placeholder = { Text("Player Name") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (newPlayerName.isNotBlank()) {
                                    onAddPlayerToTeam?.invoke(activeBatTeamId, newPlayerName.trim())
                                    newPlayerName = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
                        ) {
                            Text("Add", maxLines = 1, softWrap = false)
                        }
                    }

                    HorizontalDivider(color = SportCardBorder)

                    Text("Current Batters:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    battingSquad.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.name,
                                color = TextDark,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = {
                                playerToRename = p
                                renameInput = p.name
                            }) {
                                Text("Rename", fontSize = 12.sp, color = ScoreSphereEmerald, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSquadDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
                ) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            }
        )
    }

    // 5. Innings Opening Players Dialog (Enforces real players before starting scoring or 2nd innings)
    val needsOpeningPlayers = match.status != MatchStatus.COMPLETED && (
        currentInnings.strikerId.isBlank() ||
        currentInnings.nonStrikerId.isBlank() ||
        currentInnings.currentBowlerId.isBlank() ||
        match.status == MatchStatus.INNINGS_BREAK
    )

    if (needsOpeningPlayers) {
        var openingStrikerId by remember { mutableStateOf(currentInnings.strikerId.takeIf { it.isNotBlank() }) }
        var customStrikerName by remember { mutableStateOf(striker?.name ?: "") }

        var openingNonStrikerId by remember { mutableStateOf(currentInnings.nonStrikerId.takeIf { it.isNotBlank() }) }
        var customNonStrikerName by remember { mutableStateOf(nonStriker?.name ?: "") }

        var openingBowlerId by remember { mutableStateOf(currentInnings.currentBowlerId.takeIf { it.isNotBlank() }) }
        var customBowlerName by remember { mutableStateOf(bowler?.name ?: "") }

        val activeBatTeamName = match.battingTeamName.ifBlank { match.team1.name }
        val activeBowlTeamName = match.bowlingTeamName.ifBlank { match.team2.name }

        val sName = customStrikerName.trim().ifBlank { battingSquad.find { it.id == openingStrikerId }?.name ?: "" }
        val nsName = customNonStrikerName.trim().ifBlank { battingSquad.find { it.id == openingNonStrikerId }?.name ?: "" }
        val bName = customBowlerName.trim().ifBlank { bowlingSquad.find { it.id == openingBowlerId }?.name ?: "" }

        val isStrikerPlaceholder = sName.matches(Regex("^(Batter|Player)\\s*\\d+$", RegexOption.IGNORE_CASE))
        val isNonStrikerPlaceholder = nsName.matches(Regex("^(Batter|Player)\\s*\\d+$", RegexOption.IGNORE_CASE))
        val isBowlerPlaceholder = bName.matches(Regex("^(Bowler|Player)\\s*\\d+$", RegexOption.IGNORE_CASE))

        val isSameBatter = sName.isNotBlank() && nsName.isNotBlank() && (
            (openingStrikerId != null && openingStrikerId == openingNonStrikerId) ||
            sName.equals(nsName, ignoreCase = true)
        )

        val isValid = sName.isNotBlank() && nsName.isNotBlank() && bName.isNotBlank() &&
                !isSameBatter && !isStrikerPlaceholder && !isNonStrikerPlaceholder && !isBowlerPlaceholder

        AlertDialog(
            onDismissRequest = { /* Cannot dismiss without valid players to prevent scoring without actual players */ },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsCricket,
                        contentDescription = null,
                        tint = ScoreSphereEmerald
                    )
                    Text(
                        text = if (match.status == MatchStatus.INNINGS_BREAK) "Start 2nd Innings" else "Select Opening Players",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Match rules require opening batters for $activeBatTeamName and opening bowler for $activeBowlTeamName before scoring can start.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMedium
                    )

                    // 1. STRIKER
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "1. Opening Striker ($activeBatTeamName):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        OutlinedTextField(
                            value = customStrikerName,
                            onValueChange = {
                                customStrikerName = it
                                openingStrikerId = battingSquad.find { p -> p.name.equals(it.trim(), ignoreCase = true) }?.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter striker name") },
                            singleLine = true,
                            isError = isStrikerPlaceholder
                        )
                        if (battingSquad.isNotEmpty()) {
                            Text("Or select from $activeBatTeamName:", fontSize = 11.sp, color = TextMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                battingSquad.take(6).forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (openingStrikerId == p.id) ScoreSphereEmerald else Color(0xFFF1F5F9),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                openingStrikerId = p.id
                                                customStrikerName = p.name
                                            }
                                    ) {
                                        Text(
                                            text = p.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (openingStrikerId == p.id) Color.White else TextDark,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. NON-STRIKER
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "2. Opening Non-Striker ($activeBatTeamName):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        OutlinedTextField(
                            value = customNonStrikerName,
                            onValueChange = {
                                customNonStrikerName = it
                                openingNonStrikerId = battingSquad.find { p -> p.name.equals(it.trim(), ignoreCase = true) }?.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter non-striker name") },
                            singleLine = true,
                            isError = isSameBatter || isNonStrikerPlaceholder
                        )
                        if (isSameBatter) {
                            Text("Striker and non-striker must be different players!", color = Color(0xFFDC2626), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (battingSquad.isNotEmpty()) {
                            Text("Or select from $activeBatTeamName:", fontSize = 11.sp, color = TextMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                battingSquad.filter { it.id != openingStrikerId }.take(6).forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (openingNonStrikerId == p.id) ScoreSphereEmerald else Color(0xFFF1F5F9),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                openingNonStrikerId = p.id
                                                customNonStrikerName = p.name
                                            }
                                    ) {
                                        Text(
                                            text = p.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (openingNonStrikerId == p.id) Color.White else TextDark,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. BOWLER
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "3. Opening Bowler ($activeBowlTeamName):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        OutlinedTextField(
                            value = customBowlerName,
                            onValueChange = {
                                customBowlerName = it
                                openingBowlerId = bowlingSquad.find { p -> p.name.equals(it.trim(), ignoreCase = true) }?.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter bowler name") },
                            singleLine = true,
                            isError = isBowlerPlaceholder
                        )
                        if (bowlingSquad.isNotEmpty()) {
                            Text("Or select from $activeBowlTeamName:", fontSize = 11.sp, color = TextMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bowlingSquad.take(6).forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (openingBowlerId == p.id) Color(0xFF1D4ED8) else Color(0xFFF1F5F9),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                openingBowlerId = p.id
                                                customBowlerName = p.name
                                            }
                                    ) {
                                        Text(
                                            text = p.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (openingBowlerId == p.id) Color.White else TextDark,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isStrikerPlaceholder || isNonStrikerPlaceholder || isBowlerPlaceholder) {
                        Text(
                            text = "Generic placeholders (e.g. 'Batter 1') are prohibited. Please provide real player names.",
                            color = Color(0xFFDC2626),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val activeBatTeamId = if (match.currentInningsIndex == 1) match.innings1.battingTeamId else match.innings2.battingTeamId
                        val activeBowlTeamId = if (match.currentInningsIndex == 1) match.innings1.bowlingTeamId else match.innings2.bowlingTeamId

                        val finalStrikerId = openingStrikerId ?: run {
                            onAddPlayerToTeam?.invoke(activeBatTeamId, sName)
                            battingSquad.find { it.name.equals(sName, ignoreCase = true) }?.id ?: sName
                        }
                        val finalNonStrikerId = openingNonStrikerId ?: run {
                            onAddPlayerToTeam?.invoke(activeBatTeamId, nsName)
                            battingSquad.find { it.name.equals(nsName, ignoreCase = true) }?.id ?: nsName
                        }
                        val finalBowlerId = openingBowlerId ?: run {
                            onAddPlayerToTeam?.invoke(activeBowlTeamId, bName)
                            bowlingSquad.find { it.name.equals(bName, ignoreCase = true) }?.id ?: bName
                        }

                        onStartInnings?.invoke(finalStrikerId, finalNonStrikerId, finalBowlerId)
                    },
                    enabled = isValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScoreSphereEmerald,
                        disabledContainerColor = Color(0xFFCBD5E1)
                    )
                ) {
                    Text(if (match.status == MatchStatus.INNINGS_BREAK) "Start 2nd Innings" else "Start Innings")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (match.status == MatchStatus.INNINGS_BREAK) {
                        TextButton(onClick = onUndoLastBall) {
                            Text("Undo Last Ball", color = Color(0xFF1D4ED8))
                        }
                    }
                    TextButton(onClick = onBack) {
                        Text("Exit to Matches", color = TextMedium)
                    }
                }
            }
        )
    }

    if (showEditDeliveryDialog && deliveries.isNotEmpty()) {
        val lastDelivery = deliveries.last()
        val sName = battingSquad.find { it.id == lastDelivery.strikerId }?.name ?: striker?.name ?: "Striker"
        val bName = bowlingSquad.find { it.id == lastDelivery.bowlerId }?.name ?: bowler?.name ?: "Bowler"
        EditLastDeliveryDialog(
            delivery = lastDelivery,
            strikerName = sName,
            bowlerName = bName,
            onDismiss = { showEditDeliveryDialog = false },
            onConfirm = { runs, extraType, extraRuns, isWicket, wType, angle, dist, zone, pLen, pLin ->
                onEditLastBall?.invoke(runs, extraType, extraRuns, isWicket, wType, angle, dist, zone, pLen, pLin)
                showEditDeliveryDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditLastDeliveryDialog(
    delivery: Delivery,
    strikerName: String = "Striker",
    bowlerName: String = "Bowler",
    onDismiss: () -> Unit,
    onConfirm: (
        runsOffBat: Int,
        extraType: ExtraType,
        extraRuns: Int,
        isWicket: Boolean,
        wicketType: WicketType?,
        shotAngle: Float?,
        shotDistance: Float?,
        shotZone: String?,
        pitchLength: String?,
        pitchLine: String?
    ) -> Unit
) {
    var editedRuns by remember { mutableIntStateOf(delivery.runsOffBat) }
    var editedExtraType by remember { mutableStateOf(delivery.extraType) }
    var editedExtraRuns by remember { mutableIntStateOf(delivery.extraRuns) }
    var editedIsWicket by remember { mutableStateOf(delivery.isWicket) }
    var editedWicketType by remember { mutableStateOf(delivery.wicketType ?: WicketType.BOWLED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = ScoreSphereEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Edit Last Delivery",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Ball Info Header Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, SportCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "BALL OVER ${delivery.overNumber}.${delivery.ballInOver}",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = ScoreSphereEmerald
                        )
                        Text(
                            text = "$bowlerName to $strikerName",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextDark
                        )
                    }
                }

                // 1. Runs Off Bat Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Runs off bat:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 1, 2, 3, 4, 6).forEach { r ->
                            val isSel = editedRuns == r
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { editedRuns = r },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) ScoreSphereEmerald else Color.White,
                                border = BorderStroke(1.dp, if (isSel) ScoreSphereEmerald else SportCardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$r",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isSel) Color.White else TextDark
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Extra Type Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Extra Type:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDark
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExtraType.entries.forEach { et ->
                            val isSel = editedExtraType == et
                            val label = when (et) {
                                ExtraType.NONE -> "None"
                                ExtraType.WIDE -> "Wd"
                                ExtraType.NO_BALL -> "Nb"
                                ExtraType.BYE -> "Bye"
                                ExtraType.LEG_BYE -> "Lb"
                                ExtraType.PENALTY_BATTING -> "Pen(Bat)"
                                ExtraType.PENALTY_FIELDING -> "Pen(Fld)"
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        editedExtraType = et
                                        if (et != ExtraType.NONE && editedExtraRuns == 0) {
                                            editedExtraRuns = 1
                                        }
                                        if (et == ExtraType.NONE) {
                                            editedExtraRuns = 0
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) Color(0xFFD97706) else Color.White,
                                border = BorderStroke(1.dp, if (isSel) Color(0xFFD97706) else SportCardBorder)
                            ) {
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isSel) Color.White else TextDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (editedExtraType != ExtraType.NONE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Extra Runs (${editedExtraType.name}):",
                                fontSize = 12.sp,
                                color = TextMedium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { editedExtraRuns = (editedExtraRuns - 1).coerceAtLeast(1) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                }
                                Text(
                                    text = "$editedExtraRuns",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                IconButton(
                                    onClick = { editedExtraRuns = (editedExtraRuns + 1).coerceAtMost(7) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                }
                            }
                        }
                    }
                }

                // 3. Wicket Toggle
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { editedIsWicket = !editedIsWicket },
                        shape = RoundedCornerShape(10.dp),
                        color = if (editedIsWicket) Color(0xFFFEE2E2) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (editedIsWicket) Color(0xFFEF4444) else SportCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = if (editedIsWicket) Color(0xFFDC2626) else TextMedium,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (editedIsWicket) "Wicket on this delivery" else "No wicket fell",
                                    fontWeight = FontWeight.Bold,
                                    color = if (editedIsWicket) Color(0xFF991B1B) else TextDark,
                                    fontSize = 13.sp
                                )
                            }
                            Switch(
                                checked = editedIsWicket,
                                onCheckedChange = { editedIsWicket = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFFDC2626)
                                )
                            )
                        }
                    }

                    if (editedIsWicket) {
                        Text(
                            text = "Wicket Dismissal Method:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(WicketType.BOWLED, WicketType.CAUGHT, WicketType.LBW, WicketType.RUN_OUT, WicketType.STUMPED).forEach { wt ->
                                val isSel = editedWicketType == wt
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { editedWicketType = wt },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) Color(0xFFDC2626) else Color.White,
                                    border = BorderStroke(1.dp, if (isSel) Color(0xFFDC2626) else SportCardBorder)
                                ) {
                                    Text(
                                        text = wt.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.White else TextDark,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        editedRuns,
                        editedExtraType,
                        if (editedExtraType == ExtraType.NONE) 0 else editedExtraRuns,
                        editedIsWicket,
                        if (editedIsWicket) editedWicketType else null,
                        delivery.shotAngle,
                        delivery.shotDistance,
                        delivery.shotZone,
                        delivery.pitchLength,
                        delivery.pitchLine
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
            ) {
                Text("Update & Recalculate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMedium)
            }
        }
    )
}

@Composable
fun KeypadCardButton(
    modifier: Modifier = Modifier,
    mainText: String,
    subText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SportCardBorder),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = TextDark,
                maxLines = 1,
                softWrap = false
            )
            if (subText != null) {
                Text(
                    text = subText,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    color = TextMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun ExtraCardButton(
    modifier: Modifier = Modifier,
    mainText: String,
    subText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = KeypadExtraBg,
        border = BorderStroke(1.dp, KeypadExtraBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = mainText,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = KeypadExtraText,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subText,
                fontWeight = FontWeight.Normal,
                fontSize = 9.sp,
                color = KeypadExtraText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun BallIndicator(ballType: String) {
    when (ballType) {
        "dot" -> {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0F2FE)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E3A8A))
                )
            }
        }
        "4" -> {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ScoreSphereEmerald),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "4",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "4S",
                        color = Color(0xFFA7F3D0),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        "6" -> {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF581C87)),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "6",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "6S",
                        color = Color(0xFFE9D5FF),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        "W" -> {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDC2626)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "W",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        else -> {
            if (ballType.startsWith("Wd") || ballType.startsWith("Nb")) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KeypadExtraBg,
                    border = BorderStroke(1.dp, KeypadExtraBorder)
                ) {
                    Text(
                        text = ballType,
                        color = KeypadExtraText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, SportCardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ballType,
                        color = TextDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MatchCompletedResultView(
    match: CricketMatch,
    onViewScorecard: () -> Unit,
    onUndoLastBall: () -> Unit,
    onBackToMatches: () -> Unit
) {
    val summary = match.computeMatchResultSummary()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("match_result_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SportCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFDCFCE7),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC))
                ) {
                    Text(
                        text = "MATCH COMPLETED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFF065F46),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(if (summary.isTied) Color(0xFFF1F5F9) else Color(0xFFFEF3C7))
                        .border(
                            width = 1.5.dp,
                            color = if (summary.isTied) SportCardBorder else Color(0xFFF59E0B),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (summary.isTied) Icons.Default.Balance else Icons.Default.EmojiEvents,
                        contentDescription = if (summary.isTied) "Match Tied" else "Winner Trophy",
                        tint = if (summary.isTied) Color(0xFF475569) else Color(0xFFD97706),
                        modifier = Modifier.size(34.dp)
                    )
                }

                if (!summary.isTied && summary.winnerTeamName != null) {
                    Text(
                        text = "CONGRATULATIONS!",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = ScoreSphereEmerald,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = summary.headline,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = summary.marginText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = ScoreSphereEmerald,
                        textAlign = TextAlign.Center
                    )
                    if (summary.fullDescription.isNotBlank() && !summary.fullDescription.equals(summary.marginText, ignoreCase = true)) {
                        Text(
                            text = summary.fullDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Text(
                        text = "MATCH TIED",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Both teams scored the same number of runs.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextMedium,
                        textAlign = TextAlign.Center
                    )
                }

                HorizontalDivider(color = SportCardBorder)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatchResultScoreRow(
                        teamName = summary.firstInningsTeamName,
                        inningsLabel = "1st Innings",
                        scoreText = "${match.innings1.totalRuns}/${match.innings1.wickets}",
                        oversText = match.innings1.oversDisplayLabel,
                        isWinner = !summary.isTied && summary.winnerTeamId == summary.firstInningsTeamId
                    )
                    MatchResultScoreRow(
                        teamName = summary.secondInningsTeamName,
                        inningsLabel = "2nd Innings",
                        scoreText = "${match.innings2.totalRuns}/${match.innings2.wickets}",
                        oversText = match.innings2.oversDisplayLabel,
                        isWinner = !summary.isTied && summary.winnerTeamId == summary.secondInningsTeamId
                    )
                }
            }
        }

        Button(
            onClick = onViewScorecard,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("result_view_scorecard_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ScoreSphereEmerald,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Default.Assessment,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "View Full Scorecard",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onUndoLastBall,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("result_undo_last_ball_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFEFF6FF),
                    contentColor = Color(0xFF1D4ED8)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Undo Last Ball",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            OutlinedButton(
                onClick = onBackToMatches,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("result_back_to_matches_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SportCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = TextDark
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Back to Matches",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MatchResultScoreRow(
    teamName: String,
    inningsLabel: String,
    scoreText: String,
    oversText: String,
    isWinner: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isWinner) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (isWinner) Color(0xFF6EE7B7) else SportCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = teamName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Bold
                    ),
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = inningsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black
                    ),
                    color = if (isWinner) ScoreSphereEmerald else TextDark,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "($oversText)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

