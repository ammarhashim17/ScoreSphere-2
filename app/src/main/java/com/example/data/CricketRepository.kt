package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.R
import com.example.data.firestore.CloudFunctionException
import com.example.data.firestore.FirestoreCricketRepository
import com.example.data.firestore.FirestoreErrorHandler
import com.example.data.firestore.MasterPlayerCloudGateway
import com.example.data.firestore.OperationType
import com.example.data.firestore.ScoreSphereCloudFunctionsClient
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.UUID

class CricketRepository(
    private val context: Context,
    private val cloudGateway: MasterPlayerCloudGateway? = null,
    private val networkAvailabilityProvider: (() -> Boolean)? = null,
    private val registerNetworkCallback: Boolean = true,
    private val currentUidProvider: (() -> String?)? = null
) {

    private val auth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    private val firestore: FirebaseFirestore? by lazy {
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            if (dbId.isNotBlank() && dbId != "(default)") {
                FirebaseFirestore.getInstance(dbId)
            } else {
                Log.w("CricketRepo", "Missing named firestore_database_id configuration")
                null
            }
        } catch (e: Exception) {
            Log.e("CricketRepo", "Failed to initialize named Firestore instance: ${e.message}")
            null
        }
    }

    val firestoreCricketRepository: FirestoreCricketRepository by lazy {
        FirestoreCricketRepository(firestore)
    }

    val cloudFunctionsClient: ScoreSphereCloudFunctionsClient by lazy {
        ScoreSphereCloudFunctionsClient(auth)
    }

    private val masterGateway: MasterPlayerCloudGateway by lazy {
        cloudGateway ?: cloudFunctionsClient
    }

    private val ioScope = CoroutineScope(Dispatchers.IO)
    private val syncMutex = Mutex()
    private val inFlightMasterSyncIds = Collections.synchronizedSet(mutableSetOf<String>())

    // In-memory local-first state flows
    private val _teams = MutableStateFlow<List<Team>>(emptyList())
    val teams: StateFlow<List<Team>> = _teams.asStateFlow()

    private val _players = MutableStateFlow<List<Player>>(emptyList())
    val players: StateFlow<List<Player>> = _players.asStateFlow()

    private val _matches = MutableStateFlow<List<CricketMatch>>(emptyList())
    val matches: StateFlow<List<CricketMatch>> = _matches.asStateFlow()

    private val _tournaments = MutableStateFlow<List<Tournament>>(emptyList())
    val tournaments: StateFlow<List<Tournament>> = _tournaments.asStateFlow()

    private val _deliveries = MutableStateFlow<Map<String, List<Delivery>>>(emptyMap())
    val deliveries: StateFlow<Map<String, List<Delivery>>> = _deliveries.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _userAccount = MutableStateFlow(UserAccount())
    val userAccount: StateFlow<UserAccount> = _userAccount.asStateFlow()

    private val _publicCloudPlayers = MutableStateFlow<List<PlayerProfile>>(emptyList())
    val publicCloudPlayers: StateFlow<List<PlayerProfile>> = _publicCloudPlayers.asStateFlow()

    private val _pendingMasterSyncIds = MutableStateFlow<Set<String>>(emptySet())
    val pendingMasterSyncIds: StateFlow<Set<String>> = _pendingMasterSyncIds.asStateFlow()

    private val _pendingMasterSyncCount = MutableStateFlow(0)
    val pendingMasterSyncCount: StateFlow<Int> = _pendingMasterSyncCount.asStateFlow()

    private val _playerSyncStates = MutableStateFlow<Map<String, PlayerSyncStatus>>(emptyMap())
    val playerSyncStates: StateFlow<Map<String, PlayerSyncStatus>> = _playerSyncStates.asStateFlow()

    private val _masterSyncNotice = MutableStateFlow<String?>(null)
    val masterSyncNotice: StateFlow<String?> = _masterSyncNotice.asStateFlow()

    private val localStorage = CricketLocalStorage(context)
    val storageError: StateFlow<String?> = localStorage.storageError

    init {
        // Load durable local storage first
        val saved = localStorage.loadAll()
        if (saved != null) {
            // Filter out any legacy sample fixtures while strictly preserving user data
            val sampleTournamentNames = setOf("Summer Premier League", "Summer Premier League 2026", "Champions Trophy 10-Over Cup")
            val sampleVenues = setOf("Lord's Recreation Ground, Pitch 1", "St. Jude Match Oval")

            val cleanMatches = saved.matches.filterNot { m ->
                m.tournamentName in sampleTournamentNames ||
                m.venue in sampleVenues ||
                (m.teamAName == "Riverside XI" && m.teamBName == "Northwood CC") ||
                (m.teamAName == "Northwood CC" && m.teamBName == "Riverside XI") ||
                (m.teamAName == "St. Jude CC" && m.teamBName == "Valley Titans")
            }

            val cleanTournaments = saved.tournaments.filterNot { t ->
                t.name in sampleTournamentNames || t.shortCode in setOf("SPL", "CTC")
            }

            val prunedMatchIds = saved.matches.filterNot { cleanMatches.contains(it) }.map { it.id }.toSet()
            val cleanDeliveries = saved.deliveries.filterKeys { !prunedMatchIds.contains(it) }

            _teams.value = saved.teams
            _players.value = saved.players
            _tournaments.value = cleanTournaments
            _matches.value = cleanMatches
            _deliveries.value = cleanDeliveries
            _pendingMasterSyncIds.value = saved.pendingMasterSyncIds
            _pendingMasterSyncCount.value = saved.pendingMasterSyncIds.size
            _playerSyncStates.value = saved.playerSyncStates

            if (cleanMatches.size != saved.matches.size || cleanTournaments.size != saved.tournaments.size) {
                persistLocalChanges()
            }
        } else {
            // Clean empty state for new users: no artificial or imaginary matches
            _teams.value = emptyList()
            _players.value = emptyList()
            _tournaments.value = emptyList()
            _matches.value = emptyList()
            _deliveries.value = emptyMap()
            _pendingMasterSyncIds.value = emptySet()
            _pendingMasterSyncCount.value = 0
            _playerSyncStates.value = emptyMap()
            persistLocalChanges()
        }

        // Observe public player statistics without requiring authentication
        ioScope.launch {
            try {
                firestoreCricketRepository.observePublicPlayerStats().collect { cloudProfiles ->
                    _publicCloudPlayers.value = cloudProfiles
                    // Mark any local players observed in publicPlayerStats as synced if they are not queued for metadata update
                    val cloudIds = cloudProfiles.map { it.player.id }.toSet()
                    if (cloudIds.isNotEmpty()) {
                        val updatedStates = _playerSyncStates.value.toMutableMap()
                        var changed = false
                        for (cId in cloudIds) {
                            if (cId !in _pendingMasterSyncIds.value && updatedStates[cId] == null) {
                                updatedStates[cId] = PlayerSyncStatus.SYNCED
                                changed = true
                            }
                        }
                        if (changed) {
                            _playerSyncStates.value = updatedStates
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("CricketRepo", "Public stats observer notice: ${e.message}")
            }
        }

        // Observe connectivity changes to flush offline-queued master player registrations automatically
        if (registerNetworkCallback) {
            registerConnectivityObserver()
        }

        // Observe auth state and sync with Firestore if signed in
        auth?.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                ioScope.launch {
                    _userAccount.value = firestoreCricketRepository.fetchOrInitUserAccount(user)
                    flushPendingMasterPlayerSync()
                }
                syncFromCloud(user.uid)
            } else {
                _userAccount.value = UserAccount()
            }
        }
    }

    private fun activeUserUid(): String? = currentUidProvider?.invoke() ?: auth?.currentUser?.uid

    private fun hasNetworkConnectivity(): Boolean {
        if (networkAvailabilityProvider != null) {
            return networkAvailabilityProvider.invoke() && !_isOffline.value
        }
        if (_isOffline.value) return false
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun registerConnectivityObserver() {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    ioScope.launch {
                        if (!_isOffline.value && activeUserUid() != null) {
                            flushPendingMasterPlayerSync()
                        }
                    }
                }
            })
        } catch (e: Exception) {
            Log.w("CricketRepo", "Connectivity observer registration skipped: ${e.message}")
        }
    }

    internal fun setUserAccountForTesting(account: UserAccount) {
        _userAccount.value = account
    }

    fun clearMasterSyncNotice() {
        _masterSyncNotice.value = null
    }

    private fun updateMasterSyncState(
        pendingIds: Set<String> = _pendingMasterSyncIds.value,
        states: Map<String, PlayerSyncStatus> = _playerSyncStates.value
    ) {
        _pendingMasterSyncIds.value = pendingIds
        _pendingMasterSyncCount.value = pendingIds.size
        _playerSyncStates.value = states
    }

    fun persistLocalChanges() {
        localStorage.saveAll(
            teams = _teams.value,
            players = _players.value,
            matches = _matches.value,
            deliveries = _deliveries.value,
            tournaments = _tournaments.value,
            pendingMasterSyncIds = _pendingMasterSyncIds.value,
            playerSyncStates = _playerSyncStates.value
        )
    }

    fun setOfflineMode(offline: Boolean) {
        _isOffline.value = offline
        if (!offline && activeUserUid() != null) {
            ioScope.launch {
                flushPendingMasterPlayerSync()
            }
        }
    }

    // --- Team Operations ---

    fun createTeam(name: String, shortName: String, city: String, colorHex: String = "#0F472A"): Team {
        val team = Team(
            id = UUID.randomUUID().toString(),
            name = name,
            shortName = shortName.uppercase(),
            city = city,
            colorHex = colorHex
        )
        _teams.value = _teams.value + team
        persistLocalChanges()
        syncTeamToCloud(team)
        return team
    }

    fun getTeam(teamId: String): Team? = _teams.value.find { it.id == teamId }

    // --- Unified Player Operations & Master Registry Synchronization ---

    private fun createOrRegisterPlayerInternal(
        teamId: String,
        name: String,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        isCaptain: Boolean,
        isWicketKeeper: Boolean,
        bio: String
    ): Player {
        val cleanName = name.trim().ifBlank { "Player ${_players.value.count { it.teamId == teamId } + 1}" }
        val team = getTeam(teamId)
        val teamName = team?.name?.takeIf { it.isNotBlank() } ?: "Independent Squad"
        val playerId = UUID.randomUUID().toString()
        val publicCode = generatePublicPlayerCode(cleanName, playerId)

        val player = Player(
            id = playerId,
            teamId = teamId,
            name = cleanName,
            role = role,
            battingStyle = battingStyle.trim().ifBlank { "Right-hand bat" },
            bowlingStyle = bowlingStyle.trim().ifBlank { "Right-arm medium" },
            isCaptain = isCaptain,
            isWicketKeeper = isWicketKeeper,
            publicCode = publicCode,
            teamHistory = listOf(teamName),
            bio = bio.trim(),
            claimed = false
        )

        _players.value = _players.value + player
        val initialStatus = if (!_userAccount.value.role.canManagePlayers && activeUserUid() != null) {
            PlayerSyncStatus.REQUIRES_MANAGER_ROLE
        } else {
            PlayerSyncStatus.PENDING_SYNC
        }
        updateMasterSyncState(
            pendingIds = _pendingMasterSyncIds.value + playerId,
            states = _playerSyncStates.value + (playerId to initialStatus)
        )
        persistLocalChanges()
        if (team != null) {
            syncTeamToCloud(team)
        }
        syncPlayerToCloud(player)
        return player
    }

    fun addPlayer(
        teamId: String,
        name: String,
        role: PlayerRole,
        battingStyle: String = "Right-hand bat",
        bowlingStyle: String = "Right-arm medium",
        isCaptain: Boolean = false,
        isWicketKeeper: Boolean = false
    ): Player {
        val player = createOrRegisterPlayerInternal(
            teamId = teamId,
            name = name,
            role = role,
            battingStyle = battingStyle,
            bowlingStyle = bowlingStyle,
            isCaptain = isCaptain,
            isWicketKeeper = isWicketKeeper,
            bio = ""
        )
        ioScope.launch {
            syncPlayerToMasterRegistry(player.id)
        }
        return player
    }

    suspend fun createGuestPlayer(
        name: String,
        teamId: String,
        role: PlayerRole,
        battingStyle: String = "Right-hand bat",
        bowlingStyle: String = "Right-arm medium",
        isCaptain: Boolean = false,
        isWicketKeeper: Boolean = false,
        bio: String = ""
    ): Result<Player> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Player name is required."))
        }
        val player = createOrRegisterPlayerInternal(
            teamId = teamId,
            name = cleanName,
            role = role,
            battingStyle = battingStyle,
            bowlingStyle = bowlingStyle,
            isCaptain = isCaptain,
            isWicketKeeper = isWicketKeeper,
            bio = bio
        )
        syncPlayerToMasterRegistry(player.id)
        val latest = getPlayer(player.id) ?: player
        return Result.success(latest)
    }

    fun getPlayersForTeam(teamId: String): List<Player> = _players.value.filter { it.teamId == teamId }

    fun getPlayer(playerId: String): Player? = _players.value.find { it.id == playerId }

    fun getPlayerSyncStatus(playerId: String): PlayerSyncStatus {
        _playerSyncStates.value[playerId]?.let { return it }
        if (playerId in _pendingMasterSyncIds.value) return PlayerSyncStatus.PENDING_SYNC
        if (_publicCloudPlayers.value.any { it.player.id == playerId }) return PlayerSyncStatus.SYNCED
        return PlayerSyncStatus.PENDING_SYNC
    }

    fun getOrCreatePlayer(
        teamId: String,
        name: String,
        role: PlayerRole = PlayerRole.BATTER
    ): Player {
        val cleanName = name.trim()
        val existing = _players.value.find { it.teamId == teamId && it.name.equals(cleanName, ignoreCase = true) }
        if (existing != null) {
            val state = _playerSyncStates.value[existing.id]
            val inCloud = _publicCloudPlayers.value.any { it.player.id == existing.id }
            if (!inCloud && state != PlayerSyncStatus.SYNCED) {
                if (existing.id !in _pendingMasterSyncIds.value) {
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value + existing.id,
                        states = _playerSyncStates.value + (existing.id to (state ?: PlayerSyncStatus.PENDING_SYNC))
                    )
                    persistLocalChanges()
                }
                ioScope.launch {
                    syncPlayerToMasterRegistry(existing.id)
                }
            }
            return existing
        }
        val finalName = if (cleanName.isNotBlank()) cleanName else "Player ${_players.value.count { it.teamId == teamId } + 1}"
        return addPlayer(teamId = teamId, name = finalName, role = role)
    }

    fun updatePlayerName(playerId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val existing = _players.value.find { it.id == playerId } ?: return
        val updated = existing.copy(
            name = clean,
            publicCode = existing.publicCode.ifBlank { generatePublicPlayerCode(clean, existing.id) }
        )
        _players.value = _players.value.map { if (it.id == playerId) updated else it }
        updateMasterSyncState(
            pendingIds = _pendingMasterSyncIds.value + playerId,
            states = _playerSyncStates.value + (playerId to PlayerSyncStatus.PENDING_SYNC)
        )
        persistLocalChanges()
        syncPlayerToCloud(updated)
        ioScope.launch {
            syncPlayerToMasterRegistry(playerId)
        }
    }

    suspend fun syncPlayerToMasterRegistry(playerId: String): PlayerSyncStatus {
        return syncMutex.withLock {
            val player = _players.value.find { it.id == playerId }
            if (player == null) {
                updateMasterSyncState(
                    pendingIds = _pendingMasterSyncIds.value - playerId,
                    states = _playerSyncStates.value - playerId
                )
                persistLocalChanges()
                return@withLock PlayerSyncStatus.SYNCED
            }

            if (!inFlightMasterSyncIds.add(playerId)) {
                return@withLock _playerSyncStates.value[playerId] ?: PlayerSyncStatus.SYNCING
            }

            try {
                val uid = activeUserUid()
                if (!hasNetworkConnectivity() || _isOffline.value || uid.isNullOrBlank()) {
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value + playerId,
                        states = _playerSyncStates.value + (playerId to PlayerSyncStatus.PENDING_SYNC)
                    )
                    persistLocalChanges()
                    return@withLock PlayerSyncStatus.PENDING_SYNC
                }

                // Ensure userAccount role has loaded if FirebaseUser exists before judging permissions
                val fbUser = auth?.currentUser
                if (fbUser != null && _userAccount.value.userId != uid) {
                    _userAccount.value = firestoreCricketRepository.fetchOrInitUserAccount(fbUser)
                }

                if (!_userAccount.value.role.canManagePlayers) {
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value + playerId,
                        states = _playerSyncStates.value + (playerId to PlayerSyncStatus.REQUIRES_MANAGER_ROLE)
                    )
                    _masterSyncNotice.value = "Queued locally: Team Manager or Admin role is required to register players in the master registry."
                    persistLocalChanges()
                    return@withLock PlayerSyncStatus.REQUIRES_MANAGER_ROLE
                }

                _playerSyncStates.value = _playerSyncStates.value + (playerId to PlayerSyncStatus.SYNCING)

                val team = getTeam(player.teamId)
                val teamName = team?.name?.takeIf { it.isNotBlank() }
                    ?: player.teamHistory.firstOrNull { it.isNotBlank() }
                    ?: "Independent Squad"
                val teamShort = team?.shortName?.takeIf { it.isNotBlank() } ?: teamName.take(3).uppercase()
                val teamHistory = (player.teamHistory + listOf(teamName))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()

                val cfRes = masterGateway.createGuestPlayer(
                    playerId = player.id,
                    publicCode = player.displayPlayerId,
                    name = player.name,
                    teamId = player.teamId,
                    teamName = teamName,
                    teamShort = teamShort,
                    teamHistory = teamHistory,
                    role = player.role,
                    battingStyle = player.battingStyle,
                    bowlingStyle = player.bowlingStyle,
                    isCaptain = player.isCaptain,
                    isWicketKeeper = player.isWicketKeeper,
                    bio = player.bio
                )

                if (cfRes.isSuccess) {
                    val result = cfRes.getOrThrow()
                    val canonical = player.copy(
                        publicCode = result.publicCode.ifBlank { player.displayPlayerId },
                        teamHistory = teamHistory,
                        claimed = result.claimed || player.claimed
                    )
                    if (canonical != player) {
                        _players.value = _players.value.map { if (it.id == playerId) canonical else it }
                    }
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value - playerId,
                        states = _playerSyncStates.value + (playerId to PlayerSyncStatus.SYNCED)
                    )
                    _masterSyncNotice.value = null
                    persistLocalChanges()
                    if (team != null) {
                        syncTeamToCloud(team)
                    }
                    syncPlayerToCloud(canonical)
                    syncCompletedMatchesForPlayer(playerId, uid)
                    return@withLock PlayerSyncStatus.SYNCED
                }

                val err = cfRes.exceptionOrNull()
                val httpCode = (err as? CloudFunctionException)?.httpCode ?: -1
                if (httpCode == 404) {
                    val fallbackRes = firestoreCricketRepository.createMasterPlayerIfAbsent(player, team, uid)
                    val notice = if (fallbackRes.isSuccess) {
                        "Registered /players/${player.id}, but /functions (createGuestPlayer) must be deployed to publish publicPlayerStats."
                    } else {
                        err?.message ?: "Cloud Function createGuestPlayer not deployed (HTTP 404)."
                    }
                    _masterSyncNotice.value = notice
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value + playerId,
                        states = _playerSyncStates.value + (playerId to PlayerSyncStatus.SYNC_FAILED)
                    )
                    persistLocalChanges()
                    return@withLock PlayerSyncStatus.SYNC_FAILED
                }

                if (httpCode == 403 || httpCode == 409) {
                    val status = if (httpCode == 403) PlayerSyncStatus.REQUIRES_MANAGER_ROLE else PlayerSyncStatus.SYNC_FAILED
                    _masterSyncNotice.value = err?.message
                    updateMasterSyncState(
                        pendingIds = _pendingMasterSyncIds.value + playerId,
                        states = _playerSyncStates.value + (playerId to status)
                    )
                    persistLocalChanges()
                    return@withLock status
                }

                val retryStatus = if (httpCode == 0 || !hasNetworkConnectivity() || _isOffline.value) {
                    PlayerSyncStatus.PENDING_SYNC
                } else {
                    PlayerSyncStatus.SYNC_FAILED
                }
                _masterSyncNotice.value = err?.message
                updateMasterSyncState(
                    pendingIds = _pendingMasterSyncIds.value + playerId,
                    states = _playerSyncStates.value + (playerId to retryStatus)
                )
                persistLocalChanges()
                return@withLock retryStatus
            } finally {
                inFlightMasterSyncIds.remove(playerId)
            }
        }
    }

    private suspend fun syncCompletedMatchesForPlayer(playerId: String, uid: String) {
        val player = getPlayer(playerId) ?: return
        val completedMatches = _matches.value.filter { match ->
            if (match.status != MatchStatus.COMPLETED) return@filter false
            val matchDels = _deliveries.value[match.id].orEmpty()
            match.teamAId == player.teamId ||
                match.teamBId == player.teamId ||
                matchDels.any {
                    it.strikerId == playerId ||
                        it.nonStrikerId == playerId ||
                        it.bowlerId == playerId ||
                        it.fielderId == playerId ||
                        it.dismissedPlayerId == playerId
                }
        }
        if (completedMatches.isEmpty()) return
        val squadMap = _players.value.associate { it.id to it.teamId }
        for (match in completedMatches) {
            val matchDeliveries = _deliveries.value[match.id].orEmpty()
            firestoreCricketRepository.saveMatch(match, uid)
            if (matchDeliveries.isNotEmpty()) {
                firestoreCricketRepository.saveDeliveriesBatch(match.id, matchDeliveries, uid)
            }
            masterGateway.recalculateMatchStats(match.id, uid, squadMap)
        }
    }

    suspend fun flushPendingMasterPlayerSync(): Int {
        val ids = _pendingMasterSyncIds.value.toList()
        if (ids.isEmpty()) return 0
        if (!hasNetworkConnectivity() || _isOffline.value || activeUserUid().isNullOrBlank()) {
            return 0
        }
        var synced = 0
        for (id in ids) {
            val st = syncPlayerToMasterRegistry(id)
            if (st == PlayerSyncStatus.SYNCED) {
                synced++
            }
        }
        return synced
    }

    fun retryPendingMasterPlayerSync() {
        ioScope.launch {
            flushPendingMasterPlayerSync()
        }
    }

    fun retryPlayerMasterSync(playerId: String) {
        ioScope.launch {
            syncPlayerToMasterRegistry(playerId)
        }
    }

    // --- Tournament Operations ---

    fun createTournament(
        name: String,
        shortCode: String,
        venue: String = "City Stadium",
        format: MatchFormat = MatchFormat.T20,
        totalOvers: Int = 20,
        participatingTeamIds: List<String> = emptyList(),
        description: String = "",
        bannerColorHex: String = "#00E676"
    ): Tournament {
        val tournament = Tournament(
            id = UUID.randomUUID().toString(),
            name = name,
            shortCode = shortCode.uppercase(),
            edition = "2026",
            description = description,
            venue = venue,
            format = format,
            totalOvers = totalOvers,
            participatingTeamIds = participatingTeamIds,
            status = "ONGOING",
            bannerColorHex = bannerColorHex
        )
        _tournaments.value = _tournaments.value + tournament
        persistLocalChanges()
        return tournament
    }

    fun updateTournament(tournament: Tournament) {
        _tournaments.value = _tournaments.value.map { if (it.id == tournament.id) tournament else it }
        persistLocalChanges()
    }

    fun deleteTournament(tournamentId: String) {
        _tournaments.value = _tournaments.value.filterNot { it.id == tournamentId }
        persistLocalChanges()
    }

    fun addTeamToTournament(tournamentId: String, teamId: String) {
        val current = getTournament(tournamentId) ?: return
        if (teamId !in current.participatingTeamIds) {
            val updated = current.copy(participatingTeamIds = current.participatingTeamIds + teamId)
            updateTournament(updated)
        }
    }

    fun removeTeamFromTournament(tournamentId: String, teamId: String) {
        val current = getTournament(tournamentId) ?: return
        val updated = current.copy(participatingTeamIds = current.participatingTeamIds.filterNot { it == teamId })
        updateTournament(updated)
    }

    fun getTournament(tournamentId: String): Tournament? = _tournaments.value.find { it.id == tournamentId }

    fun getMatchesForTournament(tournamentId: String): List<CricketMatch> {
        val tour = getTournament(tournamentId)
        return _matches.value.filter {
            it.tournamentId == tournamentId || (tour != null && it.tournamentName.equals(tour.name, ignoreCase = true))
        }
    }

    fun getPointsTable(tournamentId: String): List<TeamStanding> {
        val tournament = getTournament(tournamentId) ?: return emptyList()
        val tournamentMatches = getMatchesForTournament(tournamentId)
        val completedMatches = tournamentMatches.filter { it.status == MatchStatus.COMPLETED }

        val standingsMap = mutableMapOf<String, TeamStanding>()
        for (teamId in tournament.participatingTeamIds) {
            val team = getTeam(teamId)
            if (team != null) {
                standingsMap[teamId] = TeamStanding(
                    teamId = team.id,
                    teamName = team.name,
                    teamShort = team.shortName,
                    teamColorHex = team.colorHex
                )
            }
        }

        for (match in completedMatches) {
            val teamAId = match.teamAId
            val teamBId = match.teamBId

            val inn1BatTeamId = match.innings1.battingTeamId

            val (teamARuns, teamABalls) = if (inn1BatTeamId == teamAId) {
                match.innings1.totalRuns to match.innings1.legalBalls
            } else {
                match.innings2.totalRuns to match.innings2.legalBalls
            }

            val (teamBRuns, teamBBalls) = if (inn1BatTeamId == teamBId) {
                match.innings1.totalRuns to match.innings1.legalBalls
            } else {
                match.innings2.totalRuns to match.innings2.legalBalls
            }

            // Update Team A
            standingsMap[teamAId]?.let { currentA ->
                val won = match.winnerTeamId == teamAId
                val lost = match.winnerTeamId == teamBId
                val tied = match.winnerTeamId == null
                val resultForm = if (won) "W" else if (lost) "L" else "T"

                standingsMap[teamAId] = currentA.copy(
                    played = currentA.played + 1,
                    won = currentA.won + (if (won) 1 else 0),
                    lost = currentA.lost + (if (lost) 1 else 0),
                    tied = currentA.tied + (if (tied) 1 else 0),
                    points = currentA.points + (if (won) 2 else if (tied) 1 else 0),
                    runsScored = currentA.runsScored + teamARuns,
                    legalBallsFaced = currentA.legalBallsFaced + teamABalls,
                    runsConceded = currentA.runsConceded + teamBRuns,
                    legalBallsBowled = currentA.legalBallsBowled + teamBBalls,
                    recentForm = currentA.recentForm + resultForm
                )
            }

            // Update Team B
            standingsMap[teamBId]?.let { currentB ->
                val won = match.winnerTeamId == teamBId
                val lost = match.winnerTeamId == teamAId
                val tied = match.winnerTeamId == null
                val resultForm = if (won) "W" else if (lost) "L" else "T"

                standingsMap[teamBId] = currentB.copy(
                    played = currentB.played + 1,
                    won = currentB.won + (if (won) 1 else 0),
                    lost = currentB.lost + (if (lost) 1 else 0),
                    tied = currentB.tied + (if (tied) 1 else 0),
                    points = currentB.points + (if (won) 2 else if (tied) 1 else 0),
                    runsScored = currentB.runsScored + teamBRuns,
                    legalBallsFaced = currentB.legalBallsFaced + teamBBalls,
                    runsConceded = currentB.runsConceded + teamARuns,
                    legalBallsBowled = currentB.legalBallsBowled + teamABalls,
                    recentForm = currentB.recentForm + resultForm
                )
            }
        }

        // Sort by Points descending, then NRR descending, then won descending
        val sortedList = standingsMap.values.sortedWith(
            compareByDescending<TeamStanding> { it.points }
                .thenByDescending { it.nrr }
                .thenByDescending { it.won }
                .thenBy { it.teamName }
        )

        return sortedList.mapIndexed { index, standing ->
            standing.copy(rank = index + 1)
        }
    }

    fun quickStartMatch(
        teamAName: String = "Team A",
        teamBName: String = "Team B",
        overs: Int = 10,
        tossWinnerTeamIndex: Int = 1,
        tossDecision: TossDecision = TossDecision.BAT,
        strikerName: String = "Batter 1",
        nonStrikerName: String = "Batter 2",
        bowlerName: String = "Bowler 1",
        venue: String = "Local Ground",
        tournamentName: String = "Local Match",
        tournamentId: String? = null
    ): CricketMatch {
        val cleanTeamAName = teamAName.trim().ifBlank { "Team A" }
        val cleanTeamBName = teamBName.trim().ifBlank { "Team B" }

        var teamA = _teams.value.find { it.name.equals(cleanTeamAName, ignoreCase = true) }
        if (teamA == null) {
            val shortA = cleanTeamAName.take(3).uppercase()
            teamA = createTeam(cleanTeamAName, shortA, "Local", "#10B981")
        }

        var teamB = _teams.value.find { it.name.equals(cleanTeamBName, ignoreCase = true) }
        if (teamB == null) {
            val shortB = cleanTeamBName.take(3).uppercase()
            teamB = createTeam(cleanTeamBName, shortB, "Local", "#3B82F6")
        }

        // If part of a tournament, ensure these teams are registered as participants
        if (tournamentId != null) {
            addTeamToTournament(tournamentId, teamA.id)
            addTeamToTournament(tournamentId, teamB.id)
        }

        val tossWinnerId = if (tossWinnerTeamIndex == 1) teamA.id else teamB.id
        val battingFirstTeamId = if (tossWinnerId == teamA.id) {
            if (tossDecision == TossDecision.BAT) teamA.id else teamB.id
        } else {
            if (tossDecision == TossDecision.BAT) teamB.id else teamA.id
        }
        val bowlingFirstTeamId = if (battingFirstTeamId == teamA.id) teamB.id else teamA.id

        val striker = getOrCreatePlayer(battingFirstTeamId, strikerName.ifBlank { "Batter 1" }, PlayerRole.BATTER)
        val nonStriker = getOrCreatePlayer(battingFirstTeamId, nonStrikerName.ifBlank { "Batter 2" }, PlayerRole.BATTER)
        val openingBowler = getOrCreatePlayer(bowlingFirstTeamId, bowlerName.ifBlank { "Bowler 1" }, PlayerRole.BOWLER)

        val format = when (overs) {
            20 -> MatchFormat.T20
            50 -> MatchFormat.ODI
            else -> MatchFormat.CUSTOM
        }

        return createMatch(
            teamAId = teamA.id,
            teamBId = teamB.id,
            venue = venue,
            format = format,
            totalOvers = overs,
            tossWinnerId = tossWinnerId,
            tossDecision = tossDecision,
            strikerId = striker.id,
            nonStrikerId = nonStriker.id,
            openingBowlerId = openingBowler.id,
            tournamentName = tournamentName,
            tournamentId = tournamentId
        )
    }

    // --- Match Operations ---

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
        tournamentName: String = "",
        tournamentId: String? = null
    ): CricketMatch {
        val teamA = getTeam(teamAId) ?: Team(name = "Team A", shortName = "TMA")
        val teamB = getTeam(teamBId) ?: Team(name = "Team B", shortName = "TMB")

        val battingFirstTeamId = if (tossWinnerId == teamAId) {
            if (tossDecision == TossDecision.BAT) teamAId else teamBId
        } else {
            if (tossDecision == TossDecision.BAT) teamBId else teamAId
        }

        val bowlingFirstTeamId = if (battingFirstTeamId == teamAId) teamBId else teamAId

        val innings1 = MatchInnings(
            battingTeamId = battingFirstTeamId,
            bowlingTeamId = bowlingFirstTeamId,
            strikerId = strikerId,
            nonStrikerId = nonStrikerId,
            currentBowlerId = openingBowlerId
        )

        val innings2 = MatchInnings(
            battingTeamId = bowlingFirstTeamId,
            bowlingTeamId = battingFirstTeamId
        )

        val currentDateStr = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())

        val match = CricketMatch(
            id = UUID.randomUUID().toString(),
            tournamentId = tournamentId,
            tournamentName = tournamentName,
            venue = venue,
            date = currentDateStr,
            format = format,
            totalOvers = totalOvers,
            status = MatchStatus.LIVE,
            teamAId = teamAId,
            teamBId = teamBId,
            teamAName = teamA.name,
            teamBName = teamB.name,
            teamAShort = teamA.shortName,
            teamBShort = teamB.shortName,
            tossWinnerId = tossWinnerId,
            tossDecision = tossDecision,
            currentInningsIndex = 1,
            innings1 = innings1,
            innings2 = innings2
        )

        _deliveries.value = _deliveries.value + (match.id to emptyList())
        _matches.value = listOf(match) + _matches.value
        persistLocalChanges()
        syncMatchToCloud(match)
        return match
    }

    fun getMatch(matchId: String): CricketMatch? = _matches.value.find { it.id == matchId }

    fun updateMatch(updated: CricketMatch) {
        _matches.value = _matches.value.map { if (it.id == updated.id) updated else it }
        persistLocalChanges()
        syncMatchToCloud(updated)
    }

    fun deleteMatch(matchId: String) {
        _matches.value = _matches.value.filterNot { it.id == matchId }
        _deliveries.value = _deliveries.value.filterKeys { it != matchId }
        persistLocalChanges()
        val user = auth?.currentUser
        if (user != null) {
            ioScope.launch {
                firestoreCricketRepository.deleteMatch(matchId, user.uid)
            }
        }
    }

    // --- Ball-by-Ball Scoring Engine ---

    fun recordDelivery(
        matchId: String,
        runsOffBat: Int,
        extraType: ExtraType,
        extraRuns: Int,
        isWicket: Boolean,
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
        val currentMatch = getMatch(matchId) ?: return null
        if (currentMatch.status == MatchStatus.COMPLETED || currentMatch.status == MatchStatus.INNINGS_BREAK) {
            return currentMatch
        }
        val inningsIndex = currentMatch.currentInningsIndex
        val activeInnings = if (inningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        if (activeInnings.isCompleted) {
            return currentMatch
        }

        val isLegal = extraType.isLegal
        val totalExtraRuns = if (extraType != ExtraType.NONE && extraRuns == 0) extraType.autoExtraRuns else extraRuns
        val runsThisBall = runsOffBat + totalExtraRuns

        val currentLegalBalls = activeInnings.legalBalls
        val overNumber = currentLegalBalls / 6
        val ballInOver = (currentLegalBalls % 6) + if (isLegal) 1 else 0

        val wasFreeHit = currentMatch.isFreeHit

        val delivery = Delivery(
            id = UUID.randomUUID().toString(),
            matchId = matchId,
            inningsIndex = inningsIndex,
            overNumber = overNumber,
            ballInOver = ballInOver,
            isLegal = isLegal,
            strikerId = activeInnings.strikerId,
            nonStrikerId = activeInnings.nonStrikerId,
            bowlerId = activeInnings.currentBowlerId,
            runsOffBat = runsOffBat,
            extraType = extraType,
            extraRuns = totalExtraRuns,
            isWicket = isWicket,
            wicketType = wicketType,
            dismissedPlayerId = dismissedPlayerId ?: if (isWicket) activeInnings.strikerId else null,
            fielderId = fielderId,
            shotAngle = shotAngle,
            shotDistance = shotDistance,
            shotZone = shotZone,
            pitchLength = pitchLength,
            pitchLine = pitchLine,
            isFreeHit = wasFreeHit
        )

        // Store delivery
        val matchDeliveries = _deliveries.value[matchId]?.toMutableList() ?: mutableListOf()
        matchDeliveries.add(delivery)
        _deliveries.value = _deliveries.value + (matchId to matchDeliveries)

        // Calculate updated innings state
        val updatedRuns = activeInnings.totalRuns + runsThisBall
        val updatedWickets = activeInnings.wickets + (if (isWicket) 1 else 0)
        val updatedLegalBalls = activeInnings.legalBalls + (if (isLegal) 1 else 0)

        val updatedWides = activeInnings.wides + (if (extraType == ExtraType.WIDE) totalExtraRuns else 0)
        val updatedNoBalls = activeInnings.noBalls + (if (extraType == ExtraType.NO_BALL) totalExtraRuns else 0)
        val updatedByes = activeInnings.byes + (if (extraType == ExtraType.BYE) runsOffBat else 0)
        val updatedLegByes = activeInnings.legByes + (if (extraType == ExtraType.LEG_BYE) runsOffBat else 0)

        // Strike rotation logic:
        // Odd runs swap strike on that ball
        var currentStriker = activeInnings.strikerId
        var currentNonStriker = activeInnings.nonStrikerId

        if (isWicket) {
            val outId = dismissedPlayerId ?: activeInnings.strikerId
            val finalNextId = if (updatedWickets >= 10) {
                ""
            } else if (nextBatterId.isNullOrBlank()) {
                val batTeamId = activeInnings.battingTeamId
                val autoBatter = getOrCreatePlayer(batTeamId, "Batter ${_players.value.count { it.teamId == batTeamId } + 1}")
                autoBatter.id
            } else {
                nextBatterId
            }
            if (outId == currentStriker) {
                currentStriker = finalNextId
            } else if (outId == currentNonStriker) {
                currentNonStriker = finalNextId
            }
        }

        val runsForStrike = runsOffBat + (if (extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE) totalExtraRuns else 0)
        val swapDueToRuns = runsForStrike % 2 != 0
        if (swapDueToRuns) {
            val temp = currentStriker
            currentStriker = currentNonStriker
            currentNonStriker = temp
        }

        // Over completion check (6 legal balls)
        val overFinished = isLegal && (updatedLegalBalls % 6 == 0)
        if (overFinished) {
            // Batsmen swap ends at over end
            val temp = currentStriker
            currentStriker = currentNonStriker
            currentNonStriker = temp
        }

        // Innings completion checks:
        val maxBalls = currentMatch.effectiveOvers.coerceAtLeast(1) * 6
        val allOut = updatedWickets >= 10
        val oversDone = updatedLegalBalls >= maxBalls

        // Second innings target chase check
        var matchStatus = currentMatch.status
        var winnerTeamId = currentMatch.winnerTeamId
        var winDescription = currentMatch.winDescription
        var nextInningsIndex = currentMatch.currentInningsIndex

        var updatedInnings1 = currentMatch.innings1
        var updatedInnings2 = currentMatch.innings2

        if (inningsIndex == 1) {
            val inn1Done = allOut || oversDone
            val shouldChange = overFinished && !inn1Done
            updatedInnings1 = activeInnings.copy(
                totalRuns = updatedRuns,
                wickets = updatedWickets,
                legalBalls = updatedLegalBalls,
                wides = updatedWides,
                noBalls = updatedNoBalls,
                byes = updatedByes,
                legByes = updatedLegByes,
                strikerId = currentStriker,
                nonStrikerId = currentNonStriker,
                isCompleted = inn1Done,
                lastOverBowlerId = if (overFinished) activeInnings.currentBowlerId else activeInnings.lastOverBowlerId,
                mustChangeBowler = shouldChange
            )
            if (inn1Done) {
                matchStatus = MatchStatus.INNINGS_BREAK
                nextInningsIndex = 2
                val inn2Bat = activeInnings.bowlingTeamId.ifBlank {
                    if (activeInnings.battingTeamId == currentMatch.teamAId) currentMatch.teamBId else currentMatch.teamAId
                }
                val inn2Bowl = activeInnings.battingTeamId.ifBlank {
                    if (inn2Bat == currentMatch.teamAId) currentMatch.teamBId else currentMatch.teamAId
                }
                updatedInnings2 = currentMatch.innings2.copy(
                    battingTeamId = inn2Bat,
                    bowlingTeamId = inn2Bowl
                )
            }
        } else {
            val target = currentMatch.targetScore
            val targetReached = updatedRuns >= target
            val inn2Done = allOut || oversDone || targetReached
            val shouldChange = overFinished && !inn2Done

            updatedInnings2 = activeInnings.copy(
                totalRuns = updatedRuns,
                wickets = updatedWickets,
                legalBalls = updatedLegalBalls,
                wides = updatedWides,
                noBalls = updatedNoBalls,
                byes = updatedByes,
                legByes = updatedLegByes,
                strikerId = currentStriker,
                nonStrikerId = currentNonStriker,
                isCompleted = inn2Done,
                lastOverBowlerId = if (overFinished) activeInnings.currentBowlerId else activeInnings.lastOverBowlerId,
                mustChangeBowler = shouldChange
            )

            if (inn2Done) {
                matchStatus = MatchStatus.COMPLETED
                val preResultMatch = currentMatch.copy(
                    status = MatchStatus.COMPLETED,
                    currentInningsIndex = nextInningsIndex,
                    innings1 = updatedInnings1,
                    innings2 = updatedInnings2
                )
                val summary = preResultMatch.computeMatchResultSummary()
                winnerTeamId = summary.winnerTeamId
                winDescription = summary.fullDescription
            }
        }

        val nextFreeHit = (extraType == ExtraType.NO_BALL) || (wasFreeHit && !isLegal)

        val updatedMatch = currentMatch.copy(
            status = matchStatus,
            currentInningsIndex = nextInningsIndex,
            innings1 = updatedInnings1,
            innings2 = updatedInnings2,
            winnerTeamId = winnerTeamId,
            winDescription = winDescription,
            isFreeHit = nextFreeHit
        )

        updateMatch(updatedMatch)
        syncDeliveryToCloud(delivery)
        return updatedMatch
    }

    fun applyDlsTarget(
        matchId: String,
        revisedOvers: Int,
        revisedTarget: Int,
        notes: String = ""
    ): CricketMatch? {
        val currentMatch = getMatch(matchId) ?: return null
        val revised = currentMatch.copy(
            isDlsApplied = true,
            dlsOriginalOvers = currentMatch.dlsOriginalOvers ?: currentMatch.totalOvers,
            dlsRevisedOvers = revisedOvers,
            dlsRevisedTarget = revisedTarget,
            dlsNotes = notes
        )
        val updated = if (revised.currentInningsIndex == 2 && revised.status == MatchStatus.LIVE) {
            val inn2 = revised.innings2
            val maxBalls = revised.effectiveOvers.coerceAtLeast(1) * 6
            val inn2Done = inn2.totalRuns >= revised.targetScore || inn2.legalBalls >= maxBalls || inn2.wickets >= 10
            if (inn2Done) {
                val completedDraft = revised.copy(
                    status = MatchStatus.COMPLETED,
                    innings2 = inn2.copy(isCompleted = true, mustChangeBowler = false)
                )
                val summary = completedDraft.computeMatchResultSummary()
                completedDraft.copy(
                    winnerTeamId = summary.winnerTeamId,
                    winDescription = summary.fullDescription
                )
            } else revised
        } else revised
        updateMatch(updated)
        return updated
    }

    fun recordPenaltyRuns(
        matchId: String,
        toBattingTeam: Boolean,
        runs: Int = 5,
        reason: String = "Penalty runs"
    ): CricketMatch? {
        val extraType = if (toBattingTeam) ExtraType.PENALTY_BATTING else ExtraType.PENALTY_FIELDING
        return recordDelivery(
            matchId = matchId,
            runsOffBat = 0,
            extraType = extraType,
            extraRuns = runs,
            isWicket = false
        )
    }

    fun retireBatter(
        matchId: String,
        batterId: String,
        isHurt: Boolean,
        nextBatterId: String? = null
    ): CricketMatch? {
        val wicketType = if (isHurt) WicketType.RETIRED_HURT else WicketType.RETIRED_OUT
        return recordDelivery(
            matchId = matchId,
            runsOffBat = 0,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = !isHurt,
            wicketType = wicketType,
            dismissedPlayerId = batterId,
            nextBatterId = nextBatterId
        )
    }

    fun swapStrikeManually(matchId: String) {
        val currentMatch = getMatch(matchId) ?: return
        val inningsIndex = currentMatch.currentInningsIndex
        val active = if (inningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val swapped = active.copy(strikerId = active.nonStrikerId, nonStrikerId = active.strikerId)
        val updatedMatch = if (inningsIndex == 1) currentMatch.copy(innings1 = swapped) else currentMatch.copy(innings2 = swapped)
        updateMatch(updatedMatch)
    }

    fun changeBowler(matchId: String, newBowlerId: String) {
        val currentMatch = getMatch(matchId) ?: return
        val inningsIndex = currentMatch.currentInningsIndex
        val active = if (inningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val updated = active.copy(
            currentBowlerId = newBowlerId,
            mustChangeBowler = false
        )
        val updatedMatch = if (inningsIndex == 1) currentMatch.copy(innings1 = updated) else currentMatch.copy(innings2 = updated)
        updateMatch(updatedMatch)
    }

    fun changeBowlerByName(matchId: String, bowlerName: String) {
        val currentMatch = getMatch(matchId) ?: return
        val inningsIndex = currentMatch.currentInningsIndex
        val active = if (inningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val bowler = getOrCreatePlayer(active.bowlingTeamId, bowlerName, PlayerRole.BOWLER)
        changeBowler(matchId, bowler.id)
    }

    fun changeBatters(matchId: String, strikerId: String, nonStrikerId: String) {
        val currentMatch = getMatch(matchId) ?: return
        val inningsIndex = currentMatch.currentInningsIndex
        val active = if (inningsIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val updated = active.copy(strikerId = strikerId, nonStrikerId = nonStrikerId)
        val updatedMatch = if (inningsIndex == 1) currentMatch.copy(innings1 = updated) else currentMatch.copy(innings2 = updated)
        updateMatch(updatedMatch)
    }

    fun startSecondInnings(matchId: String, strikerId: String, nonStrikerId: String, openingBowlerId: String) {
        val currentMatch = getMatch(matchId) ?: return
        val updatedInnings2 = currentMatch.innings2.copy(
            strikerId = strikerId,
            nonStrikerId = nonStrikerId,
            currentBowlerId = openingBowlerId
        )
        val updatedMatch = currentMatch.copy(
            currentInningsIndex = 2,
            status = MatchStatus.LIVE,
            innings2 = updatedInnings2
        )
        updateMatch(updatedMatch)
    }

    fun undoLastDelivery(matchId: String): CricketMatch? {
        val currentMatch = getMatch(matchId) ?: return null
        val matchDeliveries = _deliveries.value[matchId]?.toMutableList() ?: return null
        if (matchDeliveries.isEmpty()) return null

        val lastDelivery = matchDeliveries.removeAt(matchDeliveries.size - 1)
        _deliveries.value = _deliveries.value + (matchId to matchDeliveries)
        persistLocalChanges()
        val user = auth?.currentUser
        if (user != null) {
            ioScope.launch {
                try {
                    firestore?.collection("users")?.document(user.uid)
                        ?.collection("matches")?.document(matchId)
                        ?.collection("deliveries")?.document(lastDelivery.id)?.delete()
                } catch (e: Exception) {
                    Log.w("CricketRepo", "Cloud undo notice: ${e.message}")
                }
            }
        }

        // Recalculate match innings from scratch from remaining deliveries for perfect consistency
        val innIndex = lastDelivery.inningsIndex
        val remainingForInn = matchDeliveries.filter { it.inningsIndex == innIndex }

        var runs = 0
        var wickets = 0
        var legalBalls = 0
        var wides = 0
        var noBalls = 0
        var byes = 0
        var legByes = 0

        for (d in remainingForInn) {
            runs += d.totalRunsThisBall
            if (d.isWicket) wickets++
            if (d.isLegal) legalBalls++
            if (d.extraType == ExtraType.WIDE) wides += d.extraRuns
            if (d.extraType == ExtraType.NO_BALL) noBalls += d.extraRuns
            if (d.extraType == ExtraType.BYE) byes += d.runsOffBat
            if (d.extraType == ExtraType.LEG_BYE) legByes += d.runsOffBat
        }

        val targetInn = if (innIndex == 1) currentMatch.innings1 else currentMatch.innings2
        val completedOvers = legalBalls / 6
        val restoredLastOverBowlerId = if (completedOvers > 0) {
            remainingForInn.lastOrNull { it.overNumber == completedOvers - 1 }?.bowlerId
        } else null
        val previousDelivery = remainingForInn.lastOrNull()
        val restoredFreeHit = if (previousDelivery != null) {
            (previousDelivery.extraType == ExtraType.NO_BALL) || (previousDelivery.isFreeHit && !previousDelivery.isLegal)
        } else false

        val restoredInn = targetInn.copy(
            totalRuns = runs,
            wickets = wickets,
            legalBalls = legalBalls,
            wides = wides,
            noBalls = noBalls,
            byes = byes,
            legByes = legByes,
            strikerId = lastDelivery.strikerId,
            nonStrikerId = lastDelivery.nonStrikerId,
            currentBowlerId = lastDelivery.bowlerId,
            isCompleted = false,
            lastOverBowlerId = restoredLastOverBowlerId,
            mustChangeBowler = false
        )

        val updatedMatch = if (innIndex == 1) {
            val hasInn2Deliveries = matchDeliveries.any { it.inningsIndex == 2 }
            val restoredInn2 = if (hasInn2Deliveries) {
                currentMatch.innings2
            } else {
                currentMatch.innings2.copy(
                    totalRuns = 0,
                    wickets = 0,
                    legalBalls = 0,
                    wides = 0,
                    noBalls = 0,
                    byes = 0,
                    legByes = 0,
                    strikerId = "",
                    nonStrikerId = "",
                    currentBowlerId = "",
                    isCompleted = false,
                    lastOverBowlerId = null,
                    mustChangeBowler = false
                )
            }
            currentMatch.copy(
                currentInningsIndex = 1,
                innings1 = restoredInn,
                innings2 = restoredInn2,
                status = MatchStatus.LIVE,
                winnerTeamId = null,
                winDescription = "",
                isFreeHit = restoredFreeHit
            )
        } else {
            currentMatch.copy(
                currentInningsIndex = 2,
                innings2 = restoredInn,
                status = MatchStatus.LIVE,
                winnerTeamId = null,
                winDescription = "",
                isFreeHit = restoredFreeHit
            )
        }

        updateMatch(updatedMatch)
        return updatedMatch
    }

    fun getLastDelivery(matchId: String): Delivery? {
        return _deliveries.value[matchId]?.lastOrNull()
    }

    fun editLastDelivery(
        matchId: String,
        newRunsOffBat: Int,
        newExtraType: ExtraType,
        newExtraRuns: Int,
        newIsWicket: Boolean,
        newWicketType: WicketType? = null,
        newDismissedPlayerId: String? = null,
        newFielderId: String? = null,
        newShotAngle: Float? = null,
        newShotDistance: Float? = null,
        newShotZone: String? = null,
        newPitchLength: String? = null,
        newPitchLine: String? = null
    ): CricketMatch? {
        val lastDelivery = getLastDelivery(matchId) ?: return null
        val undidMatch = undoLastDelivery(matchId) ?: return null

        val dismissedId = if (newIsWicket) {
            newDismissedPlayerId ?: lastDelivery.strikerId
        } else null

        return recordDelivery(
            matchId = matchId,
            runsOffBat = newRunsOffBat,
            extraType = newExtraType,
            extraRuns = newExtraRuns,
            isWicket = newIsWicket,
            wicketType = if (newIsWicket) newWicketType ?: WicketType.BOWLED else null,
            dismissedPlayerId = dismissedId,
            fielderId = newFielderId,
            shotAngle = newShotAngle ?: lastDelivery.shotAngle,
            shotDistance = newShotDistance ?: lastDelivery.shotDistance,
            shotZone = newShotZone ?: lastDelivery.shotZone,
            pitchLength = newPitchLength ?: lastDelivery.pitchLength,
            pitchLine = newPitchLine ?: lastDelivery.pitchLine
        )
    }

    fun getTournamentBatterLeaders(tournamentId: String): List<TournamentCapLeader> {
        val tourMatches = getMatchesForTournament(tournamentId)
        if (tourMatches.isEmpty()) return emptyList()

        val batterMap = mutableMapOf<String, TournamentCapLeader>()

        for (m in tourMatches) {
            val s1 = getBattingScorecard(m.id, 1)
            val s2 = getBattingScorecard(m.id, 2)
            val allBatters = s1 + s2

            for (b in allBatters) {
                if (b.balls > 0 || b.runs > 0) {
                    val current = batterMap[b.playerId]
                    val p = getPlayer(b.playerId)
                    val teamId = p?.teamId ?: (if (s1.any { it.playerId == b.playerId }) m.innings1.battingTeamId else m.innings2.battingTeamId)
                    val t = getTeam(teamId)
                    val pName = b.name.ifBlank { p?.name ?: "Batter" }
                    val tName = t?.name ?: (if (teamId == m.teamAId) m.teamAName else m.teamBName)
                    val tShort = t?.shortName ?: (if (teamId == m.teamAId) m.teamAShort else m.teamBShort)

                    if (current == null) {
                        batterMap[b.playerId] = TournamentCapLeader(
                            playerId = b.playerId,
                            playerName = pName,
                            teamName = tName,
                            teamShort = tShort,
                            matchesPlayed = 1,
                            inningsBatted = 1,
                            runs = b.runs,
                            balls = b.balls,
                            fours = b.fours,
                            sixes = b.sixes,
                            highestScore = b.runs
                        )
                    } else {
                        batterMap[b.playerId] = current.copy(
                            matchesPlayed = current.matchesPlayed + 1,
                            inningsBatted = current.inningsBatted + 1,
                            runs = current.runs + b.runs,
                            balls = current.balls + b.balls,
                            fours = current.fours + b.fours,
                            sixes = current.sixes + b.sixes,
                            highestScore = maxOf(current.highestScore, b.runs)
                        )
                    }
                }
            }
        }

        return batterMap.values
            .sortedWith(compareByDescending<TournamentCapLeader> { it.runs }.thenByDescending { it.strikeRate })
            .mapIndexed { idx, leader ->
                val sr = if (leader.balls > 0) (leader.runs.toDouble() * 100.0) / leader.balls.toDouble() else 0.0
                leader.copy(rank = idx + 1, strikeRate = sr)
            }
    }

    fun getTournamentBowlerLeaders(tournamentId: String): List<TournamentCapLeader> {
        val tourMatches = getMatchesForTournament(tournamentId)
        if (tourMatches.isEmpty()) return emptyList()

        val bowlerMap = mutableMapOf<String, TournamentCapLeader>()

        for (m in tourMatches) {
            val b1 = getBowlingScorecard(m.id, 1)
            val b2 = getBowlingScorecard(m.id, 2)
            val allBowlers = b1 + b2

            for (bw in allBowlers) {
                if (bw.legalBallsBowled > 0) {
                    val current = bowlerMap[bw.playerId]
                    val p = getPlayer(bw.playerId)
                    val teamId = p?.teamId ?: (if (b1.any { it.playerId == bw.playerId }) m.innings1.bowlingTeamId else m.innings2.bowlingTeamId)
                    val t = getTeam(teamId)
                    val pName = bw.name.ifBlank { p?.name ?: "Bowler" }
                    val tName = t?.name ?: (if (teamId == m.teamAId) m.teamAName else m.teamBName)
                    val tShort = t?.shortName ?: (if (teamId == m.teamAId) m.teamAShort else m.teamBShort)

                    val matchFigures = "${bw.wicketsTaken}/${bw.runsConceded}"

                    if (current == null) {
                        bowlerMap[bw.playerId] = TournamentCapLeader(
                            playerId = bw.playerId,
                            playerName = pName,
                            teamName = tName,
                            teamShort = tShort,
                            matchesPlayed = 1,
                            wickets = bw.wicketsTaken,
                            legalBallsBowled = bw.legalBallsBowled,
                            maidens = bw.maidens,
                            runsConceded = bw.runsConceded,
                            bestFigures = matchFigures
                        )
                    } else {
                        val newWickets = current.wickets + bw.wicketsTaken
                        val newBalls = current.legalBallsBowled + bw.legalBallsBowled
                        val newRuns = current.runsConceded + bw.runsConceded
                        val newMaidens = current.maidens + bw.maidens

                        val currentBestW = current.bestFigures.substringBefore("/").toIntOrNull() ?: 0
                        val currentBestR = current.bestFigures.substringAfter("/").toIntOrNull() ?: 999
                        val isBetter = bw.wicketsTaken > currentBestW || (bw.wicketsTaken == currentBestW && bw.runsConceded < currentBestR)
                        val bestFig = if (isBetter) matchFigures else current.bestFigures

                        bowlerMap[bw.playerId] = current.copy(
                            matchesPlayed = current.matchesPlayed + 1,
                            wickets = newWickets,
                            legalBallsBowled = newBalls,
                            maidens = newMaidens,
                            runsConceded = newRuns,
                            bestFigures = bestFig
                        )
                    }
                }
            }
        }

        return bowlerMap.values
            .sortedWith(compareByDescending<TournamentCapLeader> { it.wickets }.thenBy { it.economy })
            .mapIndexed { idx, leader ->
                val ovStr = "${leader.legalBallsBowled / 6}.${leader.legalBallsBowled % 6}"
                val econ = if (leader.legalBallsBowled > 0) (leader.runsConceded.toDouble() * 6.0) / leader.legalBallsBowled.toDouble() else 0.0
                leader.copy(rank = idx + 1, oversBowled = ovStr, economy = econ)
            }
    }

    // --- Scorecard & Statistics Helpers ---

    fun getDeliveriesForMatch(matchId: String, inningsIndex: Int): List<Delivery> {
        return _deliveries.value[matchId]?.filter { it.inningsIndex == inningsIndex } ?: emptyList()
    }

    fun getBattingScorecard(matchId: String, inningsIndex: Int): List<BatterScorecardItem> {
        val match = getMatch(matchId) ?: return emptyList()
        val innings = if (inningsIndex == 1) match.innings1 else match.innings2
        val batTeamPlayers = getPlayersForTeam(innings.battingTeamId)
        val deliveries = getDeliveriesForMatch(matchId, inningsIndex)

        val batterRuns = mutableMapOf<String, Int>()
        val batterBalls = mutableMapOf<String, Int>()
        val batterFours = mutableMapOf<String, Int>()
        val batterSixes = mutableMapOf<String, Int>()
        val dismissals = mutableMapOf<String, String>()

        for (d in deliveries) {
            if (d.strikerId.isNotBlank()) {
                val sId = d.strikerId
                batterRuns[sId] = (batterRuns[sId] ?: 0) + d.runsOffBat
                if (d.extraType != ExtraType.WIDE) {
                    batterBalls[sId] = (batterBalls[sId] ?: 0) + 1
                }
                if (d.runsOffBat == 4) batterFours[sId] = (batterFours[sId] ?: 0) + 1
                if (d.runsOffBat == 6) batterSixes[sId] = (batterSixes[sId] ?: 0) + 1
            }

            if (d.isWicket && d.dismissedPlayerId != null) {
                val bowler = getPlayer(d.bowlerId)?.name ?: "Bowler"
                val fielder = d.fielderId?.let { getPlayer(it)?.name } ?: "Fielder"
                val text = when (d.wicketType) {
                    WicketType.BOWLED -> "b $bowler"
                    WicketType.CAUGHT -> "c $fielder b $bowler"
                    WicketType.LBW -> "lbw b $bowler"
                    WicketType.RUN_OUT -> "run out ($fielder)"
                    WicketType.STUMPED -> "st $fielder b $bowler"
                    WicketType.HIT_WICKET -> "hit wicket b $bowler"
                    WicketType.RETIRED_HURT -> "retired hurt"
                    else -> "out"
                }
                dismissals[d.dismissedPlayerId] = text
            }
        }

        // Return batters who faced a ball, were dismissed, or are current crease batters
        val activeOrFacedIds = (batterBalls.keys + dismissals.keys + setOf(innings.strikerId, innings.nonStrikerId))
            .filter { it.isNotBlank() }

        return activeOrFacedIds.map { playerId ->
            val player = getPlayer(playerId)
            val name = player?.name ?: "Batter"
            val isDismissed = dismissals.containsKey(playerId)
            val dismissal = if (isDismissed) dismissals[playerId] ?: "out" else "not out"
            BatterScorecardItem(
                playerId = playerId,
                name = name,
                runs = batterRuns[playerId] ?: 0,
                balls = batterBalls[playerId] ?: 0,
                fours = batterFours[playerId] ?: 0,
                sixes = batterSixes[playerId] ?: 0,
                isNotOut = !isDismissed,
                dismissalText = dismissal,
                isStriker = playerId == innings.strikerId,
                isNonStriker = playerId == innings.nonStrikerId,
                dismissal = dismissal
            )
        }
    }

    fun getBowlingScorecard(matchId: String, inningsIndex: Int): List<BowlerScorecardItem> {
        val match = getMatch(matchId) ?: return emptyList()
        val innings = if (inningsIndex == 1) match.innings1 else match.innings2
        val deliveries = getDeliveriesForMatch(matchId, inningsIndex)

        val bowlerBalls = mutableMapOf<String, Int>()
        val bowlerRuns = mutableMapOf<String, Int>()
        val bowlerWickets = mutableMapOf<String, Int>()

        for (d in deliveries) {
            if (d.bowlerId.isNotBlank()) {
                val bId = d.bowlerId
                if (d.isLegal) bowlerBalls[bId] = (bowlerBalls[bId] ?: 0) + 1
                // Byes and legbyes are not conceded by bowler
                val runsConcededThisBall = d.runsOffBat + (if (d.extraType == ExtraType.WIDE || d.extraType == ExtraType.NO_BALL) d.extraRuns else 0)
                bowlerRuns[bId] = (bowlerRuns[bId] ?: 0) + runsConcededThisBall
                if (d.isWicket && d.wicketType != WicketType.RUN_OUT && d.wicketType != WicketType.RETIRED_HURT) {
                    bowlerWickets[bId] = (bowlerWickets[bId] ?: 0) + 1
                }
            }
        }

        // Calculate maidens per bowler (6 legal balls in an over with 0 runs conceded by bowler)
        val bowlerMaidens = mutableMapOf<String, Int>()
        val bowlerDeliveriesGroup = deliveries.filter { it.bowlerId.isNotBlank() }.groupBy { it.bowlerId }
        for ((bId, bDels) in bowlerDeliveriesGroup) {
            val byOver = bDels.groupBy { it.overNumber }
            var maidens = 0
            for ((_, overDels) in byOver) {
                val legalCount = overDels.count { it.isLegal }
                val concededInOver = overDels.sumOf {
                    it.runsOffBat + (if (it.extraType == ExtraType.WIDE || it.extraType == ExtraType.NO_BALL) it.extraRuns else 0)
                }
                if (legalCount == 6 && concededInOver == 0) {
                    maidens++
                }
            }
            bowlerMaidens[bId] = maidens
        }

        val activeBowlerIds = (bowlerBalls.keys + setOf(innings.currentBowlerId)).filter { it.isNotBlank() }

        return activeBowlerIds.map { bowlerId ->
            val player = getPlayer(bowlerId)
            val name = player?.name ?: "Bowler"
            val style = player?.bowlingStyle?.ifBlank { player.role.label } ?: player?.role?.label ?: ""
            val balls = bowlerBalls[bowlerId] ?: 0
            val runs = bowlerRuns[bowlerId] ?: 0
            val wkts = bowlerWickets[bowlerId] ?: 0
            val oversDbl = (balls / 6) + (balls % 6) / 10.0
            val econ = if (balls == 0) 0.0 else (runs.toDouble() * 6.0) / balls.toDouble()
            BowlerScorecardItem(
                playerId = bowlerId,
                name = name,
                legalBallsBowled = balls,
                maidens = bowlerMaidens[bowlerId] ?: 0,
                runsConceded = runs,
                wicketsTaken = wkts,
                isCurrentBowler = bowlerId == innings.currentBowlerId,
                bowlingStyle = style,
                overs = oversDbl,
                wickets = wkts,
                economy = econ
            )
        }
    }

    fun getFallOfWickets(matchId: String, inningsIndex: Int): List<FallOfWicket> {
        val deliveries = getDeliveriesForMatch(matchId, inningsIndex)
        val fows = mutableListOf<FallOfWicket>()
        var runningScore = 0
        var runningLegalBalls = 0
        var wicketCount = 0

        for (d in deliveries) {
            runningScore += d.totalRunsThisBall
            if (d.isLegal) runningLegalBalls++
            if (d.isWicket && d.dismissedPlayerId != null) {
                wicketCount++
                val name = getPlayer(d.dismissedPlayerId)?.name ?: "Batter"
                val overs = "${runningLegalBalls / 6}.${runningLegalBalls % 6} ov"
                fows.add(FallOfWicket(wicketCount, runningScore, name, overs))
            }
        }
        return fows
    }

    fun getCurrentPartnership(matchId: String): Partnership {
        val match = getMatch(matchId) ?: return Partnership()
        val innings = if (match.currentInningsIndex == 1) match.innings1 else match.innings2
        val deliveries = getDeliveriesForMatch(matchId, match.currentInningsIndex)

        val batterA = getPlayer(innings.strikerId)?.name ?: "Striker"
        val batterB = getPlayer(innings.nonStrikerId)?.name ?: "Non-Striker"

        // Find deliveries since last wicket
        val lastWicketIndex = deliveries.indexOfLast { it.isWicket }
        val partnershipDeliveries = if (lastWicketIndex >= 0) {
            deliveries.drop(lastWicketIndex + 1)
        } else {
            deliveries
        }

        var partRuns = 0
        var partBalls = 0
        var aRuns = 0
        var bRuns = 0

        for (d in partnershipDeliveries) {
            partRuns += d.totalRunsThisBall
            if (d.isLegal) partBalls++
            if (d.strikerId == innings.strikerId) aRuns += d.runsOffBat
            if (d.strikerId == innings.nonStrikerId) bRuns += d.runsOffBat
        }

        return Partnership(
            runs = partRuns,
            balls = partBalls,
            batterAName = batterA,
            batterARuns = aRuns,
            batterBName = batterB,
            batterBRuns = bRuns
        )
    }

    fun getPartnershipsForInnings(matchId: String, inningsIndex: Int): List<Partnership> {
        val deliveries = getDeliveriesForMatch(matchId, inningsIndex)
        if (deliveries.isEmpty()) return emptyList()

        val partnerships = mutableListOf<Partnership>()
        var currentSegment = mutableListOf<Delivery>()

        for (d in deliveries) {
            currentSegment.add(d)
            if (d.isWicket) {
                val p = computePartnershipFromDeliveries(currentSegment)
                if (p != null) partnerships.add(p)
                currentSegment = mutableListOf()
            }
        }
        if (currentSegment.isNotEmpty()) {
            val p = computePartnershipFromDeliveries(currentSegment)
            if (p != null) partnerships.add(p)
        }

        return partnerships
    }

    private fun computePartnershipFromDeliveries(dels: List<Delivery>): Partnership? {
        if (dels.isEmpty()) return null
        var runs = 0
        var legalBalls = 0
        val batterRuns = mutableMapOf<String, Int>()

        for (d in dels) {
            runs += d.totalRunsThisBall
            if (d.isLegal) legalBalls++
            if (d.strikerId.isNotBlank()) {
                batterRuns[d.strikerId] = (batterRuns[d.strikerId] ?: 0) + d.runsOffBat
            }
        }

        val distinctBatters = dels.mapNotNull { it.strikerId.takeIf { s -> s.isNotBlank() } }.distinct()
        val batterAId = distinctBatters.getOrNull(0) ?: ""
        val batterBId = distinctBatters.getOrNull(1) ?: ""

        val batterAName = getPlayer(batterAId)?.name ?: if (distinctBatters.isNotEmpty()) "Batter" else ""
        val batterBName = if (batterBId.isNotBlank()) getPlayer(batterBId)?.name ?: "" else ""

        return Partnership(
            runs = runs,
            balls = legalBalls,
            batterAName = batterAName,
            batterARuns = batterRuns[batterAId] ?: 0,
            batterBName = batterBName,
            batterBRuns = batterRuns[batterBId] ?: 0
        )
    }

    fun getMatchMilestones(matchId: String): MatchMilestones {
        val match = getMatch(matchId) ?: return MatchMilestones()

        // 1. Partnerships
        val currentPart = getCurrentPartnership(matchId)
        val allParts = getPartnershipsForInnings(matchId, 1) + getPartnershipsForInnings(matchId, 2)
        val highestPart = allParts.maxByOrNull { it.runs }

        // 2. Top Scorer across match
        val allBatters = getBattingScorecard(matchId, 1) + getBattingScorecard(matchId, 2)
        val topScorer = allBatters.filter { it.runs > 0 || it.balls > 0 }.maxByOrNull { it.runs }

        // 3. Highest Wicket-Taker across match
        val allBowlers = getBowlingScorecard(matchId, 1) + getBowlingScorecard(matchId, 2)
        val topBowler = allBowlers.filter { it.wicketsTaken > 0 || it.legalBallsBowled > 0 }
            .sortedWith(compareByDescending<BowlerScorecardItem> { it.wicketsTaken }.thenBy { it.runsConceded })
            .firstOrNull()

        // 4. Boundaries
        val allDels = (getDeliveriesForMatch(matchId, 1) + getDeliveriesForMatch(matchId, 2))
        val total4s = allDels.count { it.runsOffBat == 4 }
        val total6s = allDels.count { it.runsOffBat == 6 }

        return MatchMilestones(
            currentPartnership = currentPart,
            highestPartnership = highestPart,
            topScorer = topScorer,
            highestWicketTaker = topBowler,
            totalBoundaries = total4s,
            totalSixes = total6s
        )
    }

    fun getCareerStats(): List<PlayerStatsSummary> {
        val playerMap = mutableMapOf<String, PlayerStatsSummary>()

        for (p in _players.value) {
            val team = getTeam(p.teamId)?.name ?: ""
            playerMap[p.id] = PlayerStatsSummary(
                playerId = p.id,
                playerName = p.name,
                teamName = team
            )
        }

        for (match in _matches.value) {
            for (innIndex in 1..2) {
                val batting = getBattingScorecard(match.id, innIndex)
                for (b in batting) {
                    val existing = playerMap[b.playerId] ?: continue
                    val isCentury = b.runs >= 100
                    val isFifty = b.runs in 50..99
                    playerMap[b.playerId] = existing.copy(
                        matches = existing.matches + 1,
                        runs = existing.runs + b.runs,
                        ballsFaced = existing.ballsFaced + b.balls,
                        fours = existing.fours + b.fours,
                        sixes = existing.sixes + b.sixes,
                        highestScore = maxOf(existing.highestScore, b.runs),
                        hundreds = existing.hundreds + if (isCentury) 1 else 0,
                        fifties = existing.fifties + if (isFifty) 1 else 0
                    )
                }

                val bowling = getBowlingScorecard(match.id, innIndex)
                for (bw in bowling) {
                    val existing = playerMap[bw.playerId] ?: continue
                    playerMap[bw.playerId] = existing.copy(
                        ballsBowled = existing.ballsBowled + bw.legalBallsBowled,
                        runsConceded = existing.runsConceded + bw.runsConceded,
                        wickets = existing.wickets + bw.wicketsTaken
                    )
                }
            }
        }

        return playerMap.values.toList().sortedByDescending { it.runs }
    }

    // --- Player Profile & Performance History Linked to Firestore ---

    fun getPlayerProfile(playerId: String): PlayerProfile {
        val player = getPlayer(playerId) ?: return PlayerProfile()
        val team = getTeam(player.teamId)
        val teamName = team?.name ?: "Independent Club"
        val teamShort = team?.shortName ?: "IC"

        val performances = mutableListOf<PlayerMatchPerformance>()
        var matchesCount = 0
        var innsBatted = 0
        var notOuts = 0
        var totalRuns = 0
        var totalBalls = 0
        var totalFours = 0
        var totalSixes = 0
        var highestScore = 0
        var hundreds = 0
        var fifties = 0
        var ducks = 0

        var innsBowled = 0
        var totalBallsBowled = 0
        var totalRunsConceded = 0
        var totalWickets = 0
        var totalMaidens = 0
        var bestW = -1
        var bestR = 999
        var threeW = 0
        var fiveW = 0
        var totalCatches = 0
        var totalStumpings = 0
        var totalRunOuts = 0
        var potmCount = 0
        val discoveredTeams = linkedSetOf<String>()
        if (teamName.isNotBlank()) discoveredTeams.add(teamName)
        player.teamHistory.filter { it.isNotBlank() }.forEach { discoveredTeams.add(it) }

        for (match in _matches.value) {
            val deliveriesForMatch = (getDeliveriesForMatch(match.id, 1) + getDeliveriesForMatch(match.id, 2))
            val playerFacedBalls = deliveriesForMatch.filter { it.strikerId == playerId }
            val playerBowledBalls = deliveriesForMatch.filter { it.bowlerId == playerId && it.isLegal }
            val playerFieldedDeliveries = deliveriesForMatch.filter { it.fielderId == playerId && it.isWicket }

            val isMatchAssociated = match.teamAId == player.teamId || match.teamBId == player.teamId ||
                    playerFacedBalls.isNotEmpty() || playerBowledBalls.isNotEmpty() || playerFieldedDeliveries.isNotEmpty()

            if (isMatchAssociated) {
                matchesCount++
                val matchTeamName = when {
                    match.teamAId == player.teamId -> match.teamAName
                    match.teamBId == player.teamId -> match.teamBName
                    else -> teamName
                }
                if (matchTeamName.isNotBlank()) discoveredTeams.add(matchTeamName)

                var matchRuns = 0
                var matchBalls = 0
                var matchFours = 0
                var matchSixes = 0
                var dismissal = "not out"
                var isNotOut = true

                // Check batting in innings 1 and 2
                for (innIndex in 1..2) {
                    val battingCard = getBattingScorecard(match.id, innIndex)
                    val batterItem = battingCard.find { it.playerId == playerId }
                    if (batterItem != null) {
                        innsBatted++
                        matchRuns = batterItem.runs
                        matchBalls = batterItem.balls
                        matchFours = batterItem.fours
                        matchSixes = batterItem.sixes
                        dismissal = batterItem.dismissalText
                        isNotOut = batterItem.isNotOut
                        if (isNotOut) notOuts++
                        if (matchRuns == 0 && !isNotOut) ducks++
                        if (matchRuns >= 100) hundreds++
                        else if (matchRuns >= 50) fifties++
                        highestScore = maxOf(highestScore, matchRuns)
                        totalRuns += matchRuns
                        totalBalls += matchBalls
                        totalFours += matchFours
                        totalSixes += matchSixes
                        break
                    }
                }

                // Check bowling in innings 1 and 2
                var matchBallsBowled = 0
                var matchRunsConceded = 0
                var matchWickets = 0
                var matchMaidens = 0
                for (innIndex in 1..2) {
                    val bowlingCard = getBowlingScorecard(match.id, innIndex)
                    val bowlerItem = bowlingCard.find { it.playerId == playerId }
                    if (bowlerItem != null) {
                        innsBowled++
                        matchBallsBowled = bowlerItem.legalBallsBowled
                        matchRunsConceded = bowlerItem.runsConceded
                        matchWickets = bowlerItem.wicketsTaken
                        matchMaidens = bowlerItem.maidens
                        totalBallsBowled += matchBallsBowled
                        totalRunsConceded += matchRunsConceded
                        totalWickets += matchWickets
                        totalMaidens += matchMaidens

                        if (matchWickets >= 5) fiveW++
                        else if (matchWickets >= 3) threeW++

                        if (matchWickets > bestW || (matchWickets == bestW && matchRunsConceded < bestR)) {
                            bestW = matchWickets
                            bestR = matchRunsConceded
                        }
                        break
                    }
                }

                // Tally fielding contributions in this match
                val matchCatches = playerFieldedDeliveries.count { it.wicketType == WicketType.CAUGHT }
                val matchStumpings = playerFieldedDeliveries.count { it.wicketType == WicketType.STUMPED }
                val matchRunOuts = playerFieldedDeliveries.count { it.wicketType == WicketType.RUN_OUT }
                totalCatches += matchCatches
                totalStumpings += matchStumpings
                totalRunOuts += matchRunOuts

                val isPotm = match.playerOfMatch.contains(player.name, ignoreCase = true)
                if (isPotm) potmCount++

                val sr = if (matchBalls > 0) (matchRuns.toDouble() * 100.0) / matchBalls else 0.0
                val econ = if (matchBallsBowled > 0) (matchRunsConceded.toDouble() * 6.0) / matchBallsBowled else 0.0
                val oversStr = "${matchBallsBowled / 6}.${matchBallsBowled % 6}"

                if (matchBalls > 0 || matchBallsBowled > 0 || matchCatches > 0 || matchStumpings > 0 || matchRunOuts > 0 || isPotm) {
                    performances.add(
                        PlayerMatchPerformance(
                            matchId = match.id,
                            matchTitle = "${match.teamAName} vs ${match.teamBName}",
                            tournamentName = match.tournamentName,
                            date = match.date,
                            venue = match.venue,
                            runsScored = matchRuns,
                            ballsFaced = matchBalls,
                            fours = matchFours,
                            sixes = matchSixes,
                            strikeRate = sr,
                            dismissal = dismissal,
                            isNotOut = isNotOut,
                            legalBallsBowled = matchBallsBowled,
                            oversString = oversStr,
                            runsConceded = matchRunsConceded,
                            wicketsTaken = matchWickets,
                            maidens = matchMaidens,
                            economyRate = econ,
                            catches = matchCatches,
                            isPlayerOfMatch = isPotm,
                            matchRating = if (isPotm) 9.4 else if (matchRuns > 30 || matchWickets >= 2) 8.4 else 7.2,
                            teamName = matchTeamName,
                            stumpings = matchStumpings,
                            runOuts = matchRunOuts
                        )
                    )
                }
            }
        }

        val initialPerformances = performances

        val calculatedRuns = if (totalRuns > 0) totalRuns else initialPerformances.sumOf { it.runsScored }
        val calculatedBalls = if (totalBalls > 0) totalBalls else initialPerformances.sumOf { it.ballsFaced }
        val calculatedFours = if (totalFours > 0) totalFours else initialPerformances.sumOf { it.fours }
        val calculatedSixes = if (totalSixes > 0) totalSixes else initialPerformances.sumOf { it.sixes }
        val calculatedHS = if (highestScore > 0) highestScore else initialPerformances.maxOfOrNull { it.runsScored } ?: 0
        val calculatedInnsBatted = if (innsBatted > 0) innsBatted else initialPerformances.count { it.ballsFaced > 0 }
        val calculatedNotOuts = if (notOuts > 0) notOuts else initialPerformances.count { it.isNotOut && it.ballsFaced > 0 }

        val calculatedBallsBowled = if (totalBallsBowled > 0) totalBallsBowled else initialPerformances.sumOf { it.legalBallsBowled }
        val calculatedRunsConceded = if (totalRunsConceded > 0) totalRunsConceded else initialPerformances.sumOf { it.runsConceded }
        val calculatedWickets = if (totalWickets > 0) totalWickets else initialPerformances.sumOf { it.wicketsTaken }
        val calculatedInnsBowled = if (innsBowled > 0) innsBowled else initialPerformances.count { it.legalBallsBowled > 0 }
        val calculatedPotm = if (potmCount > 0) potmCount else initialPerformances.count { it.isPlayerOfMatch }

        val bestBFig = if (bestW >= 0) "$bestW/$bestR" else {
            val bestPerf = initialPerformances.maxByOrNull { it.wicketsTaken }
            if (bestPerf != null && bestPerf.wicketsTaken > 0) "${bestPerf.wicketsTaken}/${bestPerf.runsConceded}" else "-"
        }

        val profile = PlayerProfile(
            player = player.copy(teamHistory = discoveredTeams.toList()),
            teamName = teamName,
            teamShort = teamShort,
            matchesPlayed = maxOf(matchesCount, initialPerformances.size),
            inningsBatted = calculatedInnsBatted,
            notOuts = calculatedNotOuts,
            totalRuns = calculatedRuns,
            totalBallsFaced = calculatedBalls,
            fours = calculatedFours,
            sixes = calculatedSixes,
            highestScore = calculatedHS,
            centuries = hundreds,
            fifties = fifties,
            ducks = ducks,
            inningsBowled = calculatedInnsBowled,
            totalLegalBallsBowled = calculatedBallsBowled,
            totalRunsConceded = calculatedRunsConceded,
            totalWicketsTaken = calculatedWickets,
            maidens = totalMaidens,
            bestBowlingFigures = bestBFig,
            threeWicketHauls = threeW,
            fiveWicketHauls = fiveW,
            catches = totalCatches,
            playerOfMatchAwards = calculatedPotm,
            matchPerformances = initialPerformances,
            teamHistory = discoveredTeams.toList(),
            stumpings = totalStumpings,
            runOuts = totalRunOuts
        )

        // Automatically sync scorer's local profile mirror when signed in
        syncPlayerProfileToCloud(profile)

        return profile
    }

    fun syncPlayerProfileToCloud(profile: PlayerProfile) {
        val user = auth?.currentUser ?: return
        val db = firestore ?: return
        ioScope.launch {
            try {
                val statsData = hashMapOf(
                    "playerId" to profile.player.id,
                    "teamId" to profile.player.teamId,
                    "playerName" to profile.player.name,
                    "teamName" to profile.teamName,
                    "matchesPlayed" to profile.matchesPlayed,
                    "inningsBatted" to profile.inningsBatted,
                    "notOuts" to profile.notOuts,
                    "totalRuns" to profile.totalRuns,
                    "totalBallsFaced" to profile.totalBallsFaced,
                    "highestScore" to profile.highestScore,
                    "battingAverage" to profile.battingAverage,
                    "battingStrikeRate" to profile.battingStrikeRate,
                    "centuries" to profile.centuries,
                    "fifties" to profile.fifties,
                    "inningsBowled" to profile.inningsBowled,
                    "totalLegalBallsBowled" to profile.totalLegalBallsBowled,
                    "totalRunsConceded" to profile.totalRunsConceded,
                    "totalWicketsTaken" to profile.totalWicketsTaken,
                    "bestBowlingFigures" to profile.bestBowlingFigures,
                    "bowlingEconomy" to profile.bowlingEconomy,
                    "playerOfMatchAwards" to profile.playerOfMatchAwards
                )

                db.collection("users").document(user.uid)
                    .collection("player_profiles").document(profile.player.id)
                    .set(statsData, SetOptions.merge()).await()

                for (perf in profile.matchPerformances) {
                    val perfData = hashMapOf(
                        "matchId" to perf.matchId,
                        "matchTitle" to perf.matchTitle,
                        "tournamentName" to perf.tournamentName,
                        "date" to perf.date,
                        "venue" to perf.venue,
                        "runsScored" to perf.runsScored,
                        "ballsFaced" to perf.ballsFaced,
                        "strikeRate" to perf.strikeRate,
                        "dismissal" to perf.dismissal,
                        "oversString" to perf.oversString,
                        "wicketsTaken" to perf.wicketsTaken,
                        "runsConceded" to perf.runsConceded,
                        "economyRate" to perf.economyRate,
                        "isPlayerOfMatch" to perf.isPlayerOfMatch,
                        "matchRating" to perf.matchRating
                    )
                    db.collection("users").document(user.uid)
                        .collection("player_profiles").document(profile.player.id)
                        .collection("history").document(perf.matchId)
                        .set(perfData, SetOptions.merge()).await()
                }
                Log.d("CricketRepo", "Player profile synced to Firestore: ${profile.player.name}")
            } catch (e: Exception) {
                Log.w("CricketRepo", "Failed to sync player profile to cloud: ${e.message}")
            }
        }
    }

    fun updatePlayerBio(
        playerId: String,
        name: String,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        isCaptain: Boolean,
        isWicketKeeper: Boolean
    ) {
        val cleanName = name.trim().ifBlank { "Player" }
        _players.value = _players.value.map {
            if (it.id == playerId) {
                it.copy(
                    name = cleanName,
                    role = role,
                    battingStyle = battingStyle,
                    bowlingStyle = bowlingStyle,
                    isCaptain = isCaptain,
                    isWicketKeeper = isWicketKeeper,
                    publicCode = it.publicCode.ifBlank { generatePublicPlayerCode(cleanName, it.id) }
                )
            } else it
        }
        val updated = _players.value.find { it.id == playerId }
        if (updated != null) {
            updateMasterSyncState(
                pendingIds = _pendingMasterSyncIds.value + playerId,
                states = _playerSyncStates.value + (playerId to PlayerSyncStatus.PENDING_SYNC)
            )
            persistLocalChanges()
            syncPlayerToCloud(updated)
            val updatedProfile = getPlayerProfile(playerId)
            syncPlayerProfileToCloud(updatedProfile)
            ioScope.launch {
                syncPlayerToMasterRegistry(playerId)
            }
        } else {
            persistLocalChanges()
        }
    }

    // --- Public Player Directory & Profile Claiming ---

    fun getPublicDirectoryProfiles(): List<PlayerProfile> {
        val merged = linkedMapOf<String, PlayerProfile>()
        for (cloudProfile in _publicCloudPlayers.value) {
            merged[cloudProfile.player.id] = cloudProfile
        }
        for (localPlayer in _players.value) {
            if (!merged.containsKey(localPlayer.id)) {
                merged[localPlayer.id] = getPlayerProfile(localPlayer.id)
            }
        }
        return merged.values.sortedWith(
            compareByDescending<PlayerProfile> { it.totalRuns }
                .thenByDescending { it.totalWicketsTaken }
                .thenBy { it.player.name.lowercase() }
        )
    }

    fun searchPublicPlayers(query: String): List<PlayerProfile> {
        val all = getPublicDirectoryProfiles()
        val q = query.trim()
        if (q.isBlank()) return all
        return all.filter { profile ->
            profile.player.name.contains(q, ignoreCase = true) ||
                profile.player.id.contains(q, ignoreCase = true) ||
                profile.player.displayPlayerId.contains(q, ignoreCase = true) ||
                profile.teamName.contains(q, ignoreCase = true) ||
                profile.teamHistory.any { it.contains(q, ignoreCase = true) }
        }
    }

    suspend fun loadPublicPlayerProfile(playerIdOrCode: String): PlayerProfile? {
        val remote = firestoreCricketRepository.getPublicPlayerProfile(playerIdOrCode)
        if (remote != null) return remote
        val localPlayer = _players.value.find {
            it.id.equals(playerIdOrCode, ignoreCase = true) ||
                it.displayPlayerId.equals(playerIdOrCode, ignoreCase = true)
        }
        return localPlayer?.let { getPlayerProfile(it.id) }
    }

    suspend fun issueClaimCode(playerId: String, expiresInHours: Int = 24): Result<IssuedClaimCodeResult> {
        return cloudFunctionsClient.issueClaimCode(playerId, expiresInHours)
    }

    suspend fun claimProfile(playerId: String, claimCode: String): Result<Pair<String, String>> {
        val res = cloudFunctionsClient.claimPlayerProfile(playerId, claimCode)
        if (res.isSuccess) {
            val user = auth?.currentUser
            if (user != null) {
                _userAccount.value = firestoreCricketRepository.fetchOrInitUserAccount(user)
            }
            _players.value = _players.value.map {
                if (it.id == playerId) it.copy(claimed = true) else it
            }
            persistLocalChanges()
        }
        return res
    }

    suspend fun updateClaimedOwnerBio(
        playerId: String,
        battingStyle: String,
        bowlingStyle: String,
        bio: String,
        photoUrl: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        val res = firestoreCricketRepository.updateClaimedOwnerBio(
            playerId = playerId,
            currentUid = uid,
            battingStyle = battingStyle,
            bowlingStyle = bowlingStyle,
            bio = bio,
            photoUrl = photoUrl
        )
        if (res.isSuccess) {
            _players.value = _players.value.map {
                if (it.id == playerId) {
                    it.copy(
                        battingStyle = battingStyle,
                        bowlingStyle = bowlingStyle,
                        bio = bio,
                        photoUrl = photoUrl
                    )
                } else it
            }
            persistLocalChanges()
        }
        return res
    }

    suspend fun assignUserRole(targetUserId: String, role: UserRole): Result<Unit> {
        return cloudFunctionsClient.setUserRole(targetUserId, role)
    }

    suspend fun refreshUserAccount() {
        val user = auth?.currentUser ?: return
        _userAccount.value = firestoreCricketRepository.fetchOrInitUserAccount(user)
    }

    // --- Sample Data Deprecated: Real user match data only ---

    fun loadSampleData() {
        // No-op: In compliance with strict real-match persistence requirements,
        // no synthetic or mock matches are generated.
    }

    // --- Cloud Sync Implementation ---

    private fun syncTeamToCloud(team: Team) {
        val user = auth?.currentUser ?: return
        val db = firestore ?: return
        ioScope.launch {
            try {
                val data = hashMapOf(
                    "teamId" to team.id,
                    "userId" to user.uid,
                    "name" to team.name,
                    "shortName" to team.shortName,
                    "city" to team.city,
                    "primaryColorHex" to team.colorHex
                )
                db.collection("users").document(user.uid).collection("teams").document(team.id)
                    .set(data, SetOptions.merge()).await()
            } catch (e: Exception) {
                FirestoreErrorHandler.logError(e, OperationType.WRITE, "users/${user.uid}/teams/${team.id}", user.uid)
            }
        }
    }

    private fun syncPlayerToCloud(player: Player) {
        val user = auth?.currentUser ?: return
        val db = firestore ?: return
        ioScope.launch {
            try {
                val data = hashMapOf(
                    "playerId" to player.id,
                    "publicCode" to player.displayPlayerId,
                    "teamId" to player.teamId,
                    "userId" to user.uid,
                    "name" to player.name,
                    "role" to player.role.name,
                    "battingStyle" to player.battingStyle,
                    "bowlingStyle" to player.bowlingStyle,
                    "isCaptain" to player.isCaptain,
                    "isWicketKeeper" to player.isWicketKeeper,
                    "teamHistory" to player.teamHistory,
                    "claimed" to player.claimed
                )
                db.collection("users").document(user.uid).collection("teams").document(player.teamId)
                    .collection("players").document(player.id)
                    .set(data, SetOptions.merge()).await()
            } catch (e: Exception) {
                FirestoreErrorHandler.logError(
                    e,
                    OperationType.WRITE,
                    "users/${user.uid}/teams/${player.teamId}/players/${player.id}",
                    user.uid
                )
            }
        }
    }

    private fun syncMatchToCloud(match: CricketMatch) {
        val user = auth?.currentUser ?: return
        ioScope.launch {
            val saved = firestoreCricketRepository.saveMatch(match, user.uid)
            if (saved && match.status == MatchStatus.COMPLETED && !_isOffline.value) {
                val matchDeliveries = _deliveries.value[match.id].orEmpty()
                if (matchDeliveries.isNotEmpty()) {
                    firestoreCricketRepository.saveDeliveriesBatch(match.id, matchDeliveries, user.uid)
                }
                val squadMap = _players.value.associate { it.id to it.teamId }
                masterGateway.recalculateMatchStats(match.id, user.uid, squadMap)
            }
        }
    }

    private fun syncDeliveryToCloud(delivery: Delivery) {
        val user = auth?.currentUser ?: return
        ioScope.launch {
            firestoreCricketRepository.saveDelivery(delivery, user.uid)
        }
    }

    private fun syncFromCloud(userId: String) {
        val db = firestore ?: return
        ioScope.launch {
            _isSyncing.value = true
            try {
                // Fetch user's teams
                val teamDocs = db.collection("users").document(userId).collection("teams").get().await()
                val loadedTeams = mutableListOf<Team>()
                val loadedPlayers = mutableListOf<Player>()

                for (doc in teamDocs.documents) {
                    val id = doc.getString("teamId") ?: doc.id
                    val name = doc.getString("name") ?: ""
                    val shortName = doc.getString("shortName") ?: ""
                    val city = doc.getString("city") ?: ""
                    val color = doc.getString("primaryColorHex") ?: "#0F472A"
                    if (name.isNotBlank()) {
                        loadedTeams.add(Team(id, name, shortName, city, color))

                        // Fetch players for this team
                        try {
                            val playerDocs = db.collection("users").document(userId)
                                .collection("teams").document(id)
                                .collection("players").get().await()
                            for (pDoc in playerDocs.documents) {
                                val pId = pDoc.getString("playerId") ?: pDoc.id
                                val pName = pDoc.getString("name") ?: ""
                                val pRoleStr = pDoc.getString("role") ?: PlayerRole.BATTER.name
                                val pRole = try { PlayerRole.valueOf(pRoleStr) } catch (e: Exception) { PlayerRole.BATTER }
                                val batStyle = pDoc.getString("battingStyle") ?: "Right-hand bat"
                                val bowlStyle = pDoc.getString("bowlingStyle") ?: "Right-arm medium"
                                val isCap = pDoc.getBoolean("isCaptain") ?: false
                                val isWk = pDoc.getBoolean("isWicketKeeper") ?: false
                                val pubCode = pDoc.getString("publicCode") ?: ""
                                val claimedFlag = pDoc.getBoolean("claimed") ?: false
                                val photo = pDoc.getString("photoUrl") ?: ""
                                val pBio = pDoc.getString("bio") ?: ""
                                val historyRaw = (pDoc.get("teamHistory") as? List<*>)?.mapNotNull { it as? String }
                                    ?: listOfNotNull(name.takeIf { it.isNotBlank() })
                                if (pName.isNotBlank()) {
                                    loadedPlayers.add(
                                        Player(
                                            id = pId,
                                            teamId = id,
                                            name = pName,
                                            role = pRole,
                                            battingStyle = batStyle,
                                            bowlingStyle = bowlStyle,
                                            isCaptain = isCap,
                                            isWicketKeeper = isWk,
                                            publicCode = pubCode,
                                            teamHistory = historyRaw,
                                            photoUrl = photo,
                                            bio = pBio,
                                            claimed = claimedFlag
                                        )
                                    )
                                }
                            }
                        } catch (pe: Exception) {
                            Log.w("CricketRepo", "Player fetch error for team $id: ${pe.message}")
                        }
                    }
                }
                // Non-destructive merge: preserve locally created offline teams and queued players
                val mergedTeamsMap = linkedMapOf<String, Team>()
                for (ct in loadedTeams) mergedTeamsMap[ct.id] = ct
                val localOnlyTeams = mutableListOf<Team>()
                for (lt in _teams.value) {
                    if (!mergedTeamsMap.containsKey(lt.id)) {
                        mergedTeamsMap[lt.id] = lt
                        localOnlyTeams.add(lt)
                    }
                }
                if (mergedTeamsMap.isNotEmpty()) {
                    _teams.value = mergedTeamsMap.values.toList()
                }

                val mergedPlayersMap = linkedMapOf<String, Player>()
                for (cp in loadedPlayers) mergedPlayersMap[cp.id] = cp
                val localOnlyPlayers = mutableListOf<Player>()
                for (lp in _players.value) {
                    val cloudP = mergedPlayersMap[lp.id]
                    if (cloudP == null) {
                        mergedPlayersMap[lp.id] = lp
                        localOnlyPlayers.add(lp)
                    } else {
                        mergedPlayersMap[lp.id] = cloudP.copy(
                            publicCode = cloudP.publicCode.ifBlank { lp.displayPlayerId },
                            claimed = cloudP.claimed || lp.claimed,
                            bio = cloudP.bio.ifBlank { lp.bio },
                            photoUrl = cloudP.photoUrl.ifBlank { lp.photoUrl },
                            teamHistory = (cloudP.teamHistory + lp.teamHistory).filter { it.isNotBlank() }.distinct()
                        )
                    }
                }
                if (mergedPlayersMap.isNotEmpty()) {
                    _players.value = mergedPlayersMap.values.toList()
                }

                for (lt in localOnlyTeams) syncTeamToCloud(lt)
                for (lp in localOnlyPlayers) syncPlayerToCloud(lp)

                // Fetch user's matches & deliveries from Firestore using FirestoreCricketRepository
                val cloudMatches = firestoreCricketRepository.getMatches(userId)
                if (cloudMatches.isNotEmpty()) {
                    val localMatches = _matches.value.toMutableList()
                    for (cm in cloudMatches) {
                        val existingIndex = localMatches.indexOfFirst { it.id == cm.id }
                        if (existingIndex >= 0) {
                            localMatches[existingIndex] = cm
                        } else {
                            localMatches.add(cm)
                        }
                    }
                    _matches.value = localMatches

                    val currentDeliveries = _deliveries.value.toMutableMap()
                    for (m in cloudMatches) {
                        if (!currentDeliveries.containsKey(m.id) || currentDeliveries[m.id].isNullOrEmpty()) {
                            val dList = firestoreCricketRepository.getDeliveriesForMatch(m.id, userId)
                            if (dList.isNotEmpty()) {
                                currentDeliveries[m.id] = dList
                            }
                        }
                    }
                    _deliveries.value = currentDeliveries
                }

                persistLocalChanges()
                flushPendingMasterPlayerSync()
            } catch (e: Exception) {
                Log.w("CricketRepo", "Cloud fetch note: ${e.message}")
            } finally {
                _isSyncing.value = false
            }
        }
    }
}
