package com.example.domain

import androidx.annotation.StringRes
import com.example.R

data class PowerPreset(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val chipLabelRes: Int,
    val va: Int,
    val tariff: Double
)

object TariffPresets {
    const val DEFAULT_KEY = "R1_1300"
    const val CUSTOM_KEY = "CUSTOM"

    val all: List<PowerPreset> = listOf(
        PowerPreset("R1_450_SUBSIDI", R.string.preset_450_subsidi, R.string.chip_450, 450, 415.00),
        PowerPreset("R1_900_SUBSIDI", R.string.preset_900_subsidi, R.string.chip_900, 900, 605.00),
        PowerPreset("R1_900_RTM", R.string.preset_900_rtm, R.string.chip_900, 900, 1352.00),
        PowerPreset("R1_1300", R.string.preset_1300, R.string.chip_1300, 1300, 1444.70),
        PowerPreset("R1_2200", R.string.preset_2200, R.string.chip_2200, 2200, 1444.70),
        PowerPreset("R2_3500_5500", R.string.preset_3500_5500, R.string.chip_3500, 3500, 1699.53),
        PowerPreset("R3_6600", R.string.preset_6600, R.string.chip_6600, 6600, 1699.53)
    )

    val customPreset = PowerPreset(
        key = CUSTOM_KEY,
        labelRes = R.string.preset_custom,
        chipLabelRes = R.string.chip_custom,
        va = 0,
        tariff = 1444.70
    )

    val allWithCustom: List<PowerPreset> = all + customPreset

    fun byKey(key: String): PowerPreset? = all.firstOrNull { it.key == key }

    fun byKeyIncludingCustom(key: String): PowerPreset =
        allWithCustom.firstOrNull { it.key == key } ?: byKey(DEFAULT_KEY)!!
}
