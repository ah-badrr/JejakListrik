package com.example

import com.example.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {
    @Test
    fun name_checksBlankAndMaxLength() {
        assertNull(Validators.name("AC Kamar"))
        assertEquals(R.string.err_name_length, Validators.name("   "))
        assertEquals(R.string.err_name_length, Validators.name("A".repeat(41)))
    }

    @Test
    fun watt_checksRange1To10000() {
        assertNull(Validators.watt(350))
        assertEquals(R.string.err_number_format, Validators.watt(null))
        assertEquals(R.string.err_watt_range, Validators.watt(0))
        assertEquals(R.string.err_watt_range, Validators.watt(10_001))
    }

    @Test
    fun quantity_checksRange1To100() {
        assertNull(Validators.quantity(1))
        assertNull(Validators.quantity(100))
        assertEquals(R.string.err_number_format, Validators.quantity(null))
        assertEquals(R.string.err_quantity_range, Validators.quantity(0))
        assertEquals(R.string.err_quantity_range, Validators.quantity(101))
    }

    @Test
    fun hours_checksRange0To24AndHalfHourSteps() {
        assertNull(Validators.hours(0.0))
        assertNull(Validators.hours(0.5))
        assertNull(Validators.hours(7.5))
        assertNull(Validators.hours(24.0))
        assertEquals(R.string.err_number_format, Validators.hours(null))
        assertEquals(R.string.err_hours_range, Validators.hours(-0.5))
        assertEquals(R.string.err_hours_range, Validators.hours(24.5))
        assertEquals(R.string.err_hours_step, Validators.hours(7.3))
    }

    @Test
    fun daysStandbyNotesBudgetAndEmission_validateNewBounds() {
        assertNull(Validators.daysPerMonth(1))
        assertNull(Validators.daysPerMonth(31))
        assertEquals(R.string.err_days_range, Validators.daysPerMonth(0))
        assertEquals(R.string.err_days_range, Validators.daysPerMonth(32))

        assertNull(Validators.standbyWatt(0.0, 100))
        assertNull(Validators.standbyWatt(100.0, 100))
        assertEquals(R.string.err_standby_range, Validators.standbyWatt(-1.0, 100))
        assertEquals(R.string.err_standby_range, Validators.standbyWatt(101.0, 100))

        assertNull(Validators.notes("A".repeat(200)))
        assertEquals(R.string.err_notes_length, Validators.notes("A".repeat(201)))

        assertNull(Validators.budget(0.0))
        assertNull(Validators.budget(250_000.0))
        assertEquals(R.string.err_budget_range, Validators.budget(-1.0))

        assertNull(Validators.emissionFactor(0.87))
        assertNull(Validators.emissionFactor(2.0))
        assertEquals(R.string.err_emission_range, Validators.emissionFactor(2.1))
    }

    @Test
    fun tariffAndTarget_checkBounds() {
        assertNull(Validators.tariff(1444.70))
        assertEquals(R.string.err_tariff_range, Validators.tariff(0.0))
        assertEquals(R.string.err_tariff_range, Validators.tariff(10_001.0))

        assertNull(Validators.target(0.0))
        assertNull(Validators.target(150.0))
        assertEquals(R.string.err_target_range, Validators.target(-1.0))
        assertEquals(R.string.err_target_range, Validators.target(100_001.0))
    }
}
