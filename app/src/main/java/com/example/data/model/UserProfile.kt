package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val name: String = "",
    val email: String = "",
    val powerPresetKey: String = "R1_1300",
    val tariffPerKwh: Double = 1444.70,
    val billingMode: String = "PRABAYAR",
    val monthlyTargetKwh: Double = 150.0,
    val monthlyBudgetRp: Double = 250_000.0,
    val emissionFactor: Double = 0.87,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
