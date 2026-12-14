package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import com.example.BuildConfig
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.CategorizedBoardThemeSection
import com.example.ui.components.CategorizedPieceStyleSection
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.UiThemeSelectorSection
import com.example.ui.theme.DamasTheme
import kotlin.math.roundToInt

@Composable
fun ProfileCustomizationDialog(
    playerName: String,
    selectedAvatar: PlayerAvatar,
    selectedUiTheme: AppUiTheme,
    selectedBoardTheme: BoardVisualTheme,
    selectedPieceStyle: PieceStyle,
    selectedCpuDifficulty: CpuDifficulty,
    animationsEnabled: Boolean,
    selectedAnimationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    soundVolume: Float,
    isCloudProfileSynced: Boolean,
    updateCheckInProgress: Boolean = false,
    updateStatusMessage: String? = null,
    onPlayerNameChange: (String) -> Unit,
    onSelectAvatar: (PlayerAvatar) -> Unit,
    onSelectUiTheme: (AppUiTheme) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onSelectCpuDifficulty: (CpuDifficulty) -> Unit,
    onAnimationsEnabledChange: (Boolean) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onPreviewSound: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onUnlockEasterEgg: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val ui = DamasTheme.palette
    val haptic = LocalHapticFeedback.current
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableLongStateOf(0L) }
    var secretHintMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(secretHintMessage) {
        if (secretHintMessage != null) {
            delay(1750L)
            secretHintMessage = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(26.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(ui.bgCardTop, ui.bgCardBottom))
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(ui.accentBright.copy(alpha = 0.72f), ui.accent.copy(alpha = 0.22f))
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
                    ringColor = ui.accentBright
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perfil y Ajustes",
                        style = MaterialTheme.typography.titleLarge,
                        color = ui.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isCloudProfileSynced) Icons.Rounded.CloudDone else Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = if (isCloudProfileSynced) ui.statusSuccess else ui.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isCloudProfileSynced) "Guardado en tu cuenta Google"
                            else "Guardado en este dispositivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCloudProfileSynced) ui.statusSuccess else ui.textSecondary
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
                        tint = ui.textSecondary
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
                // 1. Animation & Audio Settings
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("AJUSTES DE ANIMACIÓN Y SONIDO")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ui.bgCardDeep,
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.20f)),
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
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Animación de fichas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ui.textPrimary
                                    )
                                    Text(
                                        text = if (animationsEnabled) "Salto a salto con arco suave"
                                        else "Desactivada (movimiento instantáneo)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ui.textSecondary
                                    )
                                }
                                Switch(
                                    checked = animationsEnabled,
                                    onCheckedChange = onAnimationsEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ui.onAccent,
                                        checkedTrackColor = ui.accentBright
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
                                                    if (selected) Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                                                    else Brush.horizontalGradient(listOf(ui.bgCardElevated, ui.bgCardElevated))
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.22f),
                                                    shape = pillShape
                                                )
                                                .clickable { onSelectAnimationSpeed(speed) }
                                                .testTag("settings_anim_speed_${speed.wireValue}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = speed.labelEs,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) ui.onAccent else ui.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ui.bgCardDeep,
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.20f)),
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
                                    tint = if (soundEnabled) ui.accentBright else ui.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Efectos de sonido",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ui.textPrimary
                                    )
                                    Text(
                                        text = "Menús, conexión, saltos y victoria (sin música)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ui.textSecondary
                                    )
                                }
                                Switch(
                                    checked = soundEnabled,
                                    onCheckedChange = onSoundEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ui.onAccent,
                                        checkedTrackColor = ui.accentBright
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
                                        color = ui.textSecondary
                                    )
                                    Slider(
                                        value = soundVolume.coerceIn(0f, 1f),
                                        onValueChange = onSoundVolumeChange,
                                        onValueChangeFinished = onPreviewSound,
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = ui.accentBright,
                                            activeTrackColor = ui.accent,
                                            inactiveTrackColor = ui.accent.copy(alpha = 0.22f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_sound_volume_slider")
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ui.accentBright,
                                        modifier = Modifier.width(38.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }

                BrassRuleDivider()

                // 2. Player Name & Avatar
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
                                tint = ui.accentBright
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
                                                if (selected) ui.accent.copy(alpha = 0.18f)
                                                else ui.bgCardDeep
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.16f),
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
                                            ringColor = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.42f)
                                        )
                                        Text(
                                            text = avatar.labelEs,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (selected) ui.accentBright else ui.textSecondary,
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

                BrassRuleDivider()

                // 3. COLOR DE INTERFAZ (5 UI palettes)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("COLOR DE INTERFAZ")
                    UiThemeSelectorSection(
                        selectedUiTheme = selectedUiTheme,
                        onSelectUiTheme = onSelectUiTheme
                    )
                }

                BrassRuleDivider()

                // 4. TABLERO GUARDADO (15 boards grouped by category, shared single source of truth)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("TABLERO GUARDADO")
                    CategorizedBoardThemeSection(
                        selectedBoardTheme = selectedBoardTheme,
                        onSelectBoardTheme = onSelectBoardTheme
                    )
                }

                BrassRuleDivider()

                // 5. TIPO DE FICHAS (15 piece styles with 2-line descriptions, shared single source of truth)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("TIPO DE FICHAS")
                    CategorizedPieceStyleSection(
                        selectedPieceStyle = selectedPieceStyle,
                        onSelectPieceStyle = onSelectPieceStyle
                    )
                }

                BrassRuleDivider()

                // 6. CPU Difficulty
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
                                        if (selected) Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                                        else Brush.horizontalGradient(listOf(ui.bgCardDeep, ui.bgCardDeep))
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.22f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelectCpuDifficulty(diff) }
                                    .testTag("profile_cpu_${diff.wireValue}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = diff.labelEs,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ui.onAccent else ui.textPrimary
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ui.bgCardDeep,
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedCpuDifficulty.descriptionEs,
                            style = MaterialTheme.typography.bodySmall,
                            color = ui.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                BrassRuleDivider()

                // 7. Beta Update Checker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.update_section_title))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ui.bgCardDeep,
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.20f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                val versionInteraction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(
                                            interactionSource = versionInteraction,
                                            indication = null
                                        ) {
                                            val now = SystemClock.elapsedRealtime()
                                            val nextCount = if (now - lastVersionTapMs <= 1_500L) {
                                                versionTapCount + 1
                                            } else {
                                                1
                                            }
                                            lastVersionTapMs = now
                                            if (nextCount >= 7) {
                                                versionTapCount = 0
                                                secretHintMessage = null
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onUnlockEasterEgg()
                                            } else {
                                                versionTapCount = nextCount
                                                if (nextCount >= 4) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val remaining = 7 - nextCount
                                                    val stepWord = if (remaining == 1) "paso" else "pasos"
                                                    secretHintMessage = "Estás a $remaining $stepWord de descubrir un secreto..."
                                                }
                                            }
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("version_easter_egg_trigger"),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Versión v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ui.textPrimary
                                    )
                                    Text(
                                        text = "Comprueba si hay un APK nuevo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ui.textSecondary
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    enabled = !updateCheckInProgress,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_check_updates_button")
                                ) {
                                    if (updateCheckInProgress) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = ui.accentBright
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.update_checking_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ui.accentBright
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.update_check_btn),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ui.accentBright
                                        )
                                    }
                                }
                            }
                            if (!updateStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = updateStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ui.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ui.accent,
                    contentColor = ui.onAccent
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

        // Subtle floating developer-style secret countdown pill
        AnimatedVisibility(
            visible = secretHintMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xF018101E),
                border = BorderStroke(1.2.dp, Color(0xFFF5D287).copy(alpha = 0.78f)),
                shadowElevation = 10.dp,
                modifier = Modifier.testTag("easter_egg_countdown_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFF69EC2),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = secretHintMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFCF4EA)
                    )
                }
            }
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
        color = DamasTheme.palette.accent
    )
}
