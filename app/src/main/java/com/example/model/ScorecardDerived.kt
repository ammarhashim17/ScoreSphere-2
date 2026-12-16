package com.example.model

data class BatterScorecardItem(
    val playerId: String = "",
    val name: String = "",
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val isNotOut: Boolean = true,
    val dismissalText: String = "not out",
    val isStriker: Boolean = false,
    val isNonStriker: Boolean = false,
    val dismissal: String = "not out"
) {
    val displayDismissal: String
        get() = if (isNotOut) "not out" else if (dismissal.isNotBlank() && dismissal != "not out") dismissal else dismissalText

    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs.toDouble() * 100.0) / balls.toDouble()
}

data class BowlerScorecardItem(
    val playerId: String = "",
    val name: String = "",
    val legalBallsBowled: Int = 0,
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val wicketsTaken: Int = 0,
    val isCurrentBowler: Boolean = false,
    val bowlingStyle: String = "Right-arm seam",
    val overs: Double = 0.0,
    val wickets: Int = 0,
    val economy: Double = 0.0
) {
    val oversCompleted: Int get() = legalBallsBowled / 6
    val ballsInCurrentOver: Int get() = legalBallsBowled % 6
    val oversString: String get() = "$oversCompleted.$ballsInCurrentOver"

    val economyRate: Double
        get() = if (legalBallsBowled == 0) (if (economy > 0.0) economy else 0.0) else (runsConceded.toDouble() * 6.0) / legalBallsBowled.toDouble()
}

data class FallOfWicket(
    val wicketNumber: Int,
    val score: Int,
    val batterName: String,
    val oversString: String
)

data class Partnership(
    val runs: Int = 0,
    val balls: Int = 0,
    val batterAName: String = "",
    val batterARuns: Int = 0,
    val batterBName: String = "",
    val batterBRuns: Int = 0
)

data class PlayerStatsSummary(
    val playerId: String,
    val playerName: String,
    val teamName: String,
    val matches: Int = 0,
    val runs: Int = 0,
    val highestScore: Int = 0,
    val ballsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val fifties: Int = 0,
    val hundreds: Int = 0,
    val wickets: Int = 0,
    val ballsBowled: Int = 0,
    val runsConceded: Int = 0
) {
    val battingAverage: Double
        get() = if (matches == 0) 0.0 else runs.toDouble() / matches.toDouble()

    val strikeRate: Double
        get() = if (ballsFaced == 0) 0.0 else (runs.toDouble() * 100.0) / ballsFaced.toDouble()

    val bowlingEconomy: Double
        get() = if (ballsBowled == 0) 0.0 else (runsConceded.toDouble() * 6.0) / ballsBowled.toDouble()
}

data class MatchMilestones(
    val currentPartnership: Partnership? = null,
    val highestPartnership: Partnership? = null,
    val topScorer: BatterScorecardItem? = null,
    val highestWicketTaker: BowlerScorecardItem? = null,
    val totalBoundaries: Int = 0,
    val totalSixes: Int = 0
) {
    val hasMilestones: Boolean
        get() = (currentPartnership != null && (currentPartnership.runs > 0 || currentPartnership.balls > 0)) ||
                (highestPartnership != null && highestPartnership.runs > 0) ||
                (topScorer != null && (topScorer.runs > 0 || topScorer.balls > 0)) ||
                (highestWicketTaker != null && (highestWicketTaker.wicketsTaken > 0 || highestWicketTaker.legalBallsBowled > 0))
}
