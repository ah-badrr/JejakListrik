package com.example.util

import androidx.annotation.StringRes
import com.example.R

object Validators {
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    @StringRes
    fun email(s: String): Int? =
        if (emailRegex.matches(s.trim())) null else R.string.err_email_invalid

    @StringRes
    fun password(s: String): Int? =
        if (s.length >= 6) null else R.string.err_password_short

    @StringRes
    fun passwordConfirm(pw: String, confirm: String): Int? =
        if (pw == confirm) null else R.string.err_password_mismatch

    @StringRes
    fun name(s: String): Int? {
        val trimmed = s.trim()
        return if (trimmed.length in 1..40) null else R.string.err_name_length
    }

    @StringRes
    fun watt(v: Int?): Int? = when {
        v == null -> R.string.err_number_format
        v !in 1..10_000 -> R.string.err_watt_range
        else -> null
    }

    @StringRes
    fun quantity(v: Int?): Int? = when {
        v == null -> R.string.err_number_format
        v !in 1..100 -> R.string.err_quantity_range
        else -> null
    }

    @StringRes
    fun hours(v: Double?): Int? = when {
        v == null -> R.string.err_number_format
        v < 0.0 || v > 24.0 -> R.string.err_hours_range
        (v * 2.0) % 1.0 != 0.0 -> R.string.err_hours_step
        else -> null
    }

    @StringRes
    fun daysPerMonth(v: Int?): Int? = when {
        v == null -> R.string.err_number_format
        v !in 1..31 -> R.string.err_days_range
        else -> null
    }

    @StringRes
    fun standbyWatt(v: Double?, activeWatt: Int?): Int? = when {
        v == null -> R.string.err_number_format
        v < 0.0 -> R.string.err_standby_range
        activeWatt != null && v > activeWatt.toDouble() -> R.string.err_standby_range
        else -> null
    }

    @StringRes
    fun notes(s: String): Int? =
        if (s.length <= 200) null else R.string.err_notes_length

    @StringRes
    fun tariff(v: Double?): Int? = when {
        v == null -> R.string.err_number_format
        v <= 0.0 || v > 10_000.0 -> R.string.err_tariff_range
        else -> null
    }

    @StringRes
    fun target(v: Double?): Int? = when {
        v == null -> R.string.err_number_format
        v < 0.0 || v > 100_000.0 -> R.string.err_target_range
        else -> null
    }

    @StringRes
    fun budget(v: Double?): Int? = when {
        v == null -> R.string.err_number_format
        v < 0.0 || v > 1_000_000_000.0 -> R.string.err_budget_range
        else -> null
    }

    @StringRes
    fun emissionFactor(v: Double?): Int? = when {
        v == null -> R.string.err_number_format
        v < 0.0 || v > 2.0 -> R.string.err_emission_range
        else -> null
    }
}
