package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.components.ScoreSphereActionButton
import com.example.ui.components.ScoreSphereOutlinedActionButton
import com.example.ui.theme.*

@Composable
fun TournamentsScreen(
    tournaments: List<Tournament>,
    selectedTournamentId: String?,
    allTeams: List<Team>,
    onSelectTournament: (String) -> Unit,
    onCreateTournament: (name: String, shortCode: String, venue: String, format: MatchFormat, overs: Int, teamIds: List<String>, desc: String) -> Unit,
    onAddTeamToTournament: (tournamentId: String, teamId: String) -> Unit,
    getStandings: (String) -> List<TeamStanding>,
    getTournamentMatches: (String) -> List<CricketMatch>,
    getTournamentBatterLeaders: ((String) -> List<TournamentCapLeader>)? = null,
    getTournamentBowlerLeaders: ((String) -> List<TournamentCapLeader>)? = null,
    onStartTournamentMatch: (tournamentId: String, teamAId: String, teamBId: String, overs: Int, tossWinnerTeamIndex: Int, tossDecision: TossDecision) -> Unit,
    onLiveScoringClicked: (String) -> Unit,
    onViewScorecardClicked: (String) -> Unit,
    onBack: () -> Unit
) {
    // Determine active tournament
    val activeTournament = tournaments.find { it.id == selectedTournamentId }
        ?: tournaments.firstOrNull()

    // Sub-tab selection: 0 = Points Table, 1 = Matches, 2 = Participating Teams
    var selectedSubTab by remember { mutableIntStateOf(0) }

    // Dialogs
    var showCreateTournamentDialog by remember { mutableStateOf(false) }
    var showStartTournamentMatchDialog by remember { mutableStateOf(false) }
    var showAddTeamDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CricketBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CricketCardBg)
                                .border(1.dp, CricketCardBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Tournaments & Leagues",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text("🏆", fontSize = 17.sp)
                            }
                            Text(
                                text = "Standings • Teams • Points Table",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Create Tournament Button (always single line)
                    ScoreSphereActionButton(
                        text = "New League",
                        onClick = { showCreateTournamentDialog = true },
                        icon = Icons.Default.Add,
                        containerColor = ScoreSphereEmerald,
                        contentColor = Color.White,
                        cornerRadius = 12.dp,
                        horizontalPadding = 12.dp,
                        fontSizeSp = 12.5f,
                        modifier = Modifier.testTag("create_tournament_button")
                    )
                }

                // Horizontal Tournament Chips Selector
                if (tournaments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tournaments.forEach { tour ->
                            val isSelected = tour.id == activeTournament?.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) ElectricMintSubtle else CricketCardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ElectricMint else CricketCardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectTournament(tour.id) }
                                    .testTag("tournament_tab_${tour.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (isSelected) ElectricMint else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tour.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) ElectricMint else TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) ElectricMint.copy(alpha = 0.25f) else Color(0xFF263238),
                                        modifier = Modifier.padding(start = 2.dp)
                                    ) {
                                        Text(
                                            text = "${tour.participatingTeamIds.size} Teams",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isSelected) ElectricMint else TextSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = CricketBg
    ) { innerPadding ->
        if (tournaments.isEmpty()) {
            // Empty State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                    border = BorderStroke(1.dp, CricketCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ElectricMintSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = ElectricMint,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = "No Tournaments Created Yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Organize customized cricket tournaments where only selected teams can play matches, track rankings, and calculate real-time net run rate (NRR).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { showCreateTournamentDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text(
                                text = "Create First Tournament 🏆",
                                fontWeight = FontWeight.Bold,
                                color = ScoreSphereGreenDeep
                            )
                        }
                    }
                }
            }
        } else if (activeTournament != null) {
            val standings = getStandings(activeTournament.id)
            val tournamentMatches = getTournamentMatches(activeTournament.id)
            val tournamentTeams = allTeams.filter { it.id in activeTournament.participatingTeamIds }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Tournament Hero Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                        border = BorderStroke(1.dp, CricketCardBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF0F2B1D),
                                            CricketCardBg
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ElectricMintSubtle,
                                            border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = activeTournament.shortCode.ifBlank { "SPL" },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = ElectricMint,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0x33FFB300)
                                        ) {
                                            Text(
                                                text = "${activeTournament.totalOvers} Overs (${activeTournament.format.name})",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = FlareAmber,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0x3300E676)
                                    ) {
                                        Text(
                                            text = "• ACTIVE LEAGUE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp
                                            ),
                                            color = ElectricMint,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = activeTournament.name,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = (-0.5).sp
                                        ),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${activeTournament.venue} • Edition ${activeTournament.edition}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (activeTournament.description.isNotBlank()) {
                                        Text(
                                            text = activeTournament.description,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = TextSecondary.copy(alpha = 0.8f),
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }

                                // Metrics Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0A130E))
                                        .border(1.dp, CricketCardBorder, RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${activeTournament.participatingTeamIds.size}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ElectricMint
                                        )
                                        Text(
                                            text = "Teams",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(30.dp)
                                            .background(CricketCardBorder)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${tournamentMatches.size}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Matches",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(30.dp)
                                            .background(CricketCardBorder)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        val completedCount = tournamentMatches.count { it.status == MatchStatus.COMPLETED }
                                        Text(
                                            text = "$completedCount",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = FlareAmber
                                        )
                                        Text(
                                            text = "Completed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                // Crucial Action: Start Tournament Match with ONLY selected teams
                                Button(
                                    onClick = { showStartTournamentMatchDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("start_tournament_match_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricMint,
                                        contentColor = ScoreSphereGreenDeep
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsCricket,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Play Tournament Match 🏏",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Sub Tabs: Points Table | Matches | Teams | Caps (scrollable single-line pills)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CricketCardBg,
                        border = BorderStroke(1.dp, CricketCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val tabs = listOf(
                                "📊 Points",
                                "🏏 Matches (${tournamentMatches.size})",
                                "🛡️ Teams (${tournamentTeams.size})",
                                "👑 Caps"
                            )

                            tabs.forEachIndexed { index, title ->
                                val isSelected = selectedSubTab == index
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ElectricMint else Color.Transparent)
                                        .clickable { selectedSubTab = index }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) ScoreSphereGreenDeep else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Tab Contents
                when (selectedSubTab) {
                    0 -> {
                        // --- POINTS TABLE TAB ---
                        item {
                            PointsTableHeader()
                        }

                        if (standings.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CricketCardBg,
                                    border = BorderStroke(1.dp, CricketCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("📋", fontSize = 28.sp)
                                        Text(
                                            text = "No Standings Recorded",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Play matches between the selected teams to populate the points table and NRR standings.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(standings) { standing ->
                                TeamStandingRowCard(standing = standing)
                            }

                            // Rules & Qualification Guide Card
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF0F1A14),
                                    border = BorderStroke(1.dp, CricketCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(ElectricMint)
                                            )
                                            Text(
                                                text = "POINTS & RANKING SYSTEM",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                                color = ElectricMint
                                            )
                                        }
                                        Text(
                                            text = "• Win: 2 pts • Tie/No Result: 1 pt • Loss: 0 pt",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "• NRR = (Runs Scored / Overs Faced) - (Runs Conceded / Overs Bowled)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "• Top 2 teams (highlighted in emerald) advance to the tournament finals.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = Color(0xFF81C784)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // --- MATCHES TAB ---
                        if (tournamentMatches.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CricketCardBg,
                                    border = BorderStroke(1.dp, CricketCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("🏏", fontSize = 28.sp)
                                        Text(
                                            text = "No Matches In This Tournament",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Schedule a tournament match between two of the selected teams.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { showStartTournamentMatchDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = ElectricMint),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = "Start Tournament Match",
                                                fontWeight = FontWeight.Bold,
                                                color = ScoreSphereGreenDeep
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(tournamentMatches) { match ->
                                TournamentMatchItemCard(
                                    match = match,
                                    onLiveScoringClicked = { onLiveScoringClicked(match.id) },
                                    onViewScorecardClicked = { onViewScorecardClicked(match.id) }
                                )
                            }
                        }
                    }

                    2 -> {
                        // --- PARTICIPATING TEAMS TAB ---
                        item {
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
                                        text = "Selected Tournament Teams",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Only these ${tournamentTeams.size} teams can play in this tournament",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                ScoreSphereOutlinedActionButton(
                                    text = "Add Team",
                                    onClick = { showAddTeamDialog = true },
                                    icon = Icons.Default.Add,
                                    accentColor = ElectricMint,
                                    cornerRadius = 12.dp,
                                    horizontalPadding = 12.dp,
                                    fontSizeSp = 12f
                                )
                            }
                        }

                        items(tournamentTeams) { team ->
                            TournamentTeamCard(team = team)
                        }
                    }

                    3 -> {
                        // --- LEADERBOARDS & CAPS TAB ---
                        val batterLeaders = activeTournament?.let { getTournamentBatterLeaders?.invoke(it.id) } ?: emptyList()
                        val bowlerLeaders = activeTournament?.let { getTournamentBowlerLeaders?.invoke(it.id) } ?: emptyList()

                        item {
                            TournamentCapsSection(
                                batterLeaders = batterLeaders,
                                bowlerLeaders = bowlerLeaders
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Create Tournament Modal Dialog ---
    if (showCreateTournamentDialog) {
        CreateTournamentDialog(
            allTeams = allTeams,
            onDismiss = { showCreateTournamentDialog = false },
            onCreate = { name, shortCode, venue, format, overs, teamIds, desc ->
                onCreateTournament(name, shortCode, venue, format, overs, teamIds, desc)
                showCreateTournamentDialog = false
            }
        )
    }

    // --- Start Tournament Match Modal Dialog ---
    if (showStartTournamentMatchDialog && activeTournament != null) {
        val eligibleTeams = allTeams.filter { it.id in activeTournament.participatingTeamIds }
        StartTournamentMatchDialog(
            tournament = activeTournament,
            eligibleTeams = eligibleTeams,
            onDismiss = { showStartTournamentMatchDialog = false },
            onStartMatch = { teamAId, teamBId, overs, tossWinIndex, tossDec ->
                onStartTournamentMatch(activeTournament.id, teamAId, teamBId, overs, tossWinIndex, tossDec)
                showStartTournamentMatchDialog = false
            }
        )
    }

    // --- Add Team to Tournament Modal Dialog ---
    if (showAddTeamDialog && activeTournament != null) {
        val availableTeamsToAdd = allTeams.filter { it.id !in activeTournament.participatingTeamIds }
        AddTeamToTournamentDialog(
            availableTeams = availableTeamsToAdd,
            onDismiss = { showAddTeamDialog = false },
            onAddTeam = { teamId ->
                onAddTeamToTournament(activeTournament.id, teamId)
                showAddTeamDialog = false
            }
        )
    }
}

// -----------------------------------------------------------------------------
// Points Table Components
// -----------------------------------------------------------------------------

@Composable
fun PointsTableHeader() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0F1B14),
        border = BorderStroke(1.dp, CricketCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val metrics = computeResponsiveMetrics(maxWidth.value)
            val statW = metrics.tableMetricCompactDp.dp
            val ptsW = (metrics.tableMetricCompactDp + 10f).dp
            val nrrW = metrics.tableNrrWidthDp.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.cardInnerPaddingDp.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.width(statW)
                )
                Text(
                    text = "TEAM",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = "P",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.width(statW),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "W",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.width(statW),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "L",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.width(statW),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "PTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = ElectricMint,
                    modifier = Modifier.width(ptsW),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "NRR",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.width(nrrW),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
fun TeamStandingRowCard(standing: TeamStanding) {
    var expanded by remember { mutableStateOf(false) }
    val isQualifying = standing.rank <= 2

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .testTag("standing_row_${standing.teamShort}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isQualifying) Color(0xFF132A1E) else CricketCardBg
        ),
        border = BorderStroke(
            1.dp,
            if (isQualifying) ElectricMint.copy(alpha = 0.4f) else CricketCardBorder
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val metrics = computeResponsiveMetrics(maxWidth.value)
            val statW = metrics.tableMetricCompactDp.dp
            val ptsW = (metrics.tableMetricCompactDp + 10f).dp
            val nrrW = metrics.tableNrrWidthDp.dp

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.cardInnerPaddingDp.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rank with qualification badge
                    Box(
                        modifier = Modifier.width(statW),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (isQualifying) {
                            Surface(
                                shape = CircleShape,
                                color = ElectricMint,
                                modifier = Modifier.size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${standing.rank}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = ScoreSphereGreenDeep
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${standing.rank}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextSecondary
                            )
                        }
                    }

                    // Team Crest & Name
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val parsedColor = try {
                            Color(android.graphics.Color.parseColor(standing.teamColorHex))
                        } catch (e: Exception) {
                            ScoreSphereGreen
                        }

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(parsedColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = standing.teamShort.take(2),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = standing.teamName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Recent Form Chips
                            if (standing.recentForm.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    standing.recentForm.takeLast(4).forEach { res ->
                                        val isWin = res == "W"
                                        val isLoss = res == "L"
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isWin) Color(0xFF00E676)
                                                    else if (isLoss) Color(0xFFEF4444)
                                                    else Color(0xFFFFB300)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = res,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // P (Played)
                    Text(
                        text = "${standing.played}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        modifier = Modifier.width(statW),
                        textAlign = TextAlign.Center
                    )

                    // W (Won)
                    Text(
                        text = "${standing.won}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (standing.won > 0) Color(0xFF81C784) else TextSecondary,
                        modifier = Modifier.width(statW),
                        textAlign = TextAlign.Center
                    )

                    // L (Lost)
                    Text(
                        text = "${standing.lost}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (standing.lost > 0) Color(0xFFE57373) else TextSecondary,
                        modifier = Modifier.width(statW),
                        textAlign = TextAlign.Center
                    )

                    // PTS (Points)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (standing.points > 0) ElectricMintSubtle else Color(0xFF1E2822),
                        modifier = Modifier
                            .width(ptsW)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "${standing.points}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = if (standing.points > 0) ElectricMint else TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    // NRR
                    Text(
                        text = standing.nrrFormatted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (standing.nrr >= 0) ElectricMint else Color(0xFFE57373)
                        ),
                        modifier = Modifier.width(nrrW),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Expandable Breakdown
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0D1712))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Match Run Rates & Overview:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Runs Scored: ${standing.runsScored} off ${(standing.legalBallsFaced / 6)}.${standing.legalBallsFaced % 6} ov",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextSecondary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            val forRate = if (standing.oversFacedDouble > 0) standing.runsScored / standing.oversFacedDouble else 0.0
                            Text(
                                text = String.format("For RR: %.2f", forRate),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Runs Conceded: ${standing.runsConceded} off ${(standing.legalBallsBowled / 6)}.${standing.legalBallsBowled % 6} ov",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextSecondary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            val agRate = if (standing.oversBowledDouble > 0) standing.runsConceded / standing.oversBowledDouble else 0.0
                            Text(
                                text = String.format("Against RR: %.2f", agRate),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = TextPrimary,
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

// -----------------------------------------------------------------------------
// Tournament Match Card
// -----------------------------------------------------------------------------

@Composable
fun TournamentMatchItemCard(
    match: CricketMatch,
    onLiveScoringClicked: () -> Unit,
    onViewScorecardClicked: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
        border = BorderStroke(1.dp, CricketCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (match.status == MatchStatus.LIVE || match.status == MatchStatus.INNINGS_BREAK) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0x3300E676),
                            border = BorderStroke(1.dp, ElectricMint)
                        ) {
                            Text(
                                text = "• LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                color = ElectricMint,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (match.status == MatchStatus.COMPLETED) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0x333B82F6)
                        ) {
                            Text(
                                text = "RESULT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFF60A5FA),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${match.format.name} • ${match.venue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = match.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Teams and scores
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Team A
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = match.teamAName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val innA = if (match.innings1.battingTeamId == match.teamAId) match.innings1 else match.innings2
                    if (innA.legalBalls > 0 || innA.totalRuns > 0) {
                        Text(
                            text = "${innA.totalRuns}/${innA.wickets} (${innA.oversString} ov)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = "vs",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // Team B
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = match.teamBName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                    val innB = if (match.innings1.battingTeamId == match.teamBId) match.innings1 else match.innings2
                    if (innB.legalBalls > 0 || innB.totalRuns > 0) {
                        Text(
                            text = "${innB.totalRuns}/${innB.wickets} (${innB.oversString} ov)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Win description
            if (match.winDescription.isNotBlank()) {
                Text(
                    text = match.winDescription,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = FlareAmber
                )
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (match.status == MatchStatus.LIVE || match.status == MatchStatus.INNINGS_BREAK) {
                    ScoreSphereActionButton(
                        text = "Resume Scoring",
                        onClick = onLiveScoringClicked,
                        containerColor = FlareAmber,
                        cornerRadius = 10.dp,
                        horizontalPadding = 14.dp,
                        fontSizeSp = 12f
                    )
                } else {
                    ScoreSphereOutlinedActionButton(
                        text = "View Scorecard",
                        onClick = onViewScorecardClicked,
                        accentColor = CricketCardBorder,
                        cornerRadius = 10.dp,
                        horizontalPadding = 14.dp,
                        fontSizeSp = 12f
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Tournament Team Card
// -----------------------------------------------------------------------------

@Composable
fun TournamentTeamCard(team: Team) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
        border = BorderStroke(1.dp, CricketCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val parsedColor = try {
                Color(android.graphics.Color.parseColor(team.colorHex))
            } catch (e: Exception) {
                ScoreSphereGreen
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(parsedColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = team.shortName.take(3),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = "${team.city} • Code: ${team.shortName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ElectricMintSubtle,
                border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Enrolled",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricMint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Modal Dialogs: Create Tournament, Start Tournament Match, Add Team
// -----------------------------------------------------------------------------

@Composable
fun CreateTournamentDialog(
    allTeams: List<Team>,
    onDismiss: () -> Unit,
    onCreate: (name: String, shortCode: String, venue: String, format: MatchFormat, overs: Int, teamIds: List<String>, desc: String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var shortCodeInput by remember { mutableStateOf("") }
    var venueInput by remember { mutableStateOf("City Stadium") }
    var descInput by remember { mutableStateOf("") }
    var selectedOvers by remember { mutableIntStateOf(20) }
    var selectedFormat by remember { mutableStateOf(MatchFormat.T20) }

    // Multi-selected teams
    val selectedTeamIds = remember { mutableStateListOf<String>() }

    // Preselect initial 2-4 teams if available
    LaunchedEffect(allTeams) {
        if (selectedTeamIds.isEmpty() && allTeams.isNotEmpty()) {
            allTeams.take(4).forEach { selectedTeamIds.add(it.id) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CricketCardBg),
            border = BorderStroke(1.dp, CricketCardBorder)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Create Tournament",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                        }
                    }
                    Text(
                        text = "Set up a tournament and select exactly which teams can participate and compete in the standings table.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                // Tournament Name
                item {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Tournament Name") },
                        placeholder = { Text("e.g. Premier T20 Trophy 2026") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Short Code & Venue
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = shortCodeInput,
                            onValueChange = { shortCodeInput = it.take(5) },
                            label = { Text("Code") },
                            placeholder = { Text("SPL") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = venueInput,
                            onValueChange = { venueInput = it },
                            label = { Text("Main Venue") },
                            modifier = Modifier.weight(2f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Overs Selection
                item {
                    Text(
                        text = "Match Overs Format",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5 to "5 Ov", 10 to "10 Ov", 20 to "T20 (20)", 50 to "ODI (50)").forEach { (ov, label) ->
                            val isSel = selectedOvers == ov
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) ElectricMint else Color(0xFF132219),
                                border = BorderStroke(1.dp, if (isSel) ElectricMint else CricketCardBorder),
                                modifier = Modifier.clickable {
                                    selectedOvers = ov
                                    selectedFormat = when (ov) {
                                        20 -> MatchFormat.T20
                                        50 -> MatchFormat.ODI
                                        else -> MatchFormat.CUSTOM
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSel) ScoreSphereGreenDeep else TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Participating Teams Picker Header
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Select Participating Teams",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selectedTeamIds.size >= 2) ElectricMintSubtle else Color(0x33EF4444)
                            ) {
                                Text(
                                    text = "${selectedTeamIds.size} Selected",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedTeamIds.size >= 2) ElectricMint else Color(0xFFEF4444),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Only selected teams will be eligible to play matches in this tournament.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = TextSecondary
                        )
                    }
                }

                // Teams Checklist
                if (allTeams.isEmpty()) {
                    item {
                        Text(
                            text = "No teams available yet. Teams will be auto-generated for the tournament.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FlareAmber
                        )
                    }
                } else {
                    items(allTeams) { team ->
                        val isChecked = selectedTeamIds.contains(team.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChecked) Color(0xFF132A1E) else Color(0xFF0F1A14),
                            border = BorderStroke(
                                1.dp,
                                if (isChecked) ElectricMint.copy(alpha = 0.5f) else CricketCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) {
                                        selectedTeamIds.remove(team.id)
                                    } else {
                                        selectedTeamIds.add(team.id)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val parsedColor = try {
                                        Color(android.graphics.Color.parseColor(team.colorHex))
                                    } catch (e: Exception) {
                                        ScoreSphereGreen
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(parsedColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(team.shortName.take(2), fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text(
                                            text = team.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(team.city, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                                    }
                                }

                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedTeamIds.add(team.id) else selectedTeamIds.remove(team.id)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ElectricMint,
                                        checkmarkColor = ScoreSphereGreenDeep
                                    )
                                )
                            }
                        }
                    }
                }

                // Description
                item {
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("Tournament Description (Optional)") },
                        placeholder = { Text("Rules, qualification criteria...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 2
                    )
                }

                // Submit Button
                item {
                    val isValid = nameInput.isNotBlank() && selectedTeamIds.size >= 2
                    Button(
                        onClick = {
                            val code = shortCodeInput.ifBlank { nameInput.take(3).uppercase() }
                            onCreate(
                                nameInput.trim(),
                                code,
                                venueInput.trim(),
                                selectedFormat,
                                selectedOvers,
                                selectedTeamIds.toList(),
                                descInput.trim()
                            )
                        },
                        enabled = isValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_create_tournament_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricMint,
                            contentColor = ScoreSphereGreenDeep,
                            disabledContainerColor = Color(0xFF1B2F23)
                        )
                    ) {
                        Text(
                            text = if (isValid) "Create Tournament 🏆" else "Select at least 2 teams",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Start Tournament Match Dialog
// -----------------------------------------------------------------------------

@Composable
fun StartTournamentMatchDialog(
    tournament: Tournament,
    eligibleTeams: List<Team>,
    onDismiss: () -> Unit,
    onStartMatch: (teamAId: String, teamBId: String, overs: Int, tossWinIndex: Int, tossDec: TossDecision) -> Unit
) {
    if (eligibleTeams.size < 2) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                border = BorderStroke(1.dp, CricketCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("⚠️", fontSize = 32.sp)
                    Text("Need At Least 2 Teams", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Text("This tournament currently has less than 2 selected teams. Please add more teams to this tournament first.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                    Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = ElectricMint)) {
                        Text("Understood", color = ScoreSphereGreenDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    var selectedTeamAId by remember { mutableStateOf(eligibleTeams[0].id) }
    var selectedTeamBId by remember { mutableStateOf(eligibleTeams[1].id) }
    var tossWinnerIndex by remember { mutableIntStateOf(1) } // 1 = Team A, 2 = Team B
    var tossDecision by remember { mutableStateOf(TossDecision.BAT) }
    var matchOvers by remember { mutableIntStateOf(tournament.totalOvers) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CricketCardBg),
            border = BorderStroke(1.dp, CricketCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "New Tournament Match",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tournament.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F1A14),
                    border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricMint, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Only selected teams in this tournament can play",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint
                        )
                    }
                }

                // Team A Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Team A (Home)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        eligibleTeams.forEach { t ->
                            val isSel = t.id == selectedTeamAId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) ElectricMint else Color(0xFF132219),
                                border = BorderStroke(1.dp, if (isSel) ElectricMint else CricketCardBorder),
                                modifier = Modifier.clickable {
                                    selectedTeamAId = t.id
                                    if (selectedTeamBId == t.id) {
                                        selectedTeamBId = eligibleTeams.firstOrNull { it.id != t.id }?.id ?: ""
                                    }
                                }
                            ) {
                                Text(
                                    text = t.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) ScoreSphereGreenDeep else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Team B Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Team B (Away)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        eligibleTeams.filter { it.id != selectedTeamAId }.forEach { t ->
                            val isSel = t.id == selectedTeamBId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) Color(0xFF3B82F6) else Color(0xFF132219),
                                border = BorderStroke(1.dp, if (isSel) Color(0xFF3B82F6) else CricketCardBorder),
                                modifier = Modifier.clickable { selectedTeamBId = t.id }
                            ) {
                                Text(
                                    text = t.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) Color.White else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Toss resolution
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Toss Winner & Decision", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    val teamAName = eligibleTeams.find { it.id == selectedTeamAId }?.name ?: "Team A"
                    val teamBName = eligibleTeams.find { it.id == selectedTeamBId }?.name ?: "Team B"

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (tossWinnerIndex == 1) ElectricMint else Color(0xFF132219),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tossWinnerIndex = 1 }
                        ) {
                            Text(
                                text = "$teamAName won toss",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tossWinnerIndex == 1) ScoreSphereGreenDeep else TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (tossWinnerIndex == 2) ElectricMint else Color(0xFF132219),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tossWinnerIndex = 2 }
                        ) {
                            Text(
                                text = "$teamBName won toss",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tossWinnerIndex == 2) ScoreSphereGreenDeep else TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (tossDecision == TossDecision.BAT) FlareAmber else Color(0xFF132219),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tossDecision = TossDecision.BAT }
                        ) {
                            Text(
                                text = "Elected to BAT 🏏",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tossDecision == TossDecision.BAT) Color.White else TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (tossDecision == TossDecision.BOWL) FlareAmber else Color(0xFF132219),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tossDecision = TossDecision.BOWL }
                        ) {
                            Text(
                                text = "Elected to BOWL ⚾",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tossDecision == TossDecision.BOWL) Color.White else TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Start Match Button
                Button(
                    onClick = {
                        onStartMatch(selectedTeamAId, selectedTeamBId, matchOvers, tossWinnerIndex, tossDecision)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_tournament_match_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricMint,
                        contentColor = ScoreSphereGreenDeep
                    )
                ) {
                    Text(
                        text = "Start Tournament Match Now 🏏",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Add Team to Tournament Dialog
// -----------------------------------------------------------------------------

@Composable
fun AddTeamToTournamentDialog(
    availableTeams: List<Team>,
    onDismiss: () -> Unit,
    onAddTeam: (teamId: String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CricketCardBg),
            border = BorderStroke(1.dp, CricketCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Team to Tournament",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                if (availableTeams.isEmpty()) {
                    Text(
                        text = "All your existing teams are already enrolled in this tournament!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "Select a club to enroll into this tournament points table:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    availableTeams.forEach { team ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F1B14),
                            border = BorderStroke(1.dp, CricketCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddTeam(team.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val parsedColor = try {
                                        Color(android.graphics.Color.parseColor(team.colorHex))
                                    } catch (e: Exception) {
                                        ScoreSphereGreen
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parsedColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(team.shortName.take(2), fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Text(team.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                }
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = ElectricMint)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentCapsSection(
    batterLeaders: List<TournamentCapLeader>,
    bowlerLeaders: List<TournamentCapLeader>
) {
    var leaderViewMode by remember { mutableStateOf("ORANGE") } // "ORANGE" or "PURPLE"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Selector: [ 🧢 Orange Cap (Runs) ]  [ 🧢 Purple Cap (Wickets) ]
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CricketCardBg,
            border = BorderStroke(1.dp, CricketCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val capFontSp = if (maxWidth < 360.dp) 10.5f else 12f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { leaderViewMode = "ORANGE" },
                        shape = RoundedCornerShape(10.dp),
                        color = if (leaderViewMode == "ORANGE") Color(0xFFEA580C) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🧢 Orange Cap (Runs)",
                                fontSize = capFontSp.sp,
                                fontWeight = if (leaderViewMode == "ORANGE") FontWeight.Black else FontWeight.SemiBold,
                                color = if (leaderViewMode == "ORANGE") Color.White else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { leaderViewMode = "PURPLE" },
                        shape = RoundedCornerShape(10.dp),
                        color = if (leaderViewMode == "PURPLE") Color(0xFF7C3AED) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🧢 Purple Cap (Wickets)",
                                fontSize = capFontSp.sp,
                                fontWeight = if (leaderViewMode == "PURPLE") FontWeight.Black else FontWeight.SemiBold,
                                color = if (leaderViewMode == "PURPLE") Color.White else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (leaderViewMode == "ORANGE") {
            // ORANGE CAP HERO BANNER
            val topBatter = batterLeaders.firstOrNull()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(20.dp))
                    .testTag("orange_cap_hero_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFEA580C), Color(0xFF9A3412))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x33FFFFFF)
                            ) {
                                Text(
                                    text = "👑 ORANGE CAP LEADER",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text("🧢 MOST RUNS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFED7AA))
                        }

                        if (topBatter != null && topBatter.runs > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = topBatter.playerName,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 22.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topBatter.teamName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFFFEDD5),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${topBatter.runs}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 34.sp
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "RUNS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFFED7AA),
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x26000000),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${topBatter.matchesPlayed} Matches",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFFED7AA))
                                    Text(
                                        text = "${topBatter.ballsFaced} Balls",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFFED7AA))
                                    Text(
                                        text = "SR ${topBatter.strikeRateString}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFEF08A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFFED7AA))
                                    Text(
                                        text = "${topBatter.fours}x4 / ${topBatter.sixes}x6",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "No runs recorded in tournament matches yet. Start live scoring a match to see the Orange Cap leader!",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFEDD5)
                            )
                        }
                    }
                }
            }

            // ORANGE CAP TABLE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(16.dp))
                    .testTag("orange_cap_table_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                border = BorderStroke(1.dp, CricketCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Orange Cap Standings (Top Run Scorers)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )

                    // Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F1B14))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(22.dp))
                        Text("BATTER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.weight(1f))
                        Text("M", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text("RUNS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFB923C), modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
                        Text("SR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(46.dp), textAlign = TextAlign.End)
                    }

                    if (batterLeaders.isEmpty()) {
                        Text(
                            text = "No tournament batting records available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        batterLeaders.take(10).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.rank}",
                                    fontSize = 12.sp,
                                    fontWeight = if (item.rank == 1) FontWeight.Black else FontWeight.Medium,
                                    color = if (item.rank == 1) Color(0xFFEA580C) else TextSecondary,
                                    modifier = Modifier.width(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = item.playerName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.teamName,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${item.matchesPlayed}",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.width(28.dp),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${item.runs}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (item.rank == 1) Color(0xFFEA580C) else TextPrimary,
                                    modifier = Modifier.width(42.dp),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = item.strikeRateString,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.width(46.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                            HorizontalDivider(color = CricketCardBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        } else {
            // PURPLE CAP HERO BANNER
            val topBowler = bowlerLeaders.firstOrNull()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(20.dp))
                    .testTag("purple_cap_hero_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF7C3AED), Color(0xFF4C1D95))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x33FFFFFF)
                            ) {
                                Text(
                                    text = "👑 PURPLE CAP LEADER",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text("🧢 MOST WICKETS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE9D5FF))
                        }

                        if (topBowler != null && topBowler.wickets > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = topBowler.playerName,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 22.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topBowler.teamName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFF3E8FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${topBowler.wickets}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 34.sp
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "WICKETS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFE9D5FF),
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x26000000),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${topBowler.matchesPlayed} Matches",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFE9D5FF))
                                    Text(
                                        text = "${topBowler.oversBowled} Overs",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFE9D5FF))
                                    Text(
                                        text = "${topBowler.runsConceded} Runs Conc.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text("•", fontSize = 11.sp, color = Color(0xFFE9D5FF))
                                    Text(
                                        text = "Econ ${topBowler.economyString}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFEF08A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "No wickets recorded in tournament matches yet. Bowl in live tournament matches to crown the Purple Cap!",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF3E8FF)
                            )
                        }
                    }
                }
            }

            // PURPLE CAP TABLE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(16.dp))
                    .testTag("purple_cap_table_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                border = BorderStroke(1.dp, CricketCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Purple Cap Standings (Top Bowlers)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )

                    // Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F1B14))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(22.dp))
                        Text("BOWLER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.weight(1f))
                        Text("M", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text("WKTS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA78BFA), modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
                        Text("ECON", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(46.dp), textAlign = TextAlign.End)
                    }

                    if (bowlerLeaders.isEmpty()) {
                        Text(
                            text = "No tournament bowling records available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        bowlerLeaders.take(10).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.rank}",
                                    fontSize = 12.sp,
                                    fontWeight = if (item.rank == 1) FontWeight.Black else FontWeight.Medium,
                                    color = if (item.rank == 1) Color(0xFF7C3AED) else TextSecondary,
                                    modifier = Modifier.width(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = item.playerName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.teamName,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${item.matchesPlayed}",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.width(28.dp),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${item.wickets}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (item.rank == 1) Color(0xFF7C3AED) else TextPrimary,
                                    modifier = Modifier.width(42.dp),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = item.economyString,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.width(46.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                            HorizontalDivider(color = CricketCardBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}
