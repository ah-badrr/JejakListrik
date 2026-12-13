package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BillingMode
import com.example.data.model.UserProfile
import com.example.data.repo.DeviceRepository
import com.example.data.repo.ProfileRepository
import com.example.domain.DashboardSummary
import com.example.domain.EnergyCalculator
import com.example.util.ErrorMapper
import com.example.util.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeData(
    val name: String,
    val powerPresetKey: String,
    val billingMode: BillingMode,
    val targetKwh: Double,
    val monthlyBudgetRp: Double,
    val summary: DashboardSummary,
    val hasDevices: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val deviceRepository: DeviceRepository,
    private val profileRepository: ProfileRepository,
    private val currentUserId: String,
    private val fallbackDisplayName: String
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    val state: StateFlow<UiState<HomeData>> = retryTrigger
        .flatMapLatest {
            combine(
                deviceRepository.observeDevices(currentUserId),
                profileRepository.observeProfile(currentUserId)
            ) { devices, profileOrNull ->
                val profile = profileOrNull ?: UserProfile(name = fallbackDisplayName)
                val displayName = profile.name.trim().ifBlank {
                    fallbackDisplayName.ifBlank { "Pengguna" }
                }
                val summary = EnergyCalculator.summarize(devices, profile)
                HomeData(
                    name = displayName,
                    powerPresetKey = profile.powerPresetKey,
                    billingMode = BillingMode.fromRaw(profile.billingMode),
                    targetKwh = profile.monthlyTargetKwh,
                    monthlyBudgetRp = profile.monthlyBudgetRp,
                    summary = summary,
                    hasDevices = devices.isNotEmpty()
                )
            }
                .map<HomeData, UiState<HomeData>> { UiState.Success(it) }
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

    fun retry() {
        retryTrigger.value++
    }
}
