package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.AppUiTheme

/**
 * Unified Flat Design semantic UI palette tokens (zero gradients, zero neon glows).
 * Changing AppUiTheme dynamically re-colors every surface, border, button, icon,
 * segmented control, and slider across the entire application.
 */
@Immutable
data class AppUiPalette(
    val isLight: Boolean = false,
    val bgApp: Color,
    val bgGlow: Color,
    val bgCardTop: Color,
    val bgCardBottom: Color,
    val bgCardDeep: Color,
    val bgCardElevated: Color,
    val bgHighlightTop: Color,
    val bgHighlightBottom: Color,
    val bgBannerInfo: Color,
    val bgBannerError: Color,
    val accent: Color,
    val accentBright: Color,
    val accentMuted: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderOutline: Color,
    val borderSubtle: Color,
    val statusSuccess: Color,
    val statusError: Color,
    val swatchBg: Color,
    val swatchBorder: Color,
    val swatchAccent: Color
) {
    val textMuted: Color
        get() = textSecondary.copy(alpha = 0.55f)

    fun toColorScheme(): ColorScheme = if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = bgCardElevated,
            onPrimaryContainer = accent,
            secondary = accentSecondary,
            onSecondary = onAccent,
            secondaryContainer = bgCardBottom,
            onSecondaryContainer = textPrimary,
            tertiary = statusSuccess,
            onTertiary = Color.White,
            background = bgApp,
            onBackground = textPrimary,
            surface = bgCardBottom,
            onSurface = textPrimary,
            surfaceVariant = bgCardDeep,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = bgApp,
            surfaceContainerLow = bgCardDeep,
            surfaceContainer = bgCardBottom,
            surfaceContainerHigh = bgCardElevated,
            outline = borderOutline,
            outlineVariant = borderSubtle,
            error = statusError,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = bgCardElevated,
            onPrimaryContainer = accentBright,
            secondary = accentSecondary,
            onSecondary = onAccent,
            secondaryContainer = bgCardBottom,
            onSecondaryContainer = textPrimary,
            tertiary = statusSuccess,
            onTertiary = Color.White,
            background = bgApp,
            onBackground = textPrimary,
            surface = bgCardBottom,
            onSurface = textPrimary,
            surfaceVariant = bgCardDeep,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = bgApp,
            surfaceContainerLow = bgCardDeep,
            surfaceContainer = bgCardBottom,
            surfaceContainerHigh = bgCardElevated,
            outline = borderOutline,
            outlineVariant = borderSubtle,
            error = statusError,
            onError = Color.White
        )
    }
}

/**
 * Flat Design "Obsidiana Neón" — solid obsidian #0B0A10, solid card #161421,
 * 1px solid #262238 border, flat vibrant purple #7C3AED, flat cyan #06B6D4.
 */
val ObsidianNeonUiPalette = AppUiPalette(
    isLight = false,
    bgApp = Color(0xFF0B0A10),
    bgGlow = Color(0xFF0B0A10),
    bgCardTop = Color(0xFF161421),
    bgCardBottom = Color(0xFF161421),
    bgCardDeep = Color(0xFF1F1C2E),
    bgCardElevated = Color(0xFF1D1A2B),
    bgHighlightTop = Color(0xFF1A1728),
    bgHighlightBottom = Color(0xFF1A1728),
    bgBannerInfo = Color(0xFF1D1A2B),
    bgBannerError = Color(0xFF331822),
    accent = Color(0xFF7C3AED),
    accentBright = Color(0xFF9D6BFF),
    accentMuted = Color(0xFF5B21B6),
    accentSecondary = Color(0xFF06B6D4),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF9490A8),
    borderOutline = Color(0xFF342F4C),
    borderSubtle = Color(0xFF262238),
    statusSuccess = Color(0xFF10B981),
    statusError = Color(0xFFEF4444),
    swatchBg = Color(0xFF161421),
    swatchBorder = Color(0xFF06B6D4),
    swatchAccent = Color(0xFF7C3AED)
)

/**
 * Flat Design "Madera Clásica" — solid dark walnut with solid warm amber & terracotta.
 */
val ClassicGoldUiPalette = AppUiPalette(
    isLight = false,
    bgApp = Color(0xFF110D0A),
    bgGlow = Color(0xFF110D0A),
    bgCardTop = Color(0xFF1C1612),
    bgCardBottom = Color(0xFF1C1612),
    bgCardDeep = Color(0xFF271F19),
    bgCardElevated = Color(0xFF241C16),
    bgHighlightTop = Color(0xFF231B15),
    bgHighlightBottom = Color(0xFF231B15),
    bgBannerInfo = Color(0xFF261D17),
    bgBannerError = Color(0xFF3B1B19),
    accent = Color(0xFFD9943B),
    accentBright = Color(0xFFEBB463),
    accentMuted = Color(0xFF9E6A26),
    accentSecondary = Color(0xFF38BDF8),
    onAccent = Color(0xFF140D07),
    textPrimary = Color(0xFFF9F4EE),
    textSecondary = Color(0xFFB0A092),
    borderOutline = Color(0xFF42342A),
    borderSubtle = Color(0xFF31261E),
    statusSuccess = Color(0xFF10B981),
    statusError = Color(0xFFEF4444),
    swatchBg = Color(0xFF1C1612),
    swatchBorder = Color(0xFFEBB463),
    swatchAccent = Color(0xFFD9943B)
)

/**
 * Flat Design "Azul Real" — solid midnight slate with solid cobalt blue & cyan.
 */
val RoyalNavyUiPalette = AppUiPalette(
    isLight = false,
    bgApp = Color(0xFF090E18),
    bgGlow = Color(0xFF090E18),
    bgCardTop = Color(0xFF121A2B),
    bgCardBottom = Color(0xFF121A2B),
    bgCardDeep = Color(0xFF1A253C),
    bgCardElevated = Color(0xFF172236),
    bgHighlightTop = Color(0xFF162034),
    bgHighlightBottom = Color(0xFF162034),
    bgBannerInfo = Color(0xFF17233A),
    bgBannerError = Color(0xFF381924),
    accent = Color(0xFF3B82F6),
    accentBright = Color(0xFF60A5FA),
    accentMuted = Color(0xFF1D4ED8),
    accentSecondary = Color(0xFF06B6D4),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    borderOutline = Color(0xFF2D3F5E),
    borderSubtle = Color(0xFF212E47),
    statusSuccess = Color(0xFF10B981),
    statusError = Color(0xFFEF4444),
    swatchBg = Color(0xFF121A2B),
    swatchBorder = Color(0xFF06B6D4),
    swatchAccent = Color(0xFF3B82F6)
)

/**
 * Flat Design "Esmeralda" — solid deep forest slate with solid emerald & teal.
 */
val ForestEmeraldUiPalette = AppUiPalette(
    isLight = false,
    bgApp = Color(0xFF08120F),
    bgGlow = Color(0xFF08120F),
    bgCardTop = Color(0xFF11201B),
    bgCardBottom = Color(0xFF11201B),
    bgCardDeep = Color(0xFF192E27),
    bgCardElevated = Color(0xFF162A23),
    bgHighlightTop = Color(0xFF152721),
    bgHighlightBottom = Color(0xFF152721),
    bgBannerInfo = Color(0xFF152922),
    bgBannerError = Color(0xFF381A1C),
    accent = Color(0xFF10B981),
    accentBright = Color(0xFF34D399),
    accentMuted = Color(0xFF047857),
    accentSecondary = Color(0xFF06B6D4),
    onAccent = Color(0xFF04140E),
    textPrimary = Color(0xFFF0FDF8),
    textSecondary = Color(0xFF8FB5A8),
    borderOutline = Color(0xFF274A3E),
    borderSubtle = Color(0xFF1D382F),
    statusSuccess = Color(0xFF22C55E),
    statusError = Color(0xFFEF4444),
    swatchBg = Color(0xFF11201B),
    swatchBorder = Color(0xFF06B6D4),
    swatchAccent = Color(0xFF10B981)
)

/**
 * Flat Design "Rosa Terciopelo" — solid matte plum with solid rose & cyan accents.
 */
val VelvetRoseUiPalette = AppUiPalette(
    isLight = false,
    bgApp = Color(0xFF140B12),
    bgGlow = Color(0xFF140B12),
    bgCardTop = Color(0xFF21141E),
    bgCardBottom = Color(0xFF21141E),
    bgCardDeep = Color(0xFF2E1C2A),
    bgCardElevated = Color(0xFF291926),
    bgHighlightTop = Color(0xFF281825),
    bgHighlightBottom = Color(0xFF281825),
    bgBannerInfo = Color(0xFF2B1A27),
    bgBannerError = Color(0xFF3E1824),
    accent = Color(0xFFEC4899),
    accentBright = Color(0xFFF472B6),
    accentMuted = Color(0xFFBE185D),
    accentSecondary = Color(0xFF22D3EE),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFFDF2F8),
    textSecondary = Color(0xFFC29EB5),
    borderOutline = Color(0xFF4F3047),
    borderSubtle = Color(0xFF382233),
    statusSuccess = Color(0xFF10B981),
    statusError = Color(0xFFEF4444),
    swatchBg = Color(0xFF21141E),
    swatchBorder = Color(0xFF22D3EE),
    swatchAccent = Color(0xFFEC4899)
)

/**
 * Flat Design "Claro Minimal" — crisp daylight flat surfaces with solid violet & teal accents.
 */
val LightMinimalUiPalette = AppUiPalette(
    isLight = true,
    bgApp = Color(0xFFF4F5F8),
    bgGlow = Color(0xFFF4F5F8),
    bgCardTop = Color(0xFFFFFFFF),
    bgCardBottom = Color(0xFFFFFFFF),
    bgCardDeep = Color(0xFFECEEF4),
    bgCardElevated = Color(0xFFE6E8F0),
    bgHighlightTop = Color(0xFFF5F3FF),
    bgHighlightBottom = Color(0xFFF5F3FF),
    bgBannerInfo = Color(0xFFEDE9FE),
    bgBannerError = Color(0xFFFEE2E2),
    accent = Color(0xFF6D28D9),
    accentBright = Color(0xFF7C3AED),
    accentMuted = Color(0xFF5B21B6),
    accentSecondary = Color(0xFF0891B2),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF11131C),
    textSecondary = Color(0xFF5D6275),
    borderOutline = Color(0xFFD0D4E0),
    borderSubtle = Color(0xFFE1E4EE),
    statusSuccess = Color(0xFF059669),
    statusError = Color(0xFFDC2626),
    swatchBg = Color(0xFFFFFFFF),
    swatchBorder = Color(0xFF0891B2),
    swatchAccent = Color(0xFF6D28D9)
)

fun AppUiTheme.toUiPalette(): AppUiPalette = when (this) {
    AppUiTheme.OBSIDIAN_NEON -> ObsidianNeonUiPalette
    AppUiTheme.CLASSIC_GOLD -> ClassicGoldUiPalette
    AppUiTheme.ROYAL_NAVY -> RoyalNavyUiPalette
    AppUiTheme.FOREST_EMERALD -> ForestEmeraldUiPalette
    AppUiTheme.VELVET_ROSE -> VelvetRoseUiPalette
    AppUiTheme.LIGHT_MINIMAL -> LightMinimalUiPalette
}

val LocalAppUiPalette = staticCompositionLocalOf { ObsidianNeonUiPalette }

object DamasTheme {
    val palette: AppUiPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAppUiPalette.current
}

val ArtisanalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DamasChinasTheme(
    uiTheme: AppUiTheme = AppUiTheme.OBSIDIAN_NEON,
    content: @Composable () -> Unit
) {
    val palette = uiTheme.toUiPalette()
    CompositionLocalProvider(LocalAppUiPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = Typography,
            shapes = ArtisanalShapes,
            content = content
        )
    }
}
