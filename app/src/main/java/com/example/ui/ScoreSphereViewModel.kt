package com.example.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.CricketRepository
import com.example.model.*
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class Screen {
    DASHBOARD,
    MATCHES,
    TOURNAMENTS,
    LIVE_SCORING,
    MATCH_DETAILS,
    TEAMS,
    CREATE_MATCH,
    STATS,
    PROFILE,
    PLAYER_PROFILE,
    PUBLIC_PLAYERS
}

class ScoreSphereViewModel(private val repository: CricketRepository) : ViewModel() {

    private val auth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth?.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _currentScreen = MutableStateFlow(Screen.DASHBOARD)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _selectedMatchId = MutableStateFlow<String?>(null)
    val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

    private val _selectedPlayerId = MutableStateFlow<String?>(null)
    val selectedPlayerId: StateFlow<String?> = _selectedPlayerId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _matchesFilterTab = MutableStateFlow("ALL") // "ALL", "LIVE", "UPCOMING", "COMPLETED"
    val matchesFilterTab: StateFlow<String> = _matchesFilterTab.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Modals in Live Scoring
    private val _showWicketDialog = MutableStateFlow(false)
    val showWicketDialog: StateFlow<Boolean> = _showWicketDialog.asStateFlow()

    private val _showBowlerDialog = MutableStateFlow(false)
    val showBowlerDialog: StateFlow<Boolean> = _showBowlerDialog.asStateFlow()

    private val _showInningsBreakDialog = MutableStateFlow(false)
    val showInningsBreakDialog: StateFlow<Boolean> = _showInningsBreakDialog.asStateFlow()

    // Sound and Haptic Feedback Settings
    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    fun toggleSound() {
        _soundEnabled.value = !_soundEnabled.value
    }

    fun toggleHaptic() {
        _hapticEnabled.value = !_hapticEnabled.value
    }

    val teams = repository.teams.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val players = repository.players.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val matches = repository.matches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tournaments = repository.tournaments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val isOffline = repository.isOffline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val isSyncing = repository.isSyncing.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val storageError: StateFlow<String?> = repository.storageError
    val userAccount: StateFlow<UserAccount> = repository.userAccount
    val publicCloudPlayers: StateFlow<List<PlayerProfile>> = repository.publicCloudPlayers
    val playerSyncStates: StateFlow<Map<String, PlayerSyncStatus>> = repository.playerSyncStates
    val pendingMasterSyncCount: StateFlow<Int> = repository.pendingMasterSyncCount
    val masterSyncNotice: StateFlow<String?> = repository.masterSyncNotice

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private val _publicSearchQuery = MutableStateFlow("")
    val publicSearchQuery: StateFlow<String> = _publicSearchQuery.asStateFlow()

    private val _selectedPublicProfile = MutableStateFlow<PlayerProfile?>(null)
    val selectedPublicProfile: StateFlow<PlayerProfile?> = _selectedPublicProfile.asStateFlow()

    private val _claimUiState = MutableStateFlow<ClaimUiState>(ClaimUiState.Idle)
    val claimUiState: StateFlow<ClaimUiState> = _claimUiState.asStateFlow()

    private val _issuedClaimCode = MutableStateFlow<IssuedClaimCodeResult?>(null)
    val issuedClaimCode: StateFlow<IssuedClaimCodeResult?> = _issuedClaimCode.asStateFlow()

    private val _issuedClaimError = MutableStateFlow<String?>(null)
    val issuedClaimError: StateFlow<String?> = _issuedClaimError.asStateFlow()

    private val _guestPlayerStatus = MutableStateFlow<String?>(null)
    val guestPlayerStatus: StateFlow<String?> = _guestPlayerStatus.asStateFlow()

    private val _roleAssignStatus = MutableStateFlow<String?>(null)
    val roleAssignStatus: StateFlow<String?> = _roleAssignStatus.asStateFlow()

    private val _playerBackScreen = MutableStateFlow(Screen.TEAMS)
    val playerBackScreen: StateFlow<Screen> = _playerBackScreen.asStateFlow()

    init {
        auth?.addAuthStateListener { fbAuth ->
            _currentUser.value = fbAuth.currentUser
        }
    }

    fun navigateTo(screen: Screen, matchId: String? = null) {
        if (matchId != null) {
            _selectedMatchId.value = matchId
        }
        _currentScreen.value = screen
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setMatchesFilterTab(tab: String) {
        _matchesFilterTab.value = tab
    }

    fun toggleOffline() {
        repository.setOfflineMode(!isOffline.value)
    }

    fun loadSampleData() {
        repository.loadSampleData()
    }

    // --- Authentication ---

    fun signInWithGoogle(context: Context) {
        _authLoading.value = true
        _authError.value = null

        val serverClientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            _authError.value = "Google Sign-In configuration missing"
            _authLoading.value = false
            return
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = serverClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

        viewModelScope.launch {
            try {
                val result = credentialManager.getCredential(context as Activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val fbAuth = auth ?: throw IllegalStateException("Firebase Auth is not initialized")
                    fbAuth.signInWithCredential(authCredential).await()
                    _authLoading.value = false
                } else {
                    _authError.value = "Unexpected credential returned"
                    _authLoading.value = false
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("ScoreSphereAuth", "Sign-in was cancelled by user: ${e.message}")
                _authLoading.value = false
            } catch (e: Exception) {
                Log.e("ScoreSphereAuth", "Google sign-in error", e)
                _authError.value = e.localizedMessage ?: "Sign in failed"
                _authLoading.value = false
            }
        }
    }

    fun signOut(context: Context) {
        auth?.signOut()
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.e("ScoreSphereAuth", "Error clearing credentials: ${e.message}")
            }
        }
    }

    // --- Live Scoring Actions ---

    fun recordRun(matchId: String, runs: Int) {
        val match = repository.getMatch(matchId) ?: return
        if (match.status != MatchStatus.LIVE) return
        val activeInnings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
        if (activeInnings.isCompleted) return
        if (activeInnings.mustChangeBowler) {
            _showBowlerDialog.value = true
            return
        }

        val updated = repository.recordDelivery(
            matchId = matchId,
            runsOffBat = runs,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = false
        )
        val newInnings = if (updated?.currentInningsIndex == 1) updated.innings1 else updated?.innings2
        if (updated?.status == MatchStatus.LIVE && newInnings?.mustChangeBowler == true) {
            _showBowlerDialog.value = true
        }
    }

    fun recordExtra(matchId: String, extraType: ExtraType, runsScored: Int = 0) {
        val match = repository.getMatch(matchId) ?: return
        if (match.status != MatchStatus.LIVE) return
        val activeInnings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
        if (activeInnings.isCompleted) return
        if (activeInnings.mustChangeBowler) {
            _showBowlerDialog.value = true
            return
        }

        val updated = repository.recordDelivery(
            matchId = matchId,
            runsOffBat = runsScored,
            extraType = extraType,
            extraRuns = extraType.autoExtraRuns,
            isWicket = false
        )
        val newInnings = if (updated?.currentInningsIndex == 1) updated.innings1 else updated?.innings2
        if (updated?.status == MatchStatus.LIVE && newInnings?.mustChangeBowler == true) {
            _showBowlerDialog.value = true
        }
    }

    fun openWicketModal() {
        _showWicketDialog.value = true
    }

    fun closeWicketModal() {
        _showWicketDialog.value = false
    }

    fun confirmWicket(
        matchId: String,
        wicketType: WicketType,
        dismissedPlayerId: String,
        fielderId: String?,
        nextBatterId: String?,
        nextBatterName: String? = null
    ) {
        _showWicketDialog.value = false
        val match = repository.getMatch(matchId) ?: return
        if (match.status != MatchStatus.LIVE) return
        val currentInnings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
        if (currentInnings.isCompleted) return

        val willBeAllOut = currentInnings.wickets + 1 >= 10
        val finalBatterId = if (willBeAllOut) {
            null
        } else if (!nextBatterName.isNullOrBlank()) {
            repository.getOrCreatePlayer(currentInnings.battingTeamId, nextBatterName, PlayerRole.BATTER).id
        } else {
            nextBatterId
        }

        val updated = repository.recordDelivery(
            matchId = matchId,
            runsOffBat = 0,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = true,
            wicketType = wicketType,
            dismissedPlayerId = dismissedPlayerId,
            fielderId = fielderId,
            nextBatterId = finalBatterId
        )
        val newInnings = if (updated?.currentInningsIndex == 1) updated.innings1 else updated?.innings2
        if (updated?.status == MatchStatus.LIVE && newInnings?.mustChangeBowler == true) {
            _showBowlerDialog.value = true
        }
    }

    fun swapStrike(matchId: String) {
        val match = repository.getMatch(matchId) ?: return
        if (match.status != MatchStatus.LIVE) return
        repository.swapStrikeManually(matchId)
    }

    fun openBowlerModal() {
        _showBowlerDialog.value = true
    }

    fun closeBowlerModal() {
        _showBowlerDialog.value = false
    }

    fun changeBowler(matchId: String, bowlerId: String) {
        _showBowlerDialog.value = false
        repository.changeBowler(matchId, bowlerId)
    }

    fun changeBowlerByName(matchId: String, bowlerName: String) {
        _showBowlerDialog.value = false
        repository.changeBowlerByName(matchId, bowlerName)
    }

    fun undoLastBall(matchId: String) {
        _showWicketDialog.value = false
        _showBowlerDialog.value = false
        repository.undoLastDelivery(matchId)
    }

    fun getLastDelivery(matchId: String): Delivery? {
        return repository.getLastDelivery(matchId)
    }

    fun editLastBall(
        matchId: String,
        runsOffBat: Int,
        extraType: ExtraType,
        extraRuns: Int,
        isWicket: Boolean,
        wicketType: WicketType? = null,
        dismissedPlayerId: String? = null,
        fielderId: String? = null,
        shotAngle: Float? = null,
        shotDistance: Float? = null,
        shotZone: String? = null,
        pitchLength: String? = null,
        pitchLine: String? = null
    ): CricketMatch? {
        return repository.editLastDelivery(
            matchId = matchId,
            newRunsOffBat = runsOffBat,
            newExtraType = extraType,
            newExtraRuns = extraRuns,
            newIsWicket = isWicket,
            newWicketType = wicketType,
            newDismissedPlayerId = dismissedPlayerId,
            newFielderId = fielderId,
            newShotAngle = shotAngle,
            newShotDistance = shotDistance,
            newShotZone = shotZone,
            newPitchLength = pitchLength,
            newPitchLine = pitchLine
        )
    }

    fun recordDeliveryWithTelemetry(
        matchId: String,
        runsOffBat: Int,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isWicket: Boolean = false,
        wicketType: WicketType? = null,
        dismissedPlayerId: String? = null,
        fielderId: String? = null,
        nextBatterId: String? = null,
        shotAngle: Float? = null,
        shotDistance: Float? = null,
        shotZone: String? = null,
        pitchLength: String? = null,
        pitchLine: String? = null
    ): CricketMatch? {
        val match = repository.getMatch(matchId) ?: return null
        if (match.status != MatchStatus.LIVE) return null
        val activeInnings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
        if (activeInnings.isCompleted) return null
        if (activeInnings.mustChangeBowler) {
            _showBowlerDialog.value = true
            return null
        }

        val updated = repository.recordDelivery(
            matchId = matchId,
            runsOffBat = runsOffBat,
            extraType = extraType,
            extraRuns = extraRuns,
            isWicket = isWicket,
            wicketType = wicketType,
            dismissedPlayerId = dismissedPlayerId,
            fielderId = fielderId,
            nextBatterId = nextBatterId,
            shotAngle = shotAngle,
            shotDistance = shotDistance,
            shotZone = shotZone,
            pitchLength = pitchLength,
            pitchLine = pitchLine
        )
        val newInnings = if (updated?.currentInningsIndex == 1) updated.innings1 else updated?.innings2
        if (updated?.status == MatchStatus.LIVE && newInnings?.mustChangeBowler == true) {
            _showBowlerDialog.value = true
        }
        return updated
    }

    fun applyDlsTarget(matchId: String, revisedOvers: Int, revisedTarget: Int, notes: String): CricketMatch? {
        return repository.applyDlsTarget(matchId, revisedOvers, revisedTarget, notes)
    }

    fun recordPenaltyRuns(matchId: String, toBattingTeam: Boolean, runs: Int = 5, reason: String = "Penalty runs"): CricketMatch? {
        return repository.recordPenaltyRuns(matchId, toBattingTeam, runs, reason)
    }

    fun retireBatter(
        matchId: String,
        batterId: String,
        isHurt: Boolean,
        nextBatterId: String? = null,
        nextBatterName: String? = null
    ): CricketMatch? {
        val finalNextBatterId = if (!nextBatterName.isNullOrBlank()) {
            val match = repository.getMatch(matchId)
            val currentInnings = if (match?.currentInningsIndex == 1) match.innings1 else match?.innings2
            if (currentInnings != null) {
                repository.getOrCreatePlayer(currentInnings.battingTeamId, nextBatterName, PlayerRole.BATTER).id
            } else nextBatterId
        } else {
            nextBatterId
        }
        return repository.retireBatter(matchId, batterId, isHurt, finalNextBatterId)
    }

    fun startSecondInnings(matchId: String, strikerId: String, nonStrikerId: String, bowlerId: String) {
        _showInningsBreakDialog.value = false
        repository.startSecondInnings(matchId, strikerId, nonStrikerId, bowlerId)
    }

    fun startInnings(matchId: String, strikerId: String, nonStrikerId: String, bowlerId: String) {
        val currentMatch = repository.getMatch(matchId) ?: return
        val activeInn = if (currentMatch.currentInningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val batTeamId = activeInn.battingTeamId.ifBlank {
            if (currentMatch.currentInningsIndex == 1) currentMatch.teamAId else currentMatch.teamBId
        }
        val bowlTeamId = activeInn.bowlingTeamId.ifBlank {
            if (batTeamId == currentMatch.teamAId) currentMatch.teamBId else currentMatch.teamAId
        }
        val resolvedStrikerId = if (repository.getPlayer(strikerId) != null) {
            strikerId
        } else {
            repository.getOrCreatePlayer(batTeamId, strikerId, PlayerRole.BATTER).id
        }
        val resolvedNonStrikerId = if (repository.getPlayer(nonStrikerId) != null) {
            nonStrikerId
        } else {
            repository.getOrCreatePlayer(batTeamId, nonStrikerId, PlayerRole.BATTER).id
        }
        val resolvedBowlerId = if (repository.getPlayer(bowlerId) != null) {
            bowlerId
        } else {
            repository.getOrCreatePlayer(bowlTeamId, bowlerId, PlayerRole.BOWLER).id
        }
        if (currentMatch.currentInningsIndex == 1) {
            val updatedInnings1 = currentMatch.innings1.copy(
                strikerId = resolvedStrikerId,
                nonStrikerId = resolvedNonStrikerId,
                currentBowlerId = resolvedBowlerId
            )
            repository.updateMatch(currentMatch.copy(innings1 = updatedInnings1, status = MatchStatus.LIVE))
        } else {
            repository.startSecondInnings(matchId, resolvedStrikerId, resolvedNonStrikerId, resolvedBowlerId)
        }
    }

    // --- Dynamic Player & Match Creation Actions ---

    fun updatePlayerName(playerId: String, newName: String) {
        repository.updatePlayerName(playerId, newName)
    }

    fun getOrCreatePlayer(teamId: String, name: String, role: PlayerRole = PlayerRole.BATTER): Player {
        return repository.getOrCreatePlayer(teamId, name, role)
    }

    fun quickStartMatch(
        teamAName: String,
        teamBName: String,
        overs: Int = 10,
        tossWinnerTeamIndex: Int = 1,
        tossDecision: TossDecision = TossDecision.BAT,
        strikerName: String,
        nonStrikerName: String,
        bowlerName: String,
        venue: String = "Local Ground",
        tournamentName: String = "Local Match",
        tournamentId: String? = null
    ): CricketMatch {
        val match = repository.quickStartMatch(
            teamAName = teamAName,
            teamBName = teamBName,
            overs = overs,
            tossWinnerTeamIndex = tossWinnerTeamIndex,
            tossDecision = tossDecision,
            strikerName = strikerName,
            nonStrikerName = nonStrikerName,
            bowlerName = bowlerName,
            venue = venue,
            tournamentName = tournamentName,
            tournamentId = tournamentId
        )
        _selectedMatchId.value = match.id
        _currentScreen.value = Screen.LIVE_SCORING
        return match
    }

    fun createTeam(name: String, shortName: String, city: String, colorHex: String): Team {
        return repository.createTeam(name, shortName, city, colorHex)
    }

    fun addPlayer(teamId: String, name: String, role: PlayerRole, isCaptain: Boolean = false, isKeeper: Boolean = false): Player {
        return repository.addPlayer(teamId, name, role, isCaptain = isCaptain, isWicketKeeper = isKeeper)
    }

    fun createMatch(
        teamAId: String,
        teamBId: String,
        venue: String,
        format: MatchFormat,
        totalOvers: Int,
        tossWinnerId: String,
        tossDecision: TossDecision,
        strikerId: String,
        nonStrikerId: String,
        openingBowlerId: String,
        tournamentName: String,
        tournamentId: String? = null
    ): CricketMatch {
        val match = repository.createMatch(
            teamAId = teamAId,
            teamBId = teamBId,
            venue = venue,
            format = format,
            totalOvers = totalOvers,
            tossWinnerId = tossWinnerId,
            tossDecision = tossDecision,
            strikerId = strikerId,
            nonStrikerId = nonStrikerId,
            openingBowlerId = openingBowlerId,
            tournamentName = tournamentName,
            tournamentId = tournamentId
        )
        _selectedMatchId.value = match.id
        _currentScreen.value = Screen.LIVE_SCORING
        return match
    }

    // --- Tournament Management ---

    fun selectTournament(tournamentId: String) {
        _selectedTournamentId.value = tournamentId
    }

    fun createTournament(
        name: String,
        shortCode: String,
        venue: String = "City Stadium",
        format: MatchFormat = MatchFormat.T20,
        totalOvers: Int = 20,
        selectedTeamIds: List<String> = emptyList(),
        description: String = "",
        bannerColorHex: String = "#00E676"
    ): Tournament {
        val tournament = repository.createTournament(
            name = name,
            shortCode = shortCode,
            venue = venue,
            format = format,
            totalOvers = totalOvers,
            participatingTeamIds = selectedTeamIds,
            description = description,
            bannerColorHex = bannerColorHex
        )
        _selectedTournamentId.value = tournament.id
        return tournament
    }

    fun addTeamToTournament(tournamentId: String, teamId: String) {
        repository.addTeamToTournament(tournamentId, teamId)
    }

    fun removeTeamFromTournament(tournamentId: String, teamId: String) {
        repository.removeTeamFromTournament(tournamentId, teamId)
    }

    fun getTournament(tournamentId: String): Tournament? = repository.getTournament(tournamentId)

    fun getTournamentStandings(tournamentId: String): List<TeamStanding> = repository.getPointsTable(tournamentId)

    fun getTournamentMatches(tournamentId: String): List<CricketMatch> = repository.getMatchesForTournament(tournamentId)

    fun getTeamsForTournament(tournamentId: String): List<Team> {
        val tournament = repository.getTournament(tournamentId) ?: return emptyList()
        return repository.teams.value.filter { it.id in tournament.participatingTeamIds }
    }

    fun getTournamentBatterLeaders(tournamentId: String): List<TournamentCapLeader> {
        return repository.getTournamentBatterLeaders(tournamentId)
    }

    fun getTournamentBowlerLeaders(tournamentId: String): List<TournamentCapLeader> {
        return repository.getTournamentBowlerLeaders(tournamentId)
    }

    // --- Scorecard, Public Player Directory & Profile Claiming ---

    fun selectPlayer(playerId: String, fromScreen: Screen = Screen.TEAMS) {
        _playerBackScreen.value = fromScreen
        _selectedPlayerId.value = playerId
        _selectedPublicProfile.value = repository.getPlayerProfile(playerId)
        _claimUiState.value = ClaimUiState.Idle
        _issuedClaimCode.value = null
        _issuedClaimError.value = null
        _currentScreen.value = Screen.PLAYER_PROFILE
        viewModelScope.launch {
            val remote = repository.loadPublicPlayerProfile(playerId)
            if (remote != null && _selectedPlayerId.value == playerId) {
                _selectedPublicProfile.value = remote
            }
        }
    }

    fun openPublicPlayerProfile(playerIdOrCode: String, fromScreen: Screen = Screen.PUBLIC_PLAYERS) {
        _playerBackScreen.value = fromScreen
        _selectedPlayerId.value = playerIdOrCode
        _claimUiState.value = ClaimUiState.Idle
        _issuedClaimCode.value = null
        _issuedClaimError.value = null
        _currentScreen.value = Screen.PLAYER_PROFILE
        viewModelScope.launch {
            val profile = repository.loadPublicPlayerProfile(playerIdOrCode)
            if (profile != null) {
                _selectedPlayerId.value = profile.player.id
                _selectedPublicProfile.value = profile
            }
        }
    }

    fun setPublicSearchQuery(query: String) {
        _publicSearchQuery.value = query
    }

    fun getFilteredPublicPlayers(query: String = _publicSearchQuery.value): List<PlayerProfile> {
        return repository.searchPublicPlayers(query)
    }

    fun createGuestPlayer(
        name: String,
        teamId: String,
        role: PlayerRole,
        battingStyle: String = "Right-hand bat",
        bowlingStyle: String = "Right-arm medium",
        isCaptain: Boolean = false,
        isWicketKeeper: Boolean = false,
        bio: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.createGuestPlayer(
                name = name,
                teamId = teamId,
                role = role,
                battingStyle = battingStyle,
                bowlingStyle = bowlingStyle,
                isCaptain = isCaptain,
                isWicketKeeper = isWicketKeeper,
                bio = bio
            )
            _guestPlayerStatus.value = res.fold(
                onSuccess = { p ->
                    when (repository.getPlayerSyncStatus(p.id)) {
                        PlayerSyncStatus.SYNCED ->
                            "Player registered in master directory: ${p.name} (${p.displayPlayerId})"
                        PlayerSyncStatus.REQUIRES_MANAGER_ROLE ->
                            "Saved locally: ${p.name} (${p.displayPlayerId}) • Manager role needed for master sync"
                        PlayerSyncStatus.SYNC_FAILED ->
                            "Saved locally: ${p.name} (${p.displayPlayerId}) • Tap Sync Now to retry master sync"
                        PlayerSyncStatus.PENDING_SYNC, PlayerSyncStatus.SYNCING ->
                            "Saved locally & queued for master sync: ${p.name} (${p.displayPlayerId})"
                    }
                },
                onFailure = { e -> e.message ?: "Failed to create guest player" }
            )
        }
    }

    fun retryPendingMasterPlayerSync() {
        repository.retryPendingMasterPlayerSync()
    }

    fun clearMasterSyncNotice() {
        repository.clearMasterSyncNotice()
    }

    fun clearGuestPlayerStatus() {
        _guestPlayerStatus.value = null
    }

    fun issueClaimCode(playerId: String, expiresInHours: Int = 24) {
        _issuedClaimError.value = null
        viewModelScope.launch {
            val res = repository.issueClaimCode(playerId, expiresInHours)
            res.fold(
                onSuccess = { result ->
                    _issuedClaimCode.value = result
                    _issuedClaimError.value = null
                },
                onFailure = { err ->
                    _issuedClaimError.value = err.message ?: "Could not issue claim code."
                }
            )
        }
    }

    fun clearIssuedClaimCode() {
        _issuedClaimCode.value = null
        _issuedClaimError.value = null
    }

    fun claimPlayerProfile(playerId: String, claimCode: String) {
        if (claimCode.isBlank()) {
            _claimUiState.value = ClaimUiState.Error("Please enter the verification claim code.")
            return
        }
        _claimUiState.value = ClaimUiState.Loading
        viewModelScope.launch {
            val res = repository.claimProfile(playerId, claimCode)
            res.fold(
                onSuccess = { (claimedId, pubCode) ->
                    val refreshed = repository.loadPublicPlayerProfile(claimedId)
                    if (refreshed != null) {
                        _selectedPublicProfile.value = refreshed
                    }
                    _claimUiState.value = ClaimUiState.Success(
                        playerId = claimedId,
                        publicCode = pubCode,
                        message = "Profile claimed successfully! Match history & statistics preserved."
                    )
                },
                onFailure = { err ->
                    _claimUiState.value = ClaimUiState.Error(
                        err.message ?: "Claim verification failed. Check code or authorization."
                    )
                }
            )
        }
    }

    fun resetClaimState() {
        _claimUiState.value = ClaimUiState.Idle
    }

    fun updateClaimedOwnerBio(
        playerId: String,
        battingStyle: String,
        bowlingStyle: String,
        bio: String,
        photoUrl: String
    ) {
        viewModelScope.launch {
            val res = repository.updateClaimedOwnerBio(playerId, battingStyle, bowlingStyle, bio, photoUrl)
            if (res.isSuccess) {
                val refreshed = repository.loadPublicPlayerProfile(playerId)
                if (refreshed != null) {
                    _selectedPublicProfile.value = refreshed
                }
            }
        }
    }

    fun assignUserRole(targetUid: String, role: UserRole) {
        viewModelScope.launch {
            val res = repository.assignUserRole(targetUid.trim(), role)
            _roleAssignStatus.value = res.fold(
                onSuccess = { "Updated role to ${role.label} for $targetUid" },
                onFailure = { e -> e.message ?: "Failed to assign role" }
            )
        }
    }

    fun clearRoleAssignStatus() {
        _roleAssignStatus.value = null
    }

    fun refreshUserAccount() {
        viewModelScope.launch {
            repository.refreshUserAccount()
        }
    }

    fun getPlayerProfile(playerId: String): PlayerProfile {
        val local = repository.getPlayerProfile(playerId)
        val cachedRemote = _selectedPublicProfile.value
        return if (cachedRemote != null && cachedRemote.player.id == playerId &&
            (local.player.name.isBlank() || cachedRemote.matchesPlayed >= local.matchesPlayed)
        ) {
            cachedRemote
        } else if (local.player.id.isNotBlank()) {
            local
        } else {
            cachedRemote ?: local
        }
    }

    fun syncPlayerProfile(profile: PlayerProfile) = repository.syncPlayerProfileToCloud(profile)

    fun updatePlayerBio(
        playerId: String,
        name: String,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        isCaptain: Boolean,
        isWicketKeeper: Boolean
    ) {
        repository.updatePlayerBio(playerId, name, role, battingStyle, bowlingStyle, isCaptain, isWicketKeeper)
    }

    fun getBattingScorecard(matchId: String, inningsIndex: Int) = repository.getBattingScorecard(matchId, inningsIndex)
    fun getBowlingScorecard(matchId: String, inningsIndex: Int) = repository.getBowlingScorecard(matchId, inningsIndex)
    fun getFallOfWickets(matchId: String, inningsIndex: Int) = repository.getFallOfWickets(matchId, inningsIndex)
    fun getCurrentPartnership(matchId: String) = repository.getCurrentPartnership(matchId)
    fun getDeliveries(matchId: String, inningsIndex: Int) = repository.getDeliveriesForMatch(matchId, inningsIndex)
    fun getCareerStats() = repository.getCareerStats()
    fun getMatchMilestones(matchId: String) = repository.getMatchMilestones(matchId)
    fun getPlayersForTeam(teamId: String) = repository.getPlayersForTeam(teamId)
    fun getTeam(teamId: String) = repository.getTeam(teamId)
    fun getMatch(matchId: String) = repository.getMatch(matchId)
}
