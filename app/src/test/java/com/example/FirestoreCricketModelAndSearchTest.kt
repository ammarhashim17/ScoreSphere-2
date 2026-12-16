package com.example

import com.example.data.firestore.FirestoreDeliveryDocument
import com.example.data.firestore.FirestoreMatchDocument
import com.example.data.firestore.toFirestoreMap
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class FirestoreCricketModelAndSearchTest {

    @Test
    fun testCricketMatchToFirestoreMapAndBack() {
        val match = CricketMatch(
            id = "match-123",
            tournamentName = "City Premier League",
            venue = "National Stadium",
            date = "28 Oct 2026",
            format = MatchFormat.T20,
            totalOvers = 20,
            status = MatchStatus.LIVE,
            teamAId = "team-a",
            teamBId = "team-b",
            teamAName = "Riverside Warriors",
            teamBName = "Highland Kings",
            teamAShort = "RW",
            teamBShort = "HK",
            tossWinnerId = "team-a",
            tossDecision = TossDecision.BAT,
            currentInningsIndex = 1,
            innings1 = MatchInnings(
                battingTeamId = "team-a",
                bowlingTeamId = "team-b",
                totalRuns = 85,
                wickets = 2,
                legalBalls = 60
            ),
            innings2 = MatchInnings(
                battingTeamId = "team-b",
                bowlingTeamId = "team-a",
                totalRuns = 0,
                wickets = 0,
                legalBalls = 0
            ),
            winnerTeamId = null,
            winDescription = ""
        )

        val firestoreMap = match.toFirestoreMap("user-xyz")

        assertEquals("match-123", firestoreMap["matchId"])
        assertEquals("user-xyz", firestoreMap["userId"])
        assertEquals("City Premier League", firestoreMap["tournamentName"])
        assertEquals("National Stadium", firestoreMap["venue"])
        assertEquals("28 Oct 2026", firestoreMap["date"])
        assertEquals("T20", firestoreMap["format"])
        assertEquals(20, firestoreMap["totalOvers"])
        assertEquals("LIVE", firestoreMap["status"])
        assertEquals("Riverside Warriors", firestoreMap["teamAName"])
        assertEquals("Highland Kings", firestoreMap["teamBName"])
        assertEquals(85, firestoreMap["inn1Runs"])
        assertEquals(2, firestoreMap["inn1Wickets"])
        assertEquals(60, firestoreMap["inn1Balls"])

        // Test Deserialization from FirestoreMatchDocument
        val firestoreDoc = FirestoreMatchDocument(
            matchId = firestoreMap["matchId"] as String,
            userId = firestoreMap["userId"] as String,
            tournamentName = firestoreMap["tournamentName"] as String,
            venue = firestoreMap["venue"] as String,
            date = firestoreMap["date"] as String,
            format = firestoreMap["format"] as String,
            totalOvers = firestoreMap["totalOvers"] as Int,
            status = firestoreMap["status"] as String,
            teamAId = firestoreMap["teamAId"] as String,
            teamAName = firestoreMap["teamAName"] as String,
            teamAShort = firestoreMap["teamAShort"] as String,
            teamBId = firestoreMap["teamBId"] as String,
            teamBName = firestoreMap["teamBName"] as String,
            teamBShort = firestoreMap["teamBShort"] as String,
            tossWinnerId = firestoreMap["tossWinnerId"] as String,
            tossDecision = firestoreMap["tossDecision"] as String,
            currentInnings = firestoreMap["currentInnings"] as Int,
            inn1Runs = firestoreMap["inn1Runs"] as Int,
            inn1Wickets = firestoreMap["inn1Wickets"] as Int,
            inn1Balls = firestoreMap["inn1Balls"] as Int,
            inn2Runs = firestoreMap["inn2Runs"] as Int,
            inn2Wickets = firestoreMap["inn2Wickets"] as Int,
            inn2Balls = firestoreMap["inn2Balls"] as Int,
            winnerTeamId = firestoreMap["winnerTeamId"] as String,
            winDescription = firestoreMap["winDescription"] as String
        )

        val restoredMatch = firestoreDoc.toCricketMatch()
        assertEquals(match.id, restoredMatch.id)
        assertEquals(match.tournamentName, restoredMatch.tournamentName)
        assertEquals(match.venue, restoredMatch.venue)
        assertEquals(match.teamAName, restoredMatch.teamAName)
        assertEquals(match.teamBName, restoredMatch.teamBName)
        assertEquals(85, restoredMatch.innings1.totalRuns)
        assertEquals(2, restoredMatch.innings1.wickets)
        assertEquals(60, restoredMatch.innings1.legalBalls)
    }

    @Test
    fun testDeliveryToFirestoreMapAndBack() {
        val delivery = Delivery(
            id = "del-001",
            matchId = "match-123",
            inningsIndex = 1,
            overNumber = 0,
            ballInOver = 1,
            isLegal = true,
            strikerId = "player-1",
            nonStrikerId = "player-2",
            bowlerId = "player-3",
            runsOffBat = 4,
            extraType = ExtraType.NONE,
            extraRuns = 0,
            isWicket = false,
            wicketType = null,
            dismissedPlayerId = null,
            fielderId = null
        )

        val firestoreMap = delivery.toFirestoreMap("user-xyz")

        assertEquals("del-001", firestoreMap["deliveryId"])
        assertEquals("match-123", firestoreMap["matchId"])
        assertEquals("user-xyz", firestoreMap["userId"])
        assertEquals(1, firestoreMap["inningsIndex"])
        assertEquals(0, firestoreMap["overNumber"])
        assertEquals(1, firestoreMap["ballInOver"])
        assertEquals(true, firestoreMap["isLegal"])
        assertEquals(4, firestoreMap["runsOffBat"])
        assertEquals("NONE", firestoreMap["extraType"])
        assertEquals(0, firestoreMap["extraRuns"])

        val firestoreDoc = FirestoreDeliveryDocument(
            deliveryId = firestoreMap["deliveryId"] as String,
            matchId = firestoreMap["matchId"] as String,
            userId = firestoreMap["userId"] as String,
            inningsIndex = firestoreMap["inningsIndex"] as Int,
            overNumber = firestoreMap["overNumber"] as Int,
            ballInOver = firestoreMap["ballInOver"] as Int,
            isLegal = firestoreMap["isLegal"] as Boolean,
            strikerId = firestoreMap["strikerId"] as String,
            nonStrikerId = firestoreMap["nonStrikerId"] as String,
            bowlerId = firestoreMap["bowlerId"] as String,
            runsOffBat = firestoreMap["runsOffBat"] as Int,
            extraType = firestoreMap["extraType"] as String,
            extraRuns = firestoreMap["extraRuns"] as Int,
            isWicket = firestoreMap["isWicket"] as Boolean,
            wicketType = firestoreMap["wicketType"] as String,
            dismissedPlayerId = firestoreMap["dismissedPlayerId"] as String,
            fielderId = firestoreMap["fielderId"] as String
        )

        val restoredDelivery = firestoreDoc.toDelivery()
        assertEquals(delivery.id, restoredDelivery.id)
        assertEquals(delivery.matchId, restoredDelivery.matchId)
        assertEquals(delivery.runsOffBat, restoredDelivery.runsOffBat)
        assertEquals(ExtraType.NONE, restoredDelivery.extraType)
        assertFalse(restoredDelivery.isWicket)
    }

    @Test
    fun testMatchSearchByTeamTournamentAndDate() {
        val matches = listOf(
            CricketMatch(
                id = "m1",
                tournamentName = "Summer Trophy 2026",
                teamAName = "Lahore Lions",
                teamBName = "Karachi Kings",
                date = "15 Jul 2026",
                status = MatchStatus.COMPLETED
            ),
            CricketMatch(
                id = "m2",
                tournamentName = "Champions Cup",
                teamAName = "Islamabad United",
                teamBName = "Peshawar Zalmi",
                date = "20 Aug 2026",
                status = MatchStatus.COMPLETED
            ),
            CricketMatch(
                id = "m3",
                tournamentName = "Inter-City Derby",
                teamAName = "Lahore Eagles",
                teamBName = "Multan Sultans",
                date = "28 Oct 2026",
                status = MatchStatus.LIVE
            )
        )

        fun search(query: String): List<CricketMatch> {
            val q = query.trim()
            if (q.isBlank()) return emptyList()
            return matches.filter { m ->
                m.teamAName.contains(q, ignoreCase = true) ||
                m.teamBName.contains(q, ignoreCase = true) ||
                m.teamAShort.contains(q, ignoreCase = true) ||
                m.teamBShort.contains(q, ignoreCase = true) ||
                m.tournamentName.contains(q, ignoreCase = true) ||
                m.venue.contains(q, ignoreCase = true) ||
                m.date.contains(q, ignoreCase = true) ||
                m.displayDate.contains(q, ignoreCase = true)
            }
        }

        // Search by team name
        val lahoreResults = search("Lahore")
        assertEquals(2, lahoreResults.size)
        assertTrue(lahoreResults.any { it.id == "m1" })
        assertTrue(lahoreResults.any { it.id == "m3" })

        // Search by opposing team name
        val zalmiResults = search("Zalmi")
        assertEquals(1, zalmiResults.size)
        assertEquals("m2", zalmiResults[0].id)

        // Search by tournament name
        val tournamentResults = search("Summer Trophy")
        assertEquals(1, tournamentResults.size)
        assertEquals("m1", tournamentResults[0].id)

        // Search by date
        val dateResults = search("28 Oct 2026")
        assertEquals(1, dateResults.size)
        assertEquals("m3", dateResults[0].id)

        // Search non-existent term
        val emptyResults = search("Unknown Team")
        assertEquals(0, emptyResults.size)
    }
}
