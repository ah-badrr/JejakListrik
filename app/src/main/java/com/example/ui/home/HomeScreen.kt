package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BillingMode
import com.example.domain.TariffPresets
import com.example.domain.TargetStatus
import com.example.ui.components.JejakCard
import com.example.ui.components.JejakEmptyDevicesCard
import com.example.ui.components.JejakErrorCard
import com.example.ui.components.JejakLoadingSkeleton
import com.example.ui.components.JejakLogoMark
import com.example.ui.components.categoryVisual
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricMediumStyle
import com.example.ui.theme.WarningAmber
import com.example.util.IdNumber
import com.example.util.UiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddDeviceClick: () -> Unit,
    onDevicesClick: () -> Unit,
    onEcoClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDeviceClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val current = uiState) {
                is UiState.Loading -> {
                    HomeHeader(
                        name = stringResource(R.string.home_default_user),
                        powerChipLabel = null
                    )
                    JejakLoadingSkeleton(cardCount = 4)
                }

                is UiState.Error -> {
                    HomeHeader(
                        name = stringResource(R.string.home_default_user),
                        powerChipLabel = null
                    )
                    JejakErrorCard(
                        message = stringResource(current.messageRes),
                        onRetry = viewModel::retry
                    )
                }

                is UiState.Empty, is UiState.Success -> {
                    val data = (current as? UiState.Success)?.data
                    val preset = data?.let { TariffPresets.byKeyIncludingCustom(it.powerPresetKey) }
                    HomeHeader(
                        name = data?.name ?: stringResource(R.string.home_default_user),
                        powerChipLabel = preset?.let { stringResource(it.chipLabelRes) }
                    )

                    if (data != null) {
                        val summary = data.summary

                        // Main kWh card
                        JejakCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.home_usage_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = IdNumber.formatDecimal(summary.totalKwh),
                                            style = MetricLargeStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("home_total_kwh")
                                        )
                                        Text(
                                            text = stringResource(R.string.home_kwh_per_month),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 3.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ElectricBolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // 2-col cost & CO2 cards
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            JejakCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxHeight(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (data.billingMode == BillingMode.PRABAYAR) {
                                                    R.string.home_cost_prepaid
                                                } else {
                                                    R.string.home_cost_postpaid
                                                }
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Payments,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = IdNumber.formatRupiah(summary.totalCost),
                                        style = MetricMediumStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("home_total_cost")
                                    )
                                }
                            }

                            JejakCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxHeight(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_co2_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Eco,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.home_co2_kg_value,
                                            IdNumber.formatDecimal(summary.totalCo2Kg)
                                        ),
                                        style = MetricMediumStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("home_total_co2")
                                    )
                                }
                            }
                        }

                        // Target & Monthly Budget card
                        TargetAndBudgetCard(
                            targetKwh = data.targetKwh,
                            monthlyBudgetRp = data.monthlyBudgetRp,
                            targetPercent = summary.targetPercent,
                            status = summary.targetStatus,
                            remainingBudgetRp = summary.remainingBudgetRp
                        )

                        // Quick Access 2x2 grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.home_quick_access),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickAccessTile(
                                    label = stringResource(R.string.home_quick_add),
                                    icon = Icons.Outlined.AddCircleOutline,
                                    badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = onAddDeviceClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("quick_add_button")
                                )
                                QuickAccessTile(
                                    label = stringResource(R.string.home_quick_devices),
                                    icon = Icons.Outlined.Devices,
                                    badgeColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    iconColor = MaterialTheme.colorScheme.onSurface,
                                    badgeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    onClick = onDevicesClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("quick_devices_button")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickAccessTile(
                                    label = stringResource(R.string.home_quick_eco),
                                    icon = Icons.Outlined.TipsAndUpdates,
                                    badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    onClick = onEcoClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("quick_eco_button")
                                )
                                QuickAccessTile(
                                    label = stringResource(R.string.home_quick_profile),
                                    icon = Icons.Outlined.Person,
                                    badgeColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    iconColor = MaterialTheme.colorScheme.primary,
                                    badgeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    onClick = onProfileClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("quick_profile_button")
                                )
                            }
                        }

                        // Top 3 Perangkat Paling Boros OR empty CTA
                        if (data.hasDevices && summary.topRanking.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.home_top_ranking_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                summary.topRanking.forEachIndexed { index, item ->
                                    val visual = categoryVisual(item.device.category)
                                    val shareInt = item.contributionPercent.roundToInt()
                                    val shareFraction = (item.contributionPercent / 100.0)
                                        .toFloat()
                                        .coerceIn(0f, 1f)
                                    JejakCard(
                                        onClick = { onDeviceClick(item.device.id) },
                                        modifier = Modifier.testTag(
                                            if (index == 0) "home_top_device_card"
                                            else "home_top_rank_${index + 1}"
                                        )
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (index == 0) {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer
                                                    }
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.home_rank_number, index + 1),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (index == 0) {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(visual.containerColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = visual.icon,
                                                        contentDescription = null,
                                                        tint = visual.contentColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = item.device.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = stringResource(
                                                            R.string.home_rank_desc,
                                                            IdNumber.formatDecimal(item.monthlyKwh),
                                                            IdNumber.formatRupiah(item.monthlyCost),
                                                            shareInt
                                                        ),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(shareFraction)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(
                                                            if (index == 0) WarningAmber
                                                            else MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            JejakEmptyDevicesCard(
                                message = stringResource(R.string.home_empty_message),
                                onAddClick = onAddDeviceClick
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HomeHeader(
    name: String,
    powerChipLabel: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.home_greeting, name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!powerChipLabel.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("home_power_chip")
                ) {
                    Text(
                        text = powerChipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            JejakLogoMark(
                size = 40.dp,
                modifier = Modifier.testTag("home_header_logo")
            )
        }
    }
}

@Composable
private fun TargetAndBudgetCard(
    targetKwh: Double,
    monthlyBudgetRp: Double,
    targetPercent: Int,
    status: TargetStatus,
    remainingBudgetRp: Double
) {
    val (badgeLabelRes, badgeBg, badgeFg, barColor) = when (status) {
        TargetStatus.SAFE -> Quad(
            R.string.home_status_safe,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary
        )
        TargetStatus.WARNING -> Quad(
            R.string.home_status_warning,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            WarningAmber
        )
        TargetStatus.OVER -> Quad(
            R.string.home_status_over,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error
        )
        TargetStatus.NO_TARGET -> Quad(
            R.string.home_status_no_target,
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline
        )
    }

    val targetFormatted = IdNumber.formatDecimal(targetKwh)
    val progressFraction = (targetPercent.coerceIn(0, 100)) / 100f

    JejakCard(modifier = Modifier.testTag("home_target_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_target_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    modifier = Modifier.testTag("home_target_status_badge")
                ) {
                    Text(
                        text = stringResource(badgeLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (status != TargetStatus.NO_TARGET) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (status == TargetStatus.OVER) {
                            stringResource(R.string.home_target_over_percent, targetPercent)
                        } else {
                            stringResource(
                                R.string.home_target_percent,
                                targetPercent,
                                targetFormatted
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = barColor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                    )
                }

                Text(
                    text = when (status) {
                        TargetStatus.SAFE -> stringResource(R.string.home_target_under)
                        TargetStatus.WARNING -> stringResource(R.string.home_target_warning, targetFormatted)
                        TargetStatus.OVER -> stringResource(R.string.home_target_over, targetFormatted)
                        TargetStatus.NO_TARGET -> ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when (status) {
                        TargetStatus.OVER -> MaterialTheme.colorScheme.error
                        TargetStatus.WARNING -> WarningAmber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            } else {
                Text(
                    text = stringResource(R.string.home_target_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (monthlyBudgetRp > 0.0) {
                val isOverBudget = remainingBudgetRp < 0.0
                val budgetText = if (isOverBudget) {
                    stringResource(
                        R.string.home_budget_over,
                        IdNumber.formatRupiah(abs(remainingBudgetRp))
                    )
                } else {
                    stringResource(
                        R.string.home_budget_remaining,
                        IdNumber.formatRupiah(remainingBudgetRp)
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isOverBudget) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (isOverBudget) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = budgetText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOverBudget) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.testTag("home_remaining_budget")
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    badgeColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeBorderColor: Color? = null
) {
    JejakCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val circleMod = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(badgeColor)
                .let { base ->
                    if (badgeBorderColor != null) {
                        base.border(1.dp, badgeBorderColor, CircleShape)
                    } else {
                        base
                    }
                }
            Box(modifier = circleMod, contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
