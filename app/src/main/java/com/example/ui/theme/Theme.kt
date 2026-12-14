package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorBorderSubtle = Color(0xFF3E2D23)

private val ArtisanalTabletopColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = EspressoDark,
    primaryContainer = WarmOakContainer,
    onPrimaryContainer = BrassGoldBright,
    secondary = CopperAccent,
    onSecondary = EspressoDark,
    secondaryContainer = MahoganyContainer,
    onSecondaryContainer = CreamInk,
    tertiary = SageEmerald,
    onTertiary = EspressoDark,
    background = EspressoDark,
    onBackground = CreamInk,
    surface = WalnutSurface,
    onSurface = CreamInk,
    surfaceVariant = MahoganyContainer,
    onSurfaceVariant = MutedSand,
    surfaceContainerLowest = EspressoDark,
    surfaceContainerLow = WalnutSurface,
    surfaceContainer = MahoganyContainer,
    surfaceContainerHigh = WarmOakContainer,
    outline = OutlineWood,
    outlineVariant = ColorBorderSubtle,
    error = ErrorCrimson,
    onError = EspressoDark
)

val ArtisanalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DamasChinasTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArtisanalTabletopColorScheme,
        typography = Typography,
        shapes = ArtisanalShapes,
        content = content
    )
}
