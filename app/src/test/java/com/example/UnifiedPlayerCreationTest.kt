package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CricketLocalStorage
import com.example.data.CricketRepository
import com.example.data.firestore.CloudFunctionException
import com.example.data.firestore.MasterPlayerCloudGateway
import com.example.model.*
import com.example.ui.ScoreSphereViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnifiedPlayerCreationTest {

    private class FakeMasterGateway : MasterPlayerCloudGateway {
        val masterPlayers = ConcurrentHashMap<String, GuestPlayerSyncResult>()
        val recalculatedMatches = mutableListOf<String>()
        var callCount = 0
        var nextHttpFailureCode: Int? = null
        var markExistingClaimed: Boolean = false

        override suspend fun createGuestPlayer(
            playerId: String,
            publicCode: String,
            name: String,
            teamId: String,
            teamName: String,
            teamShort: String,
            teamHistory: List<String>,
            role: PlayerRole,
            battingStyle: String,
            bowlingStyle: String,
            isCaptain: Boolean,
            isWicketKeeper: Boolean,
            bio: String
        ): Result<GuestPlayerSyncResult> {
            callCount++
            val failCode = nextHttpFailureCode
            if (failCode != null) {
                return Result.failure(CloudFunctionException(failCode, "Simulated failure $failCode"))
            }
            val existing = masterPlayers[playerId]
            val canonicalCode = existing?.publicCode ?: publicCode
            val claimed = existing?.claimed ?: markExistingClaimed
            val result = GuestPlayerSyncResult(
                playerId = playerId,
                publicCode = canonicalCode,
                claimed = claimed,
                alreadyExisted = existing != null
            )
            masterPlayers[playerId] = result
            return Result.success(result)
        }

        override suspend fun recalculateMatchStats(
            matchId: String,
            scorerUid: String,
            squadTeamMap: Map<String, String>
        ): Result<Unit> {
            recalculatedMatches.add(matchId)
            return Result.success(Unit)
        }
    }

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "scoresphere_match_records.json").delete()
        File(context.filesDir, "scoresphere_match_records.tmp").delete()
    }

    private fun buildRepo(
        gateway: FakeMasterGateway,
        onlineProvider: () -> Boolean = { true },
        uidProvider: () -> String? = { "manager-uid-1" },
        role: UserRole = UserRole.TEAM_MANAGER
    ): CricketRepository {
        val repo = CricketRepository(
            context = context,
            cloudGateway = gateway,
            networkAvailabilityProvider = onlineProvider,
            registerNetworkCallback = false,
            currentUidProvider = uidProvider
        )
        repo.setUserAccountForTesting(
            UserAccount(
                userId = uidProvider() ?: "",
                displayName = "Test Manager",
                email = "manager@example.com",
                role = role
            )
        )
        return repo
    }

    @Test
    fun allOnlinePlayerCreationEntryPointsRegisterToMasterRegistry() = runBlocking {
        val gateway = FakeMasterGateway()
        val repo = buildRepo(gateway)

        val teamA = repo.createTeam("Lahore Lions", "LHR", "Lahore")
        val teamB = repo.createTeam("Karachi Kings", "KHI", "Karachi")

        // 1. TeamsScreen / addPlayer entry point
        val p1 = repo.addPlayer(teamA.id, "Babar Azam", PlayerRole.BATTER, isCaptain = true)
        // 2. PublicPlayersScreen / createGuestPlayer entry point
        val p2 = repo.createGuestPlayer("Shaheen Afridi", teamB.id, PlayerRole.BOWLER).getOrThrow()
        // 3. getOrCreatePlayer entry point
        val p3 = repo.getOrCreatePlayer(teamA.id, "Mohammad Rizwan", PlayerRole.WICKET_KEEPER)
        // 4. quickStartMatch entry point (auto-creates players on both teams)
        repo.quickStartMatch(
            teamAName = "Multan Sultans",
            teamBName = "Quetta Gladiators",
            overs = 5,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Shan Masood",
            nonStrikerName = "Usman Khan",
            bowlerName = "Mohammad Amir"
        )

        // Allow async addPlayer/getOrCreatePlayer coroutines to finish
        delay(250)

        assertTrue(gateway.masterPlayers.containsKey(p1.id))
        assertTrue(gateway.masterPlayers.containsKey(p2.id))
        assertTrue(gateway.masterPlayers.containsKey(p3.id))
        assertEquals(6, repo.players.value.size)
        assertEquals(6, gateway.masterPlayers.size)
        assertEquals(0, repo.pendingMasterSyncCount.value)
        repo.players.value.forEach { player ->
            assertEquals(PlayerSyncStatus.SYNCED, repo.getPlayerSyncStatus(player.id))
            assertEquals(player.displayPlayerId, gateway.masterPlayers[player.id]?.publicCode)
        }
    }

    @Test
    fun offlineCreationQueuesPersistentlyAndFlushesOnReconnectIncludingCompletedMatches() = runBlocking {
        val gateway = FakeMasterGateway()
        var isOnline = false
        val offlineRepo = buildRepo(gateway, onlineProvider = { isOnline })

        val teamA = offlineRepo.createTeam("Peshawar Zalmi", "PZ", "Peshawar")
        val teamB = offlineRepo.createTeam("Islamabad United", "IU", "Islamabad")

        val striker = offlineRepo.addPlayer(teamA.id, "Saim Ayub", PlayerRole.BATTER)
        val nonStriker = offlineRepo.createGuestPlayer("Haris Rauf", teamA.id, PlayerRole.BATTER).getOrThrow()
        val bowler = offlineRepo.getOrCreatePlayer(teamB.id, "Naseem Shah", PlayerRole.BOWLER)

        // Score a 1-over match to completion entirely offline
        val match = offlineRepo.createMatch(
            teamAId = teamA.id,
            teamBId = teamB.id,
            venue = "Pindi Stadium",
            format = MatchFormat.CUSTOM,
            totalOvers = 1,
            tossWinnerId = teamA.id,
            tossDecision = TossDecision.BAT,
            strikerId = striker.id,
            nonStrikerId = nonStriker.id,
            openingBowlerId = bowler.id
        )
        // Complete 1st innings (6 dots), start 2nd innings, chase 2 runs
        repeat(6) { offlineRepo.recordDelivery(match.id, 0, ExtraType.NONE, 0, false) }
        offlineRepo.startSecondInnings(match.id, bowler.id, nonStriker.id, striker.id)
        offlineRepo.recordDelivery(match.id, 4, ExtraType.NONE, 0, false)
        assertEquals(MatchStatus.COMPLETED, offlineRepo.getMatch(match.id)?.status)

        assertEquals(0, gateway.masterPlayers.size)
        assertEquals(3, offlineRepo.pendingMasterSyncCount.value)
        assertEquals(PlayerSyncStatus.PENDING_SYNC, offlineRepo.getPlayerSyncStatus(striker.id))

        // Simulate app restart while still offline -> queue MUST survive disk reload
        val reloadedRepo = buildRepo(gateway, onlineProvider = { isOnline })
        assertEquals(3, reloadedRepo.pendingMasterSyncCount.value)
        assertEquals(PlayerSyncStatus.PENDING_SYNC, reloadedRepo.getPlayerSyncStatus(striker.id))
        assertNotNull(reloadedRepo.getPlayer(striker.id))

        // Restore connectivity -> flush sync queue
        isOnline = true
        val syncedCount = reloadedRepo.flushPendingMasterPlayerSync()
        assertEquals(3, syncedCount)
        assertEquals(0, reloadedRepo.pendingMasterSyncCount.value)
        assertEquals(3, gateway.masterPlayers.size)
        assertEquals(PlayerSyncStatus.SYNCED, reloadedRepo.getPlayerSyncStatus(striker.id))
        assertEquals(PlayerSyncStatus.SYNCED, reloadedRepo.getPlayerSyncStatus(nonStriker.id))
        assertEquals(PlayerSyncStatus.SYNCED, reloadedRepo.getPlayerSyncStatus(bowler.id))
        // Completed offline match triggered recalculation after players registered
        assertTrue(gateway.recalculatedMatches.contains(match.id))
    }

    @Test
    fun repeatedAndConcurrentSyncsAreIdempotentWithNoDuplicates() = runBlocking {
        val gateway = FakeMasterGateway()
        var isOnline = false
        val repo = buildRepo(gateway, onlineProvider = { isOnline })
        val team = repo.createTeam("Rawalpindi XI", "RWP", "Rawalpindi")
        val player = repo.createGuestPlayer("Iftikhar Ahmed", team.id, PlayerRole.ALL_ROUNDER).getOrThrow()
        val originalId = player.id
        val originalCode = player.displayPlayerId

        // Reconnect and fire concurrent + repeated flushes
        isOnline = true
        val jobs = (1..5).map {
            async { repo.syncPlayerToMasterRegistry(originalId) }
        }
        val results = jobs.awaitAll()
        assertTrue(results.all { it == PlayerSyncStatus.SYNCED })
        assertEquals(0, repo.pendingMasterSyncCount.value)
        assertEquals(1, repo.players.value.count { it.id == originalId })
        assertEquals(1, gateway.masterPlayers.size)
        assertEquals(originalCode, repo.getPlayer(originalId)?.displayPlayerId)

        // Reuse existing player via getOrCreatePlayer -> must keep same ID and not duplicate
        val reused = repo.getOrCreatePlayer(team.id, "iftikhar ahmed", PlayerRole.ALL_ROUNDER)
        assertEquals(originalId, reused.id)
        assertEquals(1, repo.players.value.size)
    }

    @Test
    fun retryAfterServerErrorPreservesIdAndRoleGatingRespectsPermissions() = runBlocking {
        val gateway = FakeMasterGateway()
        gateway.nextHttpFailureCode = 500
        val repo = buildRepo(gateway, role = UserRole.TEAM_MANAGER)
        val team = repo.createTeam("Talagang Strikers", "TLG", "Talagang")

        val p = repo.createGuestPlayer("Tariq Mahmood", team.id, PlayerRole.BOWLER).getOrThrow()
        assertEquals(PlayerSyncStatus.SYNC_FAILED, repo.getPlayerSyncStatus(p.id))
        assertEquals(1, repo.pendingMasterSyncCount.value)
        assertNotNull(repo.masterSyncNotice.value)

        // Next retry succeeds cleanly with same playerId and publicCode
        gateway.nextHttpFailureCode = null
        val flushed = repo.flushPendingMasterPlayerSync()
        assertEquals(1, flushed)
        assertEquals(PlayerSyncStatus.SYNCED, repo.getPlayerSyncStatus(p.id))
        assertEquals(0, repo.pendingMasterSyncCount.value)

        // Non-manager role (SCORER) cannot register to master registry; stays queued cleanly
        val scorerRepo = buildRepo(gateway, role = UserRole.SCORER)
        val pScorer = scorerRepo.createGuestPlayer("Junior Batter", team.id, PlayerRole.BATTER).getOrThrow()
        assertEquals(PlayerSyncStatus.REQUIRES_MANAGER_ROLE, scorerRepo.getPlayerSyncStatus(pScorer.id))
        assertEquals(1, scorerRepo.pendingMasterSyncCount.value)
    }

    @Test
    fun viewModelStartInningsResolvesInlinePlayerNamesAndPreservesLiveScoring() = runBlocking {
        val gateway = FakeMasterGateway()
        val repo = buildRepo(gateway)
        val vm = ScoreSphereViewModel(repo)

        val teamA = repo.createTeam("Alpha CC", "ALP", "City")
        val teamB = repo.createTeam("Beta CC", "BET", "City")
        val match = repo.createMatch(
            teamAId = teamA.id,
            teamBId = teamB.id,
            venue = "Ground 1",
            format = MatchFormat.T20,
            totalOvers = 20,
            tossWinnerId = teamA.id,
            tossDecision = TossDecision.BAT,
            strikerId = "",
            nonStrikerId = "",
            openingBowlerId = ""
        )

        // Simulate inline player names passed by UI before Compose recomposes squad list
        vm.startInnings(match.id, "Fakhar Zaman", "Imam Ul Haq", "Naseem Shah")
        delay(200)

        val updated = repo.getMatch(match.id)!!
        val sPlayer = repo.getPlayer(updated.innings1.strikerId)
        val nsPlayer = repo.getPlayer(updated.innings1.nonStrikerId)
        val bPlayer = repo.getPlayer(updated.innings1.currentBowlerId)

        assertNotNull(sPlayer)
        assertNotNull(nsPlayer)
        assertNotNull(bPlayer)
        assertEquals("Fakhar Zaman", sPlayer!!.name)
        assertEquals(PlayerSyncStatus.SYNCED, repo.getPlayerSyncStatus(sPlayer.id))

        // Record a 6 and confirm profile & scorecard reflect unified player IDs
        vm.recordRun(match.id, 6)
        val profile = repo.getPlayerProfile(sPlayer.id)
        assertEquals(6, profile.totalRuns)
        assertEquals(1, profile.sixes)
        val storage = CricketLocalStorage(context).loadAll()
        assertNotNull(storage)
        assertTrue(storage!!.players.any { it.id == sPlayer.id })
    }
}
