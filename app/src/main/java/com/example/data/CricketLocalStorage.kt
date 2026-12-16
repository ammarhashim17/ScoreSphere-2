package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class SavedData(
    val teams: List<Team>,
    val players: List<Player>,
    val matches: List<CricketMatch>,
    val deliveries: Map<String, List<Delivery>>,
    val tournaments: List<Tournament>,
    val pendingMasterSyncIds: Set<String> = emptySet(),
    val playerSyncStates: Map<String, PlayerSyncStatus> = emptyMap()
)

class CricketLocalStorage(private val context: Context) {

    private val _storageError = MutableStateFlow<String?>(null)
    val storageError: StateFlow<String?> = _storageError.asStateFlow()

    private val targetFile = File(context.filesDir, "scoresphere_match_records.json")
    private val tempFile = File(context.filesDir, "scoresphere_match_records.tmp")

    @Synchronized
    fun saveAll(
        teams: List<Team>,
        players: List<Player>,
        matches: List<CricketMatch>,
        deliveries: Map<String, List<Delivery>>,
        tournaments: List<Tournament>,
        pendingMasterSyncIds: Set<String> = emptySet(),
        playerSyncStates: Map<String, PlayerSyncStatus> = emptyMap()
    ): Boolean {
        return try {
            val root = JSONObject()

            // 1. Teams
            val teamsArray = JSONArray()
            for (t in teams) {
                val obj = JSONObject()
                obj.put("id", t.id)
                obj.put("name", t.name)
                obj.put("shortName", t.shortName)
                obj.put("city", t.city)
                obj.put("colorHex", t.colorHex)
                teamsArray.put(obj)
            }
            root.put("teams", teamsArray)

            // 2. Players
            val playersArray = JSONArray()
            for (p in players) {
                val obj = JSONObject()
                obj.put("id", p.id)
                obj.put("teamId", p.teamId)
                obj.put("name", p.name)
                obj.put("role", p.role.name)
                obj.put("battingStyle", p.battingStyle)
                obj.put("bowlingStyle", p.bowlingStyle)
                obj.put("isCaptain", p.isCaptain)
                obj.put("isWicketKeeper", p.isWicketKeeper)
                obj.put("publicCode", p.displayPlayerId)
                val historyArray = JSONArray()
                p.teamHistory.forEach { historyArray.put(it) }
                obj.put("teamHistory", historyArray)
                obj.put("photoUrl", p.photoUrl)
                obj.put("bio", p.bio)
                obj.put("claimed", p.claimed)
                playersArray.put(obj)
            }
            root.put("players", playersArray)

            // 3. Tournaments
            val tournamentsArray = JSONArray()
            for (tr in tournaments) {
                val obj = JSONObject()
                obj.put("id", tr.id)
                obj.put("name", tr.name)
                obj.put("shortCode", tr.shortCode)
                obj.put("edition", tr.edition)
                obj.put("description", tr.description)
                obj.put("venue", tr.venue)
                obj.put("format", tr.format.name)
                obj.put("totalOvers", tr.totalOvers)
                val partTeamsArray = JSONArray()
                tr.participatingTeamIds.forEach { partTeamsArray.put(it) }
                obj.put("participatingTeamIds", partTeamsArray)
                obj.put("status", tr.status)
                obj.put("bannerColorHex", tr.bannerColorHex)
                tournamentsArray.put(obj)
            }
            root.put("tournaments", tournamentsArray)

            // 4. Matches
            val matchesArray = JSONArray()
            for (m in matches) {
                val obj = JSONObject()
                obj.put("id", m.id)
                if (m.tournamentId != null) obj.put("tournamentId", m.tournamentId)
                obj.put("tournamentName", m.tournamentName)
                obj.put("venue", m.venue)
                obj.put("date", m.date)
                obj.put("format", m.format.name)
                obj.put("totalOvers", m.totalOvers)
                obj.put("status", m.status.name)
                obj.put("teamAId", m.teamAId)
                obj.put("teamBId", m.teamBId)
                obj.put("teamAName", m.teamAName)
                obj.put("teamBName", m.teamBName)
                obj.put("teamAShort", m.teamAShort)
                obj.put("teamBShort", m.teamBShort)
                obj.put("tossWinnerId", m.tossWinnerId)
                obj.put("tossDecision", m.tossDecision.name)
                obj.put("currentInningsIndex", m.currentInningsIndex)
                if (m.winnerTeamId != null) obj.put("winnerTeamId", m.winnerTeamId)
                obj.put("winDescription", m.winDescription)
                obj.put("isFreeHit", m.isFreeHit)
                obj.put("isDlsApplied", m.isDlsApplied)
                if (m.dlsOriginalOvers != null) obj.put("dlsOriginalOvers", m.dlsOriginalOvers)
                if (m.dlsRevisedOvers != null) obj.put("dlsRevisedOvers", m.dlsRevisedOvers)
                if (m.dlsRevisedTarget != null) obj.put("dlsRevisedTarget", m.dlsRevisedTarget)
                obj.put("dlsNotes", m.dlsNotes)

                // Innings 1
                obj.put("innings1", inningsToJson(m.innings1))
                // Innings 2
                obj.put("innings2", inningsToJson(m.innings2))

                matchesArray.put(obj)
            }
            root.put("matches", matchesArray)

            // 5. Deliveries
            val deliveriesObj = JSONObject()
            for ((key, delList) in deliveries) {
                val array = JSONArray()
                for (d in delList) {
                    val dObj = JSONObject()
                    dObj.put("id", d.id)
                    dObj.put("matchId", d.matchId)
                    dObj.put("inningsIndex", d.inningsIndex)
                    dObj.put("overNumber", d.overNumber)
                    dObj.put("ballInOver", d.ballInOver)
                    dObj.put("isLegal", d.isLegal)
                    dObj.put("strikerId", d.strikerId)
                    dObj.put("nonStrikerId", d.nonStrikerId)
                    dObj.put("bowlerId", d.bowlerId)
                    dObj.put("runsOffBat", d.runsOffBat)
                    dObj.put("extraType", d.extraType.name)
                    dObj.put("extraRuns", d.extraRuns)
                    dObj.put("isWicket", d.isWicket)
                    if (d.wicketType != null) dObj.put("wicketType", d.wicketType.name)
                    if (d.dismissedPlayerId != null) dObj.put("dismissedPlayerId", d.dismissedPlayerId)
                    if (d.fielderId != null) dObj.put("fielderId", d.fielderId)
                    if (d.shotAngle != null && d.shotAngle.isFinite()) dObj.put("shotAngle", d.shotAngle.toDouble())
                    if (d.shotDistance != null && d.shotDistance.isFinite()) dObj.put("shotDistance", d.shotDistance.toDouble())
                    if (!d.shotZone.isNullOrBlank()) dObj.put("shotZone", d.shotZone)
                    if (!d.pitchLength.isNullOrBlank()) dObj.put("pitchLength", d.pitchLength)
                    if (!d.pitchLine.isNullOrBlank()) dObj.put("pitchLine", d.pitchLine)
                    dObj.put("isFreeHit", d.isFreeHit)
                    dObj.put("timestamp", d.timestamp)
                    array.put(dObj)
                }
                deliveriesObj.put(key, array)
            }
            root.put("deliveries", deliveriesObj)

            // 6. Pending master registry sync queue & per-player sync states
            val pendingSyncArray = JSONArray()
            pendingMasterSyncIds.forEach { pendingSyncArray.put(it) }
            root.put("pendingMasterSyncIds", pendingSyncArray)

            val syncStatesObj = JSONObject()
            for ((pId, status) in playerSyncStates) {
                syncStatesObj.put(pId, status.name)
            }
            root.put("playerSyncStates", syncStatesObj)

            // Atomic file write using temporary file
            val jsonString = root.toString()
            FileOutputStream(tempFile).use { fos ->
                fos.write(jsonString.toByteArray(Charsets.UTF_8))
                fos.fd.sync()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            _storageError.value = null
            true
        } catch (e: Exception) {
            Log.e("CricketLocalStorage", "Error saving match records locally: ${e.message}", e)
            _storageError.value = "Failed to save match progress locally: ${e.localizedMessage}"
            false
        }
    }

    @Synchronized
    fun loadAll(): SavedData? {
        if (!targetFile.exists()) return null
        return try {
            val jsonString = targetFile.readText(Charsets.UTF_8)
            val root = JSONObject(jsonString)

            // 1. Teams
            val teams = mutableListOf<Team>()
            val teamsArray = root.optJSONArray("teams")
            if (teamsArray != null) {
                for (i in 0 until teamsArray.length()) {
                    val obj = teamsArray.getJSONObject(i)
                    teams.add(
                        Team(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            shortName = obj.optString("shortName", ""),
                            city = obj.optString("city", ""),
                            colorHex = obj.optString("colorHex", "#0F472A")
                        )
                    )
                }
            }

            // 2. Players
            val players = mutableListOf<Player>()
            val playersArray = root.optJSONArray("players")
            if (playersArray != null) {
                for (i in 0 until playersArray.length()) {
                    val obj = playersArray.getJSONObject(i)
                    val roleStr = obj.optString("role", PlayerRole.BATTER.name)
                    val role = try { PlayerRole.valueOf(roleStr) } catch (_: Exception) { PlayerRole.BATTER }
                    val historyList = mutableListOf<String>()
                    val historyArr = obj.optJSONArray("teamHistory")
                    if (historyArr != null) {
                        for (h in 0 until historyArr.length()) {
                            val item = historyArr.optString(h, "")
                            if (item.isNotBlank()) historyList.add(item)
                        }
                    }
                    val pId = obj.getString("id")
                    val pName = obj.getString("name")
                    val savedCode = obj.optString("publicCode", "")
                    players.add(
                        Player(
                            id = pId,
                            teamId = obj.optString("teamId", ""),
                            name = pName,
                            role = role,
                            battingStyle = obj.optString("battingStyle", "Right-hand bat"),
                            bowlingStyle = obj.optString("bowlingStyle", "Right-arm medium"),
                            isCaptain = obj.optBoolean("isCaptain", false),
                            isWicketKeeper = obj.optBoolean("isWicketKeeper", false),
                            publicCode = savedCode.ifBlank { generatePublicPlayerCode(pName, pId) },
                            teamHistory = historyList,
                            photoUrl = obj.optString("photoUrl", ""),
                            bio = obj.optString("bio", ""),
                            claimed = obj.optBoolean("claimed", false)
                        )
                    )
                }
            }

            // 3. Tournaments
            val tournaments = mutableListOf<Tournament>()
            val trArray = root.optJSONArray("tournaments")
            if (trArray != null) {
                for (i in 0 until trArray.length()) {
                    val obj = trArray.getJSONObject(i)
                    val formatStr = obj.optString("format", MatchFormat.T20.name)
                    val format = try { MatchFormat.valueOf(formatStr) } catch (_: Exception) { MatchFormat.T20 }
                    val partIds = mutableListOf<String>()
                    val pArray = obj.optJSONArray("participatingTeamIds")
                    if (pArray != null) {
                        for (j in 0 until pArray.length()) {
                            partIds.add(pArray.getString(j))
                        }
                    }
                    tournaments.add(
                        Tournament(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            shortCode = obj.optString("shortCode", ""),
                            edition = obj.optString("edition", "2026"),
                            description = obj.optString("description", ""),
                            venue = obj.optString("venue", "City Stadium"),
                            format = format,
                            totalOvers = obj.optInt("totalOvers", 20),
                            participatingTeamIds = partIds,
                            status = obj.optString("status", "ONGOING"),
                            bannerColorHex = obj.optString("bannerColorHex", "#00E676")
                        )
                    )
                }
            }

            // 4. Matches
            val matches = mutableListOf<CricketMatch>()
            val matchesArray = root.optJSONArray("matches")
            if (matchesArray != null) {
                for (i in 0 until matchesArray.length()) {
                    val obj = matchesArray.getJSONObject(i)
                    val format = try { MatchFormat.valueOf(obj.optString("format", MatchFormat.T20.name)) } catch (_: Exception) { MatchFormat.T20 }
                    val status = try { MatchStatus.valueOf(obj.optString("status", MatchStatus.LIVE.name)) } catch (_: Exception) { MatchStatus.LIVE }
                    val tossDec = try { TossDecision.valueOf(obj.optString("tossDecision", TossDecision.BAT.name)) } catch (_: Exception) { TossDecision.BAT }

                    val inn1Obj = obj.optJSONObject("innings1")
                    val inn1 = if (inn1Obj != null) jsonToInnings(inn1Obj) else MatchInnings()

                    val inn2Obj = obj.optJSONObject("innings2")
                    val inn2 = if (inn2Obj != null) jsonToInnings(inn2Obj) else MatchInnings()

                    matches.add(
                        CricketMatch(
                            id = obj.getString("id"),
                            tournamentId = if (obj.has("tournamentId")) obj.getString("tournamentId") else null,
                            tournamentName = obj.optString("tournamentName", "Summer Premier League"),
                            venue = obj.optString("venue", "City Stadium"),
                            date = obj.optString("date", "Today"),
                            format = format,
                            totalOvers = obj.optInt("totalOvers", 20),
                            status = status,
                            teamAId = obj.optString("teamAId", ""),
                            teamBId = obj.optString("teamBId", ""),
                            teamAName = obj.optString("teamAName", "Team A"),
                            teamBName = obj.optString("teamBName", "Team B"),
                            teamAShort = obj.optString("teamAShort", "TMA"),
                            teamBShort = obj.optString("teamBShort", "TMB"),
                            tossWinnerId = obj.optString("tossWinnerId", ""),
                            tossDecision = tossDec,
                            currentInningsIndex = obj.optInt("currentInningsIndex", 1),
                            innings1 = inn1,
                            innings2 = inn2,
                            winnerTeamId = if (obj.has("winnerTeamId")) obj.getString("winnerTeamId") else null,
                            winDescription = obj.optString("winDescription", ""),
                            isFreeHit = obj.optBoolean("isFreeHit", false),
                            isDlsApplied = obj.optBoolean("isDlsApplied", false),
                            dlsOriginalOvers = if (obj.has("dlsOriginalOvers")) obj.getInt("dlsOriginalOvers") else null,
                            dlsRevisedOvers = if (obj.has("dlsRevisedOvers")) obj.getInt("dlsRevisedOvers") else null,
                            dlsRevisedTarget = if (obj.has("dlsRevisedTarget")) obj.getInt("dlsRevisedTarget") else null,
                            dlsNotes = obj.optString("dlsNotes", "")
                        )
                    )
                }
            }

            // 5. Deliveries
            val deliveries = mutableMapOf<String, List<Delivery>>()
            val delObj = root.optJSONObject("deliveries")
            if (delObj != null) {
                val keys = delObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = delObj.getJSONArray(key)
                    val list = mutableListOf<Delivery>()
                    for (i in 0 until arr.length()) {
                        val d = arr.getJSONObject(i)
                        val extraType = try { ExtraType.valueOf(d.optString("extraType", ExtraType.NONE.name)) } catch (_: Exception) { ExtraType.NONE }
                        val wicketType = if (d.has("wicketType")) {
                            try { WicketType.valueOf(d.getString("wicketType")) } catch (_: Exception) { null }
                        } else null

                        list.add(
                            Delivery(
                                id = d.getString("id"),
                                matchId = d.getString("matchId"),
                                inningsIndex = d.optInt("inningsIndex", 1),
                                overNumber = d.optInt("overNumber", 0),
                                ballInOver = d.optInt("ballInOver", 1),
                                isLegal = d.optBoolean("isLegal", true),
                                strikerId = d.optString("strikerId", ""),
                                nonStrikerId = d.optString("nonStrikerId", ""),
                                bowlerId = d.optString("bowlerId", ""),
                                runsOffBat = d.optInt("runsOffBat", 0),
                                extraType = extraType,
                                extraRuns = d.optInt("extraRuns", 0),
                                isWicket = d.optBoolean("isWicket", false),
                                wicketType = wicketType,
                                dismissedPlayerId = if (d.has("dismissedPlayerId")) d.getString("dismissedPlayerId") else null,
                                fielderId = if (d.has("fielderId")) d.getString("fielderId") else null,
                                shotAngle = if (d.has("shotAngle") && !d.isNull("shotAngle")) d.optDouble("shotAngle", Double.NaN).toFloat().takeIf { it.isFinite() } else null,
                                shotDistance = if (d.has("shotDistance") && !d.isNull("shotDistance")) d.optDouble("shotDistance", Double.NaN).toFloat().takeIf { it.isFinite() } else null,
                                shotZone = if (d.has("shotZone") && !d.isNull("shotZone")) d.optString("shotZone", "").takeIf { it.isNotBlank() } else null,
                                pitchLength = if (d.has("pitchLength") && !d.isNull("pitchLength")) d.optString("pitchLength", "").takeIf { it.isNotBlank() } else null,
                                pitchLine = if (d.has("pitchLine") && !d.isNull("pitchLine")) d.optString("pitchLine", "").takeIf { it.isNotBlank() } else null,
                                isFreeHit = d.optBoolean("isFreeHit", false),
                                timestamp = d.optLong("timestamp", System.currentTimeMillis())
                            )
                        )
                    }
                    deliveries[key] = list
                }
            }

            // 6. Pending master registry sync queue & sync states (backwards compatible)
            val pendingMasterSyncIds = linkedSetOf<String>()
            val pendingArr = root.optJSONArray("pendingMasterSyncIds")
            if (pendingArr != null) {
                for (i in 0 until pendingArr.length()) {
                    val id = pendingArr.optString(i, "")
                    if (id.isNotBlank()) pendingMasterSyncIds.add(id)
                }
            }

            val playerSyncStates = mutableMapOf<String, PlayerSyncStatus>()
            val syncObj = root.optJSONObject("playerSyncStates")
            if (syncObj != null) {
                val keys = syncObj.keys()
                while (keys.hasNext()) {
                    val pId = keys.next()
                    val statusName = syncObj.optString(pId, "")
                    val parsed = try {
                        PlayerSyncStatus.valueOf(statusName)
                    } catch (_: Exception) {
                        PlayerSyncStatus.PENDING_SYNC
                    }
                    playerSyncStates[pId] = if (parsed == PlayerSyncStatus.SYNCING) {
                        PlayerSyncStatus.PENDING_SYNC
                    } else {
                        parsed
                    }
                }
            }

            _storageError.value = null
            SavedData(
                teams = teams,
                players = players,
                matches = matches,
                deliveries = deliveries,
                tournaments = tournaments,
                pendingMasterSyncIds = pendingMasterSyncIds,
                playerSyncStates = playerSyncStates
            )
        } catch (e: Exception) {
            Log.e("CricketLocalStorage", "Error reading match records locally: ${e.message}", e)
            _storageError.value = "Failed to load saved match progress: ${e.localizedMessage}. Preserving existing state."
            null
        }
    }

    private fun inningsToJson(inn: MatchInnings): JSONObject {
        val obj = JSONObject()
        obj.put("battingTeamId", inn.battingTeamId)
        obj.put("bowlingTeamId", inn.bowlingTeamId)
        obj.put("totalRuns", inn.totalRuns)
        obj.put("wickets", inn.wickets)
        obj.put("legalBalls", inn.legalBalls)
        obj.put("wides", inn.wides)
        obj.put("noBalls", inn.noBalls)
        obj.put("byes", inn.byes)
        obj.put("legByes", inn.legByes)
        obj.put("strikerId", inn.strikerId)
        obj.put("nonStrikerId", inn.nonStrikerId)
        obj.put("currentBowlerId", inn.currentBowlerId)
        obj.put("isCompleted", inn.isCompleted)
        if (inn.lastOverBowlerId != null) obj.put("lastOverBowlerId", inn.lastOverBowlerId)
        obj.put("mustChangeBowler", inn.mustChangeBowler)
        return obj
    }

    private fun jsonToInnings(obj: JSONObject): MatchInnings {
        return MatchInnings(
            battingTeamId = obj.optString("battingTeamId", ""),
            bowlingTeamId = obj.optString("bowlingTeamId", ""),
            totalRuns = obj.optInt("totalRuns", 0),
            wickets = obj.optInt("wickets", 0),
            legalBalls = obj.optInt("legalBalls", 0),
            wides = obj.optInt("wides", 0),
            noBalls = obj.optInt("noBalls", 0),
            byes = obj.optInt("byes", 0),
            legByes = obj.optInt("legByes", 0),
            strikerId = obj.optString("strikerId", ""),
            nonStrikerId = obj.optString("nonStrikerId", ""),
            currentBowlerId = obj.optString("currentBowlerId", ""),
            isCompleted = obj.optBoolean("isCompleted", false),
            lastOverBowlerId = if (obj.has("lastOverBowlerId")) obj.getString("lastOverBowlerId") else null,
            mustChangeBowler = obj.optBoolean("mustChangeBowler", false)
        )
    }
}
