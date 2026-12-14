package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.AppUiTheme
import com.example.game.PieceStyle
import com.example.game.PieceStyleCategory
import com.example.game.StarCorner
import com.example.ui.theme.DamasTheme
import com.example.ui.theme.toUiPalette

enum class AppearanceModalTab(
    val labelEs: String,
    val icon: ImageVector
) {
    UI_THEME("Interfaz", Icons.Rounded.ColorLens),
    BOARDS("Tableros", Icons.Rounded.GridView),
    PIECES("Fichas", Icons.Rounded.AutoAwesome)
}

/**
 * Shared single-source-of-truth preview corner assigned per piece style so grids feel vivid & jewel-like.
 */
fun PieceStyle.previewCorner(): StarCorner = when (this) {
    PieceStyle.CAT_EYE -> StarCorner.BOTTOM
    PieceStyle.FACETED_GEM -> StarCorner.TOP
    PieceStyle.ROYAL_PAWN -> StarCorner.BOTTOM_LEFT
    PieceStyle.COSMIC_ORB -> StarCorner.BOTTOM_RIGHT
    PieceStyle.PEARL -> StarCorner.BOTTOM_LEFT
    PieceStyle.MEDALLION -> StarCorner.TOP_RIGHT
    PieceStyle.RUNE -> StarCorner.BOTTOM_RIGHT
    PieceStyle.PYRAMID -> StarCorner.TOP
    PieceStyle.PLANET -> StarCorner.BOTTOM_LEFT
    PieceStyle.DEWDROP -> StarCorner.BOTTOM_RIGHT
    PieceStyle.GEAR -> StarCorner.TOP_RIGHT
    PieceStyle.FLOWER -> StarCorner.BOTTOM
    PieceStyle.HEART -> StarCorner.BOTTOM
    PieceStyle.BUTTERFLY -> StarCorner.BOTTOM_LEFT
    PieceStyle.BOW -> StarCorner.TOP_LEFT
}

/**
 * Shared UI Color Theme selector grid showing circular background + border preview swatches
 * for all 5 app UI palettes.
 */
@Composable
fun UiThemeSelectorSection(
    selectedUiTheme: AppUiTheme,
    onSelectUiTheme: (AppUiTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppUiTheme.entries.forEach { theme ->
            val selected = theme == selectedUiTheme
            val themePal = theme.toUiPalette()
            val tileShape = RoundedCornerShape(15.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clip(tileShape)
                    .background(
                        if (selected) ui.accent.copy(alpha = 0.18f)
                        else ui.bgCardDeep
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.20f),
                        shape = tileShape
                    )
                    .clickable { onSelectUiTheme(theme) }
                    .testTag("ui_theme_option_${theme.wireValue}")
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular swatch showing background fill, accent border, and luminous inner accent dot
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(themePal.bgGlow, themePal.swatchBg)
                            )
                        )
                        .border(2.2.dp, themePal.swatchBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(themePal.swatchAccent)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.labelEs,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (selected) ui.accentBright else ui.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = theme.subtitleEs,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ui.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(ui.accentBright),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Tema activo",
                            tint = ui.onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared categorized Board Theme grid (3 columns per category: Clásicos, Naturales, Temáticos, Girly y Floral).
 */
@Composable
fun CategorizedBoardThemeSection(
    selectedBoardTheme: BoardVisualTheme,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoardThemeCategory.entries.forEach { category ->
            val items = BoardVisualTheme.byCategory(category)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                CategorySubHeader(text = category.labelEs)
                items.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowItems.forEach { theme ->
                            val selected = theme == selectedBoardTheme
                            val tileShape = RoundedCornerShape(14.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 78.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) ui.accent.copy(alpha = 0.19f)
                                        else ui.bgCardDeep
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.18f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelectBoardTheme(theme) }
                                    .testTag("board_option_${theme.name.lowercase()}")
                                    .padding(vertical = 8.dp, horizontal = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BoardThemeSwatchPreview(
                                        theme = theme,
                                        size = 38.dp
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(ui.accentBright)
                                                .border(1.2.dp, ui.bgCardDeep, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ui.onAccent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = theme.labelEs,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ui.accentBright else ui.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared categorized Piece Style grid (2 columns per category: Clásicos y Fantasía, Girly y Floral)
 * including miniature piece icon, title, and short 2-line description.
 */
@Composable
fun CategorizedPieceStyleSection(
    selectedPieceStyle: PieceStyle,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PieceStyleCategory.entries.forEach { category ->
            val items = PieceStyle.byCategory(category)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                CategorySubHeader(text = category.labelEs)
                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        pair.forEach { style ->
                            val selected = style == selectedPieceStyle
                            val tileShape = RoundedCornerShape(14.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) ui.accent.copy(alpha = 0.19f)
                                        else ui.bgCardDeep
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.18f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelectPieceStyle(style) }
                                    .testTag("piece_option_${style.wireValue}")
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PieceStylePreview(
                                    style = style,
                                    corner = style.previewCorner(),
                                    size = 34.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.labelEs,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) ui.accentBright else ui.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = style.descriptionEs,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                                        color = ui.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySubHeader(text: String) {
    val ui = DamasTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.Bold
            ),
            color = ui.accentBright.copy(alpha = 0.88f)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(ui.accent.copy(alpha = 0.20f))
        )
    }
}

/**
 * In-game live customization modal with 3 clean tabs (Interfaz, Tableros, Fichas).
 * Updates the active UI theme, board, and pieces immediately in real time.
 */
@Composable
fun AppearanceCustomizerModal(
    selectedUiTheme: AppUiTheme,
    selectedBoardTheme: BoardVisualTheme,
    selectedPieceStyle: PieceStyle,
    onSelectUiTheme: (AppUiTheme) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onDismiss: () -> Unit,
    initialTab: AppearanceModalTab = AppearanceModalTab.BOARDS
) {
    val ui = DamasTheme.palette
    var activeTab by remember { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp)
                .widthIn(max = 540.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ui.bgCardTop.copy(alpha = 0.96f),
                            ui.bgCardBottom.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(ui.accentBright.copy(alpha = 0.78f), ui.accent.copy(alpha = 0.24f))
                    ),
                    shape = shape
                )
                .testTag("appearance_customizer_modal")
        ) {
            // Header with live active summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ui.accent.copy(alpha = 0.18f))
                        .border(1.2.dp, ui.accentBright.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = ui.accentBright,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personalizar Apariencia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ui.textPrimary
                    )
                    Text(
                        text = "${selectedUiTheme.labelEs} · ${selectedBoardTheme.labelEs} · ${selectedPieceStyle.labelEs}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ui.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("appearance_modal_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar personalización",
                        tint = ui.textSecondary
                    )
                }
            }

            // 3-tab selector bar: Interfaz | Tableros | Fichas
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(15.dp),
                color = ui.bgCardDeep,
                border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppearanceModalTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val pillShape = RoundedCornerShape(11.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(pillShape)
                                .background(
                                    if (selected) Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { activeTab = tab }
                                .testTag("appearance_tab_${tab.name.lowercase()}")
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) ui.onAccent else ui.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tab.labelEs,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ui.onAccent else ui.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            BrassRuleDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            // Scrollable tab content (updates live in real time)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                when (activeTab) {
                    AppearanceModalTab.UI_THEME -> UiThemeSelectorSection(
                        selectedUiTheme = selectedUiTheme,
                        onSelectUiTheme = onSelectUiTheme
                    )
                    AppearanceModalTab.BOARDS -> CategorizedBoardThemeSection(
                        selectedBoardTheme = selectedBoardTheme,
                        onSelectBoardTheme = onSelectBoardTheme
                    )
                    AppearanceModalTab.PIECES -> CategorizedPieceStyleSection(
                        selectedPieceStyle = selectedPieceStyle,
                        onSelectPieceStyle = onSelectPieceStyle
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ui.accent,
                    contentColor = ui.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .height(48.dp)
                    .testTag("appearance_modal_done_button")
            ) {
                Text(
                    text = "Listo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
