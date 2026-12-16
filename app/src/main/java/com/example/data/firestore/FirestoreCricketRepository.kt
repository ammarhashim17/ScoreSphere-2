package com.example.data.firestore

import android.util.Log
import com.example.model.*
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreCricketRepository(private val firestore: FirebaseFirestore?) {

    private val tag = "FirestoreCricketRepo"
    private val bootstrapAdminEmail = "ammar.cm253689@gmail.com"

    suspend fun saveMatch(match: CricketMatch, userId: String): Boolean {
        if (firestore == null || userId.isBlank()) return false
        val path = "users/$userId/matches/${match.id}"
        return try {
            val data = match.toFirestoreMap(userId)
            firestore.collection("users").document(userId)
                .collection("matches").document(match.id)
                .set(data, SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.WRITE, path, userId)
            false
        }
    }

    suspend fun saveDelivery(delivery: Delivery, userId: String): Boolean {
        if (firestore == null || userId.isBlank()) return false
        val path = "users/$userId/matches/${delivery.matchId}/deliveries/${delivery.id}"
        return try {
            val data = delivery.toFirestoreMap(userId)
            firestore.collection("users").document(userId)
                .collection("matches").document(delivery.matchId)
                .collection("deliveries").document(delivery.id)
                .set(data, SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.WRITE, path, userId)
            false
        }
    }

    suspend fun saveDeliveriesBatch(matchId: String, deliveries: List<Delivery>, userId: String): Boolean {
        if (firestore == null || userId.isBlank() || deliveries.isEmpty()) return false
        val path = "users/$userId/matches/$matchId/deliveries"
        return try {
            val batch = firestore.batch()
            for (delivery in deliveries) {
                val docRef = firestore.collection("users").document(userId)
                    .collection("matches").document(matchId)
                    .collection("deliveries").document(delivery.id)
                batch.set(docRef, delivery.toFirestoreMap(userId), SetOptions.merge())
            }
            batch.commit().await()
            true
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.WRITE, path, userId)
            false
        }
    }

    suspend fun getMatches(userId: String): List<CricketMatch> {
        if (firestore == null || userId.isBlank()) return emptyList()
        val path = "users/$userId/matches"
        return try {
            val snapshot = firestore.collection("users").document(userId)
                .collection("matches").get().await()

            snapshot.documents.mapNotNull { doc ->
                try {
                    val firestoreDoc = doc.toObject(FirestoreMatchDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                    firestoreDoc?.copy(matchId = doc.id)?.toCricketMatch()
                } catch (e: Exception) {
                    Log.w(tag, "Failed to deserialize match ${doc.id}: ${e.message}")
                    null
                }
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.LIST, path, userId)
            emptyList()
        }
    }

    suspend fun getDeliveriesForMatch(matchId: String, userId: String): List<Delivery> {
        if (firestore == null || userId.isBlank() || matchId.isBlank()) return emptyList()
        val path = "users/$userId/matches/$matchId/deliveries"
        return try {
            val snapshot = firestore.collection("users").document(userId)
                .collection("matches").document(matchId)
                .collection("deliveries").get().await()

            snapshot.documents.mapNotNull { doc ->
                try {
                    val firestoreDoc = doc.toObject(FirestoreDeliveryDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                    firestoreDoc?.copy(deliveryId = doc.id, matchId = matchId)?.toDelivery()
                } catch (e: Exception) {
                    Log.w(tag, "Failed to deserialize delivery ${doc.id}: ${e.message}")
                    null
                }
            }.sortedWith(compareBy({ it.inningsIndex }, { it.overNumber }, { it.ballInOver }))
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.LIST, path, userId)
            emptyList()
        }
    }

    suspend fun deleteMatch(matchId: String, userId: String): Boolean {
        if (firestore == null || userId.isBlank() || matchId.isBlank()) return false
        val path = "users/$userId/matches/$matchId"
        return try {
            firestore.collection("users").document(userId)
                .collection("matches").document(matchId)
                .delete()
                .await()
            true
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.DELETE, path, userId)
            false
        }
    }

    fun observeMatches(userId: String): Flow<List<CricketMatch>> = callbackFlow {
        if (firestore == null || userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$userId/matches"
        val registration = firestore.collection("users").document(userId)
            .collection("matches")
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.logError(error, OperationType.LIST, path, userId)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val matches = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(FirestoreMatchDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                                ?.copy(matchId = doc.id)
                                ?.toCricketMatch()
                        } catch (_: Exception) {
                            null
                        }
                    }
                    trySend(matches)
                }
            }

        awaitClose { registration.remove() }
    }

    // =========================================================
    // Account Role & Claim Ownership Initialization
    // =========================================================

    suspend fun fetchOrInitUserAccount(user: FirebaseUser): UserAccount {
        val fallbackRole = if (user.email.equals(bootstrapAdminEmail, ignoreCase = true) && user.isEmailVerified) {
            UserRole.ADMIN
        } else {
            UserRole.SCORER
        }
        if (firestore == null) {
            return UserAccount(
                userId = user.uid,
                displayName = user.displayName ?: "ScoreSphere User",
                email = user.email ?: "",
                role = fallbackRole
            )
        }

        val userPath = "users/${user.uid}"
        return try {
            val userRef = firestore.collection("users").document(user.uid)
            val adminRef = firestore.collection("admins").document(user.uid)

            val snap = userRef.get().await()
            val adminSnap = try { adminRef.get().await() } catch (_: Exception) { null }
            val isAdminDoc = adminSnap?.exists() == true ||
                (user.email.equals(bootstrapAdminEmail, ignoreCase = true) && user.isEmailVerified)

            if (snap.exists()) {
                val dto = snap.toObject(FirestoreUserDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                dto?.copy(userId = snap.id)?.toUserAccount(isAdminDoc)
                    ?: UserAccount(userId = user.uid, displayName = user.displayName ?: "User", email = user.email ?: "", role = fallbackRole)
            } else {
                val initialRole = if (isAdminDoc) "ADMIN" else "SCORER"
                val newUser = hashMapOf(
                    "userId" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "ScoreSphere User"),
                    "email" to (user.email ?: ""),
                    "role" to initialRole,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(newUser).await()
                UserAccount(
                    userId = user.uid,
                    displayName = newUser["displayName"] as String,
                    email = user.email ?: "",
                    role = if (isAdminDoc) UserRole.ADMIN else UserRole.SCORER
                )
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.GET, userPath, user.uid)
            UserAccount(
                userId = user.uid,
                displayName = user.displayName ?: "ScoreSphere User",
                email = user.email ?: "",
                role = fallbackRole
            )
        }
    }

    // =========================================================
    // Public Player Statistics (Unauthenticated-Safe, Zero-PII)
    // =========================================================

    fun observePublicPlayerStats(): Flow<List<PlayerProfile>> = callbackFlow {
        if (firestore == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "publicPlayerStats"
        val registration = firestore.collection("publicPlayerStats")
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.logError(error, OperationType.LIST, path, null)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val profiles = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(FirestorePublicPlayerDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                                ?.copy(playerId = doc.id)
                                ?.toPlayerProfile()
                        } catch (e: Exception) {
                            Log.w(tag, "Skipped invalid public player doc ${doc.id}: ${e.message}")
                            null
                        }
                    }
                    trySend(profiles)
                }
            }

        awaitClose { registration.remove() }
    }

    suspend fun getPublicPlayerProfile(playerIdOrCode: String): PlayerProfile? {
        if (firestore == null || playerIdOrCode.isBlank()) return null
        val key = playerIdOrCode.trim()
        return try {
            val directSnap = firestore.collection("publicPlayerStats").document(key).get().await()
            val targetDoc = if (directSnap.exists()) {
                directSnap
            } else {
                val querySnap = firestore.collection("publicPlayerStats")
                    .whereEqualTo("publicCode", key.uppercase())
                    .limit(1)
                    .get()
                    .await()
                querySnap.documents.firstOrNull()
            } ?: return null

            val publicDto = targetDoc.toObject(FirestorePublicPlayerDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                ?.copy(playerId = targetDoc.id)
                ?: return null

            val historySnap = firestore.collection("publicPlayerStats")
                .document(targetDoc.id)
                .collection("matchHistory")
                .get()
                .await()

            val historyList = historySnap.documents.mapNotNull { hDoc ->
                try {
                    hDoc.toObject(FirestorePublicMatchHistoryDocument::class.java, ServerTimestampBehavior.ESTIMATE)
                        ?.copy(matchId = hDoc.id)
                        ?.toPlayerMatchPerformance()
                } catch (_: Exception) {
                    null
                }
            }

            publicDto.toPlayerProfile(historyList)
        } catch (e: Exception) {
            FirestoreErrorHandler.logError(e, OperationType.GET, "publicPlayerStats/$key", null)
            null
        }
    }

    suspend fun updateClaimedOwnerBio(
        playerId: String,
        currentUid: String,
        battingStyle: String,
        bowlingStyle: String,
        bio: String,
        photoUrl: String
    ): Result<Unit> {
        if (firestore == null || playerId.isBlank() || currentUid.isBlank()) {
            return Result.failure(IllegalStateException("Must be signed in to update claimed profile."))
        }
        val path = "players/$playerId"
        return try {
            val updateMap = hashMapOf<String, Any>(
                "battingStyle" to battingStyle.trim().take(60),
                "bowlingStyle" to bowlingStyle.trim().take(60),
                "bio" to bio.trim().take(500),
                "photoUrl" to photoUrl.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("players").document(playerId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.logError(e, OperationType.UPDATE, path, currentUid)
            Result.failure(IllegalStateException(e.localizedMessage ?: msg, e))
        }
    }

    /**
     * Fallback master-player registration used ONLY when the Cloud Function endpoint is not yet deployed (HTTP 404).
     * Strictly complies with `firestore.rules` `players/{playerId}` create rules for Managers/Admins.
     * Preserves any existing master record without overwriting ownership or stats.
     */
    suspend fun createMasterPlayerIfAbsent(
        player: Player,
        team: Team?,
        managerUid: String
    ): Result<Boolean> {
        if (firestore == null || player.id.isBlank() || managerUid.isBlank()) {
            return Result.failure(IllegalStateException("Firestore unavailable or unauthenticated."))
        }
        val path = "players/${player.id}"
        return try {
            val docRef = firestore.collection("players").document(player.id)
            val snap = docRef.get().await()
            if (snap.exists()) {
                return Result.success(true)
            }
            val teamName = team?.name?.takeIf { it.isNotBlank() } ?: "Independent Squad"
            val teamShort = team?.shortName?.takeIf { it.isNotBlank() } ?: teamName.take(3).uppercase()
            val teamHistory = (player.teamHistory + listOf(teamName))
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(30)

            val masterPayload = hashMapOf<String, Any?>(
                "playerId" to player.id,
                "publicCode" to player.displayPlayerId.take(32),
                "name" to player.name.trim().take(80),
                "nameLower" to player.name.trim().lowercase().take(80),
                "teamId" to player.teamId.take(128),
                "teamName" to teamName.take(100),
                "teamShort" to teamShort.take(12),
                "teamHistory" to teamHistory,
                "role" to player.role.name,
                "battingStyle" to player.battingStyle.take(60),
                "bowlingStyle" to player.bowlingStyle.take(60),
                "isCaptain" to player.isCaptain,
                "isWicketKeeper" to player.isWicketKeeper,
                "photoUrl" to player.photoUrl.take(500),
                "bio" to player.bio.take(500),
                "managerUid" to managerUid,
                "linkedUserUid" to null,
                "claimed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(masterPayload).await()
            Result.success(true)
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.logError(e, OperationType.CREATE, path, managerUid)
            Result.failure(IllegalStateException(e.localizedMessage ?: msg, e))
        }
    }
}
