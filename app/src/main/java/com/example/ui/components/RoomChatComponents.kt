package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerAvatar
import com.example.online.RoomChatMessage
import com.example.ui.theme.DamasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_CHAT_PHRASES = listOf(
    "¡Hola!",
    "¡Listo!",
    "¡Buena jugada!",
    "¡Buen salto!",
    "Un segundo",
    "¡Buena partida!"
)

private enum class ChatEventKind {
    NORMAL,
    ARCANE_CAST,
    ARCANE_PICKUP,
    ARCANE_SHIELD,
    BLITZ_TIMEOUT,
    SURRENDER
}

private fun classifyChatEvent(text: String): ChatEventKind = when {
    text.startsWith("✨ ") -> ChatEventKind.ARCANE_CAST
    text.startsWith("🔮 ") -> ChatEventKind.ARCANE_PICKUP
    text.startsWith("🛡️ ") -> ChatEventKind.ARCANE_SHIELD
    text.startsWith("⏱️ ") -> ChatEventKind.BLITZ_TIMEOUT
    text.startsWith("🏳️ ") -> ChatEventKind.SURRENDER
    else -> ChatEventKind.NORMAL
}

private fun isArcaneHistoryEvent(kind: ChatEventKind): Boolean =
    kind == ChatEventKind.ARCANE_CAST ||
        kind == ChatEventKind.ARCANE_PICKUP ||
        kind == ChatEventKind.ARCANE_SHIELD

@Composable
fun LobbyChatPreviewCard(
    messages: List<RoomChatMessage>,
    unreadCount: Int,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(
        modifier = modifier
            .clickable(onClick = onOpenChat)
            .testTag("waiting_room_open_chat_button"),
        highlighted = unreadCount > 0,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = null,
                tint = ui.accentBright,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Chat de la sala",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = ui.statusSuccess
                ) {
                    Text(
                        text = if (unreadCount > 9) "9+ nuevos" else "$unreadCount nuevo(s)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ui.onAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = ui.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Abrir",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ui.accentBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val recent = messages.takeLast(2)
        if (recent.isEmpty()) {
            Text(
                text = "Aún no hay mensajes. Toca aquí para saludar a la mesa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                recent.forEach { msg ->
                    val eventKind = classifyChatEvent(msg.text)
                    val isSystemNotice = eventKind != ChatEventKind.NORMAL
                    val accent = msg.senderCorner.marblePalette().primary
                    val noticeColor = when (eventKind) {
                        ChatEventKind.ARCANE_CAST -> ArcaneGlowViolet
                        ChatEventKind.ARCANE_PICKUP, ChatEventKind.ARCANE_SHIELD -> ArcaneGlowCyan
                        ChatEventKind.BLITZ_TIMEOUT -> BlitzGlowAmber
                        ChatEventKind.SURRENDER -> ui.statusError
                        ChatEventKind.NORMAL -> MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarbleDot(corner = msg.senderCorner, size = 12.dp)
                        if (!isSystemNotice) {
                            Text(
                                text = "${msg.senderName}: ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = noticeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoomChatBottomSheet(
    roomCode: String,
    currentUserId: String,
    messages: List<RoomChatMessage>,
    isSending: Boolean,
    onlineCount: Int,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    isArcaneMode: Boolean = false,
    readOnlyHistory: Boolean = false
) {
    val ui = DamasTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var draftText by rememberSaveable(roomCode) { mutableStateOf("") }
    var filterPowersOnly by rememberSaveable(roomCode) { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val isImeVisible = WindowInsets.isImeVisible

    val displayedMessages = remember(messages, filterPowersOnly, readOnlyHistory) {
        if (readOnlyHistory || filterPowersOnly) {
            messages.filter { isArcaneHistoryEvent(classifyChatEvent(it.text)) }
        } else {
            messages
        }
    }
    val arcaneEventCount = remember(messages) {
        messages.count { isArcaneHistoryEvent(classifyChatEvent(it.text)) }
    }

    LaunchedEffect(displayedMessages.size, isImeVisible) {
        if (displayedMessages.isNotEmpty()) {
            listState.animateScrollToItem(displayedMessages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ui.bgCardBottom,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = ui.accent.copy(alpha = 0.55f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (readOnlyHistory) Icons.Rounded.AutoAwesome else Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = if (readOnlyHistory) ArcaneGlowViolet else ui.accentBright,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            readOnlyHistory -> "Historial Arcano"
                            isArcaneMode -> "Chat e Historial · $roomCode"
                            else -> "Chat · Sala $roomCode"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (readOnlyHistory) ArcaneGlowViolet else ui.statusSuccess)
                        )
                        Text(
                            text = when {
                                readOnlyHistory -> "$arcaneEventCount evento(s) arcano(s) registrado(s)"
                                isArcaneMode -> "$onlineCount en línea · $arcaneEventCount poder(es) registrado(s)"
                                else -> "$onlineCount en línea ahora"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (readOnlyHistory) ArcaneGlowViolet else ui.statusSuccess
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("room_chat_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isArcaneMode && !readOnlyHistory) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        false to "Todo (${messages.size})",
                        true to "Poderes ($arcaneEventCount)"
                    ).forEach { (onlyPowers, label) ->
                        val selected = filterPowersOnly == onlyPowers
                        val chipColor = if (onlyPowers) ArcaneGlowViolet else ui.accentBright
                        Surface(
                            shape = CircleShape,
                            color = if (selected) chipColor.copy(alpha = 0.22f) else ui.bgCardDeep,
                            border = BorderStroke(
                                width = if (selected) 1.3.dp else 1.dp,
                                color = if (selected) chipColor else ui.accent.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { filterPowersOnly = onlyPowers }
                                .testTag(if (onlyPowers) "chat_filter_powers" else "chat_filter_all")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (onlyPowers) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = chipColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) chipColor else ui.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            BrassRuleDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = if (readOnlyHistory) 420.dp else 320.dp)
            ) {
                if (displayedMessages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (readOnlyHistory || filterPowersOnly) Icons.Rounded.AutoAwesome else Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = (if (readOnlyHistory || filterPowersOnly) ArcaneGlowViolet else ui.accent).copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = when {
                                readOnlyHistory || filterPowersOnly -> "Aún no se han recogido runas ni lanzado poderes en esta partida."
                                isArcaneMode -> "Aquí verás los mensajes de la sala y el historial de poderes arcanos en tiempo real."
                                else -> "Saluda a la mesa o usa una frase rápida para coordinar la partida."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = displayedMessages,
                            key = { msg -> msg.id.ifBlank { "${msg.senderUid}_${msg.createdAt?.seconds}_${msg.text}" } }
                        ) { msg ->
                            val isMine = msg.senderUid == currentUserId
                            val timeLabel = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: ""
                            val eventKind = classifyChatEvent(msg.text)
                            if (eventKind != ChatEventKind.NORMAL) {
                                ChatSystemNoticePill(
                                    message = msg,
                                    eventKind = eventKind,
                                    timeLabel = timeLabel
                                )
                            } else {
                                ChatMessageBubble(
                                    message = msg,
                                    isMine = isMine,
                                    timeLabel = timeLabel
                                )
                            }
                        }
                    }
                }
            }

            if (!readOnlyHistory) {
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(QUICK_CHAT_PHRASES) { phrase ->
                        Surface(
                            shape = CircleShape,
                            color = ui.bgCardElevated,
                            border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.34f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !isSending) {
                                    onSendMessage(phrase)
                                }
                                .testTag("quick_chat_${phrase.hashCode()}")
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = ui.accentBright,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val submit = {
                        val trimmed = draftText.trim()
                        if (trimmed.isNotEmpty() && !isSending) {
                            onSendMessage(trimmed)
                            draftText = ""
                        }
                    }
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 240) draftText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ui.textPrimary),
                        placeholder = {
                            Text(
                                text = "Escribe un mensaje...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ui.textSecondary
                            )
                        },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ui.textPrimary,
                            unfocusedTextColor = ui.textPrimary,
                            cursorColor = ui.accentBright,
                            focusedPlaceholderColor = ui.textSecondary,
                            unfocusedPlaceholderColor = ui.textSecondary,
                            focusedBorderColor = ui.accentBright,
                            unfocusedBorderColor = ui.accent.copy(alpha = 0.35f),
                            focusedContainerColor = ui.bgCardDeep,
                            unfocusedContainerColor = ui.bgCardDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("room_chat_input")
                    )

                    val canSend = draftText.trim().isNotEmpty() && !isSending
                    Surface(
                        shape = CircleShape,
                        color = if (canSend) ui.accent else ui.bgCardElevated,
                        modifier = Modifier.requiredSize(48.dp)
                    ) {
                        IconButton(
                            onClick = submit,
                            enabled = canSend,
                            modifier = Modifier
                                .requiredSize(48.dp)
                                .testTag("room_chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Enviar mensaje",
                                tint = if (canSend) ui.onAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSystemNoticePill(
    message: RoomChatMessage,
    eventKind: ChatEventKind,
    timeLabel: String
) {
    val ui = DamasTheme.palette
    val pillShape = RoundedCornerShape(14.dp)
    val tint = when (eventKind) {
        ChatEventKind.ARCANE_CAST -> ArcaneGlowViolet
        ChatEventKind.ARCANE_PICKUP -> ArcaneGlowCyan
        ChatEventKind.ARCANE_SHIELD -> Color(0xFF60A5FA)
        ChatEventKind.BLITZ_TIMEOUT -> BlitzGlowAmber
        ChatEventKind.SURRENDER -> ui.statusError
        ChatEventKind.NORMAL -> ui.accentBright
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(pillShape)
                .background(tint.copy(alpha = 0.14f))
                .border(1.dp, tint.copy(alpha = 0.48f), pillShape)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag(
                    if (isArcaneHistoryEvent(eventKind)) "chat_arcane_history_pill"
                    else "chat_system_notice_pill"
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MarbleDot(corner = message.senderCorner, size = 12.dp)
            Text(
                text = message.text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ui.textPrimary,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (timeLabel.isNotBlank()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = ui.textSecondary.copy(alpha = 0.80f)
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: RoomChatMessage,
    isMine: Boolean,
    timeLabel: String
) {
    val ui = DamasTheme.palette
    val accent = message.senderCorner.marblePalette().primary
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isMine) 16.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 16.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            if (message.senderAvatarId.isNotBlank()) {
                PlayerAvatarBadge(
                    avatar = PlayerAvatar.fromId(message.senderAvatarId),
                    size = 26.dp,
                    ringColor = accent
                )
            } else {
                MarbleDot(corner = message.senderCorner, size = 20.dp)
            }
            Spacer(modifier = Modifier.width(7.dp))
        }

        Column(
            modifier = Modifier
                .widthIn(max = 275.dp)
                .clip(bubbleShape)
                .background(
                    if (isMine) ui.bgHighlightTop else ui.bgCardElevated
                )
                .border(
                    width = 1.dp,
                    color = if (isMine) ui.accent.copy(alpha = 0.48f) else accent.copy(alpha = 0.36f),
                    shape = bubbleShape
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isMine) {
                    Text(
                        text = message.senderName.ifBlank { "Jugador" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Tú",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ui.accentBright
                    )
                }
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
