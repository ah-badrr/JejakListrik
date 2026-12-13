package com.example

import com.example.util.IdNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IdNumberTest {
    @Test
    fun formatRupiah_usesIndonesianGroupingAndRounding() {
        assertEquals("Rp 164.696", IdNumber.formatRupiah(164695.8))
        assertEquals("Rp 0", IdNumber.formatRupiah(-50.0))
        assertEquals("Rp 121.355", IdNumber.formatRupiah(121354.8))
    }

    @Test
    fun formatDecimal_formatsTrailingZerosAndComma() {
        assertEquals("84", IdNumber.formatDecimal(84.0))
        assertEquals("2,8", IdNumber.formatDecimal(2.8))
        assertEquals("99,18", IdNumber.formatDecimal(99.18))
        assertEquals("1.444,7", IdNumber.formatDecimal(1444.70))
    }

    @Test
    fun parseDecimal_supportsIndonesianAndDotDecimals() {
        assertEquals(1444.70, IdNumber.parseDecimal("1.444,70")!!, 0.001)
        assertEquals(1444.70, IdNumber.parseDecimal("1,444.70")!!, 0.001)
        assertEquals(1.5, IdNumber.parseDecimal("1,5")!!, 0.001)
        assertEquals(1.5, IdNumber.parseDecimal("1.5")!!, 0.001)
        assertEquals(1.5, IdNumber.parseDecimal("1.500")!!, 0.001)
        assertEquals(1_000_000.0, IdNumber.parseDecimal("1.000.000")!!, 0.001)
        assertEquals(7.5, IdNumber.parseDecimal(" 7,5 ")!!, 0.001)
    }

    @Test
    fun parseDecimal_rejectsInvalidOrNegativeInput() {
        assertNull(IdNumber.parseDecimal(""))
        assertNull(IdNumber.parseDecimal("   "))
        assertNull(IdNumber.parseDecimal("-5"))
        assertNull(IdNumber.parseDecimal("12abc"))
        assertNull(IdNumber.parseDecimal("1,2.3.4"))
    }

    @Test
    fun formatKwhAndCo2_includeUnits() {
        assertEquals("114 kWh", IdNumber.formatKwh(114.0))
        assertEquals("99,18 kg CO₂", IdNumber.formatCo2(99.18))
    }
}
