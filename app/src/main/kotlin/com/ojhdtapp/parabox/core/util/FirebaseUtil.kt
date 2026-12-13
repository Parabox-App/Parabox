package com.ojhdtapp.parabox.core.util

import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.QuerySnapshot
import com.ojhdtapp.parabox.domain.model.ChangeLog
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object FirebaseUtil {
    const val FIRE_STORE_CONFIG = "config"
    const val FIRE_STORE_CHANGELOG = "change_log"

    val firestore by lazy {
        Firebase.firestore
    }

    suspend fun getChangeLogFromFireStore(): List<ChangeLog> {
        val snapshot = suspendCancellableCoroutine<QuerySnapshot> { continuation ->
            firestore.collection(FIRE_STORE_CHANGELOG)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        continuation.resume(task.result)
                    } else {
                        continuation.resumeWithException(task.exception ?: IllegalStateException("Changelog request cancelled"))
                    }
                }
        }
        // Decode inside the caller's coroutine so malformed documents reach its error state.
        return snapshot.documents.mapNotNull { it.toObject(ChangeLog::class.java) }
    }
}
