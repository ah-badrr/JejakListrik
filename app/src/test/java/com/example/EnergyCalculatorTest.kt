package com.example

import com.example.data.model.Device
import com.example.data.model.UserProfile
import com.example.domain.EnergyCalculator
import com.example.domain.TargetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnergyCalculatorTest {
    private val ac = Device(id = "1", name = "AC Kamar", watt = 350, quantity = 1, hoursPerDay = 8.0)
    private val kulkas = Device(id = "2", name = "Kulkas Kos", watt = 80, quantity = 1, hoursPerDay = 10.0)
    private val lampu = Device(id = "3", name = "Lampu", watt = 20, quantity = 2, hoursPerDay = 5.0)
    private val tv = Device(id = "4", name = "TV", watt = 100, quantity = 1, hoursPerDay = 2.0)

    @Test
    fun dailyAndMonthlyCalculations_matchFormula() {
        assertEquals(2.8, EnergyCalculator.dailyKwh(ac), 0.001)
        assertEquals(84.0, EnergyCalculator.monthlyKwh(ac), 0.001)
        assertEquals(1008.0, EnergyCalculator.yearlyKwh(ac), 0.001)
        assertEquals(73.08, EnergyCalculator.co2Kg(84.0), 0.001)
        assertEquals(121_354.8, EnergyCalculator.cost(84.0, 1444.70), 0.01)
    }

    @Test
    fun standbyAndDaysPerMonth_areIncludedInEnergyAndSimulation() {
        val deviceWithStandby = Device(
            id = "s1",
            name = "Smart TV",
            watt = 120,
            quantity = 1,
            hoursPerDay = 4.0,
            daysPerMonth = 25,
            standbyWatt = 5.0
        )
        // Active: 120 * 4 = 480 Wh; Standby: 5 * 20 = 100 Wh -> 0.58 kWh/day
        assertEquals(0.58, EnergyCalculator.dailyKwh(deviceWithStandby), 0.0001)
        // Monthly over 25 days = 14.5 kWh
        assertEquals(14.5, EnergyCalculator.monthlyKwh(deviceWithStandby), 0.0001)

        // Reducing 2 hours replaces active watt (120) with standby watt (5): net 115 W * 2 h * 25 d / 1000 = 5.75 kWh
        val sim = EnergyCalculator.simulate(deviceWithStandby, reductionHours = 2.0, tariff = 1000.0, emissionFactor = 0.87)
        assertEquals(2.0, sim.newHoursPerDay, 0.001)
        assertEquals(5.75, sim.savedKwh, 0.0001)
        assertEquals(8.75, sim.newMonthlyKwh, 0.0001)
        assertEquals(5750.0, sim.savedCost, 0.01)
        assertEquals(69_000.0, sim.savedRpPerYear, 0.01)

        // 24h device has zero standby hours
        val alwaysOn = deviceWithStandby.copy(hoursPerDay = 24.0, daysPerMonth = 30)
        assertEquals(2.88, EnergyCalculator.dailyKwh(alwaysOn), 0.0001)
    }

    @Test
    fun treesEquivalent_uses22KgPerTreePerYear() {
        // 22 kg/year / 12 = 1.8333 kg/month -> 1.0 tree/year
        assertEquals(1.0, EnergyCalculator.treesEquivalentPerYear(22.0 / 12.0), 0.001)
    }

    @Test
    fun summarize_computesTargetStatusesBudgetAndTop3() {
        val profile = UserProfile(
            tariffPerKwh = 1444.70,
            monthlyTargetKwh = 150.0,
            monthlyBudgetRp = 250_000.0
        )
        val summary = EnergyCalculator.summarize(listOf(kulkas, ac, lampu, tv), profile)
        // 84 + 24 + 6 + 6 = 120 kWh -> 80% of 150 -> WARNING
        assertEquals(120.0, summary.totalKwh, 0.001)
        assertEquals(80, summary.targetPercent)
        assertEquals(TargetStatus.WARNING, summary.targetStatus)
        assertFalse(summary.isOverTarget)
        assertEquals("AC Kamar", summary.topDevice?.name)
        assertEquals(70, summary.topSharePercent)
        assertEquals(3, summary.topRanking.size)
        assertEquals(listOf("AC Kamar", "Kulkas Kos", "Lampu"), summary.topRanking.map { it.device.name })
        assertTrue(summary.remainingBudgetRp > 0.0)

        // Safe (< 80%)
        val safeSummary = EnergyCalculator.summarize(listOf(ac), profile)
        assertEquals(TargetStatus.SAFE, safeSummary.targetStatus)

        // Over (> 100%) & Over Budget
        val tightProfile = profile.copy(monthlyTargetKwh = 90.0, monthlyBudgetRp = 100_000.0)
        val overSummary = EnergyCalculator.summarize(listOf(ac, kulkas, lampu), tightProfile)
        assertTrue(overSummary.isOverTarget)
        assertEquals(TargetStatus.OVER, overSummary.targetStatus)
        assertTrue(overSummary.remainingBudgetRp < 0.0)

        // No target (<= 0)
        val noTargetSummary = EnergyCalculator.summarize(listOf(ac), profile.copy(monthlyTargetKwh = 0.0))
        assertEquals(TargetStatus.NO_TARGET, noTargetSummary.targetStatus)
    }

    @Test
    fun sortByMonthlyKwhDesc_ordersWastefulDevicesFirst() {
        val sorted = EnergyCalculator.sortByMonthlyKwhDesc(listOf(lampu, kulkas, ac))
        assertEquals(listOf("AC Kamar", "Kulkas Kos", "Lampu"), sorted.map { it.name })
    }
}
