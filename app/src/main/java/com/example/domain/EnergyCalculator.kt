package com.example.domain

import com.example.data.model.Device
import com.example.data.model.UserProfile
import kotlin.math.floor
import kotlin.math.roundToInt

enum class TargetStatus {
    SAFE,
    WARNING,
    OVER,
    NO_TARGET
}

data class DeviceEnergy(
    val device: Device,
    val dailyKwh: Double,
    val monthlyKwh: Double,
    val yearlyKwh: Double,
    val monthlyCost: Double,
    val monthlyCo2Kg: Double,
    val contributionPercent: Double
)

data class SimulationResult(
    val newHoursPerDay: Double,
    val newMonthlyKwh: Double,
    val savedKwh: Double,
    val savedCost: Double,
    val savedRpPerYear: Double = savedCost * 12.0,
    val savedCo2Kg: Double
)

data class DashboardSummary(
    val totalKwh: Double,
    val totalCost: Double,
    val totalCo2Kg: Double,
    val targetPercent: Int,
    val isOverTarget: Boolean,
    val targetStatus: TargetStatus = TargetStatus.SAFE,
    val remainingBudgetRp: Double = 0.0,
    val topDevice: Device?,
    val topDeviceKwh: Double,
    val topSharePercent: Int,
    val topRanking: List<DeviceEnergy> = emptyList()
)

object EnergyCalculator {
    const val DAYS_PER_MONTH = 30
    const val CO2_KG_PER_KWH = 0.87
    private const val KG_CO2_PER_TREE_YEAR = 22.0

    fun dailyKwh(d: Device): Double {
        val activeHours = d.hoursPerDay.coerceIn(0.0, 24.0)
        val standbyHours = (24.0 - activeHours).coerceAtLeast(0.0)
        val clampedStandby = d.standbyWatt.coerceIn(0.0, d.watt.toDouble().coerceAtLeast(0.0))
        val activeWh = d.watt.toDouble() * d.quantity.toDouble() * activeHours
        val standbyWh = clampedStandby * d.quantity.toDouble() * standbyHours
        return (activeWh + standbyWh) / 1000.0
    }

    fun monthlyKwh(d: Device): Double {
        val days = d.daysPerMonth.coerceIn(1, 31)
        return dailyKwh(d) * days
    }

    fun yearlyKwh(d: Device): Double = monthlyKwh(d) * 12.0

    fun cost(kwh: Double, tariff: Double): Double = kwh * tariff

    fun co2Kg(kwh: Double, emissionFactor: Double = CO2_KG_PER_KWH): Double =
        kwh * emissionFactor.coerceAtLeast(0.0)

    fun treesEquivalentPerYear(co2KgPerMonth: Double): Double =
        ((co2KgPerMonth.coerceAtLeast(0.0) * 12.0) / KG_CO2_PER_TREE_YEAR)

    fun maxReduction(hoursPerDay: Double): Double =
        (floor(hoursPerDay * 2.0) / 2.0).coerceAtLeast(0.0)

    fun targetStatus(totalKwh: Double, targetKwh: Double): TargetStatus {
        if (targetKwh <= 0.0) return TargetStatus.NO_TARGET
        val pct = totalKwh / targetKwh * 100.0
        return when {
            pct < 80.0 -> TargetStatus.SAFE
            pct <= 100.0 -> TargetStatus.WARNING
            else -> TargetStatus.OVER
        }
    }

    fun simulate(
        d: Device,
        reductionHours: Double,
        tariff: Double,
        emissionFactor: Double = CO2_KG_PER_KWH
    ): SimulationResult {
        val maxRed = maxReduction(d.hoursPerDay)
        val clampedReduction = reductionHours.coerceIn(0.0, maxRed)
        val newHours = (d.hoursPerDay - clampedReduction).coerceAtLeast(0.0)
        val clampedStandby = d.standbyWatt.coerceIn(0.0, d.watt.toDouble().coerceAtLeast(0.0))
        val netDeltaWatt = (d.watt.toDouble() - clampedStandby).coerceAtLeast(0.0)
        val days = d.daysPerMonth.coerceIn(1, 31)
        val savedKwh = (netDeltaWatt * d.quantity.toDouble() * clampedReduction / 1000.0) * days
        val newMonthlyKwh = (monthlyKwh(d) - savedKwh).coerceAtLeast(0.0)
        val savedCost = cost(savedKwh, tariff)
        val savedCo2Kg = co2Kg(savedKwh, emissionFactor)
        return SimulationResult(
            newHoursPerDay = newHours,
            newMonthlyKwh = newMonthlyKwh,
            savedKwh = savedKwh,
            savedCost = savedCost,
            savedRpPerYear = savedCost * 12.0,
            savedCo2Kg = savedCo2Kg
        )
    }

    fun rankDevices(devices: List<Device>, profile: UserProfile): List<DeviceEnergy> {
        val sorted = sortByMonthlyKwhDesc(devices)
        val totalKwh = sorted.sumOf { monthlyKwh(it) }
        return sorted.map { device ->
            val daily = dailyKwh(device)
            val monthly = monthlyKwh(device)
            val yearly = monthly * 12.0
            val monthlyCost = cost(monthly, profile.tariffPerKwh)
            val monthlyCo2 = co2Kg(monthly, profile.emissionFactor)
            val pct = if (totalKwh > 0.0) (monthly / totalKwh) * 100.0 else 0.0
            DeviceEnergy(
                device = device,
                dailyKwh = daily,
                monthlyKwh = monthly,
                yearlyKwh = yearly,
                monthlyCost = monthlyCost,
                monthlyCo2Kg = monthlyCo2,
                contributionPercent = pct
            )
        }
    }

    fun summarize(devices: List<Device>, profile: UserProfile): DashboardSummary {
        val ranked = rankDevices(devices, profile)
        val totalKwh = ranked.sumOf { it.monthlyKwh }
        val totalCost = cost(totalKwh, profile.tariffPerKwh)
        val totalCo2Kg = co2Kg(totalKwh, profile.emissionFactor)
        val targetPercent = if (profile.monthlyTargetKwh > 0.0) {
            (totalKwh / profile.monthlyTargetKwh * 100.0).roundToInt()
        } else {
            0
        }
        val status = targetStatus(totalKwh, profile.monthlyTargetKwh)
        val isOverTarget = status == TargetStatus.OVER
        val remainingBudgetRp = profile.monthlyBudgetRp - totalCost
        val topEnergy = ranked.firstOrNull()
        val topDevice = topEnergy?.device
        val topDeviceKwh = topEnergy?.monthlyKwh ?: 0.0
        val topSharePercent = topEnergy?.contributionPercent?.roundToInt() ?: 0
        return DashboardSummary(
            totalKwh = totalKwh,
            totalCost = totalCost,
            totalCo2Kg = totalCo2Kg,
            targetPercent = targetPercent,
            isOverTarget = isOverTarget,
            targetStatus = status,
            remainingBudgetRp = remainingBudgetRp,
            topDevice = topDevice,
            topDeviceKwh = topDeviceKwh,
            topSharePercent = topSharePercent,
            topRanking = ranked.take(3)
        )
    }

    fun sortByMonthlyKwhDesc(devices: List<Device>): List<Device> =
        devices.sortedByDescending { monthlyKwh(it) }
}
