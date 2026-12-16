package com.example

import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testInningsOverCalculation() {
        val inn1 = MatchInnings(legalBalls = 86, totalRuns = 102, wickets = 3)
        assertEquals(14, inn1.oversCompleted)
        assertEquals(2, inn1.ballsInCurrentOver)
        assertEquals("14.2", inn1.oversString)

        // 102 runs in 86 balls -> (102 * 6) / 86 = 7.116 -> ~7.12
        val crr = inn1.currentRunRate
        assertEquals(7.12, crr, 0.05)
    }

    @Test
    fun testTargetChaseEquation() {
        val match = CricketMatch(
            totalOvers = 20,
            currentInningsIndex = 2,
            innings1 = MatchInnings(totalRuns = 148, wickets = 7, legalBalls = 120),
            innings2 = MatchInnings(totalRuns = 102, wickets = 3, legalBalls = 86)
        )

        // Target: 148 + 1 = 149
        assertEquals(149, match.targetScore)
        // Need: 149 - 102 = 47 runs
        assertEquals(47, match.requiredRuns)
        // Remaining balls: 120 - 86 = 34 balls
        assertEquals(34, match.remainingBalls)
        // Required Run Rate: (47 * 6) / 34 = 8.294 -> ~8.29
        assertEquals(8.29, match.requiredRunRate, 0.05)
    }

    @Test
    fun testDeliveryTotalRunsCalculation() {
        val dot = Delivery(runsOffBat = 0, extraType = ExtraType.NONE)
        assertEquals(0, dot.totalRunsThisBall)
        assertEquals("•", dot.displaySymbol)

        val four = Delivery(runsOffBat = 4, extraType = ExtraType.NONE)
        assertEquals(4, four.totalRunsThisBall)
        assertEquals("4", four.displaySymbol)

        val wide = Delivery(runsOffBat = 0, extraType = ExtraType.WIDE, extraRuns = 1)
        assertEquals(1, wide.totalRunsThisBall)
        assertEquals("1w", wide.displaySymbol)

        val wicket = Delivery(isWicket = true, runsOffBat = 0)
        assertEquals("W", wicket.displaySymbol)
    }

    @Test
    fun testBatterStrikeRateCalculation() {
        val item = BatterScorecardItem(
            playerId = "p1",
            name = "R. Sharma",
            runs = 42,
            balls = 29,
            fours = 4,
            sixes = 2
        )
        // 42 * 100 / 29 = 144.827
        assertEquals(144.8, item.strikeRate, 0.1)
    }
}
