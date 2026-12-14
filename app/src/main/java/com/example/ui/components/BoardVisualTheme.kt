package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BoardGrooveDark
import com.example.ui.theme.BoardHoleInnerShadow
import com.example.ui.theme.BoardHoleRecess
import com.example.ui.theme.BoardMapleDeep
import com.example.ui.theme.BoardMapleLight
import com.example.ui.theme.BoardMapleMid
import com.example.ui.theme.BoardOuterRim
import com.example.ui.theme.BoardRimHighlight
import com.example.ui.theme.BoardRimShadow
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.SageEmerald

/**
 * Handcrafted physical board materials selectable directly on the game board screen.
 */
enum class BoardVisualTheme(
    val labelEs: String,
    val previewSwatch: Color,
    val plinthTop: Color,
    val plinthMid: Color,
    val plinthBottom: Color,
    val plinthExtrusion: Color,
    val trenchColor: Color,
    val starRimLight: Color,
    val starRimMid: Color,
    val starRimDark: Color,
    val surfaceLight: Color,
    val surfaceMid: Color,
    val surfaceDeep: Color,
    val centerHexTint: Color,
    val grainDark: Color,
    val grainLight: Color,
    val grooveLine: Color,
    val holeRecess: Color,
    val holeInnerShadow: Color,
    val holeLipHighlight: Color,
    val filigreeAccent: Color,
    val filigreeBright: Color,
    val stepHintColor: Color,
    val jumpHintColor: Color,
    val cornerInlayAlphaActive: Float,
    val cornerInlayAlphaInactive: Float
) {
    /**
     * Warm heirloom walnut & golden maple wood board with polished brass filigree.
     */
    IMPERIAL_WALNUT(
        labelEs = "Nogal",
        previewSwatch = Color(0xFFD6AE76),
        plinthTop = Color(0xFF563724),
        plinthMid = Color(0xFF3A2316),
        plinthBottom = Color(0xFF1E110A),
        plinthExtrusion = Color(0xFF150B06),
        trenchColor = Color(0xFF23140C),
        starRimLight = BoardRimHighlight,
        starRimMid = BoardOuterRim,
        starRimDark = BoardRimShadow,
        surfaceLight = BoardMapleLight,
        surfaceMid = BoardMapleMid,
        surfaceDeep = BoardMapleDeep,
        centerHexTint = Color(0xFFC29258),
        grainDark = BoardGrooveDark.copy(alpha = 0.08f),
        grainLight = Color.White.copy(alpha = 0.07f),
        grooveLine = BoardGrooveDark.copy(alpha = 0.34f),
        holeRecess = BoardHoleRecess,
        holeInnerShadow = BoardHoleInnerShadow,
        holeLipHighlight = Color.White.copy(alpha = 0.32f),
        filigreeAccent = BrassGold,
        filigreeBright = BrassGoldBright,
        stepHintColor = SageEmerald,
        jumpHintColor = BrassGoldBright,
        cornerInlayAlphaActive = 0.24f,
        cornerInlayAlphaInactive = 0.07f
    ),

    /**
     * High-contrast obsidian & deep emerald jade board with radiant gold filigree so marbles pop vividly.
     */
    OBSIDIAN_JADE(
        labelEs = "Obsidiana",
        previewSwatch = Color(0xFF1B3A36),
        plinthTop = Color(0xFF253437),
        plinthMid = Color(0xFF141E21),
        plinthBottom = Color(0xFF0A0F12),
        plinthExtrusion = Color(0xFF05080A),
        trenchColor = Color(0xFF0C1417),
        starRimLight = Color(0xFF3E5954),
        starRimMid = Color(0xFF1C2E2C),
        starRimDark = Color(0xFF0D1717),
        surfaceLight = Color(0xFF233B39),
        surfaceMid = Color(0xFF162827),
        surfaceDeep = Color(0xFF0D191A),
        centerHexTint = Color(0xFF1C3633),
        grainDark = Color.Black.copy(alpha = 0.16f),
        grainLight = Color(0xFF7BE8D8).copy(alpha = 0.04f),
        grooveLine = Color(0xFF7AD9C7).copy(alpha = 0.22f),
        holeRecess = Color(0xFF0B1415),
        holeInnerShadow = Color(0xFF040809),
        holeLipHighlight = Color(0xFF7CEAD9).copy(alpha = 0.22f),
        filigreeAccent = Color(0xFFE9BF6A),
        filigreeBright = Color(0xFFFFE5A3),
        stepHintColor = Color(0xFF5CF2B8),
        jumpHintColor = Color(0xFFFFDF73),
        cornerInlayAlphaActive = 0.28f,
        cornerInlayAlphaInactive = 0.09f
    ),

    /**
     * Sculpted ivory marble stone playing field framed in royal midnight slate and rose-gold inlays.
     */
    ROYAL_MARBLE(
        labelEs = "Mármol",
        previewSwatch = Color(0xFFEBE4D8),
        plinthTop = Color(0xFF2E3750),
        plinthMid = Color(0xFF1D2438),
        plinthBottom = Color(0xFF111624),
        plinthExtrusion = Color(0xFF090C16),
        trenchColor = Color(0xFF131929),
        starRimLight = Color(0xFF576487),
        starRimMid = Color(0xFF2A334B),
        starRimDark = Color(0xFF161C2C),
        surfaceLight = Color(0xFFF6F1E7),
        surfaceMid = Color(0xFFE5DDD0),
        surfaceDeep = Color(0xFFCBBFA9),
        centerHexTint = Color(0xFFDAD0BE),
        grainDark = Color(0xFF6B5E4E).copy(alpha = 0.07f),
        grainLight = Color.White.copy(alpha = 0.25f),
        grooveLine = Color(0xFF6E6254).copy(alpha = 0.28f),
        holeRecess = Color(0xFFA89C89),
        holeInnerShadow = Color(0xFF695F50),
        holeLipHighlight = Color.White.copy(alpha = 0.65f),
        filigreeAccent = Color(0xFFD49A6A),
        filigreeBright = Color(0xFFF5C99A),
        stepHintColor = Color(0xFF1B9E67),
        jumpHintColor = Color(0xFFE58F0E),
        cornerInlayAlphaActive = 0.22f,
        cornerInlayAlphaInactive = 0.06f
    );

    fun next(): BoardVisualTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromName(raw: String?): BoardVisualTheme =
            entries.firstOrNull { it.name == raw || it.labelEs.equals(raw, ignoreCase = true) }
                ?: IMPERIAL_WALNUT
    }
}
