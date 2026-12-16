package com.example.data.firestore

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

object FirestoreErrorHandler {

    private const val TAG = "FirestoreSecurityError"

    fun buildErrorJson(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        currentUid: String?
    ): String {
        val code = (error as? FirebaseFirestoreException)?.code?.name ?: error::class.java.simpleName
        return JSONObject().apply {
            put("error", error.localizedMessage ?: error.message ?: "Unknown Firestore error")
            put("code", code)
            put("operationType", operationType.value)
            put("path", path ?: JSONObject.NULL)
            put("userId", currentUid ?: JSONObject.NULL)
            put("isAuthenticated", !currentUid.isNullOrBlank())
        }.toString()
    }

    fun logError(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        currentUid: String?
    ): String {
        val json = buildErrorJson(error, operationType, path, currentUid)
        Log.e(TAG, json, error)
        return json
    }

    fun throwHandled(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        currentUid: String?
    ): Nothing {
        val json = logError(error, operationType, path, currentUid)
        throw IllegalStateException("Firestore Error: $json", error)
    }
}
