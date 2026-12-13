package com.example.ui.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Device
import com.example.data.model.UserProfile
import com.example.data.repo.DeviceRepository
import com.example.data.repo.ProfileRepository
import com.example.data.repo.WriteResult
import com.example.domain.EnergyCalculator
import com.example.util.IdNumber
import com.example.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.round

data class DeviceFormState(
    val isEditMode: Boolean = false,
    val isLoadingInitial: Boolean = false,
    val name: String = "",
    val category: String = "AC",
    val wattText: String = "",
    val quantityText: String = "1",
    val hoursText: String = "8",
    val hoursSlider: Float = 8f,
    val daysText: String = "30",
    val standbyText: String = "0",
    val notes: String = "",
    val nameError: Int? = null,
    val wattError: Int? = null,
    val quantityError: Int? = null,
    val hoursError: Int? = null,
    val daysError: Int? = null,
    val standbyError: Int? = null,
    val notesError: Int? = null,
    val previewKwh: Double = 0.0,
    val previewCost: Double = 0.0,
    val previewCo2: Double = 0.0,
    val saving: Boolean = false,
    val writeResult: WriteResult? = null
)

class DeviceFormViewModel(
    private val deviceRepository: DeviceRepository,
    private val profileRepository: ProfileRepository,
    private val currentUserId: String,
    private val deviceId: String?
) : ViewModel() {

    private var tariffPerKwh: Double = 1444.70
    private var emissionFactor: Double = EnergyCalculator.CO2_KG_PER_KWH
    private var loadedExisting = false

    private val _uiState = MutableStateFlow(
        DeviceFormState(
            isEditMode = !deviceId.isNullOrBlank(),
            isLoadingInitial = !deviceId.isNullOrBlank()
        )
    )
    val uiState: StateFlow<DeviceFormState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = try {
                profileRepository.observeProfile(currentUserId).firstOrNull()
            } catch (_: Exception) {
                null
            } ?: UserProfile()
            tariffPerKwh = profile.tariffPerKwh
            emissionFactor = profile.emissionFactor
            recomputePreview()
        }

        if (!deviceId.isNullOrBlank()) {
            viewModelScope.launch {
                val device = try {
                    deviceRepository.observeDevice(currentUserId, deviceId).firstOrNull()
                } catch (_: Exception) {
                    null
                }
                if (device != null && !loadedExisting) {
                    loadedExisting = true
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            name = device.name,
                            category = device.category.ifBlank { "AC" },
                            wattText = device.watt.toString(),
                            quantityText = device.quantity.toString(),
                            hoursText = IdNumber.formatForInput(device.hoursPerDay),
                            hoursSlider = device.hoursPerDay.toFloat().coerceIn(0f, 24f),
                            daysText = device.daysPerMonth.coerceIn(1, 31).toString(),
                            standbyText = IdNumber.formatForInput(device.standbyWatt),
                            notes = device.notes
                        )
                    }
                    recomputePreview()
                } else {
                    _uiState.update { it.copy(isLoadingInitial = false) }
                }
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onCategoryChanged(value: String) {
        _uiState.update { it.copy(category = value) }
    }

    fun onWattChanged(value: String) {
        _uiState.update { it.copy(wattText = value, wattError = null, standbyError = null) }
        recomputePreview()
    }

    fun onQuantityChanged(value: String) {
        _uiState.update { it.copy(quantityText = value, quantityError = null) }
        recomputePreview()
    }

    fun onHoursChanged(value: String) {
        val parsed = IdNumber.parseDecimal(value)?.coerceIn(0.0, 24.0)
        _uiState.update {
            it.copy(
                hoursText = value,
                hoursSlider = parsed?.toFloat() ?: it.hoursSlider,
                hoursError = null
            )
        }
        recomputePreview()
    }

    fun onHoursSliderChanged(hours: Float) {
        val snapped = (round(hours.toDouble() * 2.0) / 2.0).coerceIn(0.0, 24.0)
        _uiState.update {
            it.copy(
                hoursSlider = snapped.toFloat(),
                hoursText = IdNumber.formatForInput(snapped),
                hoursError = null
            )
        }
        recomputePreview()
    }

    fun onDaysChanged(value: String) {
        _uiState.update { it.copy(daysText = value, daysError = null) }
        recomputePreview()
    }

    fun onStandbyChanged(value: String) {
        _uiState.update { it.copy(standbyText = value, standbyError = null) }
        recomputePreview()
    }

    fun onNotesChanged(value: String) {
        _uiState.update { it.copy(notes = value, notesError = null) }
    }

    fun clearWriteResult() {
        _uiState.update { it.copy(writeResult = null) }
    }

    private fun recomputePreview() {
        val s = _uiState.value
        val w = s.wattText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val q = s.quantityText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val h = IdNumber.parseDecimal(s.hoursText)?.coerceIn(0.0, 24.0) ?: 0.0
        val days = s.daysText.trim().toIntOrNull()?.coerceIn(1, 31) ?: 30
        val standby = if (s.standbyText.isBlank()) {
            0.0
        } else {
            IdNumber.parseDecimal(s.standbyText)?.coerceAtLeast(0.0) ?: 0.0
        }
        val temp = Device(
            watt = w,
            quantity = q,
            hoursPerDay = h,
            daysPerMonth = days,
            standbyWatt = standby
        )
        val kwh = EnergyCalculator.monthlyKwh(temp)
        val cost = EnergyCalculator.cost(kwh, tariffPerKwh)
        val co2 = EnergyCalculator.co2Kg(kwh, emissionFactor)
        _uiState.update {
            it.copy(previewKwh = kwh, previewCost = cost, previewCo2 = co2)
        }
    }

    fun save() {
        val current = _uiState.value
        if (current.saving) return

        val wattInt = current.wattText.trim().toIntOrNull()
        val qtyInt = current.quantityText.trim().toIntOrNull()
        val hoursDouble = IdNumber.parseDecimal(current.hoursText)
        val daysInt = current.daysText.trim().toIntOrNull()
        val standbyDouble = if (current.standbyText.isBlank()) {
            0.0
        } else {
            IdNumber.parseDecimal(current.standbyText)
        }

        val nameErr = Validators.name(current.name)
        val wattErr = Validators.watt(wattInt)
        val qtyErr = Validators.quantity(qtyInt)
        val hoursErr = Validators.hours(hoursDouble)
        val daysErr = Validators.daysPerMonth(daysInt)
        val standbyErr = Validators.standbyWatt(standbyDouble, wattInt)
        val notesErr = Validators.notes(current.notes)

        if (nameErr != null || wattErr != null || qtyErr != null || hoursErr != null ||
            daysErr != null || standbyErr != null || notesErr != null
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    wattError = wattErr,
                    quantityError = qtyErr,
                    hoursError = hoursErr,
                    daysError = daysErr,
                    standbyError = standbyErr,
                    notesError = notesErr
                )
            }
            return
        }

        val validDevice = Device(
            id = deviceId.orEmpty(),
            name = current.name.trim(),
            category = current.category,
            watt = wattInt!!,
            quantity = qtyInt!!,
            hoursPerDay = hoursDouble!!,
            daysPerMonth = daysInt!!,
            standbyWatt = standbyDouble!!,
            notes = current.notes.trim()
        )

        _uiState.update { it.copy(saving = true, writeResult = null) }
        viewModelScope.launch {
            val res = if (!deviceId.isNullOrBlank()) {
                deviceRepository.update(currentUserId, validDevice)
            } else {
                deviceRepository.add(currentUserId, validDevice)
            }
            _uiState.update { it.copy(saving = false, writeResult = res) }
        }
    }
}
