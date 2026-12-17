package com.example.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.game.AnimationSpeed
import com.example.game.CpuDifficulty
import com.example.game.PlayerAvatar
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.FloatingNavDock
import com.example.ui.components.HomeDockTab
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.DamasTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    playerName: String,
    selectedAvatar: PlayerAvatar,
    selectedCpuDifficulty: CpuDifficulty,
    animationsEnabled: Boolean,
    selectedAnimationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    soundVolume: Float,
    vibrationEnabled: Boolean,
    updateCheckInProgress: Boolean,
    updateStatusMessage: String?,
    onPlayerNameChange: (String) -> Unit,
    onSelectAvatar: (PlayerAvatar) -> Unit,
    onSelectCpuDifficulty: (CpuDifficulty) -> Unit,
    onAnimationsEnabledChange: (Boolean) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onPreviewSound: () -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenRules: () -> Unit,
    onUnlockEasterEgg: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onOpenHome)
    val ui = DamasTheme.palette
    val scrollState = rememberScrollState()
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Column(
                    modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Perfil",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.02).em
                        ),
                        color = ui.textPrimary
                    )
                    Text(
                        text = "Tu identidad y preferencias de partida",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = ui.textSecondary
                    )
                }

                // Block 1: Preset Vector Avatar & Player Name
                ArtisanalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PlayerAvatarBadge(
                            avatar = selectedAvatar,
                            size = 66.dp,
                            ringColor = ui.accent
                        )
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = onPlayerNameChange,
                            label = { Text("Nombre de jugador") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ui.accent,
                                unfocusedBorderColor = ui.borderSubtle,
                                focusedContainerColor = ui.bgCardDeep,
                                unfocusedContainerColor = ui.bgCardDeep,
                                focusedTextColor = ui.textPrimary,
                                unfocusedTextColor = ui.textPrimary,
                                focusedLabelColor = ui.accent,
                                unfocusedLabelColor = ui.textSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_name_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Elige tu avatar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ui.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerAvatar.entries.chunked(5).forEach { rowAvatars ->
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
                                            .heightIn(min = 64.dp)
                                            .clip(tileShape)
                                            .background(if (selected) ui.accent.copy(alpha = 0.16f) else ui.bgCardDeep)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) ui.accent else ui.borderSubtle,
                                                shape = tileShape
                                            )
                                            .clickable { onSelectAvatar(avatar) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("profile_avatar_${avatar.id}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PlayerAvatarBadge(
                                            avatar = avatar,
                                            size = 32.dp,
                                            ringColor = if (selected) ui.accent else ui.borderOutline
                                        )
                                        Text(
                                            text = avatar.labelEs,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) ui.textPrimary else ui.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Block 2: Default CPU Difficulty (3-Option Flat Segmented Selector)
                ArtisanalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Text(
                        text = "Dificultad de CPU predeterminada",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ui.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedCpuDifficulty.descriptionEs,
                        style = MaterialTheme.typography.bodySmall,
                        color = ui.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlatSegmentedSelector(
                        options = CpuDifficulty.entries,
                        selectedOption = selectedCpuDifficulty,
                        labelOf = { it.labelEs },
                        tagPrefix = "profile_cpu_",
                        wireOf = { it.wireValue },
                        onSelect = onSelectCpuDifficulty
                    )
                }

                // Block 3: Sound & Volume + Vibration Toggle
                ArtisanalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    val volumePercent = (soundVolume * 100f).roundToInt().coerceIn(0, 100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Volumen general",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ui.textPrimary
                        )
                        Text(
                            text = "$volumePercent%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ui.accent
                        )
                    }
                    Slider(
                        value = soundVolume,
                        onValueChange = onSoundVolumeChange,
                        onValueChangeFinished = onPreviewSound,
                        enabled = soundEnabled,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ui.accent,
                            activeTrackColor = ui.accent,
                            inactiveTrackColor = ui.bgCardDeep,
                            disabledThumbColor = ui.textSecondary,
                            disabledActiveTrackColor = ui.borderOutline,
                            disabledInactiveTrackColor = ui.bgCardDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_volume_slider")
                    )

                    BrassRuleDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    FlatSwitchRow(
                        title = "Efectos de sonido",
                        subtitle = "Sonidos al mover, saltar y ganar",
                        checked = soundEnabled,
                        onCheckedChange = onSoundEnabledChange,
                        tag = "profile_sound_switch"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    BrassRuleDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    FlatSwitchRow(
                        title = "Vibración",
                        subtitle = "Respuesta háptica al interactuar",
                        checked = vibrationEnabled,
                        onCheckedChange = { enabled ->
                            onVibrationEnabledChange(enabled)
                            if (enabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        tag = "profile_vibration_switch"
                    )
                }

                // Block 4: Animations & Speed
                ArtisanalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    FlatSwitchRow(
                        title = "Activar animaciones",
                        subtitle = "Saltos fluidos y transiciones en el tablero",
                        checked = animationsEnabled,
                        onCheckedChange = onAnimationsEnabledChange,
                        tag = "profile_animations_switch"
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (animationsEnabled) 1f else 0.42f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Velocidad de animación",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ui.textSecondary
                        )
                        FlatSegmentedSelector(
                            options = AnimationSpeed.entries,
                            selectedOption = selectedAnimationSpeed,
                            labelOf = { it.labelEs },
                            tagPrefix = "profile_anim_speed_",
                            wireOf = { it.wireValue },
                            enabled = animationsEnabled,
                            onSelect = onSelectAnimationSpeed
                        )
                    }
                }

                // Block 5: Rules & Updates / Version (keeps Easter Egg intact)
                ArtisanalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenRules,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ui.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_rules_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = ui.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reglas",
                                style = MaterialTheme.typography.labelLarge,
                                color = ui.textPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            enabled = !updateCheckInProgress,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ui.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_check_updates_button")
                        ) {
                            if (updateCheckInProgress) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ui.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = ui.accentSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (updateCheckInProgress) "Buscando…" else "Actualizar",
                                style = MaterialTheme.typography.labelLarge,
                                color = ui.textPrimary
                            )
                        }
                    }

                    if (!updateStatusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = updateStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ui.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = secretHintMessage ?: "Damas Arcanas v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (secretHintMessage != null) ui.accent else ui.textSecondary,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastVersionTapMs > 1800L) versionTapCount = 0
                                lastVersionTapMs = now
                                versionTapCount += 1
                                val remaining = 7 - versionTapCount
                                when {
                                    remaining <= 0 -> {
                                        versionTapCount = 0
                                        secretHintMessage = null
                                        if (vibrationEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onUnlockEasterEgg()
                                    }
                                    remaining <= 3 -> {
                                        if (vibrationEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        secretHintMessage = "Faltan $remaining toques…"
                                    }
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("profile_version_label")
                    )
                }
            }
        }

        FloatingNavDock(
            selectedTab = HomeDockTab.PROFILE,
            onSelectTab = { tab ->
                when (tab) {
                    HomeDockTab.PLAY -> onOpenHome()
                    HomeDockTab.APPEARANCE -> onOpenAppearance()
                    HomeDockTab.PROFILE -> Unit
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun <T> FlatSegmentedSelector(
    options: List<T>,
    selectedOption: T,
    labelOf: (T) -> String,
    tagPrefix: String,
    wireOf: (T) -> String,
    enabled: Boolean = true,
    onSelect: (T) -> Unit
) {
    val ui = DamasTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ui.bgCardDeep)
            .border(1.dp, ui.borderSubtle, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) ui.accent else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(option) }
                    .testTag("$tagPrefix${wireOf(option)}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) ui.onAccent else ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FlatSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val ui = DamasTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = ui.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ui.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ui.onAccent,
                checkedTrackColor = ui.accent,
                checkedBorderColor = ui.accent,
                uncheckedThumbColor = ui.textSecondary,
                uncheckedTrackColor = ui.bgCardDeep,
                uncheckedBorderColor = ui.borderOutline
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
