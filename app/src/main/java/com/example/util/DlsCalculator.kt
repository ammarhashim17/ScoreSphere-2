package com.example.util

import com.example.model.MatchFormat
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt

data class DlsResult(
    val revisedTarget: Int,
    val parScore: Int,
    val team1ResourcePercentage: Double,
    val team2ResourcePercentage: Double,
    val requiredRunRate: Double,
    val summary: String
)

object DlsCalculator {

    // Standard DLS resource constants (Standard Edition approximation of ICC tables)
    // R0(w) for wickets lost 0 to 9
    private val R0 = doubleArrayOf(100.0, 93.4, 85.1, 74.9, 62.7, 49.0, 34.9, 22.0, 11.9, 4.7)
    private const val B_FACTOR_50 = 0.035
    private const val B_FACTOR_20 = 0.082

    /**
     * Resource percentage remaining for given overs and wickets lost
     */
    fun getResourcePercentage(oversRemaining: Double, wicketsLost: Int, format: MatchFormat = MatchFormat.T20): Double {
        val w = wicketsLost.coerceIn(0, 9)
        val b = if (format == MatchFormat.ODI) B_FACTOR_50 else B_FACTOR_20
        val maxOvers = if (format == MatchFormat.ODI) 50.0 else 20.0
        val u = oversRemaining.coerceIn(0.0, maxOvers)
        
        val resource = R0[w] * (1.0 - exp(-b * u))
        return resource.coerceIn(0.0, 100.0)
    }

    /**
     * Calculates revised target for Team 2 when overs are reduced
     *
     * @param originalOvers Total match overs scheduled (e.g. 20)
     * @param revisedTeam2Overs Reduced overs allotted to Team 2 (e.g. 15)
     * @param team1TotalRuns Total runs scored by Team 1
     * @param team1OversPlayed Actual overs played by Team 1 (usually originalOvers)
     * @param wicketsLostTeam1 Wickets lost by Team 1 if interrupted during innings 1
     * @param format Match format (T20, ODI, CUSTOM)
     */
    fun calculateRevisedTarget(
        originalOvers: Int,
        revisedTeam2Overs: Int,
        team1TotalRuns: Int,
        team1OversPlayed: Int = originalOvers,
        wicketsLostTeam1: Int = 0,
        format: MatchFormat = MatchFormat.T20
    ): DlsResult {
        val totalMatchOvers = originalOvers.coerceAtLeast(5)
        val t2Overs = revisedTeam2Overs.coerceIn(5, totalMatchOvers)

        // Resource for Team 1
        val r1 = if (team1OversPlayed < totalMatchOvers) {
            val lostResource = getResourcePercentage(
                (totalMatchOvers - team1OversPlayed).toDouble(),
                wicketsLostTeam1,
                format
            )
            (100.0 - lostResource).coerceAtLeast(10.0)
        } else {
            100.0
        }

        // Resource for Team 2 (starts with 0 wickets lost and t2Overs available)
        val r2 = (getResourcePercentage(t2Overs.toDouble(), 0, format) /
                getResourcePercentage(totalMatchOvers.toDouble(), 0, format) * 100.0).coerceIn(10.0, 100.0)

        val revisedTarget: Int
        val explanation: String

        if (r2 < r1) {
            // Team 2 has fewer resources available -> Target is scaled down
            val scaledRuns = team1TotalRuns.toDouble() * (r2 / r1)
            revisedTarget = floor(scaledRuns).toInt() + 1
            explanation = "Team 2 target revised to $revisedTarget runs in $t2Overs.0 overs (R1: ${String.format("%.1f", r1)}%, R2: ${String.format("%.1f", r2)}%)."
        } else {
            // Team 2 has equal or more resources
            val g50 = if (format == MatchFormat.ODI) 245.0 else 160.0
            val extraRuns = ((r2 - r1) / 100.0) * g50
            revisedTarget = (team1TotalRuns + extraRuns).roundToInt() + 1
            explanation = "Team 2 target increased to $revisedTarget runs in $t2Overs.0 overs."
        }

        val parScore = (revisedTarget - 1).coerceAtLeast(0)
        val rrr = if (t2Overs > 0) (revisedTarget.toDouble() / t2Overs.toDouble()) else 0.0

        return DlsResult(
            revisedTarget = revisedTarget.coerceAtLeast(1),
            parScore = parScore,
            team1ResourcePercentage = r1,
            team2ResourcePercentage = r2,
            requiredRunRate = rrr,
            summary = explanation
        )
    }
}
