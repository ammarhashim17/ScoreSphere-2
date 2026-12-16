package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CricketLocalStorage
import com.example.data.CricketRepository
import com.example.model.ExtraType
import com.example.model.TossDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScoreSpherePersistenceAndScoringTest {

    @Test
    fun testInitialBowlingFiguresAre0000AndMaidenIncrementsOn6Dots() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)

        val match = repo.quickStartMatch(
            teamAName = "Talagang",
            teamBName = "Chakwal",
            overs = 2,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Ali",
            nonStrikerName = "Ahmed",
            bowlerName = "Usman"
        )

        val bowler = repo.getPlayersForTeam(match.team2.id).first { it.name == "Usman" }

        // Before any delivery is bowled
        var bowlingScorecard = repo.getBowlingScorecard(match.id, 1)
        val initialFigures = bowlingScorecard.firstOrNull { it.playerId == bowler.id }
        assertNotNull(initialFigures)
        assertEquals(0, initialFigures!!.maidens)
        assertEquals(0, initialFigures.legalBallsBowled)
        assertEquals(0, initialFigures.runsConceded)
        assertEquals(0, initialFigures.wickets)
        assertEquals("0.0-0-0-0", "${initialFigures.oversString}-${initialFigures.maidens}-${initialFigures.runsConceded}-${initialFigures.wickets}")

        // Bowl 6 dot balls (1 complete maiden over)
        for (i in 1..6) {
            repo.recordDelivery(
                matchId = match.id,
                runsOffBat = 0,
                extraType = ExtraType.NONE,
                extraRuns = 0,
                isWicket = false
            )
        }

        val deliveries = repo.getDeliveriesForMatch(match.id, 1)
        assertEquals(6, deliveries.size)

        bowlingScorecard = repo.getBowlingScorecard(match.id, 1)
        val afterOverFigures = bowlingScorecard.first { it.playerId == bowler.id }
        assertEquals(1, afterOverFigures.maidens)
        assertEquals(6, afterOverFigures.legalBallsBowled)
        assertEquals(0, afterOverFigures.runsConceded)
        assertEquals("1.0-1-0-0", "${afterOverFigures.oversString}-${afterOverFigures.maidens}-${afterOverFigures.runsConceded}-${afterOverFigures.wickets}")
    }

    @Test
    fun testDurableLocalStorageSavesAndRestoresMatchStateExactly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = CricketLocalStorage(context)

        val repo = CricketRepository(context)
        val match = repo.quickStartMatch(
            teamAName = "Rawalpindi",
            teamBName = "Islamabad",
            overs = 5,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Babar",
            nonStrikerName = "Rizwan",
            bowlerName = "Shaheen"
        )

        // Record a 4 and a wide
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.WIDE, extraRuns = 1, isWicket = false)

        // Read directly from storage file
        val savedData = storage.loadAll()
        assertNotNull(savedData)
        val savedMatch = savedData!!.matches.find { it.id == match.id }
        assertNotNull(savedMatch)
        assertEquals(5, savedMatch!!.innings1.totalRuns) // 4 + 1
        assertEquals(1, savedMatch.innings1.legalBalls) // 1 legal ball

        // Reload repo with saved data
        val restoredRepo = CricketRepository(context)
        val restoredMatch = restoredRepo.getMatch(match.id)
        assertNotNull(restoredMatch)
        assertEquals(5, restoredMatch!!.innings1.totalRuns)
        assertEquals(1, restoredMatch.innings1.legalBalls)
        val restoredDeliveries = restoredRepo.getDeliveriesForMatch(match.id, 1)
        assertEquals(2, restoredDeliveries.size)
        assertEquals(4, restoredDeliveries[0].runsOffBat)
        assertEquals(ExtraType.WIDE, restoredDeliveries[1].extraType)
    }

    @Test
    fun testUndoLastDeliveryUpdatesScoreAndHistoryConsistently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)
        val match = repo.quickStartMatch(
            teamAName = "Lahore",
            teamBName = "Karachi",
            overs = 2,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Fakhar",
            nonStrikerName = "Saim",
            bowlerName = "Amir"
        )

        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        var m = repo.getMatch(match.id)!!
        assertEquals(6, m.innings1.totalRuns)
        assertEquals(1, m.innings1.legalBalls)

        // Undo
        repo.undoLastDelivery(match.id)
        m = repo.getMatch(match.id)!!
        assertEquals(0, m.innings1.totalRuns)
        assertEquals(0, m.innings1.legalBalls)
        assertEquals(0, repo.getDeliveriesForMatch(match.id, 1).size)
    }

    @Test
    fun testNewUserStartsEmptyWithoutSampleMatches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storageFile = java.io.File(context.filesDir, "scoresphere_match_records.json")
        if (storageFile.exists()) {
            storageFile.delete()
        }

        val repo = CricketRepository(context)
        assertEquals(0, repo.matches.value.size)
        assertEquals(0, repo.teams.value.size)
        assertEquals(0, repo.tournaments.value.size)
    }

    @Test
    fun testMatchDateIsAutomaticallyRecordedAndPreserved() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)
        val match = repo.quickStartMatch(
            teamAName = "Peshawar",
            teamBName = "Quetta",
            overs = 3,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Haris",
            nonStrikerName = "Ayub",
            bowlerName = "Naseem"
        )

        val expectedDate = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        assertEquals(expectedDate, match.date)
        assertEquals(expectedDate, match.displayDate)

        // Verify restoration preserves original date
        val restoredRepo = CricketRepository(context)
        val restored = restoredRepo.getMatch(match.id)
        assertNotNull(restored)
        assertEquals(expectedDate, restored!!.date)
        assertEquals(expectedDate, restored.displayDate)
    }

    @Test
    fun testLegacyDateFallbackToDateUnavailable() {
        val blankDateMatch = com.example.model.CricketMatch(date = "")
        assertEquals("Date unavailable", blankDateMatch.displayDate)

        val todayMatch = com.example.model.CricketMatch(date = "Today")
        assertEquals("Date unavailable", todayMatch.displayDate)

        val yesterdayMatch = com.example.model.CricketMatch(date = "Yesterday")
        assertEquals("Date unavailable", yesterdayMatch.displayDate)

        val validMatch = com.example.model.CricketMatch(date = "27 Oct 2026")
        assertEquals("27 Oct 2026", validMatch.displayDate)
    }

    @Test
    fun testMatchMilestonesCalculatesPartnershipTopScorerAndTopBowler() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CricketRepository(context)
        val match = repo.quickStartMatch(
            teamAName = "Multan",
            teamBName = "Sialkot",
            overs = 2,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Shan",
            nonStrikerName = "Sohaib",
            bowlerName = "Shoaib"
        )

        val batter1 = repo.getPlayersForTeam(match.team1.id).first { it.name == "Shan" }
        val batter2 = repo.getPlayersForTeam(match.team1.id).first { it.name == "Sohaib" }
        val incomingBatter = repo.addPlayer(match.team1.id, "Iftikhar", com.example.model.PlayerRole.BATTER)
        val bowler = repo.getPlayersForTeam(match.team2.id).first { it.name == "Shoaib" }

        // Ball 1: Shan hits 4
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        // Ball 2: Shan hits 6
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        // Ball 3: Shan takes single (strike rotates)
        repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        // Ball 4: Sohaib out caught
        repo.recordDelivery(
            match.id,
            runsOffBat = 0,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = true,
            wicketType = com.example.model.WicketType.CAUGHT,
            dismissedPlayerId = batter2.id,
            nextBatterId = incomingBatter.id
        )

        // Ball 5: Shan hits 2
        repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)

        val milestones = repo.getMatchMilestones(match.id)
        assertNotNull(milestones)
        assertEquals(true, milestones.hasMilestones)

        // Top Scorer: Shan (4 + 6 + 1 = 11 runs, strike rotated to Sohaib on single)
        assertNotNull(milestones.topScorer)
        assertEquals("Shan", milestones.topScorer!!.name)
        assertEquals(11, milestones.topScorer!!.runs)

        // Top Bowler: Shoaib (1 wicket)
        assertNotNull(milestones.highestWicketTaker)
        assertEquals("Shoaib", milestones.highestWicketTaker!!.name)
        assertEquals(1, milestones.highestWicketTaker!!.wicketsTaken)

        // Boundaries: 1x4 and 1x6
        assertEquals(1, milestones.totalBoundaries)
        assertEquals(1, milestones.totalSixes)

        // Highest Partnership: 1st wicket partnership of 11 runs (4 + 6 + 1)
        assertNotNull(milestones.highestPartnership)
        assertEquals(11, milestones.highestPartnership!!.runs)
        assertEquals(4, milestones.highestPartnership!!.balls)

        // Current Partnership: 2 runs
        assertNotNull(milestones.currentPartnership)
        assertEquals(2, milestones.currentPartnership!!.runs)
    }
}
