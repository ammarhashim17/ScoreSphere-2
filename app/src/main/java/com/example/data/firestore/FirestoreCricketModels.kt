package com.example.data.firestore

import com.example.model.*
import com.google.firebase.Timestamp
import java.util.Date

data class FirestoreMatchDocument(
    val matchId: String = "",
    val userId: String = "",
    val tournamentName: String = "",
    val venue: String = "",
    val date: String = "",
    val format: String = "T20",
    val totalOvers: Int = 20,
    val status: String = "UPCOMING",
    val teamAId: String = "",
    val teamAName: String = "",
    val teamAShort: String = "",
    val teamBId: String = "",
    val teamBName: String = "",
    val teamBShort: String = "",
    val tossWinnerId: String = "",
    val tossDecision: String = "BAT",
    val currentInnings: Int = 1,
    val inn1Runs: Int = 0,
    val inn1Wickets: Int = 0,
    val inn1Balls: Int = 0,
    val inn2Runs: Int = 0,
    val inn2Wickets: Int = 0,
    val inn2Balls: Int = 0,
    val winnerTeamId: String = "",
    val winDescription: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCricketMatch(): CricketMatch {
        val parsedFormat = try { MatchFormat.valueOf(format) } catch (_: Exception) { MatchFormat.T20 }
        val parsedStatus = try { MatchStatus.valueOf(status) } catch (_: Exception) { MatchStatus.UPCOMING }
        val parsedTossDecision = try { TossDecision.valueOf(tossDecision) } catch (_: Exception) { TossDecision.BAT }

        return CricketMatch(
            id = matchId,
            tournamentName = tournamentName,
            venue = venue,
            date = date,
            format = parsedFormat,
            totalOvers = totalOvers,
            status = parsedStatus,
            teamAId = teamAId,
            teamBId = teamBId,
            teamAName = teamAName,
            teamBName = teamBName,
            teamAShort = teamAShort,
            teamBShort = teamBShort,
            tossWinnerId = tossWinnerId,
            tossDecision = parsedTossDecision,
            currentInningsIndex = currentInnings,
            innings1 = MatchInnings(
                battingTeamId = if (tossWinnerId == teamAId && parsedTossDecision == TossDecision.BAT ||
                    tossWinnerId == teamBId && parsedTossDecision == TossDecision.BOWL) teamAId else teamBId,
                bowlingTeamId = if (tossWinnerId == teamAId && parsedTossDecision == TossDecision.BAT ||
                    tossWinnerId == teamBId && parsedTossDecision == TossDecision.BOWL) teamBId else teamAId,
                totalRuns = inn1Runs,
                wickets = inn1Wickets,
                legalBalls = inn1Balls
            ),
            innings2 = MatchInnings(
                battingTeamId = if (tossWinnerId == teamAId && parsedTossDecision == TossDecision.BAT ||
                    tossWinnerId == teamBId && parsedTossDecision == TossDecision.BOWL) teamBId else teamAId,
                bowlingTeamId = if (tossWinnerId == teamAId && parsedTossDecision == TossDecision.BAT ||
                    tossWinnerId == teamBId && parsedTossDecision == TossDecision.BOWL) teamAId else teamBId,
                totalRuns = inn2Runs,
                wickets = inn2Wickets,
                legalBalls = inn2Balls
            ),
            winnerTeamId = winnerTeamId.ifBlank { null },
            winDescription = winDescription
        )
    }
}

data class FirestoreDeliveryDocument(
    val deliveryId: String = "",
    val matchId: String = "",
    val userId: String = "",
    val inningsIndex: Int = 1,
    val overNumber: Int = 0,
    val ballInOver: Int = 1,
    val isLegal: Boolean = true,
    val strikerId: String = "",
    val nonStrikerId: String = "",
    val bowlerId: String = "",
    val runsOffBat: Int = 0,
    val extraType: String = "NONE",
    val extraRuns: Int = 0,
    val isWicket: Boolean = false,
    val wicketType: String = "",
    val dismissedPlayerId: String = "",
    val fielderId: String = "",
    val shotAngle: Double? = null,
    val shotDistance: Double? = null,
    val shotZone: String? = null,
    val pitchLength: String? = null,
    val pitchLine: String? = null,
    val timestamp: Timestamp? = null
) {
    fun toDelivery(): Delivery {
        val parsedExtraType = try { ExtraType.valueOf(extraType) } catch (_: Exception) { ExtraType.NONE }
        val parsedWicketType = try {
            if (wicketType.isNotBlank()) WicketType.valueOf(wicketType) else null
        } catch (_: Exception) { null }

        return Delivery(
            id = deliveryId,
            matchId = matchId,
            inningsIndex = inningsIndex,
            overNumber = overNumber,
            ballInOver = ballInOver,
            isLegal = isLegal,
            strikerId = strikerId,
            nonStrikerId = nonStrikerId,
            bowlerId = bowlerId,
            runsOffBat = runsOffBat,
            extraType = parsedExtraType,
            extraRuns = extraRuns,
            isWicket = isWicket,
            wicketType = parsedWicketType,
            dismissedPlayerId = dismissedPlayerId.ifBlank { null },
            fielderId = fielderId.ifBlank { null },
            shotAngle = shotAngle?.toFloat()?.takeIf { it.isFinite() },
            shotDistance = shotDistance?.toFloat()?.takeIf { it.isFinite() },
            shotZone = shotZone?.takeIf { it.isNotBlank() },
            pitchLength = pitchLength?.takeIf { it.isNotBlank() },
            pitchLine = pitchLine?.takeIf { it.isNotBlank() }
        )
    }
}

fun CricketMatch.toFirestoreMap(userId: String): Map<String, Any?> {
    return hashMapOf(
        "matchId" to id,
        "userId" to userId,
        "tournamentName" to tournamentName,
        "venue" to venue,
        "date" to date,
        "format" to format.name,
        "totalOvers" to totalOvers,
        "status" to status.name,
        "teamAId" to teamAId,
        "teamAName" to teamAName,
        "teamAShort" to teamAShort,
        "teamBId" to teamBId,
        "teamBName" to teamBName,
        "teamBShort" to teamBShort,
        "tossWinnerId" to tossWinnerId,
        "tossDecision" to tossDecision.name,
        "currentInnings" to currentInningsIndex,
        "inn1Runs" to innings1.totalRuns,
        "inn1Wickets" to innings1.wickets,
        "inn1Balls" to innings1.legalBalls,
        "inn2Runs" to innings2.totalRuns,
        "inn2Wickets" to innings2.wickets,
        "inn2Balls" to innings2.legalBalls,
        "winnerTeamId" to (winnerTeamId ?: ""),
        "winDescription" to winDescription,
        "updatedAt" to Timestamp.now()
    )
}

fun Delivery.toFirestoreMap(userId: String): Map<String, Any?> {
    return hashMapOf(
        "deliveryId" to id,
        "matchId" to matchId,
        "userId" to userId,
        "inningsIndex" to inningsIndex,
        "overNumber" to overNumber,
        "ballInOver" to ballInOver,
        "isLegal" to isLegal,
        "strikerId" to strikerId,
        "nonStrikerId" to nonStrikerId,
        "bowlerId" to bowlerId,
        "runsOffBat" to runsOffBat,
        "extraType" to extraType.name,
        "extraRuns" to extraRuns,
        "isWicket" to isWicket,
        "wicketType" to (wicketType?.name ?: ""),
        "dismissedPlayerId" to (dismissedPlayerId ?: ""),
        "fielderId" to (fielderId ?: ""),
        "shotAngle" to shotAngle?.takeIf { it.isFinite() }?.toDouble(),
        "shotDistance" to shotDistance?.takeIf { it.isFinite() }?.toDouble(),
        "shotZone" to shotZone?.takeIf { it.isNotBlank() },
        "pitchLength" to pitchLength?.takeIf { it.isNotBlank() },
        "pitchLine" to pitchLine?.takeIf { it.isNotBlank() },
        "timestamp" to Timestamp.now()
    )
}

data class FirestoreUserDocument(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "SCORER",
    val linkedPlayerId: String? = null,
    val allowMultipleClaims: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toUserAccount(isAdminDoc: Boolean = false): UserAccount {
        val parsedRole = if (isAdminDoc) {
            UserRole.ADMIN
        } else {
            try { UserRole.valueOf(role) } catch (_: Exception) { UserRole.SCORER }
        }
        return UserAccount(
            userId = userId,
            displayName = displayName,
            email = email,
            role = parsedRole,
            linkedPlayerId = linkedPlayerId?.takeIf { it.isNotBlank() },
            allowMultipleClaims = allowMultipleClaims
        )
    }
}

data class FirestorePublicMatchHistoryDocument(
    val matchId: String = "",
    val matchTitle: String = "",
    val tournamentName: String = "",
    val date: String = "",
    val venue: String = "",
    val teamName: String = "",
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
    val stumpings: Int = 0,
    val runOuts: Int = 0,
    val isPlayerOfMatch: Boolean = false,
    val matchRating: Double = 8.5,
    val updatedAt: Timestamp? = null
) {
    fun toPlayerMatchPerformance(): PlayerMatchPerformance {
        return PlayerMatchPerformance(
            matchId = matchId,
            matchTitle = matchTitle,
            tournamentName = tournamentName,
            date = date,
            venue = venue,
            runsScored = runsScored,
            ballsFaced = ballsFaced,
            fours = fours,
            sixes = sixes,
            strikeRate = strikeRate,
            dismissal = dismissal,
            isNotOut = isNotOut,
            legalBallsBowled = legalBallsBowled,
            oversString = oversString,
            runsConceded = runsConceded,
            wicketsTaken = wicketsTaken,
            maidens = maidens,
            economyRate = economyRate,
            catches = catches,
            isPlayerOfMatch = isPlayerOfMatch,
            matchRating = matchRating,
            teamName = teamName,
            stumpings = stumpings,
            runOuts = runOuts
        )
    }
}

data class FirestorePublicPlayerDocument(
    val playerId: String = "",
    val publicCode: String = "",
    val name: String = "",
    val nameLower: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val teamShort: String = "",
    val teamHistory: List<String> = emptyList(),
    val role: String = "BATTER",
    val battingStyle: String = "Right-hand bat",
    val bowlingStyle: String = "Right-arm medium",
    val isCaptain: Boolean = false,
    val isWicketKeeper: Boolean = false,
    val photoUrl: String = "",
    val bio: String = "",
    val claimed: Boolean = false,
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
    val stumpings: Int = 0,
    val runOuts: Int = 0,
    val playerOfMatchAwards: Int = 0,
    val updatedAt: Timestamp? = null
) {
    fun toPlayerProfile(history: List<PlayerMatchPerformance> = emptyList()): PlayerProfile {
        val parsedRole = try { PlayerRole.valueOf(role) } catch (_: Exception) { PlayerRole.BATTER }
        val cleanHistory = teamHistory.filter { it.isNotBlank() }.distinct()
        val player = Player(
            id = playerId,
            teamId = teamId,
            name = name,
            role = parsedRole,
            battingStyle = battingStyle,
            bowlingStyle = bowlingStyle,
            isCaptain = isCaptain,
            isWicketKeeper = isWicketKeeper,
            publicCode = publicCode,
            teamHistory = cleanHistory,
            photoUrl = photoUrl,
            bio = bio,
            claimed = claimed
        )
        return PlayerProfile(
            player = player,
            teamName = teamName,
            teamShort = teamShort,
            matchesPlayed = matchesPlayed,
            inningsBatted = inningsBatted,
            notOuts = notOuts,
            totalRuns = totalRuns,
            totalBallsFaced = totalBallsFaced,
            fours = fours,
            sixes = sixes,
            highestScore = highestScore,
            centuries = centuries,
            fifties = fifties,
            ducks = ducks,
            inningsBowled = inningsBowled,
            totalLegalBallsBowled = totalLegalBallsBowled,
            totalRunsConceded = totalRunsConceded,
            totalWicketsTaken = totalWicketsTaken,
            maidens = maidens,
            bestBowlingFigures = bestBowlingFigures.ifBlank { "-" },
            threeWicketHauls = threeWicketHauls,
            fiveWicketHauls = fiveWicketHauls,
            catches = catches,
            playerOfMatchAwards = playerOfMatchAwards,
            matchPerformances = history,
            teamHistory = cleanHistory,
            stumpings = stumpings,
            runOuts = runOuts
        )
    }
}

