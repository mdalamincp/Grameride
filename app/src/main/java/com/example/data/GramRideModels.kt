package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VehicleType {
    RICKSHAW,
    CNG,
    PRIVATE_CAR;

    companion object {
        fun fromRaw(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: CNG
    }
}

enum class AvailabilityStatus {
    AVAILABLE,
    ON_TRIP,
    OFFLINE;

    companion object {
        fun fromRaw(raw: String?): AvailabilityStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

@Keep
@IgnoreExtraProperties
data class DriverListing(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val driverName: String = "",
    val standPhone: String = "",
    val vehicleType: String = VehicleType.CNG.name,
    val standName: String = "",
    val vehicleLabel: String = "",
    val seatCount: Long = 3L,
    val fareNote: String = "",
    val routeNote: String = "",
    val availability: String = AvailabilityStatus.AVAILABLE.name,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedVehicleType: VehicleType
        get() = VehicleType.fromRaw(vehicleType)

    val parsedAvailability: AvailabilityStatus
        get() = AvailabilityStatus.fromRaw(availability)
}

@Keep
@IgnoreExtraProperties
data class CallLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val standPhone: String = "",
    val vehicleType: String = VehicleType.CNG.name,
    val standName: String = "",
    val pickupNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedVehicleType: VehicleType
        get() = VehicleType.fromRaw(vehicleType)
}

@Keep
@IgnoreExtraProperties
data class FavoriteDriver(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverName: String = "",
    val standPhone: String = "",
    val vehicleType: String = VehicleType.CNG.name,
    val standName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedVehicleType: VehicleType
        get() = VehicleType.fromRaw(vehicleType)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
