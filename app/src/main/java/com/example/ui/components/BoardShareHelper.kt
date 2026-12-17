package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.game.GameMode
import com.example.game.GameState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Renders a polished branded PNG snapshot of the current Chinese Checkers board
 * into app cache and opens the Android system share sheet via zero-permission FileProvider.
 */
object BoardShareHelper {

    suspend fun shareBoardBitmap(
        context: Context,
        boardBitmap: Bitmap,
        game: GameState,
        roomCodeBadge: String?
    ) {
        val shareFileResult = withContext(Dispatchers.IO) {
            runCatching {
                val framed = composeShareCardBitmap(
                    boardBitmap = boardBitmap,
                    game = game,
                    roomCodeBadge = roomCodeBadge
                )
                val shareDir = File(context.cacheDir, "shared_boards").apply { mkdirs() }
                // Keep cache tidy by removing older snapshots
                shareDir.listFiles()?.forEach { old ->
                    if (old.isFile && old.name.startsWith("damas_tablero_")) {
                        old.delete()
                    }
                }
                val file = File(shareDir, "damas_tablero_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    framed.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                if (framed !== boardBitmap && !framed.isRecycled) {
                    framed.recycle()
                }
                file
            }
        }

        shareFileResult.fold(
            onSuccess = { file ->
                try {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val modeText = when (game.gameMode) {
                        GameMode.CLASSIC -> "Clásico"
                        GameMode.ARCANE -> "Batalla Arcano"
                        GameMode.BLITZ -> "Relámpago ${game.blitz?.initialClockSeconds ?: 20}s"
                    }
                    val summaryText = if (game.winner != null) {
                        "¡${game.winner.name} ganó en Damas Arcanas ($modeText · ${game.moveCount} jugadas)!"
                    } else {
                        "Mi partida de Damas Arcanas · Modo $modeText · Jugada #${game.moveCount}"
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, summaryText)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Compartir tablero de Damas Arcanas").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                } catch (_: Exception) {
                    Toast.makeText(context, "No se pudo abrir el menú de compartir.", Toast.LENGTH_SHORT).show()
                }
            },
            onFailure = {
                Toast.makeText(context, "No se pudo capturar la imagen del tablero.", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun composeShareCardBitmap(
        boardBitmap: Bitmap,
        game: GameState,
        roomCodeBadge: String?
    ): Bitmap {
        val targetWidth = 1080
        val headerHeight = 148
        val footerHeight = 148
        val horizontalPadding = 36
        val boardAreaWidth = targetWidth - horizontalPadding * 2

        val srcW = boardBitmap.width.coerceAtLeast(1)
        val srcH = boardBitmap.height.coerceAtLeast(1)
        val aspect = srcH.toFloat() / srcW.toFloat()
        val boardDrawHeight = (boardAreaWidth * aspect).roundToInt().coerceIn(720, 1280)
        val totalHeight = headerHeight + boardDrawHeight + footerHeight

        val result = Bitmap.createBitmap(targetWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Rich dark obsidian-to-walnut gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                targetWidth.toFloat(),
                totalHeight.toFloat(),
                intArrayOf(0xFF16110E.toInt(), 0xFF0E0B09.toInt(), 0xFF1A1410.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, targetWidth.toFloat(), totalHeight.toFloat(), bgPaint)

        // Subtle gold framing border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x66D9AE57
        }
        canvas.drawRoundRect(
            RectF(18f, 18f, targetWidth - 18f, totalHeight - 18f),
            34f,
            34f,
            borderPaint
        )

        // Header title & mode pill
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3D58D.toInt()
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("DAMAS CHINAS", 54f, 84f, titlePaint)

        val modeLabel = when (game.gameMode) {
            GameMode.CLASSIC -> "Modo Clásico"
            GameMode.ARCANE -> "Batalla Arcano"
            GameMode.BLITZ -> "Relámpago · ${game.blitz?.initialClockSeconds ?: 20}s"
        }
        val subtitleText = buildString {
            append(modeLabel)
            if (!roomCodeBadge.isNullOrBlank()) {
                append(" · Sala ")
                append(roomCodeBadge)
            }
            append(" · Jugada #")
            append(game.moveCount)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC7BAA6.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(subtitleText, 54f, 124f, subtitlePaint)

        // Draw captured board bitmap centered in its frame
        val srcRect = Rect(0, 0, srcW, srcH)
        val dstRect = RectF(
            horizontalPadding.toFloat(),
            headerHeight.toFloat(),
            (horizontalPadding + boardAreaWidth).toFloat(),
            (headerHeight + boardDrawHeight).toFloat()
        )
        val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(boardBitmap, srcRect, dstRect, boardPaint)

        // Footer divider & status / players line
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44D9AE57
            strokeWidth = 2f
        }
        val footerTop = (headerHeight + boardDrawHeight + 18).toFloat()
        canvas.drawLine(54f, footerTop, targetWidth - 54f, footerTop, dividerPaint)

        val statusLine = if (game.winner != null) {
            "Ganador: ${game.winner.name}"
        } else {
            "Turno actual: ${game.currentPlayer.name}"
        }
        val footerMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF7EFE2.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(statusLine, 54f, footerTop + 50f, footerMainPaint)

        val playersLine = game.players.joinToString("  ·  ") { p ->
            val tag = when {
                p.isEliminated -> "${p.name} (X)"
                else -> p.name
            }
            tag
        }
        val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB8A994.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val trimmedPlayers = if (playersLine.length > 62) playersLine.take(59) + "…" else playersLine
        canvas.drawText(trimmedPlayers, 54f, footerTop + 92f, footerSubPaint)

        return result
    }
}
