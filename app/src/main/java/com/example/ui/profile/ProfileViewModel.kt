package com.example.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BillingMode
import com.example.data.model.UserProfile
import com.example.data.repo.ProfileRepository
import com.example.data.repo.WriteResult
import com.example.domain.TariffPresets
import com.example.util.IdNumber
import com.example.util.Validators
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

data class ProfileUiState(
    val loading: Boolean = true,
    val name: String = "",
    val email: String = "",
    val powerPresetKey: String = TariffPresets.DEFAULT_KEY,
    val tariffText: String = IdNumber.formatForInput(1444.70),
    val billingMode: BillingMode = BillingMode.PRABAYAR,
    val targetText: String = IdNumber.formatForInput(150.0),
    val budgetText: String = IdNumber.formatForInput(250_000.0),
    val emissionFactorText: String = IdNumber.formatForInput(0.87),
    val nameError: Int? = null,
    val tariffError: Int? = null,
    val targetError: Int? = null,
    val budgetError: Int? = null,
    val emissionFactorError: Int? = null,
    val saving: Boolean = false,
    val saveResult: WriteResult? = null
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val currentUserId: String,
    private val userEmail: String,
    private val fallbackDisplayName: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            name = fallbackDisplayName,
            email = userEmail
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var filledOnce = false
    private var latestRemoteProfile: UserProfile? = null

    init {
        viewModelScope.launch {
            profileRepository.observeProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update { it.copy(loading = false) }
                }
                .collect { remote ->
                    latestRemoteProfile = remote
                    if (!filledOnce) {
                        filledOnce = true
                        val resolved = remote ?: UserProfile(
                            name = fallbackDisplayName.ifBlank { "Pengguna" },
                            email = userEmail
                        )
                        _uiState.update {
                            it.copy(
                                loading = false,
                                name = resolved.name.ifBlank { fallbackDisplayName.ifBlank { "Pengguna" } },
                                email = resolved.email.ifBlank { userEmail },
                                powerPresetKey = TariffPresets.byKeyIncludingCustom(resolved.powerPresetKey).key,
                                tariffText = IdNumber.formatForInput(resolved.tariffPerKwh),
                                billingMode = BillingMode.fromRaw(resolved.billingMode),
                                targetText = IdNumber.formatForInput(resolved.monthlyTargetKwh),
                                budgetText = IdNumber.formatForInput(resolved.monthlyBudgetRp),
                                emissionFactorText = IdNumber.formatForInput(resolved.emissionFactor)
                            )
                        }
                    } else {
                        _uiState.update { it.copy(loading = false) }
                    }
                }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onPresetSelected(presetKey: String) {
        if (presetKey == TariffPresets.CUSTOM_KEY) {
            _uiState.update {
                it.copy(powerPresetKey = TariffPresets.CUSTOM_KEY)
            }
            return
        }
        val preset = TariffPresets.byKey(presetKey) ?: return
        _uiState.update {
            it.copy(
                powerPresetKey = preset.key,
                tariffText = IdNumber.formatForInput(preset.tariff),
                tariffError = null
            )
        }
    }

    fun onTariffChanged(value: String) {
        val parsed = IdNumber.parseDecimal(value)
        _uiState.update { current ->
            val selectedPreset = TariffPresets.byKey(current.powerPresetKey)
            val nextKey = if (selectedPreset != null && parsed != null && abs(parsed - selectedPreset.tariff) > 0.01) {
                TariffPresets.CUSTOM_KEY
            } else {
                current.powerPresetKey
            }
            current.copy(
                powerPresetKey = nextKey,
                tariffText = value,
                tariffError = null
            )
        }
    }

    fun onBillingModeChanged(mode: BillingMode) {
        _uiState.update { it.copy(billingMode = mode) }
    }

    fun onTargetChanged(value: String) {
        _uiState.update { it.copy(targetText = value, targetError = null) }
    }

    fun onBudgetChanged(value: String) {
        _uiState.update { it.copy(budgetText = value, budgetError = null) }
    }

    fun onEmissionFactorChanged(value: String) {
        _uiState.update { it.copy(emissionFactorText = value, emissionFactorError = null) }
    }

    fun clearSaveResult() {
        _uiState.update { it.copy(saveResult = null) }
    }

    fun save() {
        val s = _uiState.value
        if (s.saving) return

        val tariffVal = IdNumber.parseDecimal(s.tariffText)
        val targetVal = IdNumber.parseDecimal(s.targetText)
        val budgetVal = IdNumber.parseDecimal(s.budgetText)
        val emissionVal = IdNumber.parseDecimal(s.emissionFactorText)

        val nameErr = Validators.name(s.name)
        val tariffErr = Validators.tariff(tariffVal)
        val targetErr = Validators.target(targetVal)
        val budgetErr = Validators.budget(budgetVal)
        val emissionErr = Validators.emissionFactor(emissionVal)

        if (nameErr != null || tariffErr != null || targetErr != null ||
            budgetErr != null || emissionErr != null
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    tariffError = tariffErr,
                    targetError = targetErr,
                    budgetError = budgetErr,
                    emissionFactorError = emissionErr
                )
            }
            return
        }

        val matchedPreset = TariffPresets.byKey(s.powerPresetKey)
        val resolvedPresetKey = if (matchedPreset != null && abs(tariffVal!! - matchedPreset.tariff) <= 0.01) {
            matchedPreset.key
        } else {
            TariffPresets.CUSTOM_KEY
        }

        val updated = UserProfile(
            name = s.name.trim(),
            email = s.email.ifBlank { userEmail },
            powerPresetKey = resolvedPresetKey,
            tariffPerKwh = tariffVal!!,
            billingMode = s.billingMode.name,
            monthlyTargetKwh = targetVal!!,
            monthlyBudgetRp = budgetVal!!,
            emissionFactor = emissionVal!!,
            createdAt = latestRemoteProfile?.createdAt
        )

        _uiState.update { it.copy(saving = true, saveResult = null, powerPresetKey = resolvedPresetKey) }
        viewModelScope.launch {
            val res = profileRepository.saveProfile(currentUserId, updated)
            _uiState.update { it.copy(saving = false, saveResult = res) }
        }
    }
}
