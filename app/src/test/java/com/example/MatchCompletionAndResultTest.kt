package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CricketRepository
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.PlayerRole
import com.example.model.TossDecision
import com.example.model.WicketType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchCompletionAndResultTest {

    private lateinit var context: Context
    private lateinit var repo: CricketRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val storageFile = File(context.filesDir, "scoresphere_match_records.json")
        if (storageFile.exists()) {
            storageFile.delete()
        }
        repo = CricketRepository(context)
    }

    private fun startSecondInningsForMatch(matchId: String) {
        val m = repo.getMatch(matchId)!!
        val batTeamId = m.innings2.battingTeamId
        val bowlTeamId = m.innings2.bowlingTeamId
        val s1 = repo.getOrCreatePlayer(batTeamId, "Chase Striker", PlayerRole.BATTER)
        val s2 = repo.getOrCreatePlayer(batTeamId, "Chase NonStriker", PlayerRole.BATTER)
        val b1 = repo.getOrCreatePlayer(bowlTeamId, "Defend Bowler", PlayerRole.BOWLER)
        repo.startSecondInnings(matchId, s1.id, s2.id, b1.id)
    }

    @Test
    fun firstInningsEndsAtSelectedOversLimitAndIgnoresExtraBalls() {
        val match = repo.quickStartMatch(
            teamAName = "Lions",
            teamBName = "Tigers",
            overs = 2,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Opener One",
            nonStrikerName = "Opener Two",
            bowlerName = "Bowler One"
        )

        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        var mid = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.LIVE, mid.status)
        assertEquals(1, mid.currentInningsIndex)
        assertTrue(mid.innings1.mustChangeBowler)

        val secondBowler = repo.getOrCreatePlayer(match.teamBId, "Bowler Two", PlayerRole.BOWLER)
        repo.changeBowler(match.id, secondBowler.id)

        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }

        val afterInn1 = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.INNINGS_BREAK, afterInn1.status)
        assertTrue(afterInn1.innings1.isCompleted)
        assertEquals(12, afterInn1.innings1.legalBalls)
        assertEquals(18, afterInn1.innings1.totalRuns)
        assertEquals(2, afterInn1.currentInningsIndex)
        assertEquals("2 overs", afterInn1.innings1.oversDisplayLabel)

        // Attempt extra delivery during INNINGS_BREAK - must be ignored safely
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        val afterBlockedTap = repo.getMatch(match.id)!!
        assertEquals(18, afterBlockedTap.innings1.totalRuns)
        assertEquals(12, afterBlockedTap.innings1.legalBalls)
        assertEquals(0, afterBlockedTap.innings2.legalBalls)
    }

    @Test
    fun firstInningsEndsWhenAllTenWicketsFall() {
        val match = repo.quickStartMatch(
            teamAName = "Falcons",
            teamBName = "Hawks",
            overs = 5,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "Bat 1",
            nonStrikerName = "Bat 2",
            bowlerName = "Pace 1"
        )
        val batSquadIds = (3..11).map { idx ->
            repo.addPlayer(match.teamAId, "Bat $idx", PlayerRole.BATTER).id
        }
        val bowler2 = repo.addPlayer(match.teamBId, "Pace 2", PlayerRole.BOWLER)
        val initialPlayerCount = repo.getPlayersForTeam(match.teamAId).size

        for (wicketIdx in 1..10) {
            val current = repo.getMatch(match.id)!!
            if (current.innings1.mustChangeBowler) {
                repo.changeBowler(match.id, if (current.innings1.currentBowlerId == bowler2.id) match.innings1.currentBowlerId else bowler2.id)
            }
            val refreshed = repo.getMatch(match.id)!!
            val nextBatterId = if (wicketIdx < 10) batSquadIds[wicketIdx - 1] else null
            repo.recordDelivery(
                matchId = match.id,
                runsOffBat = 0,
                extraType = ExtraType.NONE,
                extraRuns = 0,
                isWicket = true,
                wicketType = WicketType.BOWLED,
                dismissedPlayerId = refreshed.innings1.strikerId,
                nextBatterId = nextBatterId
            )
        }

        val afterAllOut = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.INNINGS_BREAK, afterAllOut.status)
        assertTrue(afterAllOut.innings1.isCompleted)
        assertEquals(10, afterAllOut.innings1.wickets)
        assertEquals(2, afterAllOut.currentInningsIndex)
        assertEquals(initialPlayerCount, repo.getPlayersForTeam(match.teamAId).size)
    }

    @Test
    fun secondInningsEndsImmediatelyWhenTargetReachedAndChasingTeamWinsByWickets() {
        val match = repo.quickStartMatch(
            teamAName = "Strikers",
            teamBName = "Royals",
            overs = 2,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "A1",
            nonStrikerName = "A2",
            bowlerName = "B1"
        )
        // Team A scores 10 runs across 2 overs
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        val b2 = repo.addPlayer(match.teamBId, "B2", PlayerRole.BOWLER)
        repo.changeBowler(match.id, b2.id)
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repeat(5) {
            repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }

        startSecondInningsForMatch(match.id)
        val chasedPre = repo.getMatch(match.id)!!
        assertEquals(11, chasedPre.targetScore)

        // Lose 1 wicket first, then hit 6 + 6 to reach 12 in 3 legal balls
        val nextBat = repo.addPlayer(match.teamBId, "Royals No3", PlayerRole.BATTER)
        repo.recordDelivery(
            matchId = match.id,
            runsOffBat = 0,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = true,
            wicketType = WicketType.CAUGHT,
            dismissedPlayerId = chasedPre.innings2.strikerId,
            nextBatterId = nextBat.id
        )
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)

        val completed = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, completed.status)
        assertTrue(completed.innings2.isCompleted)
        assertEquals(match.teamBId, completed.winnerTeamId)
        assertEquals(12, completed.innings2.totalRuns)
        assertEquals(3, completed.innings2.legalBalls)

        val summary = completed.computeMatchResultSummary()
        assertFalse(summary.isTied)
        assertEquals("ROYALS WINS", summary.headline)
        assertEquals("Won by 9 wickets", summary.marginText)
        assertEquals("Royals won by 9 wickets (9 balls left)", summary.fullDescription)

        // Post-completion delivery must be rejected
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        assertEquals(12, repo.getMatch(match.id)!!.innings2.totalRuns)
    }

    @Test
    fun secondInningsEndsAtOversLimitWhenTargetNotReachedAndDefendingTeamWinsByRuns() {
        val match = repo.quickStartMatch(
            teamAName = "Alpha",
            teamBName = "Beta",
            overs = 1,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "A1",
            nonStrikerName = "A2",
            bowlerName = "B1"
        )
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        startSecondInningsForMatch(match.id)

        // Beta scores 6 runs in 1 over (defeated by 18 runs)
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }

        val completed = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, completed.status)
        assertEquals(match.teamAId, completed.winnerTeamId)

        val summary = completed.computeMatchResultSummary()
        assertFalse(summary.isTied)
        assertEquals("ALPHA WINS", summary.headline)
        assertEquals("Won by 18 runs", summary.marginText)
        assertEquals("Alpha won by 18 runs", completed.winDescription)
    }

    @Test
    fun secondInningsEndsWhenTenWicketsFallAndDefendingTeamWins() {
        val match = repo.quickStartMatch(
            teamAName = "Spartans",
            teamBName = "Titans",
            overs = 3,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "S1",
            nonStrikerName = "S2",
            bowlerName = "T1"
        )
        // Spartans score 12 in 1st over, rest dots across 3 overs
        repeat(2) {
            repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        repeat(4) {
            repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        val t2 = repo.addPlayer(match.teamBId, "T2", PlayerRole.BOWLER)
        repo.changeBowler(match.id, t2.id)
        repeat(6) { repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false) }
        repo.changeBowler(match.id, match.innings1.currentBowlerId)
        repeat(6) { repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false) }

        startSecondInningsForMatch(match.id)
        val chaseBatters = (3..11).map { repo.addPlayer(match.teamBId, "Titan Bat $it", PlayerRole.BATTER).id }
        val defBowler2 = repo.addPlayer(match.teamAId, "Defend Pace 2", PlayerRole.BOWLER)

        // Take 10 wickets while conceding only 5 runs (target 13)
        for (w in 1..10) {
            val cur = repo.getMatch(match.id)!!
            if (cur.innings2.mustChangeBowler) {
                repo.changeBowler(match.id, if (cur.innings2.currentBowlerId == defBowler2.id) match.innings2.currentBowlerId else defBowler2.id)
            }
            if (w == 1) {
                repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
                repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
            }
            val ref = repo.getMatch(match.id)!!
            val nextId = if (w < 10) chaseBatters[w - 1] else null
            repo.recordDelivery(
                matchId = match.id,
                runsOffBat = 0,
                extraType = ExtraType.NONE,
                extraRuns = 0,
                isWicket = true,
                wicketType = WicketType.BOWLED,
                dismissedPlayerId = ref.innings2.strikerId,
                nextBatterId = nextId
            )
        }

        val completed = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, completed.status)
        assertTrue(completed.innings2.isCompleted)
        assertEquals(10, completed.innings2.wickets)
        assertEquals(5, completed.innings2.totalRuns)
        assertEquals(match.teamAId, completed.winnerTeamId)
        assertEquals("Spartans won by 7 runs", completed.winDescription)
    }

    @Test
    fun matchEndsInTieWithNoWinnerAndTieSummary() {
        val match = repo.quickStartMatch(
            teamAName = "Kings",
            teamBName = "Knights",
            overs = 1,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "K1",
            nonStrikerName = "K2",
            bowlerName = "N1"
        )
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        startSecondInningsForMatch(match.id)
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }

        val completed = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, completed.status)
        assertNull(completed.winnerTeamId)
        assertEquals(12, completed.innings1.totalRuns)
        assertEquals(12, completed.innings2.totalRuns)

        val summary = completed.computeMatchResultSummary()
        assertTrue(summary.isTied)
        assertNull(summary.winnerTeamId)
        assertNull(summary.winnerTeamName)
        assertEquals("MATCH TIED", summary.headline)
        assertEquals("Both teams scored the same number of runs.", summary.marginText)
        assertEquals("Match Tied", completed.resultText)
        assertEquals("Match Tied", completed.winDescription)
    }

    @Test
    fun customOversLimitsRespectedWithoutHardcoded20Overs() {
        for (customOvers in listOf(1, 5, 15)) {
            val match = repo.quickStartMatch(
                teamAName = "TeamA-$customOvers",
                teamBName = "TeamB-$customOvers",
                overs = customOvers,
                tossWinnerTeamIndex = 1,
                tossDecision = TossDecision.BAT,
                strikerName = "S1",
                nonStrikerName = "S2",
                bowlerName = "B1"
            )
            val b2 = repo.addPlayer(match.teamBId, "B2-$customOvers", PlayerRole.BOWLER)
            val totalLegal = customOvers * 6
            for (ball in 1 until totalLegal) {
                val cur = repo.getMatch(match.id)!!
                if (cur.innings1.mustChangeBowler) {
                    val alt = if (cur.innings1.currentBowlerId == b2.id) match.innings1.currentBowlerId else b2.id
                    repo.changeBowler(match.id, alt)
                }
                repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
                assertEquals("Should stay LIVE before ball $totalLegal for $customOvers overs", MatchStatus.LIVE, repo.getMatch(match.id)!!.status)
            }
            repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
            val done = repo.getMatch(match.id)!!
            assertEquals("Should enter INNINGS_BREAK at exact $totalLegal balls", MatchStatus.INNINGS_BREAK, done.status)
            assertEquals(totalLegal, done.innings1.legalBalls)
        }
    }

    @Test
    fun widesAndNoBallsDoNotIncrementLegalBallsOrEndInningsPrematurely() {
        val match = repo.quickStartMatch(
            teamAName = "Blaze",
            teamBName = "Storm",
            overs = 1,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "B1",
            nonStrikerName = "B2",
            bowlerName = "S1"
        )

        // 3 wides + 2 no balls + 5 legal balls = 10 deliveries, only 5 legal balls
        repeat(3) {
            repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.WIDE, extraRuns = 1, isWicket = false)
        }
        repeat(2) {
            repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NO_BALL, extraRuns = 1, isWicket = false)
        }
        repeat(5) {
            repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }

        var state = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.LIVE, state.status)
        assertEquals(5, state.innings1.legalBalls)
        assertEquals(5, state.innings1.totalRuns)

        // 6th legal ball finishes the 1-over innings
        repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        state = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.INNINGS_BREAK, state.status)
        assertEquals(6, state.innings1.legalBalls)
        assertEquals(6, state.innings1.totalRuns)

        // Innings 2: target is 7. Score 6 off 1 ball, then win immediately via a Wide!
        startSecondInningsForMatch(match.id)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.WIDE, extraRuns = 1, isWicket = false)

        val finished = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, finished.status)
        assertEquals(match.teamBId, finished.winnerTeamId)
        assertEquals(7, finished.innings2.totalRuns)
        assertEquals(1, finished.innings2.legalBalls)
    }

    @Test
    fun undoFinalBallOfFirstAndSecondInningsReopensPlayAndClearsResult() {
        val match = repo.quickStartMatch(
            teamAName = "Comets",
            teamBName = "Meteors",
            overs = 1,
            tossWinnerTeamIndex = 1,
            tossDecision = TossDecision.BAT,
            strikerName = "C1",
            nonStrikerName = "C2",
            bowlerName = "M1"
        )

        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        assertEquals(MatchStatus.INNINGS_BREAK, repo.getMatch(match.id)!!.status)
        assertEquals(2, repo.getMatch(match.id)!!.currentInningsIndex)

        // Undo final ball of Innings 1
        repo.undoLastDelivery(match.id)
        val reopenedInn1 = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.LIVE, reopenedInn1.status)
        assertEquals(1, reopenedInn1.currentInningsIndex)
        assertFalse(reopenedInn1.innings1.isCompleted)
        assertEquals(5, reopenedInn1.innings1.legalBalls)
        assertEquals(10, reopenedInn1.innings1.totalRuns)
        assertFalse(reopenedInn1.innings1.mustChangeBowler)

        // Re-bowl final ball of Innings 1 -> returns cleanly to INNINGS_BREAK
        repo.recordDelivery(match.id, runsOffBat = 0, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        assertEquals(MatchStatus.INNINGS_BREAK, repo.getMatch(match.id)!!.status)

        // Complete Innings 2 with chase win, then undo winning ball
        startSecondInningsForMatch(match.id)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        val wonMatch = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, wonMatch.status)
        assertNotNull(wonMatch.winnerTeamId)
        assertTrue(wonMatch.winDescription.isNotBlank())

        // Undo winning ball
        repo.undoLastDelivery(match.id)
        val reopenedInn2 = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.LIVE, reopenedInn2.status)
        assertEquals(2, reopenedInn2.currentInningsIndex)
        assertFalse(reopenedInn2.innings2.isCompleted)
        assertNull(reopenedInn2.winnerTeamId)
        assertEquals("", reopenedInn2.winDescription)
        assertEquals(6, reopenedInn2.innings2.totalRuns)
        assertEquals(1, reopenedInn2.innings2.legalBalls)

        // Re-score 4 (total 10, defending win on remaining balls dots)
        repo.recordDelivery(match.id, runsOffBat = 4, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        assertEquals(MatchStatus.LIVE, repo.getMatch(match.id)!!.status)
    }

    @Test
    fun teamBBattingFirstResolvesNamesAndWinnerAccurately() {
        // Team B wins toss and elects to BAT
        val match = repo.quickStartMatch(
            teamAName = "Team Alpha",
            teamBName = "Team Bravo",
            overs = 1,
            tossWinnerTeamIndex = 2,
            tossDecision = TossDecision.BAT,
            strikerName = "Bravo 1",
            nonStrikerName = "Bravo 2",
            bowlerName = "Alpha Bowler"
        )
        assertEquals(match.teamBId, match.innings1.battingTeamId)
        assertEquals("Team Bravo", match.battingTeamName)
        assertEquals("Team Alpha", match.bowlingTeamName)

        // Bravo scores 12 in 1 over
        repeat(6) {
            repo.recordDelivery(match.id, runsOffBat = 2, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        }
        val atBreak = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.INNINGS_BREAK, atBreak.status)
        assertEquals(match.teamAId, atBreak.innings2.battingTeamId)
        assertEquals("Team Alpha", atBreak.battingTeamName)
        assertEquals("Team Bravo", atBreak.bowlingTeamName)

        // Alpha chases 13 in 3 balls
        startSecondInningsForMatch(match.id)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 6, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)
        repo.recordDelivery(match.id, runsOffBat = 1, extraType = ExtraType.NONE, extraRuns = 0, isWicket = false)

        val finished = repo.getMatch(match.id)!!
        assertEquals(MatchStatus.COMPLETED, finished.status)
        assertEquals(match.teamAId, finished.winnerTeamId)

        val summary = finished.computeMatchResultSummary()
        assertEquals("Team Bravo", summary.firstInningsTeamName)
        assertEquals("Team Alpha", summary.secondInningsTeamName)
        assertEquals("TEAM ALPHA WINS", summary.headline)
        assertEquals("Team Alpha won by 10 wickets (3 balls left)", summary.fullDescription)
    }
}
