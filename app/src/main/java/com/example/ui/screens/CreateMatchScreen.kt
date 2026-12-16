package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*

enum class MatchCreationMode {
    QUICK_LOCAL,
    TOURNAMENT_MATCH,
    SAVED_TEAMS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateMatchScreen(
    teams: List<Team>,
    tournaments: List<Tournament> = emptyList(),
    initialTournamentId: String? = null,
    getPlayersForTeam: (String) -> List<Player>,
    onCreateMatch: (String, String, String, MatchFormat, Int, String, TossDecision, String, String, String, String, String?) -> Unit,
    onQuickStartMatch: (String, String, Int, Int, TossDecision, String, String, String, String, String, String?) -> Unit,
    onBack: () -> Unit
) {
    // Mode selection: Quick Match vs Tournament Match vs Saved Teams
    var creationMode by remember {
        mutableStateOf(
            if (initialTournamentId != null && tournaments.any { it.id == initialTournamentId }) {
                MatchCreationMode.TOURNAMENT_MATCH
            } else {
                MatchCreationMode.QUICK_LOCAL
            }
        )
    }

    // Active tournament for Tournament Match mode
    var selectedTournamentId by remember {
        mutableStateOf(initialTournamentId ?: tournaments.firstOrNull()?.id ?: "")
    }
    val activeTournament = tournaments.find { it.id == selectedTournamentId } ?: tournaments.firstOrNull()

    // Quick Local Match States
    var teamANameInput by remember { mutableStateOf("Team A") }
    var teamBNameInput by remember { mutableStateOf("Team B") }
    var selectedOvers by remember { mutableIntStateOf(10) }
    var customOversText by remember { mutableStateOf("10") }
    var quickTossWinner by remember { mutableIntStateOf(1) } // 1 for Team A, 2 for Team B
    var quickTossDecision by remember { mutableStateOf(TossDecision.BAT) }
    var strikerNameInput by remember { mutableStateOf("") }
    var nonStrikerNameInput by remember { mutableStateOf("") }
    var bowlerNameInput by remember { mutableStateOf("") }
    var venueInput by remember { mutableStateOf("Local Pitch") }
    var tournamentInput by remember { mutableStateOf("Local League") }

    // Advanced / Saved Teams Mode States
    var teamAId by remember { mutableStateOf(teams.getOrNull(0)?.id ?: "") }
    var teamBId by remember { mutableStateOf(teams.getOrNull(1)?.id ?: "") }
    var advTossWinnerId by remember { mutableStateOf(teamAId) }
    var advTossDecision by remember { mutableStateOf(TossDecision.BAT) }

    // Tournament mode teams (Restricted ONLY to participating teams in selected tournament!)
    val eligibleTournamentTeams = remember(activeTournament, teams) {
        if (activeTournament == null) emptyList()
        else teams.filter { it.id in activeTournament.participatingTeamIds }
    }
    var tourTeamAId by remember(activeTournament) {
        mutableStateOf(eligibleTournamentTeams.getOrNull(0)?.id ?: "")
    }
    var tourTeamBId by remember(activeTournament) {
        mutableStateOf(eligibleTournamentTeams.getOrNull(1)?.id ?: "")
    }
    var tourTossWinnerIndex by remember { mutableIntStateOf(1) }
    var tourTossDecision by remember { mutableStateOf(TossDecision.BAT) }

    val teamAPlayers = getPlayersForTeam(teamAId)
    val teamBPlayers = getPlayersForTeam(teamBId)

    val advBattingTeamId = if (advTossWinnerId == teamAId) {
        if (advTossDecision == TossDecision.BAT) teamAId else teamBId
    } else {
        if (advTossDecision == TossDecision.BAT) teamBId else teamAId
    }
    val advBowlingTeamId = if (advBattingTeamId == teamAId) teamBId else teamAId

    val advBattingSquad = if (advBattingTeamId == teamAId) teamAPlayers else teamBPlayers
    val advBowlingSquad = if (advBowlingTeamId == teamAId) teamAPlayers else teamBPlayers

    var advStrikerId by remember(advBattingTeamId) { mutableStateOf(advBattingSquad.getOrNull(0)?.id ?: "") }
    var advNonStrikerId by remember(advBattingTeamId) { mutableStateOf(advBattingSquad.getOrNull(1)?.id ?: "") }
    var advBowlerId by remember(advBowlingTeamId) { mutableStateOf(advBowlingSquad.getOrNull(0)?.id ?: "") }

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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextDark
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start New Match",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Configure custom overs, toss winner & innings setup",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
            contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 3-Way Mode Selector (High Contrast)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SportCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val minTabWidth = ((maxWidth - 16.dp) / 3f).coerceAtLeast(106.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                MatchCreationMode.QUICK_LOCAL to "⚡ Quick Match",
                                MatchCreationMode.TOURNAMENT_MATCH to "🏆 Tournament",
                                MatchCreationMode.SAVED_TEAMS to "🛡️ Club Teams"
                            ).forEach { (mode, label) ->
                                val isSelected = creationMode == mode
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = minTabWidth)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ScoreSphereEmerald else Color.Transparent)
                                        .clickable { creationMode = mode }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isSelected) Color.White else TextMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (creationMode) {
                MatchCreationMode.QUICK_LOCAL -> {
                    // --- QUICK LOCAL MATCH (High Contrast Card) ---
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SportCardBg),
                            border = BorderStroke(1.dp, SportCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = ScoreSphereEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Instant Local Match (On-the-Fly)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark
                                    )
                                }

                                Text(
                                    text = "Start scoring immediately. No squads or pre-registered players required! You can add and rename players anytime during the match.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMedium
                                )

                                // Team Names
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = teamANameInput,
                                        onValueChange = { teamANameInput = it },
                                        label = { Text("Team 1 Name") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("team_a_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = teamBNameInput,
                                        onValueChange = { teamBNameInput = it },
                                        label = { Text("Team 2 Name") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("team_b_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true
                                    )
                                }

                                // Custom Match Overs Section
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Match Overs",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFE8F5E9)
                                        ) {
                                            Text(
                                                text = "$selectedOvers Overs / Innings",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ScoreSphereEmerald,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Quick Preset Overs Chips
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(2, 5, 10, 15, 20, 50).forEach { ov ->
                                            val isSel = selectedOvers == ov
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSel) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, if (isSel) ScoreSphereEmerald else SportCardBorder),
                                                modifier = Modifier
                                                    .widthIn(min = 48.dp)
                                                    .clickable {
                                                        selectedOvers = ov
                                                        customOversText = "$ov"
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$ov Ov",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isSel) Color.White else TextDark,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Custom Overs Numeric Stepper & Direct Input
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, SportCardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Custom Overs (1 - 50)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "Type any overs or use - / +",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMedium,
                                                    fontSize = 11.sp
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                // Decrement Button
                                                IconButton(
                                                    onClick = {
                                                        if (selectedOvers > 1) {
                                                            selectedOvers -= 1
                                                            customOversText = "$selectedOvers"
                                                        }
                                                    },
                                                    enabled = selectedOvers > 1,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(if (selectedOvers > 1) Color.White else Color(0xFFE2E8F0))
                                                        .border(1.dp, SportCardBorder, CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Remove,
                                                        contentDescription = "Decrease Overs",
                                                        tint = if (selectedOvers > 1) TextDark else Color(0xFF94A3B8),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                // Numeric Direct Input Field
                                                OutlinedTextField(
                                                    value = customOversText,
                                                    onValueChange = { input ->
                                                        val filtered = input.filter { it.isDigit() }.take(2)
                                                        customOversText = filtered
                                                        filtered.toIntOrNull()?.let { num ->
                                                            if (num in 1..50) {
                                                                selectedOvers = num
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .width(62.dp)
                                                        .height(48.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Black,
                                                        textAlign = TextAlign.Center,
                                                        color = TextDark
                                                    ),
                                                    singleLine = true
                                                )

                                                // Increment Button
                                                IconButton(
                                                    onClick = {
                                                        if (selectedOvers < 50) {
                                                            selectedOvers += 1
                                                            customOversText = "$selectedOvers"
                                                        }
                                                    },
                                                    enabled = selectedOvers < 50,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(if (selectedOvers < 50) Color.White else Color(0xFFE2E8F0))
                                                        .border(1.dp, SportCardBorder, CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "Increase Overs",
                                                        tint = if (selectedOvers < 50) TextDark else Color(0xFF94A3B8),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Toss Winner & Decision (High Contrast)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Toss Winner & Decision",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark
                                    )
                                    val displayA = teamANameInput.ifBlank { "Team 1" }
                                    val displayB = teamBNameInput.ifBlank { "Team 2" }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (quickTossWinner == 1) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, if (quickTossWinner == 1) ScoreSphereEmerald else SportCardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { quickTossWinner = 1 }
                                        ) {
                                            Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "🪙 $displayA won toss",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (quickTossWinner == 1) Color.White else TextDark,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (quickTossWinner == 2) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, if (quickTossWinner == 2) ScoreSphereEmerald else SportCardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { quickTossWinner = 2 }
                                        ) {
                                            Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "🪙 $displayB won toss",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (quickTossWinner == 2) Color.White else TextDark,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (quickTossDecision == TossDecision.BAT) Color(0xFFD97706) else Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, if (quickTossDecision == TossDecision.BAT) Color(0xFFD97706) else SportCardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { quickTossDecision = TossDecision.BAT }
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "Elected to BAT 🏏",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                                    color = if (quickTossDecision == TossDecision.BAT) Color.White else TextDark,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (quickTossDecision == TossDecision.BOWL) Color(0xFF2563EB) else Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, if (quickTossDecision == TossDecision.BOWL) Color(0xFF2563EB) else SportCardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { quickTossDecision = TossDecision.BOWL }
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "Elected to BOWL ⚾",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                                    color = if (quickTossDecision == TossDecision.BOWL) Color.White else TextDark,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                val displayA = teamANameInput.trim().ifBlank { "Team 1" }
                                val displayB = teamBNameInput.trim().ifBlank { "Team 2" }

                                val quickBattingTeamName = if (quickTossWinner == 1) {
                                    if (quickTossDecision == TossDecision.BAT) displayA else displayB
                                } else {
                                    if (quickTossDecision == TossDecision.BAT) displayB else displayA
                                }
                                val quickBowlingTeamName = if (quickBattingTeamName == displayA) displayB else displayA

                                // --- OPENING PLAYERS REQUIREMENT ---
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Opening Players (Required)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark
                                    )
                                    Text(
                                        text = "Please enter real opening players for $quickBattingTeamName (Batting) and $quickBowlingTeamName (Bowling).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium
                                    )

                                    // Striker Input
                                    OutlinedTextField(
                                        value = strikerNameInput,
                                        onValueChange = { strikerNameInput = it },
                                        label = { Text("Opening Striker ($quickBattingTeamName)") },
                                        placeholder = { Text("e.g. Babar Azam or Ali") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_opening_striker")
                                    )

                                    // Non-Striker Input
                                    val isSameBatter = strikerNameInput.trim().isNotBlank() &&
                                            strikerNameInput.trim().equals(nonStrikerNameInput.trim(), ignoreCase = true)
                                    OutlinedTextField(
                                        value = nonStrikerNameInput,
                                        onValueChange = { nonStrikerNameInput = it },
                                        label = { Text("Opening Non-Striker ($quickBattingTeamName)") },
                                        placeholder = { Text("e.g. Mohammad Rizwan or Ahmed") },
                                        singleLine = true,
                                        isError = isSameBatter,
                                        modifier = Modifier.fillMaxWidth().testTag("input_opening_non_striker")
                                    )
                                    if (isSameBatter) {
                                        Text(
                                            text = "Opening striker and non-striker cannot be the same player!",
                                            color = Color(0xFFDC2626),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    // Bowler Input
                                    OutlinedTextField(
                                        value = bowlerNameInput,
                                        onValueChange = { bowlerNameInput = it },
                                        label = { Text("Opening Bowler ($quickBowlingTeamName)") },
                                        placeholder = { Text("e.g. Shaheen Afridi or Usman") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_opening_bowler")
                                    )
                                }

                                val sTrim = strikerNameInput.trim()
                                val nsTrim = nonStrikerNameInput.trim()
                                val bTrim = bowlerNameInput.trim()
                                val hasPlaceholder = listOf("batter 1", "batter 2", "bowler 1", "player 1", "player 2").any {
                                    sTrim.equals(it, ignoreCase = true) || nsTrim.equals(it, ignoreCase = true) || bTrim.equals(it, ignoreCase = true)
                                }
                                val isQuickPlayersValid = sTrim.isNotBlank() &&
                                        nsTrim.isNotBlank() &&
                                        bTrim.isNotBlank() &&
                                        !sTrim.equals(nsTrim, ignoreCase = true) &&
                                        !hasPlaceholder

                                if (hasPlaceholder) {
                                    Text(
                                        text = "Please enter real player names instead of placeholder names.",
                                        color = Color(0xFFDC2626),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                } else if (!isQuickPlayersValid && (sTrim.isNotBlank() || nsTrim.isNotBlank() || bTrim.isNotBlank())) {
                                    Text(
                                        text = "All 3 opening players must be entered and batters must be distinct.",
                                        color = Color(0xFFD97706),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }

                                // Start Match Button (Disabled until required players are valid!)
                                Button(
                                    onClick = {
                                        onQuickStartMatch(
                                            teamANameInput.trim(),
                                            teamBNameInput.trim(),
                                            selectedOvers,
                                            quickTossWinner,
                                            quickTossDecision,
                                            sTrim,
                                            nsTrim,
                                            bTrim,
                                            venueInput.trim(),
                                            tournamentInput.trim(),
                                            null
                                        )
                                    },
                                    enabled = isQuickPlayersValid,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("quick_start_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ScoreSphereEmerald,
                                        contentColor = Color.White,
                                        disabledContainerColor = Color(0xFFCBD5E1),
                                        disabledContentColor = Color(0xFF64748B)
                                    )
                                ) {
                                    Text(
                                        text = if (isQuickPlayersValid) "START LOCAL MATCH NOW 🏏" else "ENTER REQUIRED PLAYERS TO START",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                MatchCreationMode.TOURNAMENT_MATCH -> {
                    // --- TOURNAMENT MATCH (High Contrast Card) ---
                    if (tournaments.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = SportCardBg),
                                border = BorderStroke(1.dp, SportCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("🏆", fontSize = 32.sp)
                                    Text(
                                        text = "No Tournaments Available",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark
                                    )
                                    Text(
                                        text = "Create a tournament first in the Tournaments tab to play official matches where only selected teams compete for standings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (activeTournament != null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = SportCardBg),
                                border = BorderStroke(1.dp, SportCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ScoreSphereEmerald)
                                        Text(
                                            text = "Official Tournament Match",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextDark
                                        )
                                    }

                                    // Tournament Picker Pills
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Select Tournament:",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextDark
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            tournaments.forEach { tour ->
                                                val isSel = tour.id == activeTournament.id
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSel) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (isSel) ScoreSphereEmerald else SportCardBorder),
                                                    modifier = Modifier.clickable {
                                                        selectedTournamentId = tour.id
                                                    }
                                                ) {
                                                    Text(
                                                        text = tour.name,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isSel) Color.White else TextDark,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Crucial rule callout banner
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFE8F5E9),
                                        border = BorderStroke(1.dp, ScoreSphereEmerald.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = ScoreSphereEmerald, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Tournament Rule: Only the ${activeTournament.participatingTeamIds.size} selected teams of '${activeTournament.name}' can play in this match (${activeTournament.totalOvers} Overs).",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                color = ScoreSphereEmerald
                                            )
                                        }
                                    }

                                    if (eligibleTournamentTeams.size < 2) {
                                        Text(
                                            text = "This tournament currently has less than 2 selected teams. Please add more teams to this tournament from the Tournaments tab.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFDC2626)
                                        )
                                    } else {
                                        // Team A Picker (Only eligible tournament teams)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Team A (Select from tournament teams):",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextDark
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                eligibleTournamentTeams.forEach { team ->
                                                    val isSel = team.id == tourTeamAId
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                                        border = BorderStroke(1.dp, if (isSel) ScoreSphereEmerald else SportCardBorder),
                                                        modifier = Modifier.clickable {
                                                            tourTeamAId = team.id
                                                            if (tourTeamBId == team.id) {
                                                                tourTeamBId = eligibleTournamentTeams.firstOrNull { it.id != team.id }?.id ?: ""
                                                            }
                                                        }
                                                    ) {
                                                        Text(
                                                            text = team.name,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = if (isSel) Color.White else TextDark,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Team B Picker (Only eligible tournament teams)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Team B (Select from tournament teams):",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextDark
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                eligibleTournamentTeams.filter { it.id != tourTeamAId }.forEach { team ->
                                                    val isSel = team.id == tourTeamBId
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) Color(0xFF2563EB) else Color(0xFFF8FAFC),
                                                        border = BorderStroke(1.dp, if (isSel) Color(0xFF2563EB) else SportCardBorder),
                                                        modifier = Modifier.clickable { tourTeamBId = team.id }
                                                    ) {
                                                        Text(
                                                            text = team.name,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = if (isSel) Color.White else TextDark,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Toss Winner & Decision
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Toss Winner & Decision:",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = TextDark
                                            )
                                            val tAName = eligibleTournamentTeams.find { it.id == tourTeamAId }?.name ?: "Team A"
                                            val tBName = eligibleTournamentTeams.find { it.id == tourTeamBId }?.name ?: "Team B"

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (tourTossWinnerIndex == 1) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (tourTossWinnerIndex == 1) ScoreSphereEmerald else SportCardBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { tourTossWinnerIndex = 1 }
                                                ) {
                                                    Text(
                                                        text = "🪙 $tAName won toss",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (tourTossWinnerIndex == 1) Color.White else TextDark,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (tourTossWinnerIndex == 2) ScoreSphereEmerald else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (tourTossWinnerIndex == 2) ScoreSphereEmerald else SportCardBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { tourTossWinnerIndex = 2 }
                                                ) {
                                                    Text(
                                                        text = "🪙 $tBName won toss",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (tourTossWinnerIndex == 2) Color.White else TextDark,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (tourTossDecision == TossDecision.BAT) Color(0xFFD97706) else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (tourTossDecision == TossDecision.BAT) Color(0xFFD97706) else SportCardBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { tourTossDecision = TossDecision.BAT }
                                                ) {
                                                    Text(
                                                        text = "Elected to BAT 🏏",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (tourTossDecision == TossDecision.BAT) Color.White else TextDark,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (tourTossDecision == TossDecision.BOWL) Color(0xFF2563EB) else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (tourTossDecision == TossDecision.BOWL) Color(0xFF2563EB) else SportCardBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { tourTossDecision = TossDecision.BOWL }
                                                ) {
                                                    Text(
                                                        text = "Elected to BOWL ⚾",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (tourTossDecision == TossDecision.BOWL) Color.White else TextDark,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val tourBatTeamId = if (tourTossWinnerIndex == 1) {
                                            if (tourTossDecision == TossDecision.BAT) tourTeamAId else tourTeamBId
                                        } else {
                                            if (tourTossDecision == TossDecision.BAT) tourTeamBId else tourTeamAId
                                        }
                                        val tourBowlTeamId = if (tourBatTeamId == tourTeamAId) tourTeamBId else tourTeamAId
                                        val tBat = eligibleTournamentTeams.find { it.id == tourBatTeamId }
                                        val tBowl = eligibleTournamentTeams.find { it.id == tourBowlTeamId }
                                        val tourBatPlayers = getPlayersForTeam(tourBatTeamId)
                                        val tourBowlPlayers = getPlayersForTeam(tourBowlTeamId)

                                        var tourStriker by remember(tourBatTeamId) { mutableStateOf(tourBatPlayers.getOrNull(0)?.name ?: "") }
                                        var tourNonStriker by remember(tourBatTeamId) { mutableStateOf(tourBatPlayers.getOrNull(1)?.name ?: "") }
                                        var tourBowler by remember(tourBowlTeamId) { mutableStateOf(tourBowlPlayers.getOrNull(0)?.name ?: "") }

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Opening Players (${tBat?.name ?: "Batting"} vs ${tBowl?.name ?: "Bowling"})", fontWeight = FontWeight.Bold, color = TextDark)
                                            OutlinedTextField(
                                                value = tourStriker,
                                                onValueChange = { tourStriker = it },
                                                label = { Text("Striker (${tBat?.name ?: ""})") },
                                                placeholder = { Text("Enter striker name") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = tourNonStriker,
                                                onValueChange = { tourNonStriker = it },
                                                label = { Text("Non-Striker (${tBat?.name ?: ""})") },
                                                placeholder = { Text("Enter non-striker name") },
                                                singleLine = true,
                                                isError = tourStriker.isNotBlank() && tourStriker.equals(tourNonStriker, ignoreCase = true),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = tourBowler,
                                                onValueChange = { tourBowler = it },
                                                label = { Text("Bowler (${tBowl?.name ?: ""})") },
                                                placeholder = { Text("Enter bowler name") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        val isTourValid = tourStriker.trim().isNotBlank() &&
                                                tourNonStriker.trim().isNotBlank() &&
                                                tourBowler.trim().isNotBlank() &&
                                                !tourStriker.trim().equals(tourNonStriker.trim(), ignoreCase = true)

                                        // Launch Tournament Match Button
                                        Button(
                                            onClick = {
                                                val tA = eligibleTournamentTeams.find { it.id == tourTeamAId }
                                                val tB = eligibleTournamentTeams.find { it.id == tourTeamBId }
                                                if (tA != null && tB != null && isTourValid) {
                                                    onQuickStartMatch(
                                                        tA.name,
                                                        tB.name,
                                                        activeTournament.totalOvers,
                                                        tourTossWinnerIndex,
                                                        tourTossDecision,
                                                        tourStriker.trim(),
                                                        tourNonStriker.trim(),
                                                        tourBowler.trim(),
                                                        activeTournament.venue,
                                                        activeTournament.name,
                                                        activeTournament.id
                                                    )
                                                }
                                            },
                                            enabled = isTourValid,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("start_tournament_match_confirm_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ScoreSphereEmerald,
                                                contentColor = Color.White,
                                                disabledContainerColor = Color(0xFFCBD5E1),
                                                disabledContentColor = Color(0xFF64748B)
                                            )
                                        ) {
                                            Text(
                                                text = if (isTourValid) "START TOURNAMENT MATCH 🏆" else "SELECT OPENING PLAYERS",
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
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

                MatchCreationMode.SAVED_TEAMS -> {
                    // --- SAVED REGISTERED CLUBS (High Contrast Card) ---
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SportCardBg),
                            border = BorderStroke(1.dp, SportCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Select Registered Teams",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextDark
                                )

                                if (teams.isEmpty()) {
                                    Text(
                                        text = "No saved teams yet. Use '⚡ Quick Match' tab above to start right away, or create teams in the Teams tab.",
                                        color = Color(0xFFD97706),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                } else {
                                    Text("Team A:", style = MaterialTheme.typography.labelSmall, color = TextMedium)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        teams.forEach { team ->
                                            FilterChip(
                                                selected = teamAId == team.id,
                                                onClick = { teamAId = team.id },
                                                label = {
                                                    Text(
                                                        text = team.name,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Text("Team B:", style = MaterialTheme.typography.labelSmall, color = TextMedium)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        teams.filter { it.id != teamAId }.forEach { team ->
                                            FilterChip(
                                                selected = teamBId == team.id,
                                                onClick = { teamBId = team.id },
                                                label = {
                                                    Text(
                                                        text = team.name,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (teams.size >= 2) {
                        item {
                            val sId = advStrikerId.ifBlank { advBattingSquad.firstOrNull()?.id ?: "" }
                            val nsId = advNonStrikerId.ifBlank { advBattingSquad.getOrNull(1)?.id ?: "" }
                            val bId = advBowlerId.ifBlank { advBowlingSquad.firstOrNull()?.id ?: "" }
                            val isAdvValid = sId.isNotBlank() && nsId.isNotBlank() && sId != nsId && bId.isNotBlank()

                            if (!isAdvValid && sId.isNotBlank() && sId == nsId) {
                                Text(
                                    text = "Opening striker and non-striker cannot be the same player!",
                                    color = Color(0xFFDC2626),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    if (isAdvValid) {
                                        onCreateMatch(
                                            teamAId, teamBId, venueInput, MatchFormat.T20, selectedOvers,
                                            advTossWinnerId, advTossDecision, sId, nsId, bId, tournamentInput, null
                                        )
                                    }
                                },
                                enabled = isAdvValid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScoreSphereEmerald,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFFCBD5E1),
                                    disabledContentColor = Color(0xFF64748B)
                                )
                            ) {
                                Text(
                                    text = if (isAdvValid) "START CLUB MATCH" else "SELECT DISTINCT PLAYERS",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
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
}
