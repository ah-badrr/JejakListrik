package com.example.data.repo

import android.content.Context
import com.example.R
import com.example.data.model.BillingMode
import com.example.data.model.UserProfile
import com.example.domain.TariffPresets
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialProfile(
        uid: String,
        displayName: String?,
        email: String?
    ): WriteResult {
        val path = "users/$uid"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            val existing = withTimeoutOrNull(4_000L) {
                docRef.get().await()
            }
            if (existing != null && existing.exists()) {
                return WriteResult.Success
            }
            val safeName = displayName?.trim()?.take(40)?.ifBlank { "Pengguna" } ?: "Pengguna"
            val safeEmail = email?.trim()?.ifBlank { "pengguna@jejaklistrik.id" } ?: "pengguna@jejaklistrik.id"
            val payload = mapOf(
                "name" to safeName,
                "email" to safeEmail,
                "powerPresetKey" to TariffPresets.DEFAULT_KEY,
                "tariffPerKwh" to 1444.70,
                "billingMode" to BillingMode.PRABAYAR.name,
                "monthlyTargetKwh" to 150.0,
                "monthlyBudgetRp" to 250_000.0,
                "emissionFactor" to 0.87,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runWrite(path = path, operationType = OperationType.CREATE) {
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            WriteResult.Failure(com.example.util.ErrorMapper.toMessageRes(e))
        }
    }

    suspend fun saveProfile(userId: String, profile: UserProfile): WriteResult {
        val path = "users/$userId"
        return try {
            val signedUid = requireUserId()
            check(signedUid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(userId)
            val existing = withTimeoutOrNull(3_000L) { docRef.get().await() }
            val writeResult = if (existing != null && existing.exists()) {
                val updates = mapOf(
                    "name" to profile.name.trim(),
                    "powerPresetKey" to profile.powerPresetKey,
                    "tariffPerKwh" to profile.tariffPerKwh,
                    "billingMode" to profile.billingMode,
                    "monthlyTargetKwh" to profile.monthlyTargetKwh,
                    "monthlyBudgetRp" to profile.monthlyBudgetRp,
                    "emissionFactor" to profile.emissionFactor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runWrite(path = path, operationType = OperationType.UPDATE) {
                    docRef.update(updates).await()
                }
            } else {
                val safeEmail = profile.email.trim().ifBlank {
                    auth.currentUser?.email ?: "pengguna@jejaklistrik.id"
                }
                val payload = mapOf(
                    "name" to profile.name.trim(),
                    "email" to safeEmail,
                    "powerPresetKey" to profile.powerPresetKey,
                    "tariffPerKwh" to profile.tariffPerKwh,
                    "billingMode" to profile.billingMode,
                    "monthlyTargetKwh" to profile.monthlyTargetKwh,
                    "monthlyBudgetRp" to profile.monthlyBudgetRp,
                    "emissionFactor" to profile.emissionFactor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runWrite(path = path, operationType = OperationType.CREATE) {
                    docRef.set(payload).await()
                }
            }
            if (writeResult is WriteResult.Success) {
                try {
                    auth.currentUser?.updateProfile(
                        userProfileChangeRequest { displayName = profile.name.trim() }
                    )?.await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort Auth profile display name sync
                }
            }
            writeResult
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            WriteResult.Failure(com.example.util.ErrorMapper.toMessageRes(e))
        }
    }
}
