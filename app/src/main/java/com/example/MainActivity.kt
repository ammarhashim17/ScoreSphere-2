package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CricketRepository
import com.example.model.*
import com.example.ui.Screen
import com.example.ui.ScoreSphereViewModel
import com.example.ui.components.ScoreSphereBottomNavBar
import com.example.ui.components.ScoreSphereNavTabSpec
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = CricketRepository(applicationContext)

        setContent {
            MyApplicationTheme {
                val viewModel: ScoreSphereViewModel = viewModel { ScoreSphereViewModel(repository) }
                ScoreSphereApp(viewModel)
            }
        }
    }
}

@Composable
fun ScoreSphereApp(viewModel: ScoreSphereViewModel) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedMatchId by viewModel.selectedMatchId.collectAsStateWithLifecycle()
    val matches by viewModel.matches.collectAsStateWithLifecycle()
    val tournaments by viewModel.tournaments.collectAsStateWithLifecycle()
    val selectedTournamentId by viewModel.selectedTournamentId.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val players by viewModel.players.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val matchesFilterTab by viewModel.matchesFilterTab.collectAsStateWithLifecycle()
    val storageError by viewModel.storageError.collectAsStateWithLifecycle()

    val selectedPlayerId by viewModel.selectedPlayerId.collectAsStateWithLifecycle()
    val showWicketDialog by viewModel.showWicketDialog.collectAsStateWithLifecycle()
    val showBowlerDialog by viewModel.showBowlerDialog.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticEnabled.collectAsStateWithLifecycle()

    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val publicCloudPlayers by viewModel.publicCloudPlayers.collectAsStateWithLifecycle()
    val publicSearchQuery by viewModel.publicSearchQuery.collectAsStateWithLifecycle()
    val selectedPublicProfile by viewModel.selectedPublicProfile.collectAsStateWithLifecycle()
    val claimUiState by viewModel.claimUiState.collectAsStateWithLifecycle()
    val issuedClaimCode by viewModel.issuedClaimCode.collectAsStateWithLifecycle()
    val issuedClaimError by viewModel.issuedClaimError.collectAsStateWithLifecycle()
    val guestPlayerStatus by viewModel.guestPlayerStatus.collectAsStateWithLifecycle()
    val roleAssignStatus by viewModel.roleAssignStatus.collectAsStateWithLifecycle()
    val playerBackScreen by viewModel.playerBackScreen.collectAsStateWithLifecycle()
    val playerSyncStates by viewModel.playerSyncStates.collectAsStateWithLifecycle()
    val pendingMasterSyncCount by viewModel.pendingMasterSyncCount.collectAsStateWithLifecycle()
    val masterSyncNotice by viewModel.masterSyncNotice.collectAsStateWithLifecycle()

    var bypassAuthForOffline by remember { mutableStateOf(false) }
    var browsePublicMode by remember { mutableStateOf(false) }

    // If user is not authenticated and hasn't chosen offline scoring or public player stats browsing
    if (currentUser == null && !bypassAuthForOffline && !browsePublicMode) {
        AuthScreen(
            isLoading = authLoading,
            errorMessage = authError,
            onSignInClicked = { viewModel.signInWithGoogle(context) },
            onSkipForGuest = { bypassAuthForOffline = true },
            onBrowsePublicStats = {
                browsePublicMode = true
                viewModel.navigateTo(Screen.PUBLIC_PLAYERS)
            }
        )
        return
    }

    val isPublicVisitorOnly = currentUser == null && !bypassAuthForOffline && browsePublicMode

    // Handle system back navigation
    BackHandler(enabled = currentScreen != Screen.DASHBOARD || isPublicVisitorOnly) {
        when (currentScreen) {
            Screen.PLAYER_PROFILE -> {
                val target = if (isPublicVisitorOnly) Screen.PUBLIC_PLAYERS else playerBackScreen
                viewModel.navigateTo(target)
            }
            Screen.PUBLIC_PLAYERS -> {
                if (isPublicVisitorOnly) {
                    browsePublicMode = false
                    viewModel.navigateTo(Screen.DASHBOARD)
                } else {
                    viewModel.navigateTo(Screen.DASHBOARD)
                }
            }
            else -> viewModel.navigateTo(Screen.DASHBOARD)
        }
    }

    val selectedMatch = matches.find { it.id == selectedMatchId } ?: matches.firstOrNull()

    val isTopLevelScreen = !isPublicVisitorOnly &&
        currentScreen in listOf(Screen.DASHBOARD, Screen.MATCHES, Screen.TOURNAMENTS, Screen.TEAMS, Screen.STATS)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CricketBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevelScreen) {
                ScoreSphereBottomNavBar(
                    tabs = listOf(
                        ScoreSphereNavTabSpec(
                            id = "dashboard",
                            label = "Home",
                            icon = Icons.Default.Home,
                            selected = currentScreen == Screen.DASHBOARD,
                            testTag = "nav_item_dashboard",
                            onClick = { viewModel.navigateTo(Screen.DASHBOARD) }
                        ),
                        ScoreSphereNavTabSpec(
                            id = "matches",
                            label = "Matches",
                            icon = Icons.Default.SportsCricket,
                            selected = currentScreen == Screen.MATCHES,
                            testTag = "nav_item_matches",
                            onClick = { viewModel.navigateTo(Screen.MATCHES) }
                        ),
                        ScoreSphereNavTabSpec(
                            id = "tournaments",
                            label = "Tournaments",
                            icon = Icons.Default.EmojiEvents,
                            selected = currentScreen == Screen.TOURNAMENTS,
                            testTag = "nav_item_tournaments",
                            onClick = { viewModel.navigateTo(Screen.TOURNAMENTS) }
                        ),
                        ScoreSphereNavTabSpec(
                            id = "teams",
                            label = "Teams",
                            icon = Icons.Default.Shield,
                            selected = currentScreen == Screen.TEAMS,
                            testTag = "nav_item_teams",
                            onClick = { viewModel.navigateTo(Screen.TEAMS) }
                        ),
                        ScoreSphereNavTabSpec(
                            id = "stats",
                            label = "Stats",
                            icon = Icons.Default.Leaderboard,
                            selected = currentScreen == Screen.STATS,
                            testTag = "nav_item_stats",
                            onClick = { viewModel.navigateTo(Screen.STATS) }
                        )
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            if (storageError != null) {
                Surface(
                    color = Color(0xFFDC2626),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = storageError ?: "Local storage error",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            when (currentScreen) {
                Screen.DASHBOARD -> {
                    val liveMatch = matches.find { it.status == MatchStatus.LIVE || it.status == MatchStatus.INNINGS_BREAK }
                    val recentMatches = matches.filter { it.status == MatchStatus.COMPLETED }
                    val upcomingMatches = matches.filter { it.status == MatchStatus.UPCOMING }

                    HomeDashboardScreen(
                        userName = currentUser?.displayName?.take(18) ?: "Scorer",
                        isOffline = isOffline,
                        isSyncing = isSyncing,
                        liveMatch = liveMatch,
                        recentMatches = recentMatches,
                        upcomingMatches = upcomingMatches,
                        allMatches = matches,
                        teamsCount = teams.size,
                        playersCount = players.size,
                        players = players,
                        getMatchMilestones = { matchId -> viewModel.getMatchMilestones(matchId) },
                        onStartNewMatch = { viewModel.navigateTo(Screen.CREATE_MATCH) },
                        onQuickLaunchMatch = {
                            viewModel.navigateTo(Screen.CREATE_MATCH)
                        },
                        onResumeScoring = { matchId -> viewModel.navigateTo(Screen.LIVE_SCORING, matchId) },
                        onViewMatchDetails = { matchId -> viewModel.navigateTo(Screen.MATCH_DETAILS, matchId) },
                        onNavigate = { screen -> viewModel.navigateTo(screen) },
                        onToggleOffline = { viewModel.toggleOffline() },
                        onLoadDemoData = { viewModel.loadSampleData() }
                    )
                }

                Screen.MATCHES -> {
                    MatchesScreen(
                        matches = matches,
                        selectedTab = matchesFilterTab,
                        searchQuery = searchQuery,
                        isOffline = isOffline,
                        isSyncing = isSyncing,
                        onTabSelected = { tab -> viewModel.setMatchesFilterTab(tab) },
                        onSearchQueryChanged = { query -> viewModel.setSearchQuery(query) },
                        onLiveScoringClicked = { matchId -> viewModel.navigateTo(Screen.LIVE_SCORING, matchId) },
                        onViewScorecardClicked = { matchId -> viewModel.navigateTo(Screen.MATCH_DETAILS, matchId) },
                        onStartNewMatch = { viewModel.navigateTo(Screen.CREATE_MATCH) },
                        onNavigate = { screen -> viewModel.navigateTo(screen) },
                        getDeliveriesForMatch = { matchId, inn -> viewModel.getDeliveries(matchId, inn) },
                        getMatchMilestones = { matchId -> viewModel.getMatchMilestones(matchId) }
                    )
                }

                Screen.LIVE_SCORING -> {
                    if (selectedMatch == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text("No match selected", color = TextSecondary)
                        }
                    } else {
                        val activeBatTeamId = if (selectedMatch.currentInningsIndex == 1) selectedMatch.innings1.battingTeamId else selectedMatch.innings2.battingTeamId
                        val activeBowlTeamId = if (selectedMatch.currentInningsIndex == 1) selectedMatch.innings1.bowlingTeamId else selectedMatch.innings2.bowlingTeamId

                        val battingSquad = viewModel.getPlayersForTeam(activeBatTeamId)
                        val bowlingSquad = viewModel.getPlayersForTeam(activeBowlTeamId)
                        val deliveries = viewModel.getDeliveries(selectedMatch.id, selectedMatch.currentInningsIndex)

                        LiveScoringConsoleScreen(
                            match = selectedMatch,
                            deliveries = deliveries,
                            battingSquad = battingSquad,
                            bowlingSquad = bowlingSquad,
                            isOffline = isOffline,
                            showWicketDialog = showWicketDialog,
                            showBowlerDialog = showBowlerDialog,
                            soundEnabled = soundEnabled,
                            hapticEnabled = hapticEnabled,
                            onToggleSound = { viewModel.toggleSound() },
                            onToggleHaptic = { viewModel.toggleHaptic() },
                            onBack = { viewModel.navigateTo(Screen.MATCHES) },
                            onRecordRun = { runs -> viewModel.recordRun(selectedMatch.id, runs) },
                            onRecordExtra = { extra, runs -> viewModel.recordExtra(selectedMatch.id, extra, runs) },
                            onOpenWicketDialog = { viewModel.openWicketModal() },
                            onCloseWicketDialog = { viewModel.closeWicketModal() },
                            onConfirmWicket = { wType, batterId, fielderId, nextBatterId ->
                                viewModel.confirmWicket(selectedMatch.id, wType, batterId, fielderId, nextBatterId)
                            },
                            onConfirmWicketWithName = { wType, batterId, fielderId, nextBatterId, nextBatterName ->
                                viewModel.confirmWicket(selectedMatch.id, wType, batterId, fielderId, nextBatterId, nextBatterName)
                            },
                            onSwapStrike = { viewModel.swapStrike(selectedMatch.id) },
                            onOpenBowlerDialog = { viewModel.openBowlerModal() },
                            onCloseBowlerDialog = { viewModel.closeBowlerModal() },
                            onChangeBowler = { bowlerId -> viewModel.changeBowler(selectedMatch.id, bowlerId) },
                            onChangeBowlerByName = { bowlerName -> viewModel.changeBowlerByName(selectedMatch.id, bowlerName) },
                            onUndoLastBall = { viewModel.undoLastBall(selectedMatch.id) },
                            onEditLastBall = { runs, extraType, extraRuns, isWicket, wType, angle, dist, zone, pLen, pLin ->
                                viewModel.editLastBall(
                                    matchId = selectedMatch.id,
                                    runsOffBat = runs,
                                    extraType = extraType,
                                    extraRuns = extraRuns,
                                    isWicket = isWicket,
                                    wicketType = wType,
                                    shotAngle = angle,
                                    shotDistance = dist,
                                    shotZone = zone,
                                    pitchLength = pLen,
                                    pitchLine = pLin
                                )
                            },
                            onViewScorecard = { viewModel.navigateTo(Screen.MATCH_DETAILS, selectedMatch.id) },
                            onUpdatePlayerName = { playerId, newName -> viewModel.updatePlayerName(playerId, newName) },
                            onAddPlayerToTeam = { teamId, pName -> viewModel.addPlayer(teamId, pName, PlayerRole.ALL_ROUNDER) },
                            onRecordDeliveryWithTelemetry = { runs, extraType, extraRuns, isWicket, wType, dismissedId, fielderId, nextBatterId, angle, dist, zone, pLen, pLin ->
                                viewModel.recordDeliveryWithTelemetry(
                                    matchId = selectedMatch.id,
                                    runsOffBat = runs,
                                    extraType = extraType,
                                    extraRuns = extraRuns,
                                    isWicket = isWicket,
                                    wicketType = wType,
                                    dismissedPlayerId = dismissedId,
                                    fielderId = fielderId,
                                    nextBatterId = nextBatterId,
                                    shotAngle = angle,
                                    shotDistance = dist,
                                    shotZone = zone,
                                    pitchLength = pLen,
                                    pitchLine = pLin
                                )
                            },
                            onApplyDls = { revOvers, revTarget, notes ->
                                viewModel.applyDlsTarget(selectedMatch.id, revOvers, revTarget, notes)
                            },
                            onRecordPenaltyRuns = { toBattingTeam ->
                                viewModel.recordPenaltyRuns(selectedMatch.id, toBattingTeam)
                            },
                            onRetireBatter = { batterId, isHurt, nextBatterId, nextBatterName ->
                                viewModel.retireBatter(selectedMatch.id, batterId, isHurt, nextBatterId, nextBatterName)
                            },
                            onStartInnings = { strikerId, nonStrikerId, bowlerId ->
                                viewModel.startInnings(selectedMatch.id, strikerId, nonStrikerId, bowlerId)
                            }
                        )
                    }
                }

                Screen.MATCH_DETAILS -> {
                    if (selectedMatch == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text("No match found", color = TextSecondary)
                        }
                    } else {
                        val batting1 = viewModel.getBattingScorecard(selectedMatch.id, 1)
                        val bowling1 = viewModel.getBowlingScorecard(selectedMatch.id, 1)
                        val fow1 = viewModel.getFallOfWickets(selectedMatch.id, 1)
                        val deliv1 = viewModel.getDeliveries(selectedMatch.id, 1)

                        val batting2 = viewModel.getBattingScorecard(selectedMatch.id, 2)
                        val bowling2 = viewModel.getBowlingScorecard(selectedMatch.id, 2)
                        val fow2 = viewModel.getFallOfWickets(selectedMatch.id, 2)
                        val deliv2 = viewModel.getDeliveries(selectedMatch.id, 2)

                        MatchCenterDetailsScreen(
                            match = selectedMatch,
                            battingScorecardInn1 = batting1,
                            bowlingScorecardInn1 = bowling1,
                            fowInn1 = fow1,
                            battingScorecardInn2 = batting2,
                            bowlingScorecardInn2 = bowling2,
                            fowInn2 = fow2,
                            deliveriesInn1 = deliv1,
                            deliveriesInn2 = deliv2,
                            playerNames = players.associate { it.id to it.name },
                            isLoadingAnalytics = isSyncing,
                            onBack = { viewModel.navigateTo(Screen.MATCHES) },
                            onNavigateToScoring = { viewModel.navigateTo(Screen.LIVE_SCORING, selectedMatch.id) }
                        )
                    }
                }

                Screen.TOURNAMENTS -> {
                    TournamentsScreen(
                        tournaments = tournaments,
                        selectedTournamentId = selectedTournamentId,
                        allTeams = teams,
                        onSelectTournament = { tourId -> viewModel.selectTournament(tourId) },
                        onCreateTournament = { name, code, venue, format, overs, teamIds, desc ->
                            viewModel.createTournament(name, code, venue, format, overs, teamIds, desc)
                        },
                        onAddTeamToTournament = { tourId, teamId ->
                            viewModel.addTeamToTournament(tourId, teamId)
                        },
                        getStandings = { tourId -> viewModel.getTournamentStandings(tourId) },
                        getTournamentMatches = { tourId -> viewModel.getTournamentMatches(tourId) },
                        getTournamentBatterLeaders = { tourId -> viewModel.getTournamentBatterLeaders(tourId) },
                        getTournamentBowlerLeaders = { tourId -> viewModel.getTournamentBowlerLeaders(tourId) },
                        onStartTournamentMatch = { tourId, teamAId, teamBId, overs, tossWinIndex, tossDec ->
                            val tA = teams.find { it.id == teamAId }
                            val tB = teams.find { it.id == teamBId }
                            val tour = tournaments.find { it.id == tourId }
                            if (tA != null && tB != null && tour != null) {
                                viewModel.quickStartMatch(
                                    teamAName = tA.name,
                                    teamBName = tB.name,
                                    overs = overs,
                                    tossWinnerTeamIndex = tossWinIndex,
                                    tossDecision = tossDec,
                                    strikerName = "Batter 1",
                                    nonStrikerName = "Batter 2",
                                    bowlerName = "Bowler 1",
                                    venue = tour.venue,
                                    tournamentName = tour.name,
                                    tournamentId = tour.id
                                )
                            }
                        },
                        onLiveScoringClicked = { matchId -> viewModel.navigateTo(Screen.LIVE_SCORING, matchId) },
                        onViewScorecardClicked = { matchId -> viewModel.navigateTo(Screen.MATCH_DETAILS, matchId) },
                        onBack = { viewModel.navigateTo(Screen.DASHBOARD) }
                    )
                }

                Screen.TEAMS -> {
                    TeamsScreen(
                        teams = teams,
                        getPlayersForTeam = { teamId -> viewModel.getPlayersForTeam(teamId) },
                        onCreateTeam = { name, short, city, color -> viewModel.createTeam(name, short, city, color) },
                        onAddPlayer = { tId, name, role, isCap, isWk -> viewModel.addPlayer(tId, name, role, isCap, isWk) },
                        onPlayerClick = { player -> viewModel.selectPlayer(player.id, Screen.TEAMS) },
                        onBack = { viewModel.navigateTo(Screen.DASHBOARD) },
                        playerSyncStates = playerSyncStates,
                        pendingMasterSyncCount = pendingMasterSyncCount,
                        masterSyncNotice = masterSyncNotice,
                        onRetryMasterSync = { viewModel.retryPendingMasterPlayerSync() },
                        onDismissSyncNotice = { viewModel.clearMasterSyncNotice() }
                    )
                }

                Screen.CREATE_MATCH -> {
                    CreateMatchScreen(
                        teams = teams,
                        tournaments = tournaments,
                        initialTournamentId = selectedTournamentId,
                        getPlayersForTeam = { teamId -> viewModel.getPlayersForTeam(teamId) },
                        onCreateMatch = { tA, tB, venue, format, overs, tossWin, tossDec, str, nonStr, bowl, tour, tourId ->
                            viewModel.createMatch(tA, tB, venue, format, overs, tossWin, tossDec, str, nonStr, bowl, tour, tourId)
                        },
                        onQuickStartMatch = { tA, tB, overs, tossWin, tossDec, str, nonStr, bowl, ven, tour, tourId ->
                            viewModel.quickStartMatch(tA, tB, overs, tossWin, tossDec, str, nonStr, bowl, ven, tour, tourId)
                        },
                        onBack = { viewModel.navigateTo(Screen.DASHBOARD) }
                    )
                }

                Screen.STATS -> {
                    val stats = viewModel.getCareerStats()
                    StatsScreen(
                        stats = stats,
                        onPlayerClick = { playerId -> viewModel.selectPlayer(playerId, Screen.STATS) },
                        onOpenPublicDirectory = { viewModel.navigateTo(Screen.PUBLIC_PLAYERS) },
                        onBack = { viewModel.navigateTo(Screen.DASHBOARD) }
                    )
                }

                Screen.PUBLIC_PLAYERS -> {
                    val directoryPlayers = remember(publicCloudPlayers, players, matches, publicSearchQuery) {
                        viewModel.getFilteredPublicPlayers(publicSearchQuery)
                    }
                    PublicPlayersScreen(
                        players = directoryPlayers,
                        searchQuery = publicSearchQuery,
                        userAccount = userAccount,
                        teams = teams,
                        guestPlayerStatus = guestPlayerStatus,
                        onSearchQueryChange = { q -> viewModel.setPublicSearchQuery(q) },
                        onPlayerSelected = { playerId ->
                            viewModel.openPublicPlayerProfile(playerId, Screen.PUBLIC_PLAYERS)
                        },
                        onCreateGuestPlayer = { name, teamId, role, batStyle, bowlStyle, bio ->
                            viewModel.createGuestPlayer(
                                name = name,
                                teamId = teamId,
                                role = role,
                                battingStyle = batStyle,
                                bowlingStyle = bowlStyle,
                                bio = bio
                            )
                        },
                        onDismissGuestStatus = { viewModel.clearGuestPlayerStatus() },
                        onBack = {
                            if (isPublicVisitorOnly) {
                                browsePublicMode = false
                                viewModel.navigateTo(Screen.DASHBOARD)
                            } else {
                                viewModel.navigateTo(Screen.DASHBOARD)
                            }
                        },
                        playerSyncStates = playerSyncStates,
                        pendingMasterSyncCount = pendingMasterSyncCount,
                        masterSyncNotice = masterSyncNotice,
                        onRetryMasterSync = { viewModel.retryPendingMasterPlayerSync() },
                        onDismissSyncNotice = { viewModel.clearMasterSyncNotice() }
                    )
                }

                Screen.PLAYER_PROFILE -> {
                    val playerId = selectedPlayerId ?: players.firstOrNull()?.id
                    if (playerId == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text("No player selected", color = TextSecondary)
                        }
                    } else {
                        val profile = selectedPublicProfile?.takeIf { it.player.id == playerId }
                            ?: viewModel.getPlayerProfile(playerId)
                        PlayerProfileScreen(
                            profile = profile,
                            isOffline = isOffline,
                            isSyncing = isSyncing,
                            isSignedIn = currentUser != null,
                            userAccount = userAccount,
                            claimUiState = claimUiState,
                            issuedClaimCode = issuedClaimCode,
                            issuedClaimError = issuedClaimError,
                            canManagerEdit = !isPublicVisitorOnly,
                            onBack = {
                                val target = if (isPublicVisitorOnly) Screen.PUBLIC_PLAYERS else playerBackScreen
                                viewModel.navigateTo(target)
                            },
                            onSyncToCloud = { prof -> viewModel.syncPlayerProfile(prof) },
                            onUpdatePlayerBio = { pId, name, role, batStyle, bowlStyle, isCap, isWk ->
                                viewModel.updatePlayerBio(pId, name, role, batStyle, bowlStyle, isCap, isWk)
                            },
                            onSignInToClaim = { viewModel.signInWithGoogle(context) },
                            onIssueClaimCode = { pId -> viewModel.issueClaimCode(pId) },
                            onSubmitClaimCode = { pId, code -> viewModel.claimPlayerProfile(pId, code) },
                            onUpdateOwnerBio = { pId, batStyle, bowlStyle, bio, photo ->
                                viewModel.updateClaimedOwnerBio(pId, batStyle, bowlStyle, bio, photo)
                            },
                            onResetClaimState = { viewModel.resetClaimState() }
                        )
                    }
                }

                Screen.PROFILE -> {
                    ProfileScreen(
                        user = currentUser,
                        userAccount = userAccount,
                        isOffline = isOffline,
                        roleAssignStatus = roleAssignStatus,
                        onToggleOffline = { viewModel.toggleOffline() },
                        onLoadDemoData = { viewModel.loadSampleData() },
                        onOpenLinkedPlayer = { pId ->
                            viewModel.openPublicPlayerProfile(pId, Screen.PROFILE)
                        },
                        onBrowsePublicDirectory = {
                            viewModel.navigateTo(Screen.PUBLIC_PLAYERS)
                        },
                        onAssignUserRole = { targetUid, role ->
                            viewModel.assignUserRole(targetUid, role)
                        },
                        onClearRoleAssignStatus = { viewModel.clearRoleAssignStatus() },
                        onSignOut = {
                            viewModel.signOut(context)
                            bypassAuthForOffline = false
                            browsePublicMode = false
                        },
                        onBack = { viewModel.navigateTo(Screen.DASHBOARD) }
                    )
                }
            }
        }
    }
}
