package com.example.ui.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Device
import com.example.data.model.UserProfile
import com.example.data.repo.DeviceRepository
import com.example.data.repo.ProfileRepository
import com.example.data.repo.WriteResult
import com.example.domain.EnergyCalculator
import com.example.domain.SimulationResult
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

data class DetailData(
    val device: Device,
    val tariff: Double,
    val emissionFactor: Double,
    val dailyKwh: Double,
    val monthlyKwh: Double,
    val yearlyKwh: Double,
    val dailyCost: Double,
    val monthlyCost: Double,
    val yearlyCost: Double,
    val monthlyCo2: Double,
    val yearlyCo2: Double,
    val treesPerYear: Double,
    val contributionPercent: Double,
    val maxReduction: Double
)

sealed interface DetailEvent {
    data class Deleted(val device: Device) : DetailEvent
    data object DeviceMissing : DetailEvent
    data class Written(val result: WriteResult) : DetailEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceDetailViewModel(
    private val deviceRepository: DeviceRepository,
    private val profileRepository: ProfileRepository,
    private val currentUserId: String,
    private val deviceId: String
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val reductionHours = MutableStateFlow(0.0)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _event = MutableStateFlow<DetailEvent?>(null)
    val event: StateFlow<DetailEvent?> = _event.asStateFlow()

    private var everLoaded = false
    private var deletionHandled = false

    val state: StateFlow<UiState<DetailData>> = retryTrigger
        .flatMapLatest {
            combine(
                deviceRepository.observeDevice(currentUserId, deviceId),
                deviceRepository.observeDevices(currentUserId),
                profileRepository.observeProfile(currentUserId)
            ) { device, allDevices, profileOrNull ->
                val profile = profileOrNull ?: UserProfile()
                if (device == null) {
                    if (everLoaded && !deletionHandled) {
                        deletionHandled = true
                        _event.value = DetailEvent.DeviceMissing
                    }
                    null
                } else {
                    everLoaded = true
                    val daily = EnergyCalculator.dailyKwh(device)
                    val monthly = EnergyCalculator.monthlyKwh(device)
                    val yearly = EnergyCalculator.yearlyKwh(device)
                    val dailyCost = EnergyCalculator.cost(daily, profile.tariffPerKwh)
                    val monthlyCost = EnergyCalculator.cost(monthly, profile.tariffPerKwh)
                    val yearlyCost = EnergyCalculator.cost(yearly, profile.tariffPerKwh)
                    val monthlyCo2 = EnergyCalculator.co2Kg(monthly, profile.emissionFactor)
                    val yearlyCo2 = monthlyCo2 * 12.0
                    val treesPerYear = EnergyCalculator.treesEquivalentPerYear(monthlyCo2)
                    val totalHouseKwh = allDevices.sumOf { EnergyCalculator.monthlyKwh(it) }
                    val contribution = if (totalHouseKwh > 0.0) {
                        (monthly / totalHouseKwh) * 100.0
                    } else {
                        0.0
                    }
                    val maxRed = EnergyCalculator.maxReduction(device.hoursPerDay)
                    if (reductionHours.value > maxRed) {
                        reductionHours.value = 0.0
                    }
                    DetailData(
                        device = device,
                        tariff = profile.tariffPerKwh,
                        emissionFactor = profile.emissionFactor,
                        dailyKwh = daily,
                        monthlyKwh = monthly,
                        yearlyKwh = yearly,
                        dailyCost = dailyCost,
                        monthlyCost = monthlyCost,
                        yearlyCost = yearlyCost,
                        monthlyCo2 = monthlyCo2,
                        yearlyCo2 = yearlyCo2,
                        treesPerYear = treesPerYear,
                        contributionPercent = contribution,
                        maxReduction = maxRed
                    )
                }
            }
                .map<DetailData?, UiState<DetailData>> { data ->
                    if (data == null) UiState.Empty else UiState.Success(data)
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

    val simulation: StateFlow<Pair<Double, SimulationResult>?> = combine(state, reductionHours) { ui, red ->
        val data = (ui as? UiState.Success)?.data ?: return@combine null
        val clamped = red.coerceIn(0.0, data.maxReduction)
        clamped to EnergyCalculator.simulate(data.device, clamped, data.tariff, data.emissionFactor)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null
    )

    fun onReductionChanged(hours: Double) {
        val snapped = kotlin.math.round(hours * 2.0) / 2.0
        reductionHours.value = snapped.coerceAtLeast(0.0)
    }

    fun applyReduction() {
        if (_busy.value) return
        val data = (state.value as? UiState.Success)?.data ?: return
        val sim = simulation.value?.second ?: return
        val red = simulation.value?.first ?: 0.0
        if (red <= 0.0 || sim.newHoursPerDay < 0.0) return

        _busy.value = true
        viewModelScope.launch {
            val result = deviceRepository.updateHours(currentUserId, data.device.id, sim.newHoursPerDay)
            _busy.value = false
            if (result is WriteResult.Success || result is WriteResult.Queued) {
                reductionHours.value = 0.0
            }
            _event.value = DetailEvent.Written(result)
        }
    }

    fun delete() {
        if (_busy.value) return
        val currentDevice = (state.value as? UiState.Success)?.data?.device ?: return
        _busy.value = true
        deletionHandled = true
        viewModelScope.launch {
            val result = deviceRepository.delete(currentUserId, deviceId)
            _busy.value = false
            if (result is WriteResult.Success || result is WriteResult.Queued) {
                _event.value = DetailEvent.Deleted(currentDevice)
            } else {
                deletionHandled = false
                _event.value = DetailEvent.Written(result)
            }
        }
    }

    fun retry() {
        retryTrigger.value++
    }

    fun consumeEvent() {
        _event.value = null
    }
}
