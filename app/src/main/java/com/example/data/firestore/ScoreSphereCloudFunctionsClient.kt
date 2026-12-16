package com.example.data.firestore

import com.example.model.GuestPlayerSyncResult
import com.example.model.IssuedClaimCodeResult
import com.example.model.PlayerRole
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CloudFunctionException(
    val httpCode: Int,
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

interface MasterPlayerCloudGateway {
    suspend fun createGuestPlayer(
        playerId: String,
        publicCode: String,
        name: String,
        teamId: String,
        teamName: String,
        teamShort: String,
        teamHistory: List<String>,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        isCaptain: Boolean,
        isWicketKeeper: Boolean,
        bio: String
    ): Result<GuestPlayerSyncResult>

    suspend fun recalculateMatchStats(
        matchId: String,
        scorerUid: String,
        squadTeamMap: Map<String, String>
    ): Result<Unit>
}

class ScoreSphereCloudFunctionsClient(
    private val auth: FirebaseAuth?,
    private val projectId: String = "gen-lang-client-0500436412",
    private val region: String = "us-central1"
) : MasterPlayerCloudGateway {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun functionUrl(name: String): String =
        "https://$region-$projectId.cloudfunctions.net/$name"

    private suspend fun callAuthenticatedFunction(
        functionName: String,
        payload: JSONObject
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val currentUser = auth?.currentUser
            ?: return@withContext Result.failure(CloudFunctionException(401, "Please sign in with Google first."))

        val token = try {
            currentUser.getIdToken(false).await()?.token
        } catch (e: Exception) {
            return@withContext Result.failure(
                CloudFunctionException(401, "Failed to verify auth session: ${e.localizedMessage}", e)
            )
        }
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(CloudFunctionException(401, "Missing authentication token."))
        }

        val body = JSONObject().put("data", payload).toString().toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(functionUrl(functionName))
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val parsed = try {
                    if (rawBody.isNotBlank()) JSONObject(rawBody) else JSONObject()
                } catch (_: Exception) {
                    JSONObject()
                }

                if (response.isSuccessful) {
                    val resultObj = parsed.optJSONObject("result") ?: parsed
                    Result.success(resultObj)
                } else {
                    val errObj = parsed.optJSONObject("error")
                    val serverMsg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                    val friendly = when {
                        response.code == 404 ->
                            "Cloud Function '$functionName' is not deployed yet. Deploy `/functions` using Firebase CLI (`firebase deploy --only functions`)."
                        serverMsg != null -> serverMsg
                        else -> "Server request failed (HTTP ${response.code})."
                    }
                    Result.failure(CloudFunctionException(response.code, friendly))
                }
            }
        } catch (e: Exception) {
            Result.failure(
                CloudFunctionException(
                    0,
                    "Unable to reach Cloud Function '$functionName': ${e.localizedMessage ?: "network error"}.",
                    e
                )
            )
        }
    }

    override suspend fun createGuestPlayer(
        playerId: String,
        publicCode: String,
        name: String,
        teamId: String,
        teamName: String,
        teamShort: String,
        teamHistory: List<String>,
        role: PlayerRole,
        battingStyle: String,
        bowlingStyle: String,
        isCaptain: Boolean,
        isWicketKeeper: Boolean,
        bio: String
    ): Result<GuestPlayerSyncResult> {
        val historyArr = JSONArray()
        teamHistory.filter { it.isNotBlank() }.distinct().forEach { historyArr.put(it) }

        val payload = JSONObject().apply {
            put("playerId", playerId)
            if (publicCode.isNotBlank()) put("publicCode", publicCode)
            put("name", name)
            put("teamId", teamId)
            put("teamName", teamName)
            put("teamShort", teamShort)
            put("teamHistory", historyArr)
            put("role", role.name)
            put("battingStyle", battingStyle)
            put("bowlingStyle", bowlingStyle)
            put("isCaptain", isCaptain)
            put("isWicketKeeper", isWicketKeeper)
            put("bio", bio)
        }
        return callAuthenticatedFunction("createGuestPlayer", payload).map { res ->
            GuestPlayerSyncResult(
                playerId = res.optString("playerId", playerId),
                publicCode = res.optString("publicCode", publicCode),
                claimed = res.optBoolean("claimed", false),
                alreadyExisted = res.optBoolean("alreadyExisted", false)
            )
        }
    }

    suspend fun issueClaimCode(playerId: String, expiresInHours: Int = 24): Result<IssuedClaimCodeResult> {
        val payload = JSONObject().apply {
            put("playerId", playerId)
            put("expiresInHours", expiresInHours)
        }
        return callAuthenticatedFunction("issueClaimCode", payload).map { res ->
            IssuedClaimCodeResult(
                claimId = res.optString("claimId", ""),
                playerId = res.optString("playerId", playerId),
                publicCode = res.optString("publicCode", ""),
                claimCode = res.optString("claimCode", ""),
                expiresAtMs = res.optLong("expiresAtMs", 0L)
            )
        }
    }

    suspend fun claimPlayerProfile(playerId: String, claimCode: String): Result<Pair<String, String>> {
        val payload = JSONObject().apply {
            put("playerId", playerId)
            put("claimCode", claimCode.trim())
        }
        return callAuthenticatedFunction("claimPlayerProfile", payload).map { res ->
            res.optString("playerId", playerId) to res.optString("publicCode", "")
        }
    }

    suspend fun setUserRole(targetUserId: String, role: UserRole): Result<Unit> {
        val payload = JSONObject().apply {
            put("targetUserId", targetUserId)
            put("role", role.name)
        }
        return callAuthenticatedFunction("setUserRole", payload).map { }
    }

    override suspend fun recalculateMatchStats(
        matchId: String,
        scorerUid: String,
        squadTeamMap: Map<String, String>
    ): Result<Unit> {
        val mapObj = JSONObject()
        for ((k, v) in squadTeamMap) {
            mapObj.put(k, v)
        }
        val payload = JSONObject().apply {
            put("matchId", matchId)
            put("scorerUid", scorerUid)
            put("squadTeamMap", mapObj)
        }
        return callAuthenticatedFunction("recalculateMatchStats", payload).map { }
    }
}

