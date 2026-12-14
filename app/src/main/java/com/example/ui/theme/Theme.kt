package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.AppUiTheme

/**
 * Semantic UI palette tokens (Compose equivalent of CSS theme variables) driving all
 * backgrounds, cards, borders, accents, active buttons, and modal surfaces across the app.
 */
@Immutable
data class AppUiPalette(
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
    fun toColorScheme(): ColorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = bgCardElevated,
        onPrimaryContainer = accentBright,
        secondary = accentSecondary,
        onSecondary = onAccent,
        secondaryContainer = bgCardBottom,
        onSecondaryContainer = textPrimary,
        tertiary = statusSuccess,
        onTertiary = onAccent,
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
        onError = onAccent
    )
}

val ClassicGoldUiPalette = AppUiPalette(
    bgApp = EspressoDark,
    bgGlow = TabletopCenterGlow,
    bgCardTop = PanelTopHighlight,
    bgCardBottom = PanelBottomDeep,
    bgCardDeep = Color(0xFF18100B),
    bgCardElevated = WarmOakContainer,
    bgHighlightTop = Color(0xFF3E291D),
    bgHighlightBottom = Color(0xFF201510),
    bgBannerInfo = Color(0xFF2E2018),
    bgBannerError = Color(0xFF471F1D),
    accent = BrassGold,
    accentBright = BrassGoldBright,
    accentMuted = BrassGoldMuted,
    accentSecondary = CopperAccent,
    onAccent = EspressoDark,
    textPrimary = CreamInk,
    textSecondary = MutedSand,
    borderOutline = OutlineWood,
    borderSubtle = Color(0xFF3E2D23),
    statusSuccess = SageEmerald,
    statusError = ErrorCrimson,
    swatchBg = Color(0xFF1D1410),
    swatchBorder = BrassGoldBright,
    swatchAccent = BrassGold
)

val RoyalNavyUiPalette = AppUiPalette(
    bgApp = Color(0xFF0B1120),
    bgGlow = Color(0xFF172747),
    bgCardTop = Color(0xFF1D2C4A),
    bgCardBottom = Color(0xFF10192D),
    bgCardDeep = Color(0xFF0E1626),
    bgCardElevated = Color(0xFF233559),
    bgHighlightTop = Color(0xFF263B63),
    bgHighlightBottom = Color(0xFF131E36),
    bgBannerInfo = Color(0xFF192B49),
    bgBannerError = Color(0xFF421D28),
    accent = Color(0xFF7DD3FC),
    accentBright = Color(0xFFE0F2FE),
    accentMuted = Color(0xFF5A8FB8),
    accentSecondary = Color(0xFFCBD5E1),
    onAccent = Color(0xFF07111F),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF9FB2CA),
    borderOutline = Color(0xFF334E73),
    borderSubtle = Color(0xFF243654),
    statusSuccess = Color(0xFF5EEAD4),
    statusError = Color(0xFFFF8089),
    swatchBg = Color(0xFF0B1120),
    swatchBorder = Color(0xFFBAE6FD),
    swatchAccent = Color(0xFF7DD3FC)
)

val ForestEmeraldUiPalette = AppUiPalette(
    bgApp = Color(0xFF0A1612),
    bgGlow = Color(0xFF153127),
    bgCardTop = Color(0xFF1A382D),
    bgCardBottom = Color(0xFF0E2019),
    bgCardDeep = Color(0xFF0C1B15),
    bgCardElevated = Color(0xFF204538),
    bgHighlightTop = Color(0xFF244D3E),
    bgHighlightBottom = Color(0xFF12271F),
    bgBannerInfo = Color(0xFF17362A),
    bgBannerError = Color(0xFF431E20),
    accent = Color(0xFF6EE7B7),
    accentBright = Color(0xFFE8D89C),
    accentMuted = Color(0xFF4EA682),
    accentSecondary = Color(0xFFD9C789),
    onAccent = Color(0xFF07140F),
    textPrimary = Color(0xFFECFDF5),
    textSecondary = Color(0xFF9AC0B2),
    borderOutline = Color(0xFF2F5B4A),
    borderSubtle = Color(0xFF214235),
    statusSuccess = Color(0xFF6EE7B7),
    statusError = Color(0xFFFF867C),
    swatchBg = Color(0xFF0A1612),
    swatchBorder = Color(0xFFE8D89C),
    swatchAccent = Color(0xFF6EE7B7)
)

val VelvetRoseUiPalette = AppUiPalette(
    bgApp = Color(0xFF1B0E18),
    bgGlow = Color(0xFF361930),
    bgCardTop = Color(0xFF3C1E35),
    bgCardBottom = Color(0xFF22111F),
    bgCardDeep = Color(0xFF1E0F1B),
    bgCardElevated = Color(0xFF4A2541),
    bgHighlightTop = Color(0xFF512847),
    bgHighlightBottom = Color(0xFF291425),
    bgBannerInfo = Color(0xFF3A1D33),
    bgBannerError = Color(0xFF4F1C2A),
    accent = Color(0xFFE8A2B6),
    accentBright = Color(0xFFFBCFE8),
    accentMuted = Color(0xFFA86F83),
    accentSecondary = Color(0xFFE2B4A4),
    onAccent = Color(0xFF220C1A),
    textPrimary = Color(0xFFFDF2F8),
    textSecondary = Color(0xFFD0A9BE),
    borderOutline = Color(0xFF693B5C),
    borderSubtle = Color(0xFF4B2942),
    statusSuccess = Color(0xFF7CE8B9),
    statusError = Color(0xFFFF8698),
    swatchBg = Color(0xFF1B0E18),
    swatchBorder = Color(0xFFFBCFE8),
    swatchAccent = Color(0xFFE8A2B6)
)

val ObsidianNeonUiPalette = AppUiPalette(
    bgApp = Color(0xFF09090B),
    bgGlow = Color(0xFF1D1330),
    bgCardTop = Color(0xFF202029),
    bgCardBottom = Color(0xFF121217),
    bgCardDeep = Color(0xFF0E0E13),
    bgCardElevated = Color(0xFF282834),
    bgHighlightTop = Color(0xFF2B1E45),
    bgHighlightBottom = Color(0xFF14141D),
    bgBannerInfo = Color(0xFF1E1B33),
    bgBannerError = Color(0xFF451724),
    accent = Color(0xFFA855F7),
    accentBright = Color(0xFF22D3EE),
    accentMuted = Color(0xFF7E3DC9),
    accentSecondary = Color(0xFF38BDF8),
    onAccent = Color(0xFF09090B),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFA6A6B8),
    borderOutline = Color(0xFF433863),
    borderSubtle = Color(0xFF2A2A38),
    statusSuccess = Color(0xFF34D399),
    statusError = Color(0xFFFB7185),
    swatchBg = Color(0xFF09090B),
    swatchBorder = Color(0xFF22D3EE),
    swatchAccent = Color(0xFFA855F7)
)

fun AppUiTheme.toUiPalette(): AppUiPalette = when (this) {
    AppUiTheme.CLASSIC_GOLD -> ClassicGoldUiPalette
    AppUiTheme.ROYAL_NAVY -> RoyalNavyUiPalette
    AppUiTheme.FOREST_EMERALD -> ForestEmeraldUiPalette
    AppUiTheme.VELVET_ROSE -> VelvetRoseUiPalette
    AppUiTheme.OBSIDIAN_NEON -> ObsidianNeonUiPalette
}

val LocalAppUiPalette = staticCompositionLocalOf { ClassicGoldUiPalette }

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
    uiTheme: AppUiTheme = AppUiTheme.CLASSIC_GOLD,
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
