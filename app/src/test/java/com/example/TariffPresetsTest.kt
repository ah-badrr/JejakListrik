package com.example

import com.example.domain.TariffPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TariffPresetsTest {
    @Test
    fun allPresets_containsSevenPlnTiersAndCustomWithAllWithCustom() {
        assertEquals(7, TariffPresets.all.size)
        assertEquals(8, TariffPresets.allWithCustom.size)
        val defaultPreset = TariffPresets.byKey(TariffPresets.DEFAULT_KEY)
        assertNotNull(defaultPreset)
        assertEquals(1444.70, defaultPreset!!.tariff, 0.001)
        val customPreset = TariffPresets.byKeyIncludingCustom(TariffPresets.CUSTOM_KEY)
        assertEquals(TariffPresets.CUSTOM_KEY, customPreset.key)
    }

    @Test
    fun byKey_returnsNullWhenUnknown() {
        assertNull(TariffPresets.byKey("UNKNOWN_TIER"))
        assertEquals(
            TariffPresets.DEFAULT_KEY,
            TariffPresets.byKeyIncludingCustom("UNKNOWN_TIER").key
        )
    }
}
