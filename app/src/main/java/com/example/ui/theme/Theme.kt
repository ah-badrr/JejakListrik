package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JejakLightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = OnPrimaryWhite,
    primaryContainer = PrimaryContainerMint,
    onPrimaryContainer = OnPrimaryContainerForest,
    secondary = SecondaryAmber,
    onSecondary = OnSecondaryWhite,
    secondaryContainer = SecondaryContainerCream,
    onSecondaryContainer = OnSecondaryContainerBrown,
    tertiary = TertiarySlate,
    onTertiary = OnTertiaryWhite,
    error = ErrorRed,
    onError = OnErrorWhite,
    errorContainer = ErrorContainerRose,
    onErrorContainer = OnErrorContainerMaroon,
    background = SageCanvas,
    onBackground = OnSurfaceDark,
    surface = SageCanvas,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantSage,
    onSurfaceVariant = OnSurfaceVariantMuted,
    outline = OutlineMuted,
    outlineVariant = OutlineVariantSage,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh
)

val JejakShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JejakListrikTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JejakLightColorScheme,
        typography = JejakTypography,
        shapes = JejakShapes,
        content = content
    )
}
