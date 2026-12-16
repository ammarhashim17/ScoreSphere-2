package com.example

import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class MatchAnalyticsDashboardTest {

    private val players = mapOf(
        "p1" to "A. Sharma",
        "p2" to "R. Khan",
        "p3" to "V. Patel",
        "p4" to "M. Iqbal",
        "b1" to "S. Kumar",
        "b2" to "T. Boult",
        "f1" to "K. Williamson"
    )

    private val lookup: (String) -> String = { id -> players[id] ?: "" }

    private fun delivery(
        id: String,
        inningsIndex: Int = 1,
        overNumber: Int = 0,
        ballInOver: Int = 1,
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isWicket: Boolean = false,
        wicketType: WicketType? = null,
        strikerId: String = "p1",
        nonStrikerId: String = "p2",
        bowlerId: String = "b1",
        dismissedPlayerId: String? = null,
        fielderId: String? = null,
        timestamp: Long = 0L
    ) = Delivery(
        id = id,
        matchId = "m1",
        inningsIndex = inningsIndex,
        overNumber = overNumber,
        ballInOver = ballInOver,
        isLegal = extraType.isLegal,
        strikerId = strikerId,
        nonStrikerId = nonStrikerId,
        bowlerId = bowlerId,
        runsOffBat = runsOffBat,
        extraType = extraType,
        extraRuns = extraRuns,
        isWicket = isWicket,
        wicketType = wicketType,
        dismissedPlayerId = dismissedPlayerId ?: if (isWicket) strikerId else null,
        fielderId = fielderId,
        timestamp = timestamp
    )

    private fun makeOver(
        overNum0Based: Int,
        inningsIndex: Int,
        runsPerBall: List<Int>,
        wicketBallIndex: Int? = null,
        baseTimestamp: Long = 1_700_000_000_000L
    ): List<Delivery> {
        return runsPerBall.mapIndexed { idx, r ->
            delivery(
                id = "inn${inningsIndex}_o${overNum0Based}_b${idx + 1}",
                inningsIndex = inningsIndex,
                overNumber = overNum0Based,
                ballInOver = idx + 1,
                runsOffBat = r,
                isWicket = wicketBallIndex == idx,
                wicketType = if (wicketBallIndex == idx) WicketType.CAUGHT else null,
                fielderId = if (wicketBallIndex == idx) "f1" else null,
                strikerId = if (wicketBallIndex != null && idx > wicketBallIndex) "p3" else "p1",
                nonStrikerId = "p2",
                timestamp = baseTimestamp + ((overNum0Based * 6 + idx) * 60_000L)
            )
        }
    }

    @Test
    fun testPhaseBoundariesRespectFormatAndOversConfiguration() {
        val t20 = resolvePhaseBoundaries(MatchFormat.T20, 20)
        assertEquals(listOf(1..6, 7..15, 16..20), t20.map { it.startOver..it.endOver })

        val odi = resolvePhaseBoundaries(MatchFormat.ODI, 50)
        assertEquals(listOf(1..10, 11..40, 41..50), odi.map { it.startOver..it.endOver })

        val custom10 = resolvePhaseBoundaries(MatchFormat.CUSTOM, 10)
        assertEquals(listOf(1..3, 4..8, 9..10), custom10.map { it.startOver..it.endOver })

        val custom2 = resolvePhaseBoundaries(MatchFormat.CUSTOM, 2)
        assertEquals(1, custom2.size)
        assertEquals(1..2, custom2[0].startOver..custom2[0].endOver)
    }

    @Test
    fun testIncompleteFirstInningsHidesRequiredRunRateAndMarksUnstartedPhasesUnavailable() {
        // 3 overs bowled in a 20-over T20 match (1st innings live, no target yet)
        val inn1Deliveries =
            makeOver(0, 1, listOf(0, 1, 4, 0, 2, 1)) +
            makeOver(1, 1, listOf(6, 0, 1, 0, 0, 1)) +
            makeOver(2, 1, listOf(0, 4, 0, 0, 2, 0), wicketBallIndex = 4)

        val match = CricketMatch(
            id = "m_live1",
            format = MatchFormat.T20,
            totalOvers = 20,
            status = MatchStatus.LIVE,
            teamAId = "tA",
            teamBId = "tB",
            teamAName = "Titans",
            teamBName = "Royals",
            teamAShort = "TIT",
            teamBShort = "ROY",
            currentInningsIndex = 1,
            innings1 = MatchInnings(battingTeamId = "tA", bowlingTeamId = "tB", totalRuns = 22, wickets = 1, legalBalls = 18),
            innings2 = MatchInnings(battingTeamId = "tB", bowlingTeamId = "tA")
        )

        val dashboard = computeMatchAnalyticsDashboard(match, inn1Deliveries, emptyList(), lookup)

        // No target yet -> Required Run Rate MUST be hidden
        assertFalse(dashboard.hasTarget)
        assertNull(dashboard.targetScore)
        assertNull(dashboard.currentRequiredRunRate)
        assertFalse(dashboard.innings2.hasData)

        // Cumulative runs exact check: 8 + 8 + 6 = 22
        assertEquals(22, dashboard.innings1.totalRuns)
        assertEquals(3, dashboard.innings1.overPoints.size)
        assertEquals(listOf(8, 16, 22), dashboard.innings1.overPoints.map { it.cumulativeRuns })

        // Wicket timeline accurate check
        assertEquals(1, dashboard.innings1.wicketEvents.size)
        val w1 = dashboard.innings1.wicketEvents[0]
        assertEquals(1, w1.wicketNumber)
        assertEquals(22, w1.scoreAtDismissal)
        assertEquals("2.5 ov", w1.overBallLabel)
        assertEquals("A. Sharma", w1.dismissedBatterName)
        assertEquals("c K. Williamson b S. Kumar", w1.dismissalText)

        // Phase check: Powerplay started, Middle & Death NOT started -> runRate & dotBallPercent must be null
        assertTrue(dashboard.innings1.phaseStats[0].hasStarted)
        assertFalse(dashboard.innings1.phaseStats[1].hasStarted)
        assertNull(dashboard.innings1.phaseStats[1].runRate)
        assertFalse(dashboard.innings1.phaseStats[2].hasStarted)
        assertNull(dashboard.innings1.phaseStats[2].dotBallPercent)
    }

    @Test
    fun testLiveChaseTracksRequiredRunRateAndLeadChangesWithoutFakeWinProbabilities() {
        // 10-over Custom match: Inn 1 scores 80/2 in 10 overs; Inn 2 is 42/1 after 4 overs chasing 81
        val inn1 = (0 until 10).flatMap { ov ->
            makeOver(ov, 1, listOf(1, 2, 0, 4, 1, 0), wicketBallIndex = if (ov == 3 || ov == 8) 2 else null)
        }
        val inn2 =
            makeOver(0, 2, listOf(4, 1, 0, 6, 1, 0)) + // 12 vs Inn1 8 -> +4 lead
            makeOver(1, 2, listOf(0, 0, 1, 0, 1, 0)) + // cum 14 vs Inn1 16 -> -2 behind
            makeOver(2, 2, listOf(4, 4, 1, 0, 2, 1)) + // cum 26 vs Inn1 24 -> +2 lead
            makeOver(3, 2, listOf(6, 4, 0, 4, 2, 0), wicketBallIndex = 2) // cum 42 vs Inn1 32 -> +10 lead

        val match = CricketMatch(
            id = "m_chase",
            format = MatchFormat.CUSTOM,
            totalOvers = 10,
            status = MatchStatus.LIVE,
            teamAId = "tA",
            teamBId = "tB",
            teamAName = "Alpha",
            teamBName = "Bravo",
            teamAShort = "ALP",
            teamBShort = "BRV",
            currentInningsIndex = 2,
            innings1 = MatchInnings(battingTeamId = "tA", bowlingTeamId = "tB", totalRuns = 80, wickets = 2, legalBalls = 60, isCompleted = true),
            innings2 = MatchInnings(battingTeamId = "tB", bowlingTeamId = "tA", totalRuns = 42, wickets = 1, legalBalls = 24, isCompleted = false)
        )

        val dashboard = computeMatchAnalyticsDashboard(match, inn1, inn2, lookup)

        assertTrue(dashboard.hasTarget)
        assertEquals(81, dashboard.targetScore)
        // Remaining runs = 81 - 42 = 39 in 36 balls => RRR = 39 * 6 / 36 = 6.50
        assertEquals(6.50, dashboard.currentRequiredRunRate!!, 0.01)

        // Lead changes across overs 1..4: +4, -2, +2, +10
        assertEquals(4, dashboard.momentumOvers[0].chaseLeadRuns)
        assertEquals(-2, dashboard.momentumOvers[1].chaseLeadRuns)
        assertEquals(2, dashboard.momentumOvers[2].chaseLeadRuns)
        assertEquals(10, dashboard.momentumOvers[3].chaseLeadRuns)
        // Overs 5..10 not bowled in Inn2 -> chaseLeadRuns must be null (never estimated)
        for (i in 4 until 10) {
            assertNull(dashboard.momentumOvers[i].chaseLeadRuns)
            assertNull(dashboard.momentumOvers[i].inn2RunsInOver)
        }
    }

    @Test
    fun testScoringDistributionSeparatesBatRunsAndAllExtrasWithoutDoubleCounting() {
        val deliveries = listOf(
            delivery("d1", runsOffBat = 0), // dot
            delivery("d2", runsOffBat = 1), // single
            delivery("d3", runsOffBat = 2), // two
            delivery("d4", runsOffBat = 3), // three
            delivery("d5", runsOffBat = 4), // four
            delivery("d6", runsOffBat = 6), // six
            // LiveScoringConsole passes BYE / LEG_BYE / WIDE with runsOffBat = 1, extraRuns = 0 or 1
            delivery("d7", runsOffBat = 1, extraType = ExtraType.WIDE, extraRuns = 1), // 2 wide extras
            delivery("d8", runsOffBat = 4, extraType = ExtraType.NO_BALL, extraRuns = 1), // 4 bat runs + 1 nb extra
            delivery("d9", runsOffBat = 1, extraType = ExtraType.BYE, extraRuns = 0), // 1 bye extra
            delivery("d10", runsOffBat = 0, extraType = ExtraType.LEG_BYE, extraRuns = 2), // 2 leg bye extras
            delivery("d11", runsOffBat = 0, extraType = ExtraType.PENALTY_FIELDING, extraRuns = 5) // 5 penalty extras
        )

        val dist = computeScoringDistribution(deliveries)
        val expectedTotalRuns = deliveries.sumOf { it.totalRunsThisBall } // 0+1+2+3+4+6 + 2 + 5 + 1 + 2 + 5 = 31

        assertEquals(expectedTotalRuns, dist.totalRuns)
        assertEquals(1, dist.dotBallsCount)
        assertEquals(1, dist.singlesCount)
        assertEquals(1, dist.twosCount)
        assertEquals(1, dist.threesCount)
        assertEquals(2, dist.foursCount) // d5 + d8 (no-ball four)
        assertEquals(1, dist.sixesCount)
        assertEquals(20, dist.batRuns) // 1 + 2 + 3 + 8 + 6
        assertEquals(11, dist.extrasRuns) // 2(wd) + 1(nb) + 1(b) + 2(lb) + 5(pen)
        assertEquals(dist.totalRuns, dist.batRuns + dist.extrasRuns)
        assertEquals(2, dist.widesRuns)
        assertEquals(1, dist.noBallsRuns)
        assertEquals(1, dist.byesRuns)
        assertEquals(2, dist.legByesRuns)
        assertEquals(5, dist.penaltyRuns)
    }

    @Test
    fun testPartnershipsWithZeroWicketsAndMilestonesAndDurationHandling() {
        // 12 deliveries all scored at same timestamp (duration unavailable -> null), reaching 52 runs with 0 wickets
        val deliveries = (0 until 12).map { i ->
            delivery(
                id = "d$i",
                overNumber = i / 6,
                ballInOver = (i % 6) + 1,
                runsOffBat = if (i % 2 == 0) 4 else 4 + (if (i == 11) 4 else 0), // 11*4 + 8 = 52
                strikerId = if (i % 2 == 0) "p1" else "p2",
                nonStrikerId = if (i % 2 == 0) "p2" else "p1",
                timestamp = 1_700_000_000_000L // identical timestamp
            )
        }

        val partnerships = computePartnershipsAnalytics(deliveries, isInningsCompleted = false, playerNameLookup = lookup)
        assertEquals(1, partnerships.size)
        val p = partnerships[0]
        assertEquals(1, p.partnershipNumber)
        assertEquals("A. Sharma", p.batterAName)
        assertEquals("R. Khan", p.batterBName)
        assertEquals(52, p.runs)
        assertEquals(12, p.balls)
        assertEquals("50+ Stand", p.milestoneLabel)
        assertTrue(p.isUnbroken)
        assertNull(p.durationMinutes) // identical timestamps -> unavailable, NOT 0m

        // With distinct realistic timestamps spanning 14 minutes -> durationMinutes == 14
        val timedDeliveries = deliveries.mapIndexed { idx, d ->
            d.copy(timestamp = 1_700_000_000_000L + (idx * 76_364L)) // 11 * 76364ms ~= 14.0 min
        }
        val timedPartnerships = computePartnershipsAnalytics(timedDeliveries, isInningsCompleted = true, playerNameLookup = lookup)
        assertEquals(14, timedPartnerships[0].durationMinutes)
        assertTrue(timedPartnerships[0].isUnbroken)

        // Partnership ending on a wicket is not unbroken
        val wicketEnding = timedDeliveries.dropLast(1) + timedDeliveries.last().copy(isWicket = true, wicketType = WicketType.BOWLED)
        val brokenPartnerships = computePartnershipsAnalytics(wicketEnding, isInningsCompleted = true, playerNameLookup = lookup)
        assertFalse(brokenPartnerships[0].isUnbroken)
    }

    @Test
    fun testEmptyMatchProducesCleanEmptyState() {
        val emptyMatch = CricketMatch(
            id = "m_empty",
            format = MatchFormat.T20,
            totalOvers = 20,
            status = MatchStatus.UPCOMING,
            teamAId = "tA",
            teamBId = "tB",
            teamAName = "Team A",
            teamBName = "Team B"
        )

        val dashboard = computeMatchAnalyticsDashboard(emptyMatch, emptyList(), emptyList(), lookup)
        assertFalse(dashboard.hasAnyDeliveries)
        assertFalse(dashboard.hasTarget)
        assertNull(dashboard.targetScore)
        assertNull(dashboard.currentRequiredRunRate)
        assertTrue(dashboard.momentumOvers.isEmpty())
        assertTrue(dashboard.innings1.wicketEvents.isEmpty())
        assertTrue(dashboard.innings1.partnerships.isEmpty())
        assertFalse(dashboard.innings1.distribution.hasData)
    }
}
