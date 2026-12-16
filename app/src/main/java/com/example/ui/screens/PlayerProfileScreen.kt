package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun PlayerProfileScreen(
    profile: PlayerProfile,
    isOffline: Boolean,
    isSyncing: Boolean,
    isSignedIn: Boolean = false,
    userAccount: UserAccount = UserAccount(),
    claimUiState: ClaimUiState = ClaimUiState.Idle,
    issuedClaimCode: IssuedClaimCodeResult? = null,
    issuedClaimError: String? = null,
    canManagerEdit: Boolean = true,
    onBack: () -> Unit,
    onSyncToCloud: (PlayerProfile) -> Unit,
    onUpdatePlayerBio: (playerId: String, name: String, role: PlayerRole, battingStyle: String, bowlingStyle: String, isCaptain: Boolean, isWicketKeeper: Boolean) -> Unit,
    onSignInToClaim: () -> Unit = {},
    onIssueClaimCode: (String) -> Unit = {},
    onSubmitClaimCode: (playerId: String, claimCode: String) -> Unit = { _, _ -> },
    onUpdateOwnerBio: (playerId: String, battingStyle: String, bowlingStyle: String, bio: String, photoUrl: String) -> Unit = { _, _, _, _, _ -> },
    onResetClaimState: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableStateOf("BATTING") } // "BATTING", "BOWLING", "FIELDING", "HISTORY"
    var showEditDialog by remember { mutableStateOf(false) }
    var showClaimDialog by remember { mutableStateOf(false) }
    var showOwnerBioDialog by remember { mutableStateOf(false) }

    val isOwnedByCurrentUser = isSignedIn &&
        profile.player.claimed &&
        userAccount.linkedPlayerId == profile.player.id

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
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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
                                .size(48.dp)
                                .testTag("player_profile_back_btn")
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
                                text = "Player Profile",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ID: ${profile.player.displayPlayerId}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = ScoreSphereEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isOffline) StatusOfflineBg else StatusSyncedBg)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isOffline) StatusOfflineText else StatusSyncedDot)
                        )
                        Text(
                            text = if (isOffline) "OFFLINE" else if (isSyncing) "SYNCING..." else "PUBLIC STATS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOffline) StatusOfflineText else StatusSyncedText,
                            maxLines = 1,
                            softWrap = false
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
            contentPadding = PaddingValues(top = 14.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Emerald Header Banner (ZERO PII)
            item {
                PlayerHeroBanner(
                    profile = profile,
                    showManagerEditControls = canManagerEdit && userAccount.role.canManagePlayers,
                    showCloudSyncButton = isSignedIn,
                    onCopyPlayerId = {
                        clipboard.setText(AnnotatedString(profile.player.displayPlayerId))
                        Toast.makeText(context, "Copied Player ID: ${profile.player.displayPlayerId}", Toast.LENGTH_SHORT).show()
                    },
                    onEditClicked = { showEditDialog = true },
                    onSyncClicked = {
                        onSyncToCloud(profile)
                        Toast.makeText(context, "Player statistics synced!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Ownership / Claim Profile Section
            item {
                if (!profile.player.claimed) {
                    ClaimProfilePromptCard(
                        isSignedIn = isSignedIn,
                        alreadyOwnsAnotherProfile = isSignedIn &&
                            !userAccount.linkedPlayerId.isNullOrBlank() &&
                            userAccount.linkedPlayerId != profile.player.id &&
                            !userAccount.allowMultipleClaims,
                        onSignInToClaim = onSignInToClaim,
                        onOpenClaimModal = {
                            onResetClaimState()
                            showClaimDialog = true
                        }
                    )
                } else if (isOwnedByCurrentUser) {
                    VerifiedAccountOwnerCard(
                        playerCode = profile.player.displayPlayerId,
                        onEditOwnerBio = { showOwnerBioDialog = true }
                    )
                }
            }

            // Manager / Admin Claim Code Issuance Controls
            if (isSignedIn && userAccount.role.canManagePlayers && !profile.player.claimed) {
                item {
                    ManagerClaimCodeCard(
                        playerId = profile.player.id,
                        issuedClaimCode = issuedClaimCode,
                        issuedClaimError = issuedClaimError,
                        onIssueCode = { onIssueClaimCode(profile.player.id) },
                        onCopyCode = { code ->
                            clipboard.setText(AnnotatedString(code))
                            Toast.makeText(context, "Claim code copied!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // Team History Pill Row (when available)
            if (profile.resolvedTeamHistory.isNotEmpty()) {
                item {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SportCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "TEAM HISTORY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMedium,
                                letterSpacing = 0.6.sp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                profile.resolvedTeamHistory.forEach { tName ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ScoreSphereEmeraldMint,
                                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                    ) {
                                        Text(
                                            text = tName,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ScoreSphereEmeraldDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Stats 4-Metric Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStatMetricCard(
                        title = "Matches",
                        value = "${profile.matchesPlayed}",
                        subtitle = "${profile.inningsBatted} Inns",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatMetricCard(
                        title = "Runs",
                        value = "${profile.totalRuns}",
                        subtitle = "HS ${profile.highestScore}",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatMetricCard(
                        title = "Wickets",
                        value = "${profile.totalWicketsTaken}",
                        subtitle = "BBI ${profile.bestBowlingFigures}",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatMetricCard(
                        title = "Fielding",
                        value = "${profile.totalDismissalsFielding}",
                        subtitle = "${profile.catches}C • ${profile.stumpings}St",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Segmented Category Tabs
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SportCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val minTabWidth = ((maxWidth - 20.dp) / 4f).coerceAtLeast(78.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple("BATTING", "Bat", Icons.Default.SportsCricket),
                                Triple("BOWLING", "Bowl", Icons.Default.SportsBaseball),
                                Triple("FIELDING", "Field", Icons.Default.SportsHandball),
                                Triple("HISTORY", "Matches", Icons.Default.History)
                            ).forEach { (tabKey, tabLabel, tabIcon) ->
                                val isSelected = selectedTab == tabKey
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = minTabWidth)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ScoreSphereEmerald else Color.Transparent)
                                        .clickable { selectedTab = tabKey }
                                        .padding(horizontal = 8.dp, vertical = 10.dp)
                                        .testTag("profile_tab_${tabKey.lowercase(Locale.US)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = tabIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else TextMedium,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = tabLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) Color.White else TextDark,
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

            when (selectedTab) {
                "BATTING" -> item { BattingStatsSection(profile) }
                "BOWLING" -> item { BowlingStatsSection(profile) }
                "FIELDING" -> item { FieldingStatsSection(profile) }
                "HISTORY" -> item {
                    PerformanceHistorySection(
                        performances = profile.matchPerformances,
                        playerName = profile.player.name
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditPlayerBioDialog(
            player = profile.player,
            onDismiss = { showEditDialog = false },
            onSave = { name, role, batStyle, bowlStyle, isCap, isWk ->
                onUpdatePlayerBio(profile.player.id, name, role, batStyle, bowlStyle, isCap, isWk)
                showEditDialog = false
                Toast.makeText(context, "Player profile updated!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showClaimDialog) {
        ClaimProfileVerificationDialog(
            playerName = profile.player.name,
            playerPublicCode = profile.player.displayPlayerId,
            claimUiState = claimUiState,
            onDismiss = {
                showClaimDialog = false
                onResetClaimState()
            },
            onSubmit = { code ->
                onSubmitClaimCode(profile.player.id, code)
            }
        )
    }

    if (showOwnerBioDialog) {
        OwnerBioEditDialog(
            player = profile.player,
            onDismiss = { showOwnerBioDialog = false },
            onSave = { batStyle, bowlStyle, bio, photoUrl ->
                onUpdateOwnerBio(profile.player.id, batStyle, bowlStyle, bio, photoUrl)
                showOwnerBioDialog = false
                Toast.makeText(context, "Personal profile bio updated!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerHeroBanner(
    profile: PlayerProfile,
    showManagerEditControls: Boolean,
    showCloudSyncButton: Boolean,
    onCopyPlayerId: () -> Unit,
    onEditClicked: () -> Unit,
    onSyncClicked: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_hero_banner"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ScoreSphereEmerald, ScoreSphereEmeraldDark)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = profile.player.role.label.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        if (profile.player.claimed) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF10B981),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "VERIFIED",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF59E0B),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "GUEST PROFILE",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (profile.player.isCaptain) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF6366F1),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "C",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (profile.player.isWicketKeeper) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF3B82F6),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "WK",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showManagerEditControls) {
                            IconButton(
                                onClick = onEditClicked,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .testTag("edit_player_bio_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Player Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (showCloudSyncButton) {
                            IconButton(
                                onClick = onSyncClicked,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .testTag("sync_player_cloud_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = "Sync Statistics",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Player avatar + identity
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.player.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = profile.player.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFA7F3D0)
                            ) {
                                Text(
                                    text = profile.teamShort.ifBlank { "CLUB" },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreSphereEmeraldDark
                                )
                            }

                            Text(
                                text = profile.teamName.ifBlank { "Independent Squad" },
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFD1FAE5)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (profile.player.bio.isNotBlank()) {
                    Text(
                        text = profile.player.bio,
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFE2E8F0)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.15f), thickness = 1.dp)

                // Playing Style details
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Bat: ${profile.player.battingStyle}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bowl: ${profile.player.bowlingStyle}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Public Player ID pill (ZERO PII - No DB user paths, no emails, no UIDs)
                Surface(
                    onClick = onCopyPlayerId,
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("public_player_id_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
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
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = "Player ID",
                                tint = Color(0xFFA7F3D0),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Player ID: ${profile.player.displayPlayerId}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Player ID",
                            tint = Color(0xFFA7F3D0),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClaimProfilePromptCard(
    isSignedIn: Boolean,
    alreadyOwnsAnotherProfile: Boolean,
    onSignInToClaim: () -> Unit,
    onOpenClaimModal: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("claim_this_profile_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
        border = BorderStroke(1.dp, Color(0xFFFCD34D))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Is this your player profile?",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF92400E)
                )
            }
            Text(
                text = "Claim this profile using a one-time code issued by your Team Manager or Admin to keep all existing match stats and unlock personal controls.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F)
            )

            if (alreadyOwnsAnotherProfile) {
                Text(
                    text = "Your account already owns another player profile. Ask an Admin to authorize multi-profile ownership if needed.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFB91C1C)
                )
            }

            Button(
                onClick = { if (isSignedIn) onOpenClaimModal() else onSignInToClaim() },
                enabled = !alreadyOwnsAnotherProfile,
                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("claim_this_profile_button")
            ) {
                Text(
                    text = if (isSignedIn) "Claim This Profile" else "Sign In with Google to Claim",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VerifiedAccountOwnerCard(
    playerCode: String,
    onEditOwnerBio: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verified_owner_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
        border = BorderStroke(1.dp, Color(0xFF6EE7B7))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Verified Owner",
                    tint = ScoreSphereEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Claimed Player Profile",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ScoreSphereEmeraldDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ID $playerCode linked to your account",
                        fontSize = 11.sp,
                        color = Color(0xFF047857),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onEditOwnerBio,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("owner_edit_bio_button")
            ) {
                Text("Edit Bio", fontWeight = FontWeight.Bold, color = ScoreSphereEmeraldDark, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ManagerClaimCodeCard(
    playerId: String,
    issuedClaimCode: IssuedClaimCodeResult?,
    issuedClaimError: String?,
    onIssueCode: () -> Unit,
    onCopyCode: (String) -> Unit
) {
    val activeCode = issuedClaimCode?.takeIf { it.playerId == playerId }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manager_claim_controls_card"),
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
                text = "Manager Verification Controls",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )
            Text(
                text = "Generate a single-use 24-hour verification code for the real player to claim this profile.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (issuedClaimError != null) {
                Text(
                    text = issuedClaimError,
                    color = Color(0xFFB91C1C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (activeCode != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ScoreSphereEmeraldMint,
                    border = BorderStroke(1.dp, ScoreSphereEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("issued_claim_code_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ONE-TIME CLAIM CODE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ScoreSphereEmeraldDark)
                            Text(
                                text = activeCode.claimCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ScoreSphereEmeraldDark,
                                modifier = Modifier.testTag("issued_claim_code_value")
                            )
                        }
                        IconButton(
                            onClick = { onCopyCode(activeCode.claimCode) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Claim Code", tint = ScoreSphereEmeraldDark)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onIssueCode,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("issue_claim_code_button")
            ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp), tint = ScoreSphereEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeCode != null) "Regenerate Claim Code" else "Issue One-Time Claim Code",
                    fontWeight = FontWeight.Bold,
                    color = ScoreSphereEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickStatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = TextMedium,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = ScoreSphereEmerald
                ),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BattingStatsSection(profile: PlayerProfile) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SportCardBg),
            border = BorderStroke(1.dp, SportCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BATTING AVERAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    Text(
                        text = String.format(Locale.US, "%.2f", profile.battingAverage),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ScoreSphereEmerald
                    )
                    Text("${profile.totalRuns} runs / ${(profile.inningsBatted - profile.notOuts).coerceAtLeast(0)} outs", fontSize = 11.sp, color = TextSecondary)
                }

                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .width(1.dp)
                        .background(SportCardBorder)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("STRIKE RATE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    Text(
                        text = String.format(Locale.US, "%.1f", profile.battingStrikeRate),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF6D28D9)
                    )
                    Text("${profile.totalBallsFaced} balls faced", fontSize = 11.sp, color = TextSecondary)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SportCardBg),
            border = BorderStroke(1.dp, SportCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Detailed Batting Breakdown",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextDark
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Innings", value = "${profile.inningsBatted}", modifier = Modifier.weight(1f))
                    StatCell(label = "Not Outs", value = "${profile.notOuts}", modifier = Modifier.weight(1f))
                    StatCell(label = "Highest Score", value = "${profile.highestScore}", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Centuries (100)", value = "${profile.centuries}", modifier = Modifier.weight(1f))
                    StatCell(label = "Fifties (50)", value = "${profile.fifties}", modifier = Modifier.weight(1f))
                    StatCell(label = "Ducks (0)", value = "${profile.ducks}", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Fours (4s)", value = "${profile.fours}", modifier = Modifier.weight(1f))
                    StatCell(label = "Sixes (6s)", value = "${profile.sixes}", modifier = Modifier.weight(1f))
                    val boundaryRuns = (profile.fours * 4) + (profile.sixes * 6)
                    val boundaryPct = if (profile.totalRuns > 0) (boundaryRuns.toDouble() * 100 / profile.totalRuns).toInt() else 0
                    StatCell(label = "Boundary %", value = "$boundaryPct%", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BowlingStatsSection(profile: PlayerProfile) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SportCardBg),
            border = BorderStroke(1.dp, SportCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ECONOMY RATE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    Text(
                        text = String.format(Locale.US, "%.2f", profile.bowlingEconomy),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ScoreSphereEmerald
                    )
                    Text("${profile.totalRunsConceded} runs in ${profile.bowlingOversString} ov", fontSize = 11.sp, color = TextSecondary)
                }

                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .width(1.dp)
                        .background(SportCardBorder)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BOWLING AVG", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    Text(
                        text = if (profile.totalWicketsTaken > 0) String.format(Locale.US, "%.2f", profile.bowlingAverage) else "-",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFB91C1C)
                    )
                    Text("${profile.totalWicketsTaken} wickets taken", fontSize = 11.sp, color = TextSecondary)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SportCardBg),
            border = BorderStroke(1.dp, SportCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Detailed Bowling Breakdown",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextDark
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Innings Bowled", value = "${profile.inningsBowled}", modifier = Modifier.weight(1f))
                    StatCell(label = "Overs Bowled", value = profile.bowlingOversString, modifier = Modifier.weight(1f))
                    StatCell(label = "Legal Balls", value = "${profile.totalLegalBallsBowled}", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Runs Conceded", value = "${profile.totalRunsConceded}", modifier = Modifier.weight(1f))
                    StatCell(label = "Total Wickets", value = "${profile.totalWicketsTaken}", modifier = Modifier.weight(1f))
                    StatCell(label = "Maiden Overs", value = "${profile.maidens}", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth()) {
                    StatCell(label = "Best Bowling", value = profile.bestBowlingFigures, modifier = Modifier.weight(1f))
                    StatCell(label = "3-Wkt Hauls", value = "${profile.threeWicketHauls}", modifier = Modifier.weight(1f))
                    StatCell(label = "5-Wkt Hauls", value = "${profile.fiveWicketHauls}", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FieldingStatsSection(profile: PlayerProfile) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fielding_stats_section"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Fielding & Wicketkeeping Records",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell(label = "Catches", value = "${profile.catches}", modifier = Modifier.weight(1f))
                StatCell(label = "Stumpings", value = "${profile.stumpings}", modifier = Modifier.weight(1f))
                StatCell(label = "Run Outs", value = "${profile.runOuts}", modifier = Modifier.weight(1f))
            }

            HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell(
                    label = "Total Dismissals",
                    value = "${profile.totalDismissalsFielding}",
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    label = "POTM Awards",
                    value = "${profile.playerOfMatchAwards}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PerformanceHistorySection(
    performances: List<PlayerMatchPerformance>,
    playerName: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
            border = BorderStroke(1.dp, Color(0xFFBBF7D0))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = ScoreSphereEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Official Match-by-Match Ledger",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ScoreSphereEmeraldDark
                    )
                    Text(
                        text = "Derived from scored ball-by-ball records across all matches played by $playerName.",
                        fontSize = 11.sp,
                        color = Color(0xFF166534)
                    )
                }
            }
        }

        if (performances.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SportCardBg),
                border = BorderStroke(1.dp, SportCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.SportsCricket, contentDescription = null, tint = TextMedium, modifier = Modifier.size(36.dp))
                    Text("No match performances recorded yet", fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Once $playerName plays in a match, match-by-match stats will appear here.", fontSize = 12.sp, color = TextSecondary)
                }
            }
        } else {
            performances.forEach { perf ->
                MatchPerformanceItemCard(perf)
            }
        }
    }
}

@Composable
private fun MatchPerformanceItemCard(perf: PlayerMatchPerformance) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SportCardBg),
        border = BorderStroke(1.dp, SportCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        text = perf.matchTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${perf.tournamentName.ifBlank { "Match" }} • ${perf.date}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (perf.isPlayerOfMatch) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Text(
                                text = "★ POTM",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFDBEAFE))
                    ) {
                        Text(
                            text = "Rating ${perf.matchRating}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            HorizontalDivider(color = SportCardBorderLight, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BATTING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    if (perf.ballsFaced > 0 || perf.runsScored > 0) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${perf.runsScored}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ScoreSphereEmerald
                            )
                            Text(
                                text = "(${perf.ballsFaced}b)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = "${perf.fours}x4, ${perf.sixes}x6 • SR ${String.format(Locale.US, "%.1f", perf.strikeRate)}",
                            fontSize = 11.sp,
                            color = TextDark
                        )
                        Text(
                            text = perf.dismissal,
                            fontSize = 11.sp,
                            color = if (perf.isNotOut) ScoreSphereEmeraldLight else TextSecondary,
                            fontWeight = if (perf.isNotOut) FontWeight.Bold else FontWeight.Normal
                        )
                    } else {
                        Text("Did not bat", fontSize = 12.sp, color = TextSecondary)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("BOWLING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                    if (perf.legalBallsBowled > 0) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${perf.wicketsTaken}/${perf.runsConceded}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFB91C1C)
                            )
                            Text(
                                text = "(${perf.oversString} ov)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = "${perf.maidens} Maidens • Econ ${String.format(Locale.US, "%.1f", perf.economyRate)}",
                            fontSize = 11.sp,
                            color = TextDark
                        )
                    } else {
                        Text("Did not bowl", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }

            if (perf.catches > 0 || perf.stumpings > 0 || perf.runOuts > 0) {
                Text(
                    text = "Fielding: ${perf.catches} catches • ${perf.stumpings} stumpings • ${perf.runOuts} run outs",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMedium
                )
            }
        }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TextDark
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ClaimProfileVerificationDialog(
    playerName: String,
    playerPublicCode: String,
    claimUiState: ClaimUiState,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Claim $playerName",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the single-use verification code issued by your Team Manager or Admin for Player ID $playerPublicCode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase(Locale.US) },
                    label = { Text("Verification Code (e.g. ABCD-1234)") },
                    singleLine = true,
                    enabled = claimUiState !is ClaimUiState.Loading && claimUiState !is ClaimUiState.Success,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_code_input")
                )

                when (claimUiState) {
                    is ClaimUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ScoreSphereEmerald)
                            Text("Verifying claim transactionally...", fontSize = 12.sp, color = TextMedium)
                        }
                    }

                    is ClaimUiState.Error -> {
                        Text(
                            text = claimUiState.message,
                            color = Color(0xFFB91C1C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("claim_error_text")
                        )
                    }

                    is ClaimUiState.Success -> {
                        Text(
                            text = claimUiState.message,
                            color = ScoreSphereEmeraldDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("claim_success_text")
                        )
                    }

                    ClaimUiState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            if (claimUiState is ClaimUiState.Success) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
                ) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            } else {
                Button(
                    onClick = { onSubmit(code.trim()) },
                    enabled = code.isNotBlank() && claimUiState !is ClaimUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald),
                    modifier = Modifier.testTag("submit_claim_button")
                ) {
                    Text("Verify & Claim", maxLines = 1, softWrap = false)
                }
            }
        },
        dismissButton = {
            if (claimUiState !is ClaimUiState.Success) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextSecondary, maxLines = 1, softWrap = false)
                }
            }
        }
    )
}

@Composable
private fun OwnerBioEditDialog(
    player: Player,
    onDismiss: () -> Unit,
    onSave: (battingStyle: String, bowlingStyle: String, bio: String, photoUrl: String) -> Unit
) {
    var batStyle by remember { mutableStateOf(player.battingStyle) }
    var bowlStyle by remember { mutableStateOf(player.bowlingStyle) }
    var bio by remember { mutableStateOf(player.bio) }
    var photoUrl by remember { mutableStateOf(player.photoUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit My Profile Info",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    label = { Text("Public Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { Text("Avatar Image URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(batStyle.trim(), bowlStyle.trim(), bio.trim(), photoUrl.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
            ) {
                Text("Save Changes", maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary, maxLines = 1, softWrap = false)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditPlayerBioDialog(
    player: Player,
    onDismiss: () -> Unit,
    onSave: (name: String, role: PlayerRole, battingStyle: String, bowlingStyle: String, isCaptain: Boolean, isWicketKeeper: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(player.name) }
    var selectedRole by remember { mutableStateOf(player.role) }
    var battingStyle by remember { mutableStateOf(player.battingStyle) }
    var bowlingStyle by remember { mutableStateOf(player.bowlingStyle) }
    var isCaptain by remember { mutableStateOf(player.isCaptain) }
    var isWicketKeeper by remember { mutableStateOf(player.isWicketKeeper) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Edit Player Profile",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Player Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Primary Playing Role", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerRole.values().forEach { role ->
                        val isSel = selectedRole == role
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) ScoreSphereEmerald else Color(0xFFF3F4F6))
                                .clickable { selectedRole = role }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = role.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else TextDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = battingStyle,
                    onValueChange = { battingStyle = it },
                    label = { Text("Batting Style (e.g. Right-hand bat)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bowlingStyle,
                    onValueChange = { bowlingStyle = it },
                    label = { Text("Bowling Style (e.g. Right-arm fast)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Team Captain (C)", fontSize = 13.sp, color = TextDark)
                    Switch(
                        checked = isCaptain,
                        onCheckedChange = { isCaptain = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ScoreSphereEmerald)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wicketkeeper (WK)", fontSize = 13.sp, color = TextDark)
                    Switch(
                        checked = isWicketKeeper,
                        onCheckedChange = { isWicketKeeper = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ScoreSphereEmerald)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), selectedRole, battingStyle.trim(), bowlingStyle.trim(), isCaptain, isWicketKeeper)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScoreSphereEmerald)
            ) {
                Text("Save Changes", maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary, maxLines = 1, softWrap = false)
            }
        }
    )
}
