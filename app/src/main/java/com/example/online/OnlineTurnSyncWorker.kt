package com.example.online

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit

/**
 * Play-policy-compliant background WorkManager worker that:
 * 1. Advances stuck online CPU turns when the room host has closed the app.
 * 2. Fires deduplicated system notifications when it is the signed-in player's turn
 *    or when a hosted waiting room gets new players / becomes ready.
 */
class OnlineTurnSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        if (uid == null) {
            OnlineTurnWorkScheduler.cancelAll(applicationContext)
            return Result.success()
        }

        val databaseId = applicationContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val repository = OnlineRoomRepository(db)

        val roomsResult = repository.fetchMyRoomsOnce(uid)
        val rooms = roomsResult.getOrElse { error ->
            Log.w(TAG, "Background online room check failed", error)
            return Result.retry()
        }

        val activeRooms = rooms.filter { it.parsedStatus != OnlineRoomStatus.FINISHED }
        for (room in activeRooms) {
            when (room.parsedStatus) {
                OnlineRoomStatus.PLAYING -> processPlayingRoom(repository, room, uid)
                OnlineRoomStatus.WAITING -> processWaitingRoom(room, uid)
                OnlineRoomStatus.FINISHED -> Unit
            }
        }

        return Result.success()
    }

    private suspend fun processPlayingRoom(
        repository: OnlineRoomRepository,
        initialRoom: OnlineRoom,
        uid: String
    ) {
        var current = initialRoom
        var botSteps = 0
        // If one or more CPUs are next in line and the host closed the app, advance them atomically.
        while (
            current.parsedStatus == OnlineRoomStatus.PLAYING &&
            current.isCurrentTurnBot &&
            !current.isMemberSurrendered(uid) &&
            botSteps < MAX_CONSECUTIVE_BOT_STEPS
        ) {
            val advanced = repository.tryAdvanceSingleBotTurn(current).getOrNull() ?: break
            if (advanced.moveCount == current.moveCount && advanced.currentTurnUid == current.currentTurnUid) {
                break
            }
            current = advanced
            botSteps++
        }

        if (current.parsedStatus == OnlineRoomStatus.PLAYING && current.currentTurnUid == uid) {
            if (!TurnNotificationStore.hasNotifiedOrSeenTurn(applicationContext, current.roomCode, current.moveCount)) {
                TurnNotificationStore.markTurnNotifiedOrSeen(applicationContext, current.roomCode, current.moveCount)
                val prevSlot = (current.lastMove?.get("playerSlot") as? Number)?.toInt()
                val prevName = prevSlot?.let { slot ->
                    current.parsedPlayers.firstOrNull { it.slot.toInt() == slot }?.name
                }
                RoomNotificationHelper.notifyYourTurn(
                    context = applicationContext,
                    roomCode = current.roomCode,
                    previousPlayerName = prevName,
                    moveCount = current.moveCount.toInt()
                )
            }
        }
    }

    private fun processWaitingRoom(room: OnlineRoom, uid: String) {
        if (room.hostUid != uid) return

        val prevCount = TurnNotificationStore.getLastSeenWaitingMembers(applicationContext, room.roomCode)
        val currentCount = room.totalPlayerCount
        TurnNotificationStore.setLastSeenWaitingMembers(applicationContext, room.roomCode, currentCount)

        if (prevCount in 1 until currentCount) {
            val newestGuest = room.parsedPlayers.lastOrNull { it.uid != uid && !it.bot }
            if (newestGuest != null) {
                RoomNotificationHelper.notifyPlayerJoined(
                    context = applicationContext,
                    roomCode = room.roomCode,
                    playerName = newestGuest.name.ifBlank { "Un jugador" },
                    playerCount = currentCount,
                    maxPlayers = room.maxPlayers.toInt(),
                    isRoomFull = room.isRoomFull
                )
            }
        }

        if (room.isReadyToStart) {
            if (!TurnNotificationStore.wasWaitingReadyNotified(applicationContext, room.roomCode)) {
                TurnNotificationStore.setWaitingReadyNotified(applicationContext, room.roomCode, true)
                val readyName = room.parsedPlayers
                    .lastOrNull { it.uid != uid && !it.bot && room.isMemberReady(it.uid) }
                    ?.name
                    ?: "Todos"
                RoomNotificationHelper.notifyRoomReady(
                    context = applicationContext,
                    roomCode = room.roomCode,
                    playerName = readyName,
                    readyGuests = room.readyGuestCount,
                    totalGuests = room.guestUids.size,
                    allReady = true
                )
            }
        } else {
            TurnNotificationStore.setWaitingReadyNotified(applicationContext, room.roomCode, false)
        }
    }

    companion object {
        private const val TAG = "OnlineTurnSyncWorker"
        private const val MAX_CONSECUTIVE_BOT_STEPS = 5
    }
}

object OnlineTurnWorkScheduler {
    private const val PERIODIC_WORK_NAME = "damas_online_turn_periodic"
    private const val QUICK_WORK_NAME = "damas_online_turn_quick"

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun ensurePeriodicTurnSync(context: Context) {
        val request = PeriodicWorkRequestBuilder<OnlineTurnSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleQuickBackgroundCheck(context: Context) {
        val request = OneTimeWorkRequestBuilder<OnlineTurnSyncWorker>()
            .setInitialDelay(45, TimeUnit.SECONDS)
            .setConstraints(networkConstraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            QUICK_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(PERIODIC_WORK_NAME)
        wm.cancelUniqueWork(QUICK_WORK_NAME)
    }
}
