package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.Screen
import com.example.ui.components.BallPill
import com.example.ui.components.GlowingLiveBadge
import com.example.ui.components.MatchMilestonesSummaryView
import com.example.ui.components.ScoreSphereActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TeamInitialsBadge
import com.example.ui.theme.*

@Composable
fun MatchesScreen(
    matches: List<CricketMatch>,
    selectedTab: String,
    searchQuery: String,
    isOffline: Boolean,
    isSyncing: Boolean,
    onTabSelected: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onLiveScoringClicked: (String) -> Unit,
    onViewScorecardClicked: (String) -> Unit,
    onStartNewMatch: () -> Unit,
    onNavigate: (Screen) -> Unit,
    getDeliveriesForMatch: (String, Int) -> List<Delivery>,
    getMatchMilestones: ((String) -> MatchMilestones)? = null
) {
    val liveCount = matches.count { it.status == MatchStatus.LIVE || it.status == MatchStatus.INNINGS_BREAK }
    val upcomingCount = matches.count { it.status == MatchStatus.UPCOMING }
    val completedCount = matches.count { it.status == MatchStatus.COMPLETED }

    val filteredMatches = matches.filter { match ->
        val matchesTab = when (selectedTab) {
            "LIVE" -> match.status == MatchStatus.LIVE || match.status == MatchStatus.INNINGS_BREAK
            "UPCOMING" -> match.status == MatchStatus.UPCOMING
            "COMPLETED" -> match.status == MatchStatus.COMPLETED
            else -> true
        }
        val matchesSearch = searchQuery.isBlank() ||
                match.teamAName.contains(searchQuery, ignoreCase = true) ||
                match.teamBName.contains(searchQuery, ignoreCase = true) ||
                match.venue.contains(searchQuery, ignoreCase = true) ||
                match.tournamentName.contains(searchQuery, ignoreCase = true)
        matchesTab && matchesSearch
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CricketBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "ScoreSphere",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ScoreSphereGreen,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Match Center",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isOffline) StatusOfflineAmber else StatusSyncedBlue)
                        .border(1.dp, if (isOffline) Color(0xFFFDE68A) else Color(0xFFBAE6FD), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isOffline) StatusOfflineAmberText else StatusSyncedBlueText)
                    )
                    Text(
                        text = if (isOffline) "Offline" else if (isSyncing) "Syncing..." else "Synced",
                        color = if (isOffline) StatusOfflineAmberText else StatusSyncedBlueText,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // 2. Modern Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("matches_search_input"),
                placeholder = {
                    Text(
                        "Search teams, venues, tournaments...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    } else {
                        Icon(imageVector = Icons.Default.Tune, contentDescription = "Filter", tint = TextSecondary)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CricketCardBg,
                    unfocusedContainerColor = CricketCardBg,
                    focusedBorderColor = ScoreSphereGreen,
                    unfocusedBorderColor = CricketCardBorder
                ),
                singleLine = true
            )
        }

        // 3. Modern Filter Tabs with Badge Counts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterTabItem(
                    title = "Live",
                    count = liveCount,
                    isSelected = selectedTab == "LIVE",
                    onClick = { onTabSelected(if (selectedTab == "LIVE") "ALL" else "LIVE") }
                )
                FilterTabItem(
                    title = "Upcoming",
                    count = upcomingCount,
                    isSelected = selectedTab == "UPCOMING",
                    onClick = { onTabSelected(if (selectedTab == "UPCOMING") "ALL" else "UPCOMING") }
                )
                FilterTabItem(
                    title = "Completed",
                    count = completedCount,
                    isSelected = selectedTab == "COMPLETED",
                    onClick = { onTabSelected(if (selectedTab == "COMPLETED") "ALL" else "COMPLETED") }
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElectricMintSubtle,
                    border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNavigate(Screen.TOURNAMENTS) }
                        .testTag("matches_screen_points_table_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("🏆", fontSize = 12.sp)
                        Text(
                            text = "Points Table",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 4. Matches Cards List
        if (filteredMatches.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                    border = BorderStroke(1.dp, CricketCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(CricketSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsCricket,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = "No matches found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Try adjusting your filters or setup a new cricket match.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onStartNewMatch,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Text("Setup New Match")
                        }
                    }
                }
            }
        } else {
            items(filteredMatches) { match ->
                when (match.status) {
                    MatchStatus.LIVE, MatchStatus.INNINGS_BREAK -> {
                        LiveMatchCard(
                            match = match,
                            deliveries = getDeliveriesForMatch(match.id, match.currentInningsIndex),
                            milestones = getMatchMilestones?.invoke(match.id),
                            onLiveScoring = { onLiveScoringClicked(match.id) }
                        )
                    }
                    MatchStatus.UPCOMING -> {
                        UpcomingMatchCard(
                            match = match,
                            onStartScoring = { onLiveScoringClicked(match.id) }
                        )
                    }
                    MatchStatus.COMPLETED -> {
                        CompletedMatchCard(
                            match = match,
                            milestones = getMatchMilestones?.invoke(match.id),
                            onViewScorecard = { onViewScorecardClicked(match.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTabItem(
    title: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ScoreSphereGreen else CricketCardBg)
            .border(
                width = 1.dp,
                color = if (isSelected) ScoreSphereGreen else CricketCardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isSelected) Color.White else TextPrimary,
            maxLines = 1,
            softWrap = false
        )

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isSelected) Color.White.copy(alpha = 0.25f) else Color(0xFFE2ECE4))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = if (isSelected) Color.White else TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun LiveMatchCard(
    match: CricketMatch,
    deliveries: List<Delivery>,
    milestones: MatchMilestones? = null,
    onLiveScoring: () -> Unit
) {
    val batInn = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
    val recentBalls = deliveries.takeLast(6).map { it.displaySymbol }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
        border = BorderStroke(1.dp, CricketCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Round and Glowing Live Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val headerText = listOfNotNull(
                    match.tournamentName.takeIf { it.isNotBlank() }?.uppercase(),
                    match.displayDate
                ).joinToString(" • ")
                Text(
                    text = headerText.ifBlank { match.displayDate },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color(0xFFB45309),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                GlowingLiveBadge(text = "LIVE")
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Text(
                    text = match.venue.ifBlank { "Local Pitch" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Teams and live scores
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Team 1 (First innings / Bowling team)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamInitialsBadge(initials = match.teamAShort.ifBlank { "T1" }, size = 32.dp, backgroundColor = Color(0xFF2563EB))
                        Text(
                            text = match.teamAName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversString} ov)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Team 2 (Batting team)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamInitialsBadge(initials = match.teamBShort.ifBlank { "T2" }, size = 32.dp, backgroundColor = ScoreSphereGreen)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = match.teamBName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (match.isSecondInnings) {
                                Text(
                                    text = "Target: ${match.targetScore}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFB45309),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${batInn.totalRuns}/${batInn.wickets}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 26.sp
                            ),
                            color = ScoreSphereGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "${batInn.oversString} ov",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // This Over ball capsules
            if (recentBalls.isNotEmpty()) {
                Surface(
                    color = Color(0xFFF8FAF8),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CricketCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This Over:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                        ) {
                            recentBalls.forEach { ball ->
                                BallPill(text = ball)
                            }
                        }
                    }
                }
            }

            // Equation alert
            if (match.isSecondInnings && match.status == MatchStatus.LIVE) {
                Surface(
                    color = Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SportsCricket, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(16.dp))
                        Text(
                            text = "${match.battingTeamName} need ${match.requiredRuns} runs in ${match.remainingBalls} balls",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFB45309)
                        )
                    }
                }
            }

            // Key Milestones Summary View (Partnership totals, top scorer, highest wicket-taker)
            if (milestones != null) {
                MatchMilestonesSummaryView(
                    milestones = milestones,
                    isLive = true
                )
            }

            // CTA Button with Emerald Gradient
            Button(
                onClick = onLiveScoring,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .shadow(3.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen)
            ) {
                Text(
                    text = "Open Live Scoring Console",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun UpcomingMatchCard(
    match: CricketMatch,
    onStartScoring: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
        border = BorderStroke(1.dp, CricketCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.displayDate} • ${match.format.name}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                StatusBadge(text = "Starting Soon", backgroundColor = Color(0xFFE0F2FE), textColor = Color(0xFF0369A1), showDot = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TeamInitialsBadge(initials = match.teamAShort.ifBlank { "T1" }, size = 34.dp, backgroundColor = Color(0xFF475569))
                    Text(
                        text = match.teamAName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "VS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    Text(
                        text = match.teamBName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TeamInitialsBadge(initials = match.teamBShort.ifBlank { "T2" }, size = 34.dp, backgroundColor = Color(0xFFD97706))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text(
                        text = match.venue.ifBlank { "Local Pitch" },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ScoreSphereActionButton(
                    text = "Start Scoring",
                    onClick = onStartScoring,
                    containerColor = ScoreSphereGreen,
                    cornerRadius = 12.dp,
                    horizontalPadding = 14.dp,
                    fontSizeSp = 12.5f
                )
            }
        }
    }
}

@Composable
fun CompletedMatchCard(
    match: CricketMatch,
    milestones: MatchMilestones? = null,
    onViewScorecard: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
        border = BorderStroke(1.dp, CricketCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.displayDate} • ${match.totalOvers} Overs",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                StatusBadge(text = "Completed", backgroundColor = Color(0xFFD1FAE5), textColor = Color(0xFF065F46), showDot = false)
            }

            val resultSummary = match.computeMatchResultSummary()

            // Teams & scores
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ScoreSphereGreen))
                        Text(
                            text = resultSummary.firstInningsTeamName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversString})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF94A3B8)))
                        Text(
                            text = resultSummary.secondInningsTeamName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${match.innings2.totalRuns}/${match.innings2.wickets} (${match.innings2.oversString})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (milestones != null && milestones.hasMilestones) {
                MatchMilestonesSummaryView(
                    milestones = milestones,
                    isLive = false
                )
            }

            Divider(color = CricketCardBorder, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = resultSummary.fullDescription.ifBlank { match.winDescription.ifBlank { "Match Completed" } },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ScoreSphereGreen,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )

                TextButton(
                    onClick = onViewScorecard,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = ScoreSphereGreen)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "View Scorecard",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ScoreSphereGreen,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
