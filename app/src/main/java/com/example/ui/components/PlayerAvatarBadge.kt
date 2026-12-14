package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.StarCorner
import com.example.ui.theme.DamasTheme

private data class AvatarVisualSpec(
    val icon: ImageVector,
    val bgTop: Color,
    val bgBottom: Color,
    val iconTint: Color
)

private fun PlayerAvatar.visualSpec(): AvatarVisualSpec = when (this) {
    PlayerAvatar.CROWN -> AvatarVisualSpec(
        Icons.Rounded.WorkspacePremium, Color(0xFF5A3E18), Color(0xFF281909), Color(0xFFFFE082)
    )
    PlayerAvatar.STAR -> AvatarVisualSpec(
        Icons.Rounded.AutoAwesome, Color(0xFF23396A), Color(0xFF101B38), Color(0xFF90CAF9)
    )
    PlayerAvatar.FLAME -> AvatarVisualSpec(
        Icons.Rounded.LocalFireDepartment, Color(0xFF6B2219), Color(0xFF2E0D09), Color(0xFFFFAB91)
    )
    PlayerAvatar.DIAMOND -> AvatarVisualSpec(
        Icons.Rounded.Diamond, Color(0xFF155159), Color(0xFF0A282D), Color(0xFF80DEEA)
    )
    PlayerAvatar.BOLT -> AvatarVisualSpec(
        Icons.Rounded.Bolt, Color(0xFF5C4B12), Color(0xFF292107), Color(0xFFFFF176)
    )
    PlayerAvatar.SHIELD -> AvatarVisualSpec(
        Icons.Rounded.Shield, Color(0xFF214D34), Color(0xFF0D2418), Color(0xFFA5D6A7)
    )
    PlayerAvatar.MOON -> AvatarVisualSpec(
        Icons.Rounded.NightsStay, Color(0xFF3E2463), Color(0xFF1B0E30), Color(0xFFD1C4E9)
    )
    PlayerAvatar.LOTUS -> AvatarVisualSpec(
        Icons.Rounded.Spa, Color(0xFF632145), Color(0xFF2D0D1E), Color(0xFFF48FB1)
    )
    PlayerAvatar.COMPASS -> AvatarVisualSpec(
        Icons.Rounded.Explore, Color(0xFF4F3424), Color(0xFF22140D), Color(0xFFFFCC80)
    )
    PlayerAvatar.PAW -> AvatarVisualSpec(
        Icons.Rounded.Pets, Color(0xFF34454E), Color(0xFF162026), Color(0xFFCFD8DC)
    )
}

@Composable
fun PlayerAvatarBadge(
    avatar: PlayerAvatar,
    size: Dp = 36.dp,
    ringColor: Color = DamasTheme.palette.accentBright,
    modifier: Modifier = Modifier
) {
    val spec = avatar.visualSpec()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(spec.bgTop, spec.bgBottom)))
            .border(width = (size.value * 0.055f).coerceIn(1.2f, 2.2f).dp, color = ringColor, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = spec.icon,
            contentDescription = avatar.labelEs,
            tint = spec.iconTint,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun PieceStylePreview(
    style: PieceStyle,
    corner: StarCorner = StarCorner.BOTTOM,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    val palette = corner.marblePalette()
    val filigreeBright = DamasTheme.palette.accentBright
    Canvas(modifier = modifier.size(size)) {
        val radius = (this.size.minDimension * 0.40f)
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawStyledPiece(
            style = style,
            center = center,
            shadowCenter = center + Offset(radius * 0.16f, radius * 0.24f),
            radius = radius,
            palette = palette,
            isSelected = false,
            pulse = 1f,
            subtleTurnGlow = false,
            filigreeBright = filigreeBright
        )
    }
}
