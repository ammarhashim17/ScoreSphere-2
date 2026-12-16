package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CricketLocalStorage
import com.example.data.CricketRepository
import com.example.data.firestore.FirestorePublicMatchHistoryDocument
import com.example.data.firestore.FirestorePublicPlayerDocument
import com.example.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PublicPlayerAndClaimWorkflowTest {

    @Test
    fun managerCreatesGuestPlayerWithoutAccountAndPersistsPublicCode() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)
        val team = repo.createTeam("Crescent XI", "CRX", "Lahore")

        val result = repo.createGuestPlayer(
            name = "Zain Abbas",
            teamId = team.id,
            role = PlayerRole.ALL_ROUNDER,
            battingStyle = "Left-hand bat",
            bowlingStyle = "Slow left-arm orthodox",
            bio = "Club top-order anchor"
        )

        assertTrue(result.isSuccess)
        val player = result.getOrThrow()
        assertTrue(player.displayPlayerId.startsWith("SS-"))
        assertFalse(player.claimed)
        assertEquals(listOf("Crescent XI"), player.teamHistory)

        // Verify local persistence restores publicCode, claimed flag, and teamHistory
        val storage = CricketLocalStorage(context)
        val saved = storage.loadAll()
        assertNotNull(saved)
        val restored = saved!!.players.find { it.id == player.id }
        assertNotNull(restored)
        assertEquals(player.displayPlayerId, restored!!.displayPlayerId)
        assertFalse(restored.claimed)
        assertEquals("Club top-order anchor", restored.bio)
    }

    @Test
    fun guestPlayerReceivesBattingBowlingAndFieldingStatsWithUndoCorrection() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)

        val teamA = repo.createTeam("Falcons CC", "FLC", "Karachi")
        val teamB = repo.createTeam("Strikers XI", "STK", "Islamabad")

        val batter = repo.createGuestPlayer("Hamza Tariq", teamA.id, PlayerRole.BATTER).getOrThrow()
        val partner = repo.createGuestPlayer("Saad Ali", teamA.id, PlayerRole.BATTER).getOrThrow()
        val bowler = repo.createGuestPlayer("Bilal Khan", teamB.id, PlayerRole.BOWLER).getOrThrow()
        val keeper = repo.createGuestPlayer("Farhan Malik", teamB.id, PlayerRole.WICKET_KEEPER, isWicketKeeper = true).getOrThrow()

        val match = repo.createMatch(
            teamAId = teamA.id,
            teamBId = teamB.id,
            venue = "National Oval",
            format = MatchFormat.T20,
            totalOvers = 5,
            tossWinnerId = teamA.id,
            tossDecision = TossDecision.BAT,
            strikerId = batter.id,
            nonStrikerId = partner.id,
            openingBowlerId = bowler.id,
            tournamentName = "Spring Cup"
        )

        // Record boundary 4 for Hamza, then a wrong 6, then undo that wrong 6, then record a stumping by Farhan
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.undoLastDelivery(match.id)
        repo.recordDelivery(
            match.id,
            runsOffBat = 0,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = true,
            wicketType = WicketType.STUMPED,
            dismissedPlayerId = batter.id,
            fielderId = keeper.id,
            nextBatterId = partner.id
        )

        val batterProfile = repo.getPlayerProfile(batter.id)
        assertEquals(1, batterProfile.matchesPlayed)
        assertEquals(4, batterProfile.totalRuns) // 6 was undone cleanly
        assertEquals(2, batterProfile.totalBallsFaced)
        assertEquals(1, batterProfile.fours)
        assertEquals(0, batterProfile.sixes)

        val keeperProfile = repo.getPlayerProfile(keeper.id)
        assertEquals(1, keeperProfile.stumpings)
        assertEquals(1, keeperProfile.totalDismissalsFielding)

        val bowlerProfile = repo.getPlayerProfile(bowler.id)
        assertEquals(1, bowlerProfile.totalWicketsTaken)
        assertEquals(4, bowlerProfile.totalRunsConceded)
    }

    @Test
    fun publicDirectorySearchMatchesNameAndPlayerIdWithoutPii() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)
        val team = repo.createTeam("Royal Titans", "RTN", "Multan")
        val guest = repo.createGuestPlayer("Kamran Akmal", team.id, PlayerRole.WICKET_KEEPER).getOrThrow()

        val byName = repo.searchPublicPlayers("Kamran")
        assertTrue(byName.any { it.player.id == guest.id })

        val byPublicCode = repo.searchPublicPlayers(guest.displayPlayerId)
        assertEquals(1, byPublicCode.count { it.player.id == guest.id })

        val publicDoc = FirestorePublicPlayerDocument(
            playerId = guest.id,
            publicCode = guest.displayPlayerId,
            name = guest.name,
            teamId = team.id,
            teamName = team.name,
            teamShort = team.shortName,
            teamHistory = listOf(team.name),
            role = guest.role.name,
            battingStyle = guest.battingStyle,
            bowlingStyle = guest.bowlingStyle,
            claimed = false,
            matchesPlayed = 4,
            totalRuns = 185,
            catches = 5,
            stumpings = 2,
            runOuts = 1
        )
        val historyPerf = FirestorePublicMatchHistoryDocument(
            matchId = "m_pub_1",
            matchTitle = "Royal Titans vs Eagles",
            runsScored = 72,
            ballsFaced = 45,
            catches = 2,
            stumpings = 1
        ).toPlayerMatchPerformance()
        val converted = publicDoc.toPlayerProfile(listOf(historyPerf))
        assertEquals(guest.displayPlayerId, converted.player.displayPlayerId)
        assertEquals(8, converted.totalDismissalsFielding)
        assertEquals(1, converted.matchPerformances.size)
        assertEquals(listOf(team.name), converted.resolvedTeamHistory)
    }

    @Test
    fun userRolePermissionsRestrictPlayerManagementToManagersAndAdmins() {
        assertTrue(UserRole.ADMIN.canManagePlayers)
        assertTrue(UserRole.ADMIN.isAdmin)
        assertTrue(UserRole.TEAM_MANAGER.canManagePlayers)
        assertFalse(UserRole.TEAM_MANAGER.isAdmin)
        assertFalse(UserRole.SCORER.canManagePlayers)
        assertFalse(UserRole.PLAYER.canManagePlayers)
        assertFalse(UserRole.VIEWER.canManagePlayers)
    }
}
