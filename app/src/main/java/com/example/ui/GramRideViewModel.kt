package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvailabilityStatus
import com.example.data.CallLogEntry
import com.example.data.DriverListing
import com.example.data.FavoriteDriver
import com.example.data.GramRideRepository
import com.example.data.UiState
import com.example.data.VehicleType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RideFilterState(
    val searchQuery: String = "",
    val selectedVehicleType: VehicleType? = null,
    val selectedStand: String? = null,
    val availableOnly: Boolean = false,
)

class GramRideViewModel(
    private val repository: GramRideRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _filterState = MutableStateFlow(RideFilterState())
    val filterState: StateFlow<RideFilterState> = _filterState.asStateFlow()

    private val _actionMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val actionMessage = _actionMessage.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val publishedDriversState: StateFlow<UiState<List<DriverListing>>> =
        repository.observePublishedDrivers()
            .map<List<DriverListing>, UiState<List<DriverListing>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing published drivers", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load village drivers"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val myDriversState: StateFlow<UiState<List<DriverListing>>> =
        repository.observeMyDrivers(currentUserId)
            .map<List<DriverListing>, UiState<List<DriverListing>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing my driver profiles", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load your vehicles"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val callLogsState: StateFlow<UiState<List<CallLogEntry>>> =
        repository.observeCallLogs(currentUserId)
            .map<List<CallLogEntry>, UiState<List<CallLogEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing call logs", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load call history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val favoritesState: StateFlow<UiState<List<FavoriteDriver>>> =
        repository.observeFavorites(currentUserId)
            .map<List<FavoriteDriver>, UiState<List<FavoriteDriver>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing favorite drivers", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load saved drivers"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val filteredDrivers: StateFlow<List<DriverListing>> =
        combine(publishedDriversState, _filterState) { driversUi, filter ->
            val drivers = (driversUi as? UiState.Success)?.data ?: emptyList()
            val query = filter.searchQuery.trim().lowercase()
            drivers.filter { driver ->
                val matchesVehicle = filter.selectedVehicleType == null ||
                    driver.parsedVehicleType == filter.selectedVehicleType
                val matchesStand = filter.selectedStand == null ||
                    driver.standName.equals(filter.selectedStand, ignoreCase = true)
                val matchesAvailable = !filter.availableOnly ||
                    driver.parsedAvailability == AvailabilityStatus.AVAILABLE
                val matchesQuery = query.isEmpty() ||
                    driver.driverName.lowercase().contains(query) ||
                    driver.standName.lowercase().contains(query) ||
                    driver.vehicleLabel.lowercase().contains(query) ||
                    driver.routeNote.lowercase().contains(query)
                matchesVehicle && matchesStand && matchesAvailable && matchesQuery
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val availableStands: StateFlow<List<String>> =
        publishedDriversState.map { state ->
            val drivers = (state as? UiState.Success)?.data ?: emptyList()
            drivers.map { it.standName.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .sorted()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val favoriteIds: StateFlow<Set<String>> =
        favoritesState.map { state ->
            ((state as? UiState.Success)?.data ?: emptyList()).map { it.id }.toSet()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet(),
        )

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun selectVehicleType(type: VehicleType?) {
        _filterState.value = _filterState.value.copy(selectedVehicleType = type)
    }

    fun selectStand(stand: String?) {
        _filterState.value = _filterState.value.copy(selectedStand = stand)
    }

    fun toggleAvailableOnly() {
        _filterState.value = _filterState.value.copy(
            availableOnly = !_filterState.value.availableOnly
        )
    }

    fun clearFilters() {
        _filterState.value = RideFilterState()
    }

    fun saveDriverProfile(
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
        onComplete: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDriverProfile(
                existingId = existingId,
                driverName = driverName,
                standPhone = standPhone,
                vehicleType = vehicleType,
                standName = standName,
                vehicleLabel = vehicleLabel,
                seatCount = seatCount,
                fareNote = fareNote,
                routeNote = routeNote,
                availability = availability,
                published = published,
            )
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.tryEmit(
                    if (existingId.isNullOrBlank()) "Driver listing added"
                    else "Driver listing updated"
                )
                onComplete()
            }.onFailure { err ->
                _actionMessage.tryEmit(err.localizedMessage ?: "Failed to save driver")
            }
        }
    }

    fun updateAvailability(
        driverId: String,
        availability: AvailabilityStatus,
        published: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateDriverAvailability(driverId, availability, published)
                .onFailure { err ->
                    _actionMessage.tryEmit(err.localizedMessage ?: "Failed to update status")
                }
        }
    }

    fun deleteDriverProfile(driverId: String) {
        viewModelScope.launch {
            repository.deleteDriverProfile(driverId)
                .onSuccess { _actionMessage.tryEmit("Driver listing removed") }
                .onFailure { err ->
                    _actionMessage.tryEmit(err.localizedMessage ?: "Failed to remove listing")
                }
        }
    }

    fun logCallAndNotify(driver: DriverListing, pickupNote: String = "") {
        viewModelScope.launch {
            repository.logDriverCall(driver, pickupNote)
                .onFailure { err ->
                    Log.w(TAG, "Failed to log call", err)
                }
        }
    }

    fun deleteCallLog(callId: String) {
        viewModelScope.launch {
            repository.deleteCallLog(callId)
                .onFailure { err ->
                    _actionMessage.tryEmit(err.localizedMessage ?: "Failed to delete call log")
                }
        }
    }

    fun toggleFavorite(
        driverId: String,
        driverName: String,
        standPhone: String,
        vehicleType: VehicleType,
        standName: String,
        currentlyFavorite: Boolean,
    ) {
        viewModelScope.launch {
            repository.toggleFavorite(
                driverId = driverId,
                driverName = driverName,
                standPhone = standPhone,
                vehicleType = vehicleType,
                standName = standName,
                currentlyFavorite = currentlyFavorite,
            ).onFailure { err ->
                _actionMessage.tryEmit(err.localizedMessage ?: "Failed to update saved drivers")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "GramRideVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
