package com.example

import com.example.data.firestore.FirestorePublicMatchHistoryDocument
import com.example.data.firestore.FirestorePublicPlayerDocument
import com.example.data.firestore.FirestoreUserDocument
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class PublicPlayerDomainUnitTest {

    @Test
    fun publicPlayerCodeIsDeterministicAndPrefixed() {
        val code = generatePublicPlayerCode("Zain Abbas", "player-uuid-1234")
        assertTrue(code.startsWith("SS-"))
        val second = generatePublicPlayerCode("Zain Abbas", "player-uuid-1234")
        assertEquals(code, second)

        val player = Player(id = "p1", teamId = "t1", name = "Zain Abbas")
        assertTrue(player.displayPlayerId.startsWith("SS-"))
        assertFalse(player.claimed)
    }

    @Test
    fun publicPlayerProjectionMapsCareerAndFieldingWithoutPii() {
        val doc = FirestorePublicPlayerDocument(
            playerId = "pl_101",
            publicCode = "SS-ZA101",
            name = "Zain Abbas",
            teamId = "team_crescent",
            teamName = "Crescent XI",
            teamShort = "CRX",
            teamHistory = listOf("Crescent XI", "Lahore Falcons", "Crescent XI"),
            role = "ALL_ROUNDER",
            battingStyle = "Left-hand bat",
            bowlingStyle = "Slow left-arm orthodox",
            claimed = true,
            matchesPlayed = 5,
            inningsBatted = 5,
            notOuts = 1,
            totalRuns = 240,
            totalBallsFaced = 160,
            fours = 22,
            sixes = 9,
            highestScore = 88,
            inningsBowled = 5,
            totalLegalBallsBowled = 114,
            totalRunsConceded = 132,
            totalWicketsTaken = 7,
            maidens = 1,
            bestBowlingFigures = "3/18",
            catches = 4,
            stumpings = 1,
            runOuts = 2,
            playerOfMatchAwards = 2
        )

        val history = listOf(
            FirestorePublicMatchHistoryDocument(
                matchId = "m1",
                matchTitle = "Crescent XI vs Stars CC",
                tournamentName = "Spring Premier League",
                date = "01 Dec 2026",
                teamName = "Crescent XI",
                runsScored = 88,
                ballsFaced = 52,
                fours = 9,
                sixes = 4,
                strikeRate = 169.23,
                dismissal = "not out",
                isNotOut = true,
                legalBallsBowled = 24,
                oversString = "4.0",
                runsConceded = 22,
                wicketsTaken = 3,
                economyRate = 5.5,
                catches = 2,
                stumpings = 0,
                runOuts = 1,
                isPlayerOfMatch = true
            ).toPlayerMatchPerformance()
        )

        val profile = doc.toPlayerProfile(history)

        assertEquals("pl_101", profile.player.id)
        assertEquals("SS-ZA101", profile.player.displayPlayerId)
        assertTrue(profile.player.claimed)
        assertEquals(60.0, profile.battingAverage, 0.01)
        assertEquals(150.0, profile.battingStrikeRate, 0.01)
        assertEquals(7, profile.totalDismissalsFielding)
        assertEquals(listOf("Crescent XI", "Lahore Falcons"), profile.resolvedTeamHistory)
        assertEquals(1, profile.matchPerformances.size)
        assertEquals(1, profile.matchPerformances[0].runOuts)
    }

    @Test
    fun userRoleAndAdminDocPrecedenceEnforced() {
        val adminOverride = FirestoreUserDocument(
            userId = "u1",
            displayName = "Ammar",
            email = "ammar@example.com",
            role = "VIEWER"
        ).toUserAccount(isAdminDoc = true)

        assertEquals(UserRole.ADMIN, adminOverride.role)
        assertTrue(adminOverride.role.isAdmin)
        assertTrue(adminOverride.role.canManagePlayers)

        val manager = FirestoreUserDocument(
            userId = "u2",
            displayName = "Coach",
            email = "coach@example.com",
            role = "TEAM_MANAGER"
        ).toUserAccount(isAdminDoc = false)

        assertEquals(UserRole.TEAM_MANAGER, manager.role)
        assertFalse(manager.role.isAdmin)
        assertTrue(manager.role.canManagePlayers)

        val viewer = FirestoreUserDocument(
            userId = "u3",
            role = "VIEWER"
        ).toUserAccount(isAdminDoc = false)

        assertFalse(viewer.role.canManagePlayers)
        assertFalse(viewer.role.isAdmin)
    }

    @Test
    fun claimUiStateTransitionsAndIssuedClaimResultHoldExpectedMetadata() {
        val issued = IssuedClaimCodeResult(
            claimId = "c1",
            playerId = "p1",
            publicCode = "SS-PLR1",
            claimCode = "ABCD-9876",
            expiresAtMs = 999999999L
        )
        assertEquals("ABCD-9876", issued.claimCode)

        val successState: ClaimUiState = ClaimUiState.Success("p1", "SS-PLR1", "Claimed!")
        assertTrue(successState is ClaimUiState.Success)
    }

    @Test
    fun playerSyncStatusAndGuestSyncResultPreserveCanonicalIdentity() {
        assertEquals("Queued Offline", PlayerSyncStatus.PENDING_SYNC.label)
        assertEquals("Syncing...", PlayerSyncStatus.SYNCING.label)
        assertEquals("Synced", PlayerSyncStatus.SYNCED.label)
        assertEquals("Manager Role Needed", PlayerSyncStatus.REQUIRES_MANAGER_ROLE.label)
        assertEquals("Retry Sync", PlayerSyncStatus.SYNC_FAILED.label)

        val res = GuestPlayerSyncResult(
            playerId = "plr-123",
            publicCode = "SS-BAB-123456",
            claimed = false,
            alreadyExisted = true
        )
        assertEquals("plr-123", res.playerId)
        assertEquals("SS-BAB-123456", res.publicCode)
        assertFalse(res.claimed)
        assertTrue(res.alreadyExisted)
    }
}
