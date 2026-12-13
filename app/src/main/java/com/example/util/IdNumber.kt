package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

object IdNumber {
    private val idSymbols = DecimalFormatSymbols().apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun formatRupiah(value: Double): String {
        val rounded = BigDecimal.valueOf(value.coerceAtLeast(0.0))
            .setScale(0, RoundingMode.HALF_UP)
        val df = DecimalFormat("#,##0", idSymbols).apply {
            isGroupingUsed = true
        }
        return "Rp ${df.format(rounded)}"
    }

    fun formatDecimal(value: Double, maxFraction: Int = 2): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        val rounded = BigDecimal.valueOf(safe)
            .setScale(maxFraction, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val pattern = if (maxFraction > 0) "#,##0.${"#".repeat(maxFraction)}" else "#,##0"
        val df = DecimalFormat(pattern, idSymbols).apply {
            isGroupingUsed = true
            maximumFractionDigits = maxFraction
            minimumFractionDigits = 0
        }
        return df.format(rounded)
    }

    fun formatKwh(value: Double): String = "${formatDecimal(value)} kWh"

    fun formatCo2(value: Double): String = "${formatDecimal(value)} kg CO₂"

    fun formatForInput(value: Double): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        val rounded = BigDecimal.valueOf(safe)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val df = DecimalFormat("0.##", idSymbols).apply {
            isGroupingUsed = false
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        return df.format(rounded)
    }

    /**
     * Parses Indonesian or dot-decimal number strings according to JejakListrik spec:
     * 1. Trim all whitespace; allow only digits, '.', ','. Empty -> null.
     * 2. If both '.' and ',' exist: whichever appears LAST is the decimal separator (must occur once
     *    after removing the grouping separators); the other is treated as thousands separator and removed.
     * 3. If only one separator kind exists and occurs once: it is the decimal separator (e.g. "1.500" -> 1.5).
     * 4. If only one separator kind exists and occurs >1 time: it is thousands separator (e.g. "1.000.000" -> 1000000).
     * 5. Final normalized string must match ^\d+(\.\d+)?$; negative or malformed strings return null.
     */
    fun parseDecimal(input: String): Double? {
        val cleaned = input.replace("\\s+".toRegex(), "")
        if (cleaned.isEmpty()) return null
        if (!cleaned.all { it.isDigit() || it == '.' || it == ',' }) return null

        val dotCount = cleaned.count { it == '.' }
        val commaCount = cleaned.count { it == ',' }

        val normalized = when {
            dotCount > 0 && commaCount > 0 -> {
                val lastDot = cleaned.lastIndexOf('.')
                val lastComma = cleaned.lastIndexOf(',')
                val decChar = if (lastComma > lastDot) ',' else '.'
                val grpChar = if (decChar == ',') '.' else ','
                // Decimal separator must appear only once and after all grouping separators
                if (cleaned.count { it == decChar } != 1) return null
                val decIdx = cleaned.indexOf(decChar)
                if (cleaned.lastIndexOf(grpChar) > decIdx) return null
                cleaned.replace(grpChar.toString(), "").replace(decChar, '.')
            }
            dotCount == 1 && commaCount == 0 -> cleaned
            commaCount == 1 && dotCount == 0 -> cleaned.replace(',', '.')
            dotCount > 1 && commaCount == 0 -> cleaned.replace(".", "")
            commaCount > 1 && dotCount == 0 -> cleaned.replace(",", "")
            else -> cleaned
        }

        if (!Regex("^\\d+(\\.\\d+)?$").matches(normalized)) return null
        return normalized.toDoubleOrNull()
    }
}
