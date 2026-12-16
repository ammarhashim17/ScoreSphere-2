package com.example.model

enum class PlayerRole(val label: String) {
    BATTER("Batter"),
    BOWLER("Bowler"),
    ALL_ROUNDER("All-Rounder"),
    WICKET_KEEPER("Wicketkeeper")
}

enum class MatchFormat(val label: String, val defaultOvers: Int) {
    T20("T20 Match", 20),
    ODI("One-Day (50 Ov)", 50),
    CUSTOM("Custom Overs", 10)
}

enum class MatchStatus(val label: String) {
    UPCOMING("Upcoming"),
    LIVE("Live"),
    INNINGS_BREAK("Innings Break"),
    COMPLETED("Completed")
}

enum class TossDecision(val label: String) {
    BAT("Bat"),
    BOWL("Bowl")
}

enum class ExtraType(val label: String, val isLegal: Boolean, val autoExtraRuns: Int) {
    NONE("None", true, 0),
    WIDE("Wide", false, 1),
    NO_BALL("No Ball", false, 1),
    BYE("Bye", true, 0),
    LEG_BYE("Leg Bye", true, 0),
    PENALTY_BATTING("Penalty (Bat)", true, 5),
    PENALTY_FIELDING("Penalty (Field)", true, 5)
}

enum class WicketType(val label: String, val requiresFielder: Boolean) {
    BOWLED("Bowled", false),
    CAUGHT("Caught", true),
    LBW("LBW", false),
    RUN_OUT("Run Out", true),
    STUMPED("Stumped", true),
    HIT_WICKET("Hit Wicket", false),
    RETIRED_HURT("Retired Hurt", false),
    RETIRED_OUT("Retired Out", false),
    OBSTRUCTING_FIELD("Obstructing Field", false),
    TIMED_OUT("Timed Out", false)
}

data class Team(
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val city: String = "",
    val colorHex: String = "#0F472A"
) {
    val shortCode: String get() = shortName.ifBlank { name.take(3).uppercase() }
    val primaryColorHex: String get() = colorHex
}

data class Player(
    val id: String = "",
    val teamId: String = "",
    val name: String = "",
    val role: PlayerRole = PlayerRole.BATTER,
    val battingStyle: String = "Right-hand bat",
    val bowlingStyle: String = "Right-arm medium",
    val isCaptain: Boolean = false,
    val isWicketKeeper: Boolean = false,
    val publicCode: String = "",
    val teamHistory: List<String> = emptyList(),
    val photoUrl: String = "",
    val bio: String = "",
    val claimed: Boolean = false
) {
    val displayPlayerId: String
        get() = publicCode.ifBlank { generatePublicPlayerCode(name, id) }
}

fun generatePublicPlayerCode(name: String, seedId: String): String {
    val letters = name.uppercase().filter { it in 'A'..'Z' }.take(3).padEnd(3, 'X')
    val cleanSeed = seedId.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6).padEnd(6, '0')
    return "SS-$letters-$cleanSeed"
}

data class Delivery(
    val id: String = "",
    val matchId: String = "",
    val inningsIndex: Int = 1,
    val overNumber: Int = 0,
    val ballInOver: Int = 1,
    val isLegal: Boolean = true,
    val strikerId: String = "",
    val nonStrikerId: String = "",
    val bowlerId: String = "",
    val runsOffBat: Int = 0,
    val extraType: ExtraType = ExtraType.NONE,
    val extraRuns: Int = 0,
    val isWicket: Boolean = false,
    val wicketType: WicketType? = null,
    val dismissedPlayerId: String? = null,
    val fielderId: String? = null,
    val shotAngle: Float? = null, // 0 to 360 degrees
    val shotDistance: Float? = null, // 0.0 to 1.0 (crease to rope)
    val shotZone: String? = null, // "Cover", "Point", "Mid-Wicket", "Long-On", etc.
    val pitchLength: String? = null, // "Yorker", "Full", "Good Length", "Short", "Bouncer"
    val pitchLine: String? = null, // "Outside Off", "Off Stump", "Middle", "Leg Stump", "Down Leg"
    val isFreeHit: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    val totalRunsThisBall: Int
        get() = runsOffBat + extraRuns

    val displaySymbol: String
        get() = when {
            isWicket -> "W"
            extraType == ExtraType.WIDE -> "${totalRunsThisBall}w"
            extraType == ExtraType.NO_BALL -> "${totalRunsThisBall}nb"
            extraType == ExtraType.BYE -> "${runsOffBat}b"
            extraType == ExtraType.LEG_BYE -> "${runsOffBat}lb"
            extraType == ExtraType.PENALTY_BATTING || extraType == ExtraType.PENALTY_FIELDING -> "+5p"
            runsOffBat == 0 -> "•"
            else -> "$runsOffBat"
        }
}

data class MatchInnings(
    val battingTeamId: String = "",
    val bowlingTeamId: String = "",
    val totalRuns: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val strikerId: String = "",
    val nonStrikerId: String = "",
    val currentBowlerId: String = "",
    val isCompleted: Boolean = false,
    val lastOverBowlerId: String? = null,
    val mustChangeBowler: Boolean = false
) {
    val oversCompleted: Int get() = legalBalls / 6
    val ballsInCurrentOver: Int get() = legalBalls % 6
    val oversString: String get() = "$oversCompleted.$ballsInCurrentOver"
    val oversDisplayLabel: String
        get() = if (ballsInCurrentOver == 0) {
            val ov = oversCompleted
            "$ov ${if (ov == 1) "over" else "overs"}"
        } else {
            "$oversString overs"
        }
    val totalWickets: Int get() = wickets
    val totalBalls: Int get() = legalBalls

    val currentRunRate: Double
        get() = if (legalBalls == 0) 0.0 else (totalRuns.toDouble() * 6.0) / legalBalls.toDouble()

    val totalExtras: Int
        get() = wides + noBalls + byes + legByes
}

data class Tournament(
    val id: String = "",
    val name: String = "",
    val shortCode: String = "",
    val edition: String = "2026",
    val description: String = "",
    val venue: String = "City Stadium",
    val format: MatchFormat = MatchFormat.T20,
    val totalOvers: Int = 20,
    val participatingTeamIds: List<String> = emptyList(), // Crucial: Only these selected teams can play matches in this tournament!
    val status: String = "ONGOING", // "UPCOMING", "ONGOING", "COMPLETED"
    val bannerColorHex: String = "#00E676"
)

data class TeamStanding(
    val rank: Int = 1,
    val teamId: String = "",
    val teamName: String = "",
    val teamShort: String = "",
    val teamColorHex: String = "#0F472A",
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val tied: Int = 0,
    val noResult: Int = 0,
    val points: Int = 0,
    val runsScored: Int = 0,
    val legalBallsFaced: Int = 0,
    val runsConceded: Int = 0,
    val legalBallsBowled: Int = 0,
    val recentForm: List<String> = emptyList() // e.g. ["W", "W", "L"]
) {
    val oversFacedDouble: Double
        get() = (legalBallsFaced / 6) + (legalBallsFaced % 6) / 6.0

    val oversBowledDouble: Double
        get() = (legalBallsBowled / 6) + (legalBallsBowled % 6) / 6.0

    val nrr: Double
        get() {
            val forRate = if (oversFacedDouble > 0) runsScored.toDouble() / oversFacedDouble else 0.0
            val againstRate = if (oversBowledDouble > 0) runsConceded.toDouble() / oversBowledDouble else 0.0
            return forRate - againstRate
        }

    val nrrFormatted: String
        get() {
            val rate = nrr
            val sign = if (rate > 0) "+" else ""
            return String.format(java.util.Locale.US, "%s%.3f", sign, rate)
        }
}

data class MatchResultSummary(
    val isCompleted: Boolean = false,
    val isTied: Boolean = false,
    val winnerTeamId: String? = null,
    val winnerTeamName: String? = null,
    val headline: String = "",
    val marginText: String = "",
    val fullDescription: String = "",
    val firstInningsTeamId: String = "",
    val firstInningsTeamName: String = "",
    val secondInningsTeamId: String = "",
    val secondInningsTeamName: String = ""
)

data class CricketMatch(
    val id: String = "",
    val tournamentId: String? = null,
    val tournamentName: String = "",
    val venue: String = "",
    val date: String = "",
    val format: MatchFormat = MatchFormat.T20,
    val totalOvers: Int = 20,
    val status: MatchStatus = MatchStatus.UPCOMING,
    val teamAId: String = "",
    val teamBId: String = "",
    val teamAName: String = "",
    val teamBName: String = "",
    val teamAShort: String = "",
    val teamBShort: String = "",
    val tossWinnerId: String = "",
    val tossDecision: TossDecision = TossDecision.BAT,
    val currentInningsIndex: Int = 1,
    val innings1: MatchInnings = MatchInnings(),
    val innings2: MatchInnings = MatchInnings(),
    val winnerTeamId: String? = null,
    val winDescription: String = "",
    val isFreeHit: Boolean = false,
    val isDlsApplied: Boolean = false,
    val dlsOriginalOvers: Int? = null,
    val dlsRevisedOvers: Int? = null,
    val dlsRevisedTarget: Int? = null,
    val dlsNotes: String = ""
) {
    val displayDate: String
        get() = when {
            date.isBlank() || date.equals("Today", ignoreCase = true) || date.equals("Yesterday", ignoreCase = true) -> "Date unavailable"
            else -> date
        }

    val isSecondInnings: Boolean get() = currentInningsIndex == 2
    val targetScore: Int get() = dlsRevisedTarget ?: (innings1.totalRuns + 1)
    val effectiveOvers: Int get() = (dlsRevisedOvers ?: totalOvers).coerceAtLeast(1)

    val requiredRuns: Int
        get() = if (isSecondInnings) (targetScore - innings2.totalRuns).coerceAtLeast(0) else 0

    val remainingBalls: Int
        get() = if (isSecondInnings) ((effectiveOvers * 6) - innings2.legalBalls).coerceAtLeast(0) else 0

    val requiredRunRate: Double
        get() = if (isSecondInnings && remainingBalls > 0) {
            (requiredRuns.toDouble() * 6.0) / remainingBalls.toDouble()
        } else 0.0

    fun resolveTeamName(teamId: String): String {
        return when {
            teamId == teamAId -> teamAName
            teamId == teamBId -> teamBName
            else -> ""
        }
    }

    val battingTeamName: String
        get() {
            val firstBatId = innings1.battingTeamId.ifBlank { teamAId }
            val currentBatTeamId = if (currentInningsIndex == 1) {
                firstBatId
            } else {
                innings2.battingTeamId.ifBlank { if (firstBatId == teamAId) teamBId else teamAId }
            }
            return resolveTeamName(currentBatTeamId).ifBlank { teamAName }
        }

    val bowlingTeamName: String
        get() {
            val firstBatId = innings1.battingTeamId.ifBlank { teamAId }
            val firstBowlId = innings1.bowlingTeamId.ifBlank { if (firstBatId == teamAId) teamBId else teamAId }
            val currentBowlTeamId = if (currentInningsIndex == 1) {
                firstBowlId
            } else {
                innings2.bowlingTeamId.ifBlank { firstBatId }
            }
            return resolveTeamName(currentBowlTeamId).ifBlank { teamBName }
        }

    val team1: Team get() = Team(id = teamAId, name = teamAName, shortName = teamAShort, colorHex = "#165B33")
    val team2: Team get() = Team(id = teamBId, name = teamBName, shortName = teamBShort, colorHex = "#475569")
    val targetRuns: Int get() = targetScore
    val runsNeeded: Int get() = requiredRuns

    fun computeMatchResultSummary(): MatchResultSummary {
        val firstBatId = innings1.battingTeamId.ifBlank { teamAId }
        val secondBatId = innings2.battingTeamId.ifBlank {
            if (firstBatId == teamAId) teamBId else teamAId
        }
        val firstBatName = resolveTeamName(firstBatId).ifBlank { teamAName }
        val secondBatName = resolveTeamName(secondBatId).ifBlank { teamBName }

        if (status != MatchStatus.COMPLETED) {
            return MatchResultSummary(
                isCompleted = false,
                firstInningsTeamId = firstBatId,
                firstInningsTeamName = firstBatName,
                secondInningsTeamId = secondBatId,
                secondInningsTeamName = secondBatName
            )
        }

        val target = targetScore
        val inn2Runs = innings2.totalRuns

        return when {
            inn2Runs >= target -> {
                val wicketsLeft = (10 - innings2.wickets).coerceAtLeast(1)
                val ballsLeft = ((effectiveOvers * 6) - innings2.legalBalls).coerceAtLeast(0)
                val wicketLabel = if (wicketsLeft == 1) "wicket" else "wickets"
                val ballLabel = if (ballsLeft == 1) "ball" else "balls"
                val margin = "Won by $wicketsLeft $wicketLabel"
                MatchResultSummary(
                    isCompleted = true,
                    isTied = false,
                    winnerTeamId = secondBatId,
                    winnerTeamName = secondBatName,
                    headline = "${secondBatName.uppercase()} WINS",
                    marginText = margin,
                    fullDescription = "$secondBatName won by $wicketsLeft $wicketLabel ($ballsLeft $ballLabel left)",
                    firstInningsTeamId = firstBatId,
                    firstInningsTeamName = firstBatName,
                    secondInningsTeamId = secondBatId,
                    secondInningsTeamName = secondBatName
                )
            }
            inn2Runs == target - 1 -> {
                MatchResultSummary(
                    isCompleted = true,
                    isTied = true,
                    winnerTeamId = null,
                    winnerTeamName = null,
                    headline = "MATCH TIED",
                    marginText = "Both teams scored the same number of runs.",
                    fullDescription = "Match Tied",
                    firstInningsTeamId = firstBatId,
                    firstInningsTeamName = firstBatName,
                    secondInningsTeamId = secondBatId,
                    secondInningsTeamName = secondBatName
                )
            }
            else -> {
                val marginRuns = ((target - 1) - inn2Runs).coerceAtLeast(1)
                val runLabel = if (marginRuns == 1) "run" else "runs"
                val margin = "Won by $marginRuns $runLabel"
                MatchResultSummary(
                    isCompleted = true,
                    isTied = false,
                    winnerTeamId = firstBatId,
                    winnerTeamName = firstBatName,
                    headline = "${firstBatName.uppercase()} WINS",
                    marginText = margin,
                    fullDescription = "$firstBatName won by $marginRuns $runLabel",
                    firstInningsTeamId = firstBatId,
                    firstInningsTeamName = firstBatName,
                    secondInningsTeamId = secondBatId,
                    secondInningsTeamName = secondBatName
                )
            }
        }
    }

    val resultText: String
        get() {
            if (status == MatchStatus.COMPLETED) {
                return computeMatchResultSummary().fullDescription
            }
            if (winDescription.isNotBlank()) return winDescription
            if (status == MatchStatus.INNINGS_BREAK) {
                return "Innings Break • Target $targetScore"
            }
            if (isSecondInnings) {
                return "Target $targetScore ($requiredRuns needed off $remainingBalls balls)"
            }
            return "1st Innings in progress"
        }
    val playerOfMatch: String get() = ""

    val tossWinnerName: String
        get() = if (tossWinnerId == teamAId) teamAName else if (tossWinnerId == teamBId) teamBName else teamAName

    val tossDecisionSummary: String
        get() = "$tossWinnerName won toss & chose to ${tossDecision.label.lowercase()}"
}

data class PlayerMatchPerformance(
    val matchId: String = "",
    val matchTitle: String = "",
    val tournamentName: String = "",
    val date: String = "",
    val venue: String = "",
    val runsScored: Int = 0,
    val ballsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val strikeRate: Double = 0.0,
    val dismissal: String = "not out",
    val isNotOut: Boolean = true,
    val legalBallsBowled: Int = 0,
    val oversString: String = "0.0",
    val runsConceded: Int = 0,
    val wicketsTaken: Int = 0,
    val maidens: Int = 0,
    val economyRate: Double = 0.0,
    val catches: Int = 0,
    val isPlayerOfMatch: Boolean = false,
    val matchRating: Double = 8.5,
    val teamName: String = "",
    val stumpings: Int = 0,
    val runOuts: Int = 0
)

data class PlayerProfile(
    val player: Player = Player(),
    val teamName: String = "",
    val teamShort: String = "",
    val matchesPlayed: Int = 0,
    val inningsBatted: Int = 0,
    val notOuts: Int = 0,
    val totalRuns: Int = 0,
    val totalBallsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val highestScore: Int = 0,
    val centuries: Int = 0,
    val fifties: Int = 0,
    val ducks: Int = 0,
    val inningsBowled: Int = 0,
    val totalLegalBallsBowled: Int = 0,
    val totalRunsConceded: Int = 0,
    val totalWicketsTaken: Int = 0,
    val maidens: Int = 0,
    val bestBowlingFigures: String = "-",
    val threeWicketHauls: Int = 0,
    val fiveWicketHauls: Int = 0,
    val catches: Int = 0,
    val playerOfMatchAwards: Int = 0,
    val matchPerformances: List<PlayerMatchPerformance> = emptyList(),
    val teamHistory: List<String> = emptyList(),
    val stumpings: Int = 0,
    val runOuts: Int = 0
) {
    val battingAverage: Double
        get() {
            val dismissals = inningsBatted - notOuts
            return if (dismissals > 0) (totalRuns.toDouble() / dismissals) else totalRuns.toDouble()
        }

    val battingStrikeRate: Double
        get() = if (totalBallsFaced > 0) (totalRuns.toDouble() * 100.0) / totalBallsFaced else 0.0

    val bowlingOversString: String
        get() = "${totalLegalBallsBowled / 6}.${totalLegalBallsBowled % 6}"

    val bowlingEconomy: Double
        get() = if (totalLegalBallsBowled > 0) (totalRunsConceded.toDouble() * 6.0) / totalLegalBallsBowled else 0.0

    val bowlingAverage: Double
        get() = if (totalWicketsTaken > 0) (totalRunsConceded.toDouble() / totalWicketsTaken) else 0.0

    val bowlingStrikeRate: Double
        get() = if (totalWicketsTaken > 0) (totalLegalBallsBowled.toDouble() / totalWicketsTaken) else 0.0

    val totalDismissalsFielding: Int
        get() = catches + stumpings + runOuts

    val resolvedTeamHistory: List<String>
        get() = (teamHistory + player.teamHistory + listOfNotNull(teamName.takeIf { it.isNotBlank() }))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
}

data class TournamentCapLeader(
    val rank: Int = 1,
    val playerId: String = "",
    val playerName: String = "",
    val teamName: String = "",
    val teamShort: String = "",
    val matchesPlayed: Int = 0,
    val inningsBatted: Int = 0,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val highestScore: Int = 0,
    val strikeRate: Double = 0.0,
    val wickets: Int = 0,
    val legalBallsBowled: Int = 0,
    val oversBowled: String = "0.0",
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val economy: Double = 0.0,
    val bestFigures: String = "-"
) {
    val ballsFaced: Int get() = balls
    val strikeRateString: String get() = String.format(java.util.Locale.US, "%.1f", strikeRate)
    val economyString: String get() = String.format(java.util.Locale.US, "%.2f", economy)
}

enum class UserRole(val label: String) {
    ADMIN("Admin"),
    TEAM_MANAGER("Team Manager"),
    SCORER("Scorer"),
    PLAYER("Player"),
    VIEWER("Viewer");

    val canManagePlayers: Boolean get() = this == ADMIN || this == TEAM_MANAGER
    val isAdmin: Boolean get() = this == ADMIN
}

data class UserAccount(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: UserRole = UserRole.VIEWER,
    val linkedPlayerId: String? = null,
    val allowMultipleClaims: Boolean = false
)

data class IssuedClaimCodeResult(
    val claimId: String = "",
    val playerId: String = "",
    val publicCode: String = "",
    val claimCode: String = "",
    val expiresAtMs: Long = 0L
)

sealed interface ClaimUiState {
    data object Idle : ClaimUiState
    data object Loading : ClaimUiState
    data class Success(val playerId: String, val publicCode: String, val message: String) : ClaimUiState
    data class Error(val message: String) : ClaimUiState
}

enum class PlayerSyncStatus(val label: String) {
    PENDING_SYNC("Queued Offline"),
    SYNCING("Syncing..."),
    SYNCED("Synced"),
    REQUIRES_MANAGER_ROLE("Manager Role Needed"),
    SYNC_FAILED("Retry Sync")
}

data class GuestPlayerSyncResult(
    val playerId: String,
    val publicCode: String,
    val claimed: Boolean = false,
    val alreadyExisted: Boolean = false
)



