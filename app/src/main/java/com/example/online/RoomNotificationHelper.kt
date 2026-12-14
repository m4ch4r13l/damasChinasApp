package com.example.online

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object RoomNotificationHelper {

    const val EXTRA_OPEN_ROOM_CODE = "extra_open_room_code"

    private const val CHANNEL_ID = "damas_room_alerts"
    private const val NOTIF_ID_JOIN = 2101
    private const val NOTIF_ID_READY = 2102
    private const val NOTIF_ID_CHAT = 2103
    private const val NOTIF_ID_TURN = 2104

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_room_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando es tu turno de mover, un jugador entra a tu sala, está listo o envía un mensaje."
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyPlayerJoined(
        context: Context,
        roomCode: String,
        playerName: String,
        playerCount: Int,
        maxPlayers: Int,
        isRoomFull: Boolean
    ) {
        val title = if (isRoomFull) {
            "¡Sala $roomCode llena y lista!"
        } else {
            "Nuevo jugador en sala $roomCode"
        }
        val body = if (isRoomFull) {
            "$playerName se unió ($playerCount/$maxPlayers). Ya puedes iniciar la partida."
        } else {
            "$playerName se unió a tu mesa ($playerCount/$maxPlayers)."
        }
        postNotification(
            context = context,
            notificationId = NOTIF_ID_JOIN + (roomCode.hashCode() and 0xFF),
            title = title,
            body = body,
            roomCode = roomCode
        )
    }

    fun notifyRoomReady(
        context: Context,
        roomCode: String,
        playerName: String,
        readyGuests: Int,
        totalGuests: Int,
        allReady: Boolean
    ) {
        val title = if (allReady) {
            "¡Sala $roomCode lista para jugar!"
        } else {
            "$playerName está listo en sala $roomCode"
        }
        val body = if (allReady) {
            "Todos los jugadores están listos ($readyGuests/$totalGuests). Toca para iniciar."
        } else {
            "$playerName marcó Listo ($readyGuests/$totalGuests invitados listos)."
        }
        postNotification(
            context = context,
            notificationId = NOTIF_ID_READY + (roomCode.hashCode() and 0xFF),
            title = title,
            body = body,
            roomCode = roomCode
        )
    }

    fun notifyYourTurn(
        context: Context,
        roomCode: String,
        previousPlayerName: String?,
        moveCount: Int
    ) {
        val title = "¡Es tu turno! · Sala $roomCode"
        val body = when {
            moveCount <= 0 -> "La partida comenzó y te toca abrir el juego. Toca para mover."
            !previousPlayerName.isNullOrBlank() -> "$previousPlayerName ya movió (jugada #$moveCount). Toca para hacer tu jugada."
            else -> "Te toca mover en la jugada #${moveCount + 1}. Toca para volver al tablero."
        }
        postNotification(
            context = context,
            notificationId = NOTIF_ID_TURN + (roomCode.hashCode() and 0xFF),
            title = title,
            body = body,
            roomCode = roomCode
        )
    }

    fun notifyChatMessage(
        context: Context,
        roomCode: String,
        senderName: String,
        text: String
    ) {
        postNotification(
            context = context,
            notificationId = NOTIF_ID_CHAT + (roomCode.hashCode() and 0xFF),
            title = "$senderName · Sala $roomCode",
            body = text,
            roomCode = roomCode
        )
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        roomCode: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROOM_CODE, roomCode)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
