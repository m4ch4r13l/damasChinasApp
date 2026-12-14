package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.AnimationSpeed
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.StarCorner
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.PieceStylePreview
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.PanelBottomDeep
import com.example.ui.theme.PanelTopHighlight
import com.example.ui.theme.SageEmerald
import kotlin.math.roundToInt

@Composable
fun ProfileCustomizationDialog(
    playerName: String,
    selectedAvatar: PlayerAvatar,
    selectedBoardTheme: BoardVisualTheme,
    selectedPieceStyle: PieceStyle,
    selectedCpuDifficulty: CpuDifficulty,
    animationsEnabled: Boolean,
    selectedAnimationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    soundVolume: Float,
    isCloudProfileSynced: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onSelectAvatar: (PlayerAvatar) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onSelectCpuDifficulty: (CpuDifficulty) -> Unit,
    onAnimationsEnabledChange: (Boolean) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onPreviewSound: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(PanelTopHighlight, PanelBottomDeep))
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(BrassGoldBright.copy(alpha = 0.72f), BrassGold.copy(alpha = 0.22f))
                    ),
                    shape = shape
                )
                .testTag("profile_customization_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerAvatarBadge(
                    avatar = selectedAvatar,
                    size = 44.dp,
                    ringColor = BrassGoldBright
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perfil y Ajustes",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isCloudProfileSynced) Icons.Rounded.CloudDone else Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = if (isCloudProfileSynced) SageEmerald else BrassGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isCloudProfileSynced) "Guardado en tu cuenta Google"
                            else "Guardado en este dispositivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCloudProfileSynced) SageEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar ajustes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            BrassRuleDivider(modifier = Modifier.padding(horizontal = 18.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("AJUSTES DE ANIMACIÓN Y SONIDO")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A110C),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.20f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Animation,
                                    contentDescription = null,
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Animación de fichas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (animationsEnabled) "Salto a salto con arco suave"
                                        else "Desactivada (movimiento instantáneo)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = animationsEnabled,
                                    onCheckedChange = onAnimationsEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EspressoDark,
                                        checkedTrackColor = BrassGoldBright
                                    ),
                                    modifier = Modifier.testTag("settings_animations_switch")
                                )
                            }

                            if (animationsEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimationSpeed.entries.forEach { speed ->
                                        val selected = speed == selectedAnimationSpeed
                                        val pillShape = RoundedCornerShape(12.dp)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clip(pillShape)
                                                .background(
                                                    if (selected) Brush.horizontalGradient(listOf(BrassGoldBright, BrassGold))
                                                    else Brush.horizontalGradient(listOf(Color(0xFF241812), Color(0xFF241812)))
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.22f),
                                                    shape = pillShape
                                                )
                                                .clickable { onSelectAnimationSpeed(speed) }
                                                .testTag("settings_anim_speed_${speed.wireValue}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = speed.labelEs,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) EspressoDark else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A110C),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.20f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = if (soundEnabled) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Efectos de sonido",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Menús, conexión, saltos y victoria (sin música)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = soundEnabled,
                                    onCheckedChange = onSoundEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EspressoDark,
                                        checkedTrackColor = BrassGoldBright
                                    ),
                                    modifier = Modifier.testTag("settings_sound_switch")
                                )
                            }

                            if (soundEnabled) {
                                val pct = (soundVolume.coerceIn(0f, 1f) * 100f).roundToInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Volumen",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = soundVolume.coerceIn(0f, 1f),
                                        onValueChange = onSoundVolumeChange,
                                        onValueChangeFinished = onPreviewSound,
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = BrassGoldBright,
                                            activeTrackColor = BrassGold,
                                            inactiveTrackColor = BrassGold.copy(alpha = 0.22f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_sound_volume_slider")
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BrassGoldBright,
                                        modifier = Modifier.width(38.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }

                BrassRuleDivider()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("NOMBRE EN LA MESA")
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = onPlayerNameChange,
                        singleLine = true,
                        placeholder = { Text("Tu apodo") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = BrassGoldBright
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("AVATAR DE CUENTA")
                    val rows = PlayerAvatar.entries.chunked(5)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowAvatars ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowAvatars.forEach { avatar ->
                                    val selected = avatar == selectedAvatar
                                    val tileShape = RoundedCornerShape(14.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(tileShape)
                                            .background(
                                                if (selected) BrassGold.copy(alpha = 0.18f)
                                                else Color(0xFF1A110C)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.16f),
                                                shape = tileShape
                                            )
                                            .clickable { onSelectAvatar(avatar) }
                                            .testTag("avatar_option_${avatar.id}")
                                            .padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PlayerAvatarBadge(
                                            avatar = avatar,
                                            size = 34.dp,
                                            ringColor = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.42f)
                                        )
                                        Text(
                                            text = avatar.labelEs,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("TABLERO GUARDADO")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoardVisualTheme.entries.forEach { theme ->
                            val selected = theme == selectedBoardTheme
                            val tileShape = RoundedCornerShape(14.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) BrassGold.copy(alpha = 0.18f)
                                        else Color(0xFF1A110C)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.18f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelectBoardTheme(theme) }
                                    .testTag("profile_board_${theme.name.lowercase()}")
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(theme.surfaceLight, theme.previewSwatch, theme.plinthBottom)
                                            )
                                        )
                                        .border(1.4.dp, theme.filigreeBright, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (theme == BoardVisualTheme.OBSIDIAN_JADE) Color.White else EspressoDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = theme.labelEs,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("TIPO DE FICHAS")
                    val pieceRows = PieceStyle.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pieceRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { style ->
                                    val selected = style == selectedPieceStyle
                                    val previewCorner = when (style) {
                                        PieceStyle.CAT_EYE -> StarCorner.BOTTOM
                                        PieceStyle.FACETED_GEM -> StarCorner.TOP
                                        PieceStyle.ROYAL_PAWN -> StarCorner.BOTTOM_LEFT
                                        PieceStyle.COSMIC_ORB -> StarCorner.BOTTOM_RIGHT
                                    }
                                    val tileShape = RoundedCornerShape(14.dp)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 64.dp)
                                            .clip(tileShape)
                                            .background(
                                                if (selected) BrassGold.copy(alpha = 0.18f)
                                                else Color(0xFF1A110C)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.18f),
                                                shape = tileShape
                                            )
                                            .clickable { onSelectPieceStyle(style) }
                                            .testTag("profile_piece_${style.wireValue}")
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PieceStylePreview(
                                            style = style,
                                            corner = previewCorner,
                                            size = 34.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = style.labelEs,
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                                color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = style.descriptionEs,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("DIFICULTAD DE LA CPU")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CpuDifficulty.entries.forEach { diff ->
                            val selected = diff == selectedCpuDifficulty
                            val tileShape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) Brush.horizontalGradient(listOf(BrassGoldBright, BrassGold))
                                        else Brush.horizontalGradient(listOf(Color(0xFF1A110C), Color(0xFF1A110C)))
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.22f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelectCpuDifficulty(diff) }
                                    .testTag("profile_cpu_${diff.wireValue}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = diff.labelEs,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) EspressoDark else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF18100B),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedCpuDifficulty.descriptionEs,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = EspressoDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .height(52.dp)
                    .testTag("profile_done_button")
            ) {
                Text(
                    text = "Guardar y cerrar",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.3.sp,
            fontWeight = FontWeight.Bold
        ),
        color = BrassGold
    )
}
