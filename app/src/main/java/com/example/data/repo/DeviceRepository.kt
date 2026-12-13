package com.example.data.repo

import android.content.Context
import com.example.R
import com.example.data.model.Device
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DeviceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeDevices(userId: String): Flow<List<Device>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/devices"
        emitAll(
            db.collection("users").document(userId).collection("devices")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Device::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDevice(userId: String, deviceId: String): Flow<Device?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        require(deviceId.isNotBlank()) { "Device ID must not be blank" }
        val path = "users/$userId/devices/$deviceId"
        emitAll(
            db.collection("users").document(userId).collection("devices").document(deviceId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            Device::class.java,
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

    suspend fun add(userId: String, device: Device): WriteResult {
        val signedUid = auth.currentUser?.uid
            ?: return WriteResult.Failure(R.string.err_permission)
        if (signedUid != userId) {
            return WriteResult.Failure(R.string.err_permission)
        }
        val ref = db.collection("users").document(userId).collection("devices").document()
        val payload = mapOf(
            "name" to device.name.trim(),
            "category" to device.category,
            "watt" to device.watt,
            "quantity" to device.quantity,
            "hoursPerDay" to device.hoursPerDay,
            "daysPerMonth" to device.daysPerMonth.coerceIn(1, 31),
            "standbyWatt" to device.standbyWatt.coerceIn(0.0, device.watt.toDouble()),
            "notes" to device.notes.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return runWrite(path = ref.path, operationType = OperationType.CREATE) {
            ref.set(payload).await()
        }
    }

    suspend fun restore(userId: String, device: Device): WriteResult {
        val signedUid = auth.currentUser?.uid
            ?: return WriteResult.Failure(R.string.err_permission)
        if (signedUid != userId || device.id.isBlank()) {
            return WriteResult.Failure(R.string.err_permission)
        }
        val ref = db.collection("users").document(userId).collection("devices").document(device.id)
        val payload = mapOf(
            "name" to device.name.trim(),
            "category" to device.category,
            "watt" to device.watt,
            "quantity" to device.quantity,
            "hoursPerDay" to device.hoursPerDay,
            "daysPerMonth" to device.daysPerMonth.coerceIn(1, 31),
            "standbyWatt" to device.standbyWatt.coerceIn(0.0, device.watt.toDouble()),
            "notes" to device.notes.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return runWrite(path = ref.path, operationType = OperationType.CREATE) {
            ref.set(payload).await()
        }
    }

    suspend fun update(userId: String, device: Device): WriteResult {
        val signedUid = auth.currentUser?.uid
            ?: return WriteResult.Failure(R.string.err_permission)
        if (signedUid != userId || device.id.isBlank()) {
            return WriteResult.Failure(R.string.err_permission)
        }
        val ref = db.collection("users").document(userId).collection("devices").document(device.id)
        val updates = mapOf(
            "name" to device.name.trim(),
            "category" to device.category,
            "watt" to device.watt,
            "quantity" to device.quantity,
            "hoursPerDay" to device.hoursPerDay,
            "daysPerMonth" to device.daysPerMonth.coerceIn(1, 31),
            "standbyWatt" to device.standbyWatt.coerceIn(0.0, device.watt.toDouble()),
            "notes" to device.notes.trim().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return runWrite(path = ref.path, operationType = OperationType.UPDATE) {
            ref.update(updates).await()
        }
    }

    suspend fun updateHours(userId: String, deviceId: String, hoursPerDay: Double): WriteResult {
        val signedUid = auth.currentUser?.uid
            ?: return WriteResult.Failure(R.string.err_permission)
        if (signedUid != userId || deviceId.isBlank()) {
            return WriteResult.Failure(R.string.err_permission)
        }
        val ref = db.collection("users").document(userId).collection("devices").document(deviceId)
        val updates = mapOf(
            "hoursPerDay" to hoursPerDay,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return runWrite(path = ref.path, operationType = OperationType.UPDATE) {
            ref.update(updates).await()
        }
    }

    suspend fun delete(userId: String, deviceId: String): WriteResult {
        val signedUid = auth.currentUser?.uid
            ?: return WriteResult.Failure(R.string.err_permission)
        if (signedUid != userId || deviceId.isBlank()) {
            return WriteResult.Failure(R.string.err_permission)
        }
        val ref = db.collection("users").document(userId).collection("devices").document(deviceId)
        return runWrite(path = ref.path, operationType = OperationType.DELETE) {
            ref.delete().await()
        }
    }
}
