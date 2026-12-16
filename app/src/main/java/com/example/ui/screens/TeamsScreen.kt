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
import com.example.model.*
import com.example.ui.components.ScoreSphereActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TeamInitialsBadge
import com.example.ui.theme.*

@Composable
fun TeamsScreen(
    teams: List<Team>,
    getPlayersForTeam: (String) -> List<Player>,
    onCreateTeam: (String, String, String, String) -> Unit,
    onAddPlayer: (String, String, PlayerRole, Boolean, Boolean) -> Unit,
    onPlayerClick: ((Player) -> Unit)? = null,
    onBack: () -> Unit,
    playerSyncStates: Map<String, PlayerSyncStatus> = emptyMap(),
    pendingMasterSyncCount: Int = 0,
    masterSyncNotice: String? = null,
    onRetryMasterSync: () -> Unit = {},
    onDismissSyncNotice: () -> Unit = {}
) {
    var selectedTeamId by remember { mutableStateOf<String?>(teams.firstOrNull()?.id) }
    var showCreateTeamDialog by remember { mutableStateOf(false) }
    var showAddPlayerDialog by remember { mutableStateOf(false) }

    val selectedTeam = teams.find { it.id == selectedTeamId } ?: teams.firstOrNull()
    val squad = selectedTeam?.let { getPlayersForTeam(it.id) } ?: emptyList()

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CricketBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text(
                        text = "Teams & Squads",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { showCreateTeamDialog = true },
                    modifier = Modifier.testTag("create_team_header_button")
                ) {
                    Icon(imageVector = Icons.Default.AddCircle, contentDescription = "Create Team", tint = ScoreSphereGreen)
                }
            }
        },
        containerColor = CricketBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pendingMasterSyncCount > 0 || masterSyncNotice != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (masterSyncNotice != null) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                        border = BorderStroke(
                            1.dp,
                            if (masterSyncNotice != null) Color(0xFFF59E0B) else Color(0xFF6EE7B7)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teams_master_sync_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (pendingMasterSyncCount > 0) {
                                    Text(
                                        text = "$pendingMasterSyncCount player(s) pending master registry sync",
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
                                        modifier = Modifier.testTag("teams_sync_now_btn")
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

            // Empty State when no teams exist
            if (teams.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(CricketSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = "No Teams Created Yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Create your cricket clubs, register players, and assign squad roles to start scheduling and scoring matches.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Button(
                                onClick = { showCreateTeamDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_state_create_team_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create First Team", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Team Selector Chips
            if (teams.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select Club / Team", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            teams.forEach { team ->
                                val isSelected = team.id == selectedTeam?.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ScoreSphereGreen else CricketCardBg)
                                        .border(1.dp, if (isSelected) ScoreSphereGreen else CricketCardBorder, RoundedCornerShape(12.dp))
                                        .clickable { selectedTeamId = team.id }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = team.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) Color.White else TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTeam != null) {
                // Team Profile Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TeamInitialsBadge(initials = selectedTeam.shortName, size = 48.dp, backgroundColor = ScoreSphereGreen)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedTeam.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${selectedTeam.city} • ${squad.size} Players registered",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            ScoreSphereActionButton(
                                text = "Add Player",
                                onClick = { showAddPlayerDialog = true },
                                icon = Icons.Default.PersonAdd,
                                containerColor = ScoreSphereGreen,
                                cornerRadius = 10.dp,
                                horizontalPadding = 12.dp,
                                fontSizeSp = 12f,
                                modifier = Modifier.testTag("add_player_button")
                            )
                        }
                    }
                }

                // Squad List
                item {
                    Text("Playing Squad", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }

                if (squad.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                            border = CardDefaults.outlinedCardBorder()
                        ) {
                            Text("No players in squad yet. Tap 'Add Player' to build your roster.", modifier = Modifier.padding(16.dp), color = TextSecondary)
                        }
                    }
                } else {
                    items(squad) { player ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayerClick?.invoke(player) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                            border = CardDefaults.outlinedCardBorder()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(ScoreSphereEmeraldMint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            player.name.take(2).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = ScoreSphereEmeraldDark
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = player.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (player.isCaptain) {
                                                StatusBadge(text = "C", backgroundColor = ScoreSphereGreen, showDot = false)
                                            }
                                            if (player.isWicketKeeper) {
                                                StatusBadge(text = "WK", backgroundColor = Color(0xFFD97706), showDot = false)
                                            }
                                        }
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${player.displayPlayerId} • ${player.role.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (player.claimed) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                                            ) {
                                                Text(
                                                    text = if (player.claimed) "CLAIMED" else "GUEST",
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    color = if (player.claimed) Color(0xFF166534) else Color(0xFFB45309)
                                                )
                                            }
                                            val syncStatus = playerSyncStates[player.id]
                                            if (syncStatus != null) {
                                                val (syncBg, syncFg) = when (syncStatus) {
                                                    PlayerSyncStatus.SYNCED -> Color(0xFFD1FAE5) to Color(0xFF065F46)
                                                    PlayerSyncStatus.SYNCING -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
                                                    PlayerSyncStatus.PENDING_SYNC -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
                                                    PlayerSyncStatus.REQUIRES_MANAGER_ROLE,
                                                    PlayerSyncStatus.SYNC_FAILED -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = syncBg,
                                                    modifier = Modifier.testTag("player_sync_badge_${player.id}")
                                                ) {
                                                    Text(
                                                        text = syncStatus.label,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        color = syncFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = player.bowlingStyle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "View Profile ›",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreSphereEmerald,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CricketCardBg),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("No Teams Created Yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text("Create your first cricket team to assemble squads and start scoring matches.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Button(
                                onClick = { showCreateTeamDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen)
                            ) {
                                Text("Create First Team")
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Team Dialog
    if (showCreateTeamDialog) {
        var teamName by remember { mutableStateOf("") }
        var shortName by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showCreateTeamDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("create_team_dialog"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CricketCardBg)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Create New Cricket Team", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary)

                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it },
                        label = { Text("Team Name (e.g. Northwood CC)") },
                        modifier = Modifier.fillMaxWidth().testTag("team_name_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = shortName,
                        onValueChange = { shortName = it },
                        label = { Text("Short Initials (e.g. NWD)") },
                        modifier = Modifier.fillMaxWidth().testTag("team_short_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Home Ground / City") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showCreateTeamDialog = false }) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                if (teamName.isNotBlank() && shortName.isNotBlank()) {
                                    onCreateTeam(teamName, shortName, city, "#0F472A")
                                    showCreateTeamDialog = false
                                }
                            },
                            enabled = teamName.isNotBlank() && shortName.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen)
                        ) {
                            Text("Create Team")
                        }
                    }
                }
            }
        }
    }

    // Add Player Dialog
    if (showAddPlayerDialog && selectedTeam != null) {
        var playerName by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(PlayerRole.BATTER) }
        var isCaptain by remember { mutableStateOf(false) }
        var isKeeper by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { showAddPlayerDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("add_player_dialog"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CricketCardBg)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Add Player to ${selectedTeam.name}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary)

                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { playerName = it },
                        label = { Text("Player Name") },
                        modifier = Modifier.fillMaxWidth().testTag("player_name_input"),
                        singleLine = true
                    )

                    Text("Role:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayerRole.values().forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                label = { Text(role.label, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = isCaptain,
                            onClick = { isCaptain = !isCaptain },
                            label = { Text("Captain (C)", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = isKeeper,
                            onClick = { isKeeper = !isKeeper },
                            label = { Text("Wicketkeeper (WK)", maxLines = 1, softWrap = false) }
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddPlayerDialog = false }) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                if (playerName.isNotBlank()) {
                                    onAddPlayer(selectedTeam.id, playerName, selectedRole, isCaptain, isKeeper)
                                    showAddPlayerDialog = false
                                }
                            },
                            enabled = playerName.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereGreen)
                        ) {
                            Text("Save Player")
                        }
                    }
                }
            }
        }
    }
}
