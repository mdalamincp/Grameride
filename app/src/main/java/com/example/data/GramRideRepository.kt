package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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

class GramRideRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observePublishedDrivers(): Flow<List<DriverListing>> = flow {
        val uid = requireUserId()
        val path = "drivers"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DriverListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<DriverListing> {
                            when (it.parsedAvailability) {
                                AvailabilityStatus.AVAILABLE -> 0
                                AvailabilityStatus.ON_TRIP -> 1
                                AvailabilityStatus.OFFLINE -> 2
                            }
                        }.thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyDrivers(ownerUid: String): Flow<List<DriverListing>> = flow {
        val uid = requireUserId()
        check(uid == ownerUid) { "Signed-in user mismatch" }
        val path = "drivers"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DriverListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCallLogs(userId: String): Flow<List<CallLogEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/callLogs"
        emitAll(
            db.collection("users").document(userId).collection("callLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CallLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteDriver>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FavoriteDriver::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveDriverProfile(
        existingId: String?,
        driverName: String,
        standPhone: String,
        vehicleType: VehicleType,
        standName: String,
        vehicleLabel: String,
        seatCount: Long,
        fareNote: String,
        routeNote: String,
        availability: AvailabilityStatus,
        published: Boolean,
    ): Result<Unit> {
        var docPath = "drivers"
        return try {
            val uid = requireUserId()
            val cleanName = driverName.trim()
            val cleanPhone = standPhone.trim()
            val cleanStand = standName.trim()
            val cleanLabel = vehicleLabel.trim().take(40)
            val cleanFare = fareNote.trim().take(60)
            val cleanRoute = routeNote.trim().take(120)

            require(cleanName.length in 2..60) { "Driver name must be 2–60 characters." }
            require(cleanPhone.length in 6..20 && PHONE_REGEX.matches(cleanPhone)) {
                "Enter a valid mobile number (6–20 digits)."
            }
            require(cleanStand.length in 2..80) { "Stand or village name must be 2–80 characters." }
            require(seatCount in 1L..12L) { "Seat count must be between 1 and 12." }

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection("drivers").document()
                docPath = docRef.path
                val payload = mapOf<String, Any?>(
                    "ownerUid" to uid,
                    "driverName" to cleanName,
                    "standPhone" to cleanPhone,
                    "vehicleType" to vehicleType.name,
                    "standName" to cleanStand,
                    "vehicleLabel" to cleanLabel,
                    "seatCount" to seatCount,
                    "fareNote" to cleanFare,
                    "routeNote" to cleanRoute,
                    "availability" to availability.name,
                    "published" to published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = db.collection("drivers").document(existingId)
                docPath = docRef.path
                val updatePayload = mapOf<String, Any?>(
                    "driverName" to cleanName,
                    "standPhone" to cleanPhone,
                    "vehicleType" to vehicleType.name,
                    "standName" to cleanStand,
                    "vehicleLabel" to cleanLabel,
                    "seatCount" to seatCount,
                    "fareNote" to cleanFare,
                    "routeNote" to cleanRoute,
                    "availability" to availability.name,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateDriverAvailability(
        driverId: String,
        availability: AvailabilityStatus,
        published: Boolean,
    ): Result<Unit> {
        val docPath = "drivers/$driverId"
        return try {
            requireUserId()
            require(driverId.isNotBlank()) { "Driver ID cannot be blank" }
            db.collection("drivers").document(driverId)
                .update(
                    mapOf(
                        "availability" to availability.name,
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDriverProfile(driverId: String): Result<Unit> {
        val docPath = "drivers/$driverId"
        return try {
            requireUserId()
            require(driverId.isNotBlank()) { "Driver ID cannot be blank" }
            db.collection("drivers").document(driverId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logDriverCall(driver: DriverListing, pickupNote: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/callLogs"
        return try {
            val uid = requireUserId()
            require(driver.id.isNotBlank()) { "Driver ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("callLogs").document()
            docPath = docRef.path
            val cleanNote = pickupNote.trim().take(120)
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "driverId" to driver.id,
                "driverName" to driver.driverName.take(60).ifBlank { "Driver" },
                "standPhone" to driver.standPhone.take(20),
                "vehicleType" to driver.parsedVehicleType.name,
                "standName" to driver.standName.take(80).ifBlank { "Village Stand" },
                "pickupNote" to cleanNote.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCallLog(callId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "users/$uid/callLogs/$callId"
        return try {
            val activeUid = requireUserId()
            require(callId.isNotBlank()) { "Call log ID cannot be blank" }
            db.collection("users").document(activeUid).collection("callLogs").document(callId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        driverId: String,
        driverName: String,
        standPhone: String,
        vehicleType: VehicleType,
        standName: String,
        currentlyFavorite: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "users/$uid/favorites/$driverId"
        return try {
            val activeUid = requireUserId()
            require(driverId.isNotBlank()) { "Driver ID cannot be blank" }
            val docRef = db.collection("users").document(activeUid)
                .collection("favorites").document(driverId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to activeUid,
                    "driverName" to driverName.take(60).ifBlank { "Driver" },
                    "standPhone" to standPhone.take(20),
                    "vehicleType" to vehicleType.name,
                    "standName" to standName.take(80).ifBlank { "Village Stand" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyFavorite) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    companion object {
        val PHONE_REGEX = Regex("^[0-9+\\-\\s]+$")
    }
}
