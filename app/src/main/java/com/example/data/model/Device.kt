package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Device(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val watt: Int = 0,
    val quantity: Int = 1,
    val hoursPerDay: Double = 0.0,
    val daysPerMonth: Int = 30,
    val standbyWatt: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
