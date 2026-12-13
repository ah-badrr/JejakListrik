package com.example.ui.devices

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Device
import com.example.data.model.UserProfile
import com.example.data.repo.DeviceRepository
import com.example.data.repo.ProfileRepository
import com.example.data.repo.WriteResult
import com.example.domain.EnergyCalculator
import com.example.util.ErrorMapper
import com.example.util.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortMode {
    MOST_WASTEFUL,
    NAME,
    NEWEST
}

data class DeviceRow(
    val device: Device,
    val monthlyKwh: Double,
    val monthlyCost: Double
)

data class DeviceListData(
    val rows: List<DeviceRow>,
    val totalKwh: Double,
    val totalCost: Double,
    val sortMode: SortMode,
    val searchQuery: String,
    val hasAnyDevices: Boolean
)

sealed interface DeviceListEvent {
    data class Deleted(val device: Device, val queued: Boolean) : DeviceListEvent
    data class Restored(val queued: Boolean) : DeviceListEvent
    data class Error(@StringRes val messageRes: Int) : DeviceListEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceListViewModel(
    private val deviceRepository: DeviceRepository,
    private val profileRepository: ProfileRepository,
    private val currentUserId: String
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val sortMode = MutableStateFlow(SortMode.MOST_WASTEFUL)
    private val searchQuery = MutableStateFlow("")
    private var lastDeletedDevice: Device? = null

    private val _event = MutableStateFlow<DeviceListEvent?>(null)
    val event: StateFlow<DeviceListEvent?> = _event.asStateFlow()

    val state: StateFlow<UiState<DeviceListData>> = retryTrigger
        .flatMapLatest {
            combine(
                deviceRepository.observeDevices(currentUserId),
                profileRepository.observeProfile(currentUserId),
                sortMode,
                searchQuery
            ) { devices, profileOrNull, mode, query ->
                val profile = profileOrNull ?: UserProfile()
                val trimmedQuery = query.trim().lowercase()
                val filtered = if (trimmedQuery.isEmpty()) {
                    devices
                } else {
                    devices.filter { d ->
                        d.name.lowercase().contains(trimmedQuery) ||
                            d.category.lowercase().contains(trimmedQuery)
                    }
                }
                val ordered = when (mode) {
                    SortMode.MOST_WASTEFUL -> EnergyCalculator.sortByMonthlyKwhDesc(filtered)
                    SortMode.NAME -> filtered.sortedBy { it.name.lowercase() }
                    SortMode.NEWEST -> filtered
                }
                val rows = ordered.map { device ->
                    val kwh = EnergyCalculator.monthlyKwh(device)
                    val cost = EnergyCalculator.cost(kwh, profile.tariffPerKwh)
                    DeviceRow(device = device, monthlyKwh = kwh, monthlyCost = cost)
                }
                DeviceListData(
                    rows = rows,
                    totalKwh = rows.sumOf { it.monthlyKwh },
                    totalCost = rows.sumOf { it.monthlyCost },
                    sortMode = mode,
                    searchQuery = query,
                    hasAnyDevices = devices.isNotEmpty()
                )
            }
                .map<DeviceListData, UiState<DeviceListData>> { data ->
                    if (!data.hasAnyDevices) UiState.Empty else UiState.Success(data)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error(ErrorMapper.toMessageRes(firestoreError ?: error)))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    fun setSortMode(mode: SortMode) {
        sortMode.value = mode
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun deleteDevice(device: Device) {
        viewModelScope.launch {
            when (val res = deviceRepository.delete(currentUserId, device.id)) {
                is WriteResult.Success -> {
                    lastDeletedDevice = device
                    _event.value = DeviceListEvent.Deleted(device, queued = false)
                }
                is WriteResult.Queued -> {
                    lastDeletedDevice = device
                    _event.value = DeviceListEvent.Deleted(device, queued = true)
                }
                is WriteResult.Failure -> {
                    _event.value = DeviceListEvent.Error(res.messageRes)
                }
            }
        }
    }

    fun undoDelete() {
        val device = lastDeletedDevice ?: return
        lastDeletedDevice = null
        viewModelScope.launch {
            when (val res = deviceRepository.restore(currentUserId, device)) {
                is WriteResult.Success -> _event.value = DeviceListEvent.Restored(queued = false)
                is WriteResult.Queued -> _event.value = DeviceListEvent.Restored(queued = true)
                is WriteResult.Failure -> _event.value = DeviceListEvent.Error(res.messageRes)
            }
        }
    }

    fun consumeEvent() {
        _event.value = null
    }

    fun retry() {
        retryTrigger.value++
    }
}
