package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.PlayerProfile
import com.example.model.PlayerRole
import com.example.model.PlayerSyncStatus
import com.example.model.Team
import com.example.model.UserAccount
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicPlayersScreen(
    players: List<PlayerProfile>,
    searchQuery: String,
    userAccount: UserAccount,
    teams: List<Team>,
    guestPlayerStatus: String?,
    onSearchQueryChange: (String) -> Unit,
    onPlayerSelected: (String) -> Unit,
    onCreateGuestPlayer: (
        name: String,
        teamId: String,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        bio: String
    ) -> Unit,
    onDismissGuestStatus: () -> Unit,
    onBack: () -> Unit,
    playerSyncStates: Map<String, PlayerSyncStatus> = emptyMap(),
    pendingMasterSyncCount: Int = 0,
    masterSyncNotice: String? = null,
    onRetryMasterSync: () -> Unit = {},
    onDismissSyncNotice: () -> Unit = {}
) {
    var claimFilter by remember { mutableStateOf("ALL") } // ALL, CLAIMED, UNCLAIMED
    var showCreateGuestDialog by remember { mutableStateOf(false) }

    val filteredPlayers = remember(players, searchQuery, claimFilter) {
        val q = searchQuery.trim()
        players.filter { profile ->
            val matchesQuery = q.isBlank() ||
                profile.player.name.contains(q, ignoreCase = true) ||
                profile.player.id.contains(q, ignoreCase = true) ||
                profile.player.displayPlayerId.contains(q, ignoreCase = true) ||
                profile.teamName.contains(q, ignoreCase = true) ||
                profile.resolvedTeamHistory.any { it.contains(q, ignoreCase = true) }

            val matchesFilter = when (claimFilter) {
                "CLAIMED" -> profile.player.claimed
                "UNCLAIMED" -> !profile.player.claimed
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, SportCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("public_players_back_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF3F4F6)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = TextDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player Directory",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "PUBLIC CAREER STATS • NO LOGIN NEEDED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 9.sp
                                ),
                                color = ScoreSphereEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ScoreSphereEmeraldMint,
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Text(
                            text = "${filteredPlayers.size} PLAYERS",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ScoreSphereEmeraldDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (userAccount.role.canManagePlayers) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateGuestDialog = true },
                    containerColor = ScoreSphereEmerald,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_guest_player_fab")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Register Guest Player")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guest Player", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pendingMasterSyncCount > 0 || masterSyncNotice != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (masterSyncNotice != null) Color(0xFFFEF3C7) else Color(0xFFE0F2FE),
                        border = BorderStroke(
                            1.dp,
                            if (masterSyncNotice != null) Color(0xFFF59E0B) else Color(0xFF7DD3FC)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("public_players_sync_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (pendingMasterSyncCount > 0) {
                                    Text(
                                        text = "$pendingMasterSyncCount player(s) queued offline for master registry sync",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                }
                                if (masterSyncNotice != null) {
                                    Text(
                                        text = masterSyncNotice,
                                        fontSize = 11.sp,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (pendingMasterSyncCount > 0) {
                                    TextButton(
                                        onClick = onRetryMasterSync,
                                        modifier = Modifier.testTag("public_players_sync_now_btn")
                                    ) {
                                        Text("Sync Now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ScoreSphereEmeraldDark, maxLines = 1, softWrap = false)
                                    }
                                }
                                if (masterSyncNotice != null) {
                                    IconButton(onClick = onDismissSyncNotice, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss notice", tint = Color(0xFF92400E), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (guestPlayerStatus != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = guestPlayerStatus,
                                color = ScoreSphereEmeraldDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissGuestStatus,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = ScoreSphereEmeraldDark)
                            }
                        }
                    }
                }
            }

            // Search bar by Name or Player ID
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    border = BorderStroke(
                        1.dp,
                        if (searchQuery.isNotBlank()) ScoreSphereEmerald else SportCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search players",
                            tint = if (searchQuery.isNotBlank()) ScoreSphereEmerald else TextMedium,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("public_player_search_input"),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = TextDark,
                                fontWeight = FontWeight.Medium
                            ),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by player name, ID (SS-...), or team",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("clear_public_player_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = TextMedium,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Claim Status Filter Chips (horizontally scrollable so chips never wrap into 2 lines)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All Players",
                        "UNCLAIMED" to "Unclaimed (Claimable)",
                        "CLAIMED" to "Verified Claimed"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = claimFilter == key,
                            onClick = { claimFilter = key },
                            label = {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScoreSphereEmeraldMint,
                                selectedLabelColor = ScoreSphereEmeraldDark
                            ),
                            modifier = Modifier.testTag("filter_chip_${key.lowercase(Locale.US)}")
                        )
                    }
                }
            }

            if (filteredPlayers.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("public_players_empty_state"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SportCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonSearch,
                                contentDescription = null,
                                tint = TextMedium,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (searchQuery.isBlank()) "No Public Players Yet" else "No Matching Players",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextDark
                            )
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Players registered by team managers or appearing in scored matches will display here with complete public statistics."
                                } else {
                                    "No players matched \"$searchQuery\". Try another name or Player ID (e.g. SS-...)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredPlayers, key = { it.player.id }) { profile ->
                    PublicPlayerDirectoryCard(
                        profile = profile,
                        syncStatus = playerSyncStates[profile.player.id],
                        onClick = { onPlayerSelected(profile.player.id) }
                    )
                }
            }
        }
    }

    if (showCreateGuestDialog) {
        CreateGuestPlayerDialog(
            teams = teams,
            onDismiss = { showCreateGuestDialog = false },
            onCreate = { name, teamId, role, batStyle, bowlStyle, bio ->
                onCreateGuestPlayer(name, teamId, role, batStyle, bowlStyle, bio)
                showCreateGuestDialog = false
            }
        )
    }
}

@Composable
private fun PublicPlayerDirectoryCard(
    profile: PlayerProfile,
    syncStatus: PlayerSyncStatus? = null,
    onClick: () -> Unit
) {
    val player = profile.player
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("public_player_card_${player.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SportCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ScoreSphereEmeraldMint)
                            .border(1.5.dp, ScoreSphereEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.name.take(2).uppercase(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = ScoreSphereEmeraldDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (player.claimed) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified Profile",
                                    tint = ScoreSphereEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = player.displayPlayerId,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Text(
                                text = "${profile.teamName.ifBlank { "Club Player" }} • ${player.role.label}",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (player.claimed) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                    ) {
                        Text(
                            text = if (player.claimed) "CLAIMED" else "UNCLAIMED",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (player.claimed) Color(0xFF166534) else Color(0xFFB45309),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (syncStatus != null && syncStatus != PlayerSyncStatus.SYNCED) {
                        val (bg, fg) = when (syncStatus) {
                            PlayerSyncStatus.SYNCING -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
                            PlayerSyncStatus.PENDING_SYNC -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
                            PlayerSyncStatus.REQUIRES_MANAGER_ROLE,
                            PlayerSyncStatus.SYNC_FAILED -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
                            PlayerSyncStatus.SYNCED -> Color(0xFFD1FAE5) to Color(0xFF065F46)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bg
                        ) {
                            Text(
                                text = syncStatus.label,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DirectoryMiniStat(label = "Matches", value = "${profile.matchesPlayed}", modifier = Modifier.weight(1f))
                DirectoryMiniStat(label = "Runs", value = "${profile.totalRuns}", sub = "HS ${profile.highestScore}", modifier = Modifier.weight(1f))
                DirectoryMiniStat(label = "Wickets", value = "${profile.totalWicketsTaken}", sub = profile.bestBowlingFigures, modifier = Modifier.weight(1f))
                DirectoryMiniStat(label = "Fielding", value = "${profile.totalDismissalsFielding}", sub = "C ${profile.catches}", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DirectoryMiniStat(
    label: String,
    value: String,
    sub: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = ScoreSphereEmerald,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
        if (!sub.isNullOrBlank()) {
            Text(
                text = sub,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateGuestPlayerDialog(
    teams: List<Team>,
    onDismiss: () -> Unit,
    onCreate: (name: String, teamId: String, role: PlayerRole, batStyle: String, bowlStyle: String, bio: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedTeamId by remember { mutableStateOf(teams.firstOrNull()?.id ?: "independent_club") }
    var selectedRole by remember { mutableStateOf(PlayerRole.BATTER) }
    var batStyle by remember { mutableStateOf("Right-hand bat") }
    var bowlStyle by remember { mutableStateOf("Right-arm medium") }
    var bio by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_guest_player_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Register Guest Player",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextDark
                )
                Text(
                    text = "Create a full statistical profile without requiring a login account. The player can claim it later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_player_name_input")
                )

                if (teams.isNotEmpty()) {
                    Text("Assign Team", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        teams.take(6).forEach { team ->
                            FilterChip(
                                selected = selectedTeamId == team.id,
                                onClick = { selectedTeamId = team.id },
                                label = {
                                    Text(
                                        team.shortName.ifBlank { team.name },
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }

                Text("Playing Role", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlayerRole.values().forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = {
                                Text(
                                    role.label,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = batStyle,
                    onValueChange = { batStyle = it },
                    label = { Text("Batting Style") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bowlStyle,
                    onValueChange = { bowlStyle = it },
                    label = { Text("Bowling Style") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Public Bio (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = TextSecondary, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onCreate(name.trim(), selectedTeamId, selectedRole, batStyle.trim(), bowlStyle.trim(), bio.trim())
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_create_guest_player_btn")
                    ) {
                        Text("Create Profile", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
