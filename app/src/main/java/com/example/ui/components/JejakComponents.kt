package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.Iron
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RiceBowl
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EnergyAmber
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryAmber
import kotlin.math.cos
import kotlin.math.sin

data class CategoryVisual(
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
fun categoryVisual(category: String): CategoryVisual {
    return when (category) {
        "AC", "Pendingin" -> CategoryVisual(
            icon = Icons.Outlined.AcUnit,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        "Kulkas", "Dapur" -> CategoryVisual(
            icon = Icons.Outlined.Kitchen,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        "Lampu", "Penerangan" -> CategoryVisual(
            icon = Icons.Outlined.Lightbulb,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        "TV", "Elektronik & Hiburan" -> CategoryVisual(
            icon = Icons.Outlined.Tv,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        "Kipas" -> CategoryVisual(
            icon = Icons.Outlined.Air,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        "Mesin Cuci", "Pencucian" -> CategoryVisual(
            icon = Icons.Outlined.LocalLaundryService,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        "Rice Cooker" -> CategoryVisual(
            icon = Icons.Outlined.RiceBowl,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        "Komputer & Laptop", "Komputer & Gawai" -> CategoryVisual(
            icon = Icons.Outlined.Computer,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        "Pompa Air" -> CategoryVisual(
            icon = Icons.Outlined.WaterDrop,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        "Setrika" -> CategoryVisual(
            icon = Icons.Outlined.Iron,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        "Dispenser" -> CategoryVisual(
            icon = Icons.Outlined.LocalDrink,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        else -> CategoryVisual(
            icon = Icons.Outlined.ElectricalServices,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@StringRes
fun categoryTipRes(category: String): Int = when (category) {
    "AC", "Pendingin" -> R.string.tip_cat_ac
    "Kulkas", "Dapur" -> R.string.tip_cat_kulkas
    "Lampu", "Penerangan" -> R.string.tip_cat_lampu
    "TV", "Elektronik & Hiburan" -> R.string.tip_cat_tv
    "Kipas" -> R.string.tip_cat_kipas
    "Mesin Cuci", "Pencucian" -> R.string.tip_cat_mesin_cuci
    "Rice Cooker" -> R.string.tip_cat_rice_cooker
    "Komputer & Laptop", "Komputer & Gawai" -> R.string.tip_cat_komputer
    "Pompa Air" -> R.string.tip_cat_pompa
    "Setrika" -> R.string.tip_cat_setrika
    "Dispenser" -> R.string.tip_cat_dispenser
    else -> R.string.tip_cat_lainnya
}

@Composable
fun JejakLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = R.drawable.ic_logo),
        contentDescription = contentDescription,
        modifier = modifier.size(size)
    )
}

@Composable
fun Sdg7SunBoltMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val sunOutline = SecondaryAmber
    val rayAmber = EnergyAmber
    val boltGreen = PrimaryGreen
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 28f
        val sy = this.size.height / 28f
        val center = Offset(14f * sx, 14f * sy)

        drawCircle(
            color = sunOutline,
            radius = 6f * sx,
            center = center,
            style = Stroke(width = 2f * sx)
        )

        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            drawLine(
                color = rayAmber,
                start = Offset((14f + 8f * cosA) * sx, (14f + 8f * sinA) * sy),
                end = Offset((14f + 11f * cosA) * sx, (14f + 11f * sinA) * sy),
                strokeWidth = 2f * sx,
                cap = StrokeCap.Round
            )
        }

        val boltPath = Path().apply {
            moveTo(14.5f * sx, 10.5f * sy)
            lineTo(12f * sx, 14.5f * sy)
            lineTo(14.5f * sx, 14.5f * sy)
            lineTo(13.5f * sx, 17.5f * sy)
            lineTo(16f * sx, 13.5f * sy)
            lineTo(13.5f * sx, 13.5f * sy)
            close()
        }
        drawPath(path = boltPath, color = boltGreen)
    }
}

@Composable
fun JejakCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun JejakBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .testTag("back_button")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CategoryPill(
    category: String,
    modifier: Modifier = Modifier
) {
    val visual = categoryVisual(category)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = visual.containerColor
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.labelSmall,
            color = visual.contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun JejakLoadingSkeleton(
    cardCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val barColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(cardCount) { idx ->
            JejakCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (idx == 0) 0.45f else 0.6f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(barColor)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (idx == 0) 0.7f else 0.85f)
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(barColor)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
fun JejakErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    JejakCard(
        modifier = modifier.testTag("error_state_card"),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WifiOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("retry_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun JejakEmptyDevicesCard(
    message: String,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    JejakCard(
        modifier = modifier.testTag("empty_state_card"),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Power,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_device_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.home_quick_add),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
