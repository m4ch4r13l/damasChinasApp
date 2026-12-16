package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.game.AppUiTheme
import com.example.game.PieceStyle
import com.example.game.StarCorner
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BoardThemeSwatchPreview
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.FloatingNavDock
import com.example.ui.components.HomeDockTab
import com.example.ui.components.PieceStylePreview
import com.example.ui.components.previewCorner
import com.example.ui.theme.DamasTheme
import com.example.ui.theme.toUiPalette

@Composable
fun AppearanceScreen(
    selectedUiTheme: AppUiTheme,
    selectedBoardTheme: BoardVisualTheme,
    selectedPieceStyle: PieceStyle,
    onSelectUiTheme: (AppUiTheme) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onOpenHome: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onOpenHome)
    val ui = DamasTheme.palette
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ui.bgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(bottom = 108.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Apariencia",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.02).em
                        ),
                        color = ui.textPrimary
                    )
                    Text(
                        text = "Personaliza los colores, el tablero y las fichas",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = ui.textSecondary
                    )
                }

                // Real-time Live Preview Card
                LiveAppearancePreviewCard(
                    uiTheme = selectedUiTheme,
                    boardTheme = selectedBoardTheme,
                    pieceStyle = selectedPieceStyle
                )

                // Section 1: UI Theme (Symmetric 2-Column Flat Grid with 3 solid swatch circles)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tema de Interfaz",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.02).em
                        ),
                        color = ui.textPrimary
                    )
                    val themes = AppUiTheme.entries
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        themes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { theme ->
                                    FlatUiThemeCard(
                                        theme = theme,
                                        selected = theme == selectedUiTheme,
                                        onClick = { onSelectUiTheme(theme) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Section 2: Board Style (Horizontal Flat Card Row)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estilo de Tablero",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.02).em
                            ),
                            color = ui.textPrimary
                        )
                        Text(
                            text = selectedBoardTheme.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = ui.accent
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(BoardVisualTheme.entries, key = { it.name }) { board ->
                            FlatBoardStyleCard(
                                board = board,
                                selected = board == selectedBoardTheme,
                                onClick = { onSelectBoardTheme(board) }
                            )
                        }
                    }
                }

                // Section 3: Piece / Marble Style (Clean 2-Column Flat Grid)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estilo de Canicas / Fichas",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.02).em
                            ),
                            color = ui.textPrimary
                        )
                        Text(
                            text = selectedPieceStyle.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = ui.accent
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PieceStyle.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { style ->
                                    FlatPieceStyleCard(
                                        style = style,
                                        selected = style == selectedPieceStyle,
                                        onClick = { onSelectPieceStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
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

        FloatingNavDock(
            selectedTab = HomeDockTab.APPEARANCE,
            onSelectTab = { tab ->
                when (tab) {
                    HomeDockTab.PLAY -> onOpenHome()
                    HomeDockTab.APPEARANCE -> Unit
                    HomeDockTab.PROFILE -> onOpenProfile()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun LiveAppearancePreviewCard(
    uiTheme: AppUiTheme,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(
        cornerRadius = 22.dp,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(94.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ui.bgCardDeep)
                    .border(1.dp, ui.borderSubtle, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                BoardThemeSwatchPreview(
                    theme = boardTheme,
                    size = 72.dp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Vista previa en vivo",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ui.textPrimary
                )
                Text(
                    text = "${uiTheme.labelEs} · ${boardTheme.labelEs} · ${pieceStyle.labelEs}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ui.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarCorner.entries.take(5).forEach { corner ->
                        PieceStylePreview(
                            style = pieceStyle,
                            corner = corner,
                            size = 24.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatUiThemeCard(
    theme: AppUiTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val previewPal = theme.toUiPalette()
    val shape = RoundedCornerShape(18.dp)

    Surface(
        onClick = onClick,
        shape = shape,
        color = ui.bgCardBottom,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ui.accent else ui.borderSubtle
        ),
        modifier = modifier
            .height(94.dp)
            .testTag("ui_theme_option_${theme.wireValue}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3 solid color swatch circles
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewPal.bgApp)
                            .border(1.dp, ui.borderOutline, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewPal.accent)
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewPal.accentSecondary)
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(ui.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Tema activo",
                            tint = ui.onAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Text(
                text = theme.labelEs,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.01).em
                ),
                color = ui.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FlatBoardStyleCard(
    board: BoardVisualTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = ui.bgCardBottom,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ui.accent else ui.borderSubtle
        ),
        modifier = Modifier
            .width(106.dp)
            .height(114.dp)
            .testTag("board_option_${board.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(contentAlignment = Alignment.Center) {
                BoardThemeSwatchPreview(
                    theme = board,
                    size = 54.dp
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(ui.accent)
                            .border(1.5.dp, ui.bgCardBottom, CircleShape),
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
                text = board.labelEs,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) ui.accent else ui.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FlatPieceStyleCard(
    style: PieceStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = ui.bgCardBottom,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ui.accent else ui.borderSubtle
        ),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag("piece_option_${style.wireValue}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PieceStylePreview(
                style = style,
                corner = style.previewCorner(),
                size = 34.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.labelEs,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ui.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.descriptionEs,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ui.accent),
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
    }
}
