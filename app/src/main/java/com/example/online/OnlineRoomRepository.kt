package com.example.online

import android.content.Context
import android.util.Log
import com.example.R
import com.example.game.ArcaneEngine
import com.example.game.BlitzMatchState
import com.example.game.BoardColorConfig
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.ColorAxis
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.GameMove
import com.example.game.GameState
import com.example.game.ReplayMoveEntry
import com.example.game.StarCorner
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import kotlin.random.Random

class OnlineRoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_ONLINE_ROOMS = "online_rooms"
        const val COLLECTION_MESSAGES = "messages"
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private const val ROOM_LIST_LIMIT = 10L
        private const val TTL_WAITING_MS = 2L * 60L * 60L * 1000L
        private const val TTL_PLAYING_MS = 24L * 60L * 60L * 1000L
        private const val TTL_FINISHED_MS = 7L * 24L * 60L * 60L * 1000L
        private const val MAX_REPLAY_HISTORY_MOVES = 500
        private const val BATCH_DELETE_CHUNK_SIZE = 450
    }

    private fun expiresAtWaiting(): Timestamp = Timestamp(Date(System.currentTimeMillis() + TTL_WAITING_MS))
    private fun expiresAtPlaying(): Timestamp = Timestamp(Date(System.currentTimeMillis() + TTL_PLAYING_MS))
    private fun expiresAtFinished(): Timestamp = Timestamp(Date(System.currentTimeMillis() + TTL_FINISHED_MS))

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google para jugar online.")
    }

    /**
     * One-shot fetch of the latest 10 non-expired online rooms where [userId] is a member.
     * Uses `whereArrayContains("memberUids", userId) + whereGreaterThan("expiresAt", now) + orderBy("createdAt", DESC) + limit(10)`.
     * Falls back gracefully if a composite index is not yet created on the remote database,
     * always filtering out any room whose `expiresAt` has already passed.
     */
    suspend fun fetchMyRoomsOnce(userId: String): Result<List<OnlineRoom>> {
        if (userId.isBlank()) return Result.success(emptyList())
        return try {
            val now = Timestamp.now()
            val snapshot = try {
                db.collection(COLLECTION_ONLINE_ROOMS)
                    .whereArrayContains("memberUids", userId)
                    .whereGreaterThan("expiresAt", now)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(ROOM_LIST_LIMIT)
                    .get()
                    .await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                    Log.w("OnlineRoomRepo", "Composite index pending for myRooms query; falling back safely.", e)
                    db.collection(COLLECTION_ONLINE_ROOMS)
                        .whereArrayContains("memberUids", userId)
                        .limit(ROOM_LIST_LIMIT)
                        .get()
                        .await()
                } else {
                    throw e
                }
            }
            val rooms = snapshot.toObjects(
                OnlineRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { room ->
                room.expiresAt == null || room.expiresAt > now
            }.sortedByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                .take(ROOM_LIST_LIMIT.toInt())
            Result.success(rooms)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_ONLINE_ROOMS)
            Result.failure(e)
        }
    }

    /**
     * Silent Spark-plan client-side TTL cleanup: queries up to 10 expired rooms hosted by [userId]
     * (`hostUid == userId` and `expiresAt <= Timestamp.now()`) and cascade-deletes each room's
     * `/messages` subcollection and parent document via [cascadeDeleteRoomAndMessages].
     */
    suspend fun cleanupExpiredHostedRooms(userId: String): Result<Int> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() && it == userId }
            ?: return Result.success(0)
        return try {
            val now = Timestamp.now()
            val snapshot = try {
                db.collection(COLLECTION_ONLINE_ROOMS)
                    .whereEqualTo("hostUid", uid)
                    .whereLessThanOrEqualTo("expiresAt", now)
                    .limit(ROOM_LIST_LIMIT)
                    .get()
                    .await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                    Log.w("OnlineRoomRepo", "Composite index pending for expired cleanup; falling back safely.", e)
                    db.collection(COLLECTION_ONLINE_ROOMS)
                        .whereEqualTo("hostUid", uid)
                        .limit(ROOM_LIST_LIMIT * 2)
                        .get()
                        .await()
                } else {
                    throw e
                }
            }

            val expiredRoomCodes = snapshot.documents
                .mapNotNull { doc ->
                    val hostUid = doc.getString("hostUid")
                    val expiresAt = doc.getTimestamp("expiresAt")
                    val code = doc.getString("roomCode")?.ifBlank { doc.id } ?: doc.id
                    if (hostUid == uid && expiresAt != null && expiresAt <= now && code.length == 6) {
                        code
                    } else {
                        null
                    }
                }
                .take(ROOM_LIST_LIMIT.toInt())

            var deletedCount = 0
            for (code in expiredRoomCodes) {
                try {
                    cascadeDeleteRoomAndMessages(code)
                    deletedCount++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("OnlineRoomRepo", "Silent expired cleanup skipped for room $code", e)
                }
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("OnlineRoomRepo", "Silent expired hosted rooms cleanup failed", e)
            Result.failure(e)
        }
    }

    /**
     * One-shot fetch of up to 10 open, non-expired public waiting rooms ordered by newest `createdAt`.
     * Replaces continuous collection listeners to minimize Firestore reads.
     */
    suspend fun fetchPublicWaitingRooms(): Result<List<OnlineRoom>> {
        return try {
            requireUserId()
            val now = Timestamp.now()
            val snapshot = try {
                db.collection(COLLECTION_ONLINE_ROOMS)
                    .whereEqualTo("isPublic", true)
                    .whereEqualTo("status", OnlineRoomStatus.WAITING.wireValue)
                    .whereGreaterThan("expiresAt", now)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(ROOM_LIST_LIMIT)
                    .get()
                    .await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                    Log.w("OnlineRoomRepo", "Composite index pending for publicRooms query; falling back safely.", e)
                    db.collection(COLLECTION_ONLINE_ROOMS)
                        .whereEqualTo("isPublic", true)
                        .whereEqualTo("status", OnlineRoomStatus.WAITING.wireValue)
                        .limit(ROOM_LIST_LIMIT)
                        .get()
                        .await()
                } else {
                    throw e
                }
            }
            val rooms = snapshot.toObjects(
                OnlineRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { room ->
                room.expiresAt == null || room.expiresAt > now
            }.sortedByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                .take(ROOM_LIST_LIMIT.toInt())
            Result.success(rooms)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_ONLINE_ROOMS)
            Result.failure(e)
        }
    }

    /**
     * Real-time listener for a single room document by 6-char [roomCode].
     */
    fun observeRoom(roomCode: String): Flow<OnlineRoom?> = flow {
        val uid = requireUserId()
        val normalized = normalizeCode(roomCode)
        val path = "$COLLECTION_ONLINE_ROOMS/$normalized"
        emitAll(
            db.collection(COLLECTION_ONLINE_ROOMS)
                .document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        OnlineRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        playerName: String,
        colorConfig: BoardColorConfig,
        avatarId: String = "",
        botCount: Int = 0,
        cpuDifficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
        isPublic: Boolean = false,
        gameMode: GameMode = GameMode.CLASSIC,
        turnTimerSeconds: Int = 0,
        blitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS
    ): Result<String> {
        val code = generateRoomCode()
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val safeMax = colorConfig.playerCount.coerceIn(2, 6).toLong()
            val safeName = playerName.trim().take(18).ifBlank { "Anfitrión" }
            val activeCorners = colorConfig.activeCornersClockwise()
            val hostCorner = colorConfig.effectivePreferredCorner()
            val hostRecord = OnlinePlayerRecord(
                uid = uid,
                name = safeName,
                slot = 0L,
                cornerId = hostCorner.id.toLong(),
                host = true,
                avatarId = avatarId,
                bot = false
            )
            val safeBots = botCount.coerceIn(0, (safeMax.toInt() - 1).coerceAtLeast(0))
            val freeCorners = activeCorners.filter { it != hostCorner }.toMutableList()
            val botRecords = (1..safeBots).map { botNum ->
                val corner = freeCorners.removeFirstOrNull()
                    ?: StarCorner.entries.first { candidate -> candidate != hostCorner }
                OnlinePlayerRecord(
                    uid = "${OnlineRoom.BOT_UID_PREFIX}$botNum",
                    name = "CPU $botNum",
                    slot = botNum.toLong(),
                    cornerId = corner.id.toLong(),
                    host = false,
                    avatarId = "",
                    bot = true
                )
            }
            val initialPlayers = listOf(hostRecord) + botRecords

            val payload = buildMap<String, Any> {
                put("roomCode", code)
                put("hostUid", uid)
                put("status", OnlineRoomStatus.WAITING.wireValue)
                put("isPublic", isPublic)
                put("maxPlayers", safeMax)
                put("memberUids", listOf(uid))
                put("players", initialPlayers.map { it.toFirestoreMap() })
                put("cpuDifficulty", cpuDifficulty.wireValue)
                put("activeCorners", activeCorners.map { it.id.toLong() })
                put("gameMode", gameMode.wireValue)
                put("turnTimer", if (gameMode == GameMode.BLITZ) 0L else if (turnTimerSeconds == 60) 60L else 0L)
                if (gameMode == GameMode.BLITZ) {
                    put("blitzSeconds", BlitzMatchState.normalizeInitialClockSeconds(blitzSeconds).toLong())
                }
                put("boardState", "")
                put("currentTurnIndex", 0L)
                put("currentTurnUid", uid)
                put("moveCount", 0L)
                put(
                    "presence",
                    mapOf(
                        uid to mapOf(
                            "active" to true,
                            "seenAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
                put("expiresAt", expiresAtWaiting())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_ONLINE_ROOMS).document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the host to flip a waiting room between Public (visible in browser) and Private (code-only).
     */
    suspend fun updateRoomVisibility(room: OnlineRoom, isPublic: Boolean): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La partida ya comenzó." }
            check(room.hostUid == uid) { "Solo el anfitrión puede cambiar la visibilidad de la sala." }
            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(
                mapOf(
                    "isPublic" to isPublic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        roomCode: String,
        playerName: String,
        avatarId: String = ""
    ): Result<String> {
        val code = normalizeCode(roomCode)
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            require(code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }) {
                "El código debe tener 6 letras o números."
            }
            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("No existe una sala con el código $code."))
            }
            val room = snapshot.toObject(
                OnlineRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Datos de sala inválidos."))

            // Already a member -> re-enter directly
            if (uid in room.memberUids) {
                return Result.success(code)
            }
            if (room.parsedStatus != OnlineRoomStatus.WAITING) {
                return Result.failure(IllegalStateException("Esta partida ya comenzó o terminó."))
            }
            if (room.totalPlayerCount >= room.maxPlayers.toInt()) {
                return Result.failure(IllegalStateException("La sala está llena (${room.maxPlayers} jugadores)."))
            }

            val safeName = playerName.trim().take(18).ifBlank { "Jugador ${room.totalPlayerCount + 1}" }
            val updatedUids = room.memberUids + uid
            val existingPlayers = room.parsedPlayers
            val activeCorners = room.parsedActiveCorners
            val usedCorners = existingPlayers.map { StarCorner.fromId(it.cornerId.toInt()) }.toSet()
            val nextFreeCorner = activeCorners.firstOrNull { it !in usedCorners }
                ?: StarCorner.entries.first { it !in usedCorners }

            val updatedPlayers = (existingPlayers + OnlinePlayerRecord(
                uid = uid,
                name = safeName,
                slot = existingPlayers.size.toLong(),
                cornerId = nextFreeCorner.id.toLong(),
                host = false,
                avatarId = avatarId
            )).mapIndexed { idx, rec -> rec.copy(slot = idx.toLong()) }

            docRef.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "players" to updatedPlayers.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the host to change active color lines (2p / 4p / 3p) while in the waiting room.
     */
    suspend fun updateWaitingColorLines(room: OnlineRoom, nextConfig: BoardColorConfig): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La partida ya comenzó." }
            check(room.hostUid == uid) { "Solo el anfitrión puede cambiar las líneas de colores." }

            val activeCorners = nextConfig.withPlayerCount(room.maxPlayers.toInt()).activeCornersClockwise()
            val reconciled = reconcilePlayersOnCorners(room.parsedPlayers, activeCorners)

            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(
                mapOf(
                    "activeCorners" to activeCorners.map { it.id.toLong() },
                    "players" to reconciled.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the room admin (host) to set the desired number of CPU bots (0..availableSeats)
     * and CPU difficulty while the room is waiting.
     */
    suspend fun updateWaitingBots(
        room: OnlineRoom,
        targetBotCount: Int,
        cpuDifficulty: CpuDifficulty = room.parsedCpuDifficulty
    ): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La partida ya comenzó." }
            check(room.hostUid == uid) { "Solo el administrador de la sala puede agregar o quitar CPU." }

            val existing = room.parsedPlayers
            val humans = existing.filter { !it.bot }
            val currentBots = existing.filter { it.bot }
            val maxBotsAllowed = (room.maxPlayers.toInt() - humans.size).coerceAtLeast(0)
            val safeTarget = targetBotCount.coerceIn(0, maxBotsAllowed)

            val updatedBots = when {
                safeTarget < currentBots.size -> currentBots.take(safeTarget)
                safeTarget == currentBots.size -> currentBots
                else -> {
                    val result = currentBots.toMutableList()
                    val usedCorners = (humans + result).map { StarCorner.fromId(it.cornerId.toInt()) }.toMutableSet()
                    val usedBotNums = result.mapNotNull { rec ->
                        rec.uid.removePrefix(OnlineRoom.BOT_UID_PREFIX).toIntOrNull()
                    }.toMutableSet()
                    val activeCorners = room.parsedActiveCorners

                    while (result.size < safeTarget) {
                        val nextNum = (1..5).firstOrNull { it !in usedBotNums } ?: break
                        usedBotNums.add(nextNum)
                        val nextCorner = activeCorners.firstOrNull { it !in usedCorners }
                            ?: StarCorner.entries.first { it !in usedCorners }
                        usedCorners.add(nextCorner)
                        result.add(
                            OnlinePlayerRecord(
                                uid = "${OnlineRoom.BOT_UID_PREFIX}$nextNum",
                                name = "CPU $nextNum",
                                slot = (humans.size + result.size).toLong(),
                                cornerId = nextCorner.id.toLong(),
                                host = false,
                                avatarId = "",
                                bot = true
                            )
                        )
                    }
                    result
                }
            }

            val updatedPlayers = (humans + updatedBots).mapIndexed { idx, rec ->
                rec.copy(slot = idx.toLong())
            }

            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(
                mapOf(
                    "players" to updatedPlayers.map { it.toFirestoreMap() },
                    "cpuDifficulty" to cpuDifficulty.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the room admin (host) to remove a specific CPU bot while waiting.
     */
    suspend fun removeWaitingBot(room: OnlineRoom, botUid: String): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La partida ya comenzó." }
            check(room.hostUid == uid) { "Solo el administrador de la sala puede quitar CPU." }
            if (!OnlineRoom.isBotUid(botUid)) return Result.success(Unit)

            val remaining = room.parsedPlayers
                .filterNot { it.bot && it.uid == botUid }
                .mapIndexed { idx, rec -> rec.copy(slot = idx.toLong()) }

            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(
                mapOf(
                    "players" to remaining.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows a seated member in a waiting room to select their preferred color corner.
     * - If the corner is free on the active lines, moves the player there.
     * - If occupied and the requester is the host (or it's a 2-player room), swaps seats cleanly.
     * - If the host taps a corner outside the current lines, activates that line seamlessly.
     */
    suspend fun selectWaitingCorner(room: OnlineRoom, targetCorner: StarCorner): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La partida ya comenzó." }
            check(uid in room.memberUids) { "No perteneces a esta sala." }

            val isHost = room.hostUid == uid
            var activeCorners = room.parsedActiveCorners
            val players = room.parsedPlayers.toMutableList()
            val myIndex = players.indexOfFirst { it.uid == uid }
            if (myIndex < 0) return Result.success(Unit)

            var activeCornersChanged = false
            if (targetCorner !in activeCorners) {
                if (!isHost) {
                    return Result.failure(IllegalStateException("Ese color no está en las líneas activas de esta sala."))
                }
                val currentConfig = BoardColorConfig.fromActiveCorners(
                    activeCorners = activeCorners,
                    preferred = StarCorner.fromId(players[myIndex].cornerId.toInt())
                ).withPlayerCount(room.maxPlayers.toInt())
                val updatedConfig = currentConfig.selectCorner(targetCorner)
                activeCorners = updatedConfig.activeCornersClockwise()
                activeCornersChanged = true
            }

            val reconciled = reconcilePlayersOnCorners(players, activeCorners).toMutableList()
            val myRecIdx = reconciled.indexOfFirst { it.uid == uid }
            val myCurrentCorner = StarCorner.fromId(reconciled[myRecIdx].cornerId.toInt())

            if (myCurrentCorner != targetCorner) {
                val occupantIdx = reconciled.indexOfFirst { it.cornerId.toInt() == targetCorner.id }
                if (occupantIdx < 0) {
                    reconciled[myRecIdx] = reconciled[myRecIdx].copy(cornerId = targetCorner.id.toLong())
                } else if (isHost || room.maxPlayers == 2L) {
                    reconciled[occupantIdx] = reconciled[occupantIdx].copy(cornerId = myCurrentCorner.id.toLong())
                    reconciled[myRecIdx] = reconciled[myRecIdx].copy(cornerId = targetCorner.id.toLong())
                } else {
                    return Result.failure(IllegalStateException("Ese color ya está ocupado por ${reconciled[occupantIdx].name}."))
                }
            }

            val payload = mutableMapOf<String, Any>(
                "players" to reconciled.map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isHost && activeCornersChanged) {
                payload["activeCorners"] = activeCorners.map { it.id.toLong() }
            }

            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveWaitingRoom(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            if (room.parsedStatus != OnlineRoomStatus.WAITING) {
                return Result.success(Unit)
            }
            if (room.hostUid == uid) {
                cascadeDeleteRoomAndMessages(code)
            } else if (uid in room.memberUids) {
                val remainingUids = room.memberUids.filter { it != uid }
                val remainingPlayers = room.parsedPlayers
                    .filter { it.uid != uid }
                    .mapIndexed { idx, rec -> rec.copy(slot = idx.toLong()) }
                docRef.update(
                    mapOf(
                        "memberUids" to remainingUids,
                        "players" to remainingPlayers.map { it.toFirestoreMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startMatch(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.hostUid == uid) { "Solo el anfitrión puede iniciar la partida." }
            check(room.parsedStatus == OnlineRoomStatus.WAITING) { "La sala ya fue iniciada." }
            val currentPlayers = room.parsedPlayers
            require(currentPlayers.size >= 2) { "Se necesitan al menos 2 jugadores para empezar." }

            // If fewer players joined than maxPlayers, build a balanced activeCorner set honoring the host's corner
            val hostCorner = StarCorner.fromId(
                currentPlayers.firstOrNull { it.uid == room.hostUid }?.cornerId?.toInt() ?: 0
            )
            val finalCorners = if (currentPlayers.size == room.parsedActiveCorners.size) {
                room.parsedActiveCorners
            } else {
                BoardColorConfig(
                    playerCount = currentPlayers.size,
                    selectedAxes = listOf(ColorAxis.forCorner(hostCorner)),
                    preferredCorner = hostCorner
                ).withPlayerCount(currentPlayers.size).activeCornersClockwise()
            }

            val reconciled = reconcilePlayersOnCorners(currentPlayers, finalCorners)
            val hostId = reconciled.firstOrNull { it.uid == room.hostUid }?.cornerId?.toInt() ?: 0
            val orderedClockwise = reconciled
                .sortedBy { ((it.cornerId.toInt() - hostId) + 6) % 6 }
                .mapIndexed { idx, rec -> rec.copy(slot = idx.toLong()) }

            val initialState = ChineseCheckersEngine.createInitialState(
                players = orderedClockwise.map { it.toPlayerInfo() },
                gameMode = room.parsedGameMode,
                turnTimerSeconds = room.turnTimer.toInt().coerceAtLeast(0),
                blitzSeconds = room.parsedBlitzSeconds
            )
            val encodedBoard = ChineseCheckersEngine.encodeBoardState(initialState.board)

            val startPayload = mutableMapOf<String, Any>(
                "status" to OnlineRoomStatus.PLAYING.wireValue,
                "players" to orderedClockwise.map { it.toFirestoreMap() },
                "activeCorners" to finalCorners.map { it.id.toLong() },
                "boardState" to encodedBoard,
                "initialBoardState" to encodedBoard,
                "moveHistory" to emptyList<Map<String, Any>>(),
                "currentTurnIndex" to 0L,
                "currentTurnUid" to orderedClockwise.first().uid,
                "moveCount" to 0L,
                "expiresAt" to expiresAtPlaying(),
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            initialState.arcane?.let { arcane ->
                startPayload["arcaneState"] = arcane.toFirestoreMap()
            }
            initialState.blitz?.let { blitz ->
                startPayload["blitzState"] = blitz.toFirestoreMap()
            }

            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(startPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMove(
        room: OnlineRoom,
        nextState: GameState,
        move: GameMove
    ): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida no está activa." }
            val isBotTurn = room.isCurrentTurnBot
            if (isBotTurn) {
                check(uid in room.memberUids) { "No perteneces a esta sala." }
            } else {
                check(room.currentTurnUid == uid) { "No es tu turno." }
            }

            val records = room.parsedPlayers
            val nextTurnIdx = nextState.currentTurnIndex.coerceIn(0, records.lastIndex)
            val nextTurnUid = records[nextTurnIdx].uid
            val encodedBoard = ChineseCheckersEngine.encodeBoardState(nextState.board)
            val lastMoveMap = mapOf(
                "fromQ" to move.from.q.toLong(),
                "fromR" to move.from.r.toLong(),
                "toQ" to move.to.q.toLong(),
                "toR" to move.to.r.toLong(),
                "playerSlot" to move.playerSlot.toLong(),
                "path" to move.path.take(30).map { "${it.q},${it.r}" }
            )

            val moverIndex = room.currentTurnIndex.toInt().coerceIn(0, (records.size - 1).coerceAtLeast(0))
            val replayEntryMap = ReplayMoveEntry.fromGameMove(moverIndex, move)?.toFirestoreMap()

            val updatePayload = mutableMapOf<String, Any>(
                "boardState" to encodedBoard,
                "currentTurnIndex" to nextTurnIdx.toLong(),
                "currentTurnUid" to nextTurnUid,
                "moveCount" to nextState.moveCount.toLong(),
                "lastMove" to lastMoveMap,
                "status" to if (nextState.winner != null) OnlineRoomStatus.FINISHED.wireValue else OnlineRoomStatus.PLAYING.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (replayEntryMap != null && room.moveHistory.size < MAX_REPLAY_HISTORY_MOVES) {
                updatePayload["moveHistory"] = room.moveHistory + replayEntryMap
            }
            if (nextState.winner == null && nextTurnIdx.toLong() != room.currentTurnIndex) {
                updatePayload["turnStartedAt"] = FieldValue.serverTimestamp()
            }
            nextState.arcane?.let { arcane ->
                updatePayload["arcaneState"] = arcane.toFirestoreMap()
            }
            nextState.blitz?.let { blitz ->
                updatePayload["blitzState"] = blitz.toFirestoreMap()
            }
            val winner = nextState.winner
            if (winner != null) {
                updatePayload["winnerUid"] = room.currentTurnUid
                updatePayload["winnerName"] = winner.name.take(30).ifBlank { "Ganador" }
                updatePayload["endReason"] = "normal"
                updatePayload["expiresAt"] = expiresAtFinished()
            }

            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            var didUpdate = true
            if (isBotTurn) {
                didUpdate = false
                // Atomic transaction prevents duplicate CPU moves if multiple seated devices fire simultaneously.
                db.runTransaction { transaction ->
                    val liveSnap = transaction.get(docRef)
                    val liveStatus = liveSnap.getString("status")
                    val liveMoveCount = liveSnap.getLong("moveCount") ?: -1L
                    val liveTurnUid = liveSnap.getString("currentTurnUid") ?: ""
                    if (
                        liveStatus == OnlineRoomStatus.PLAYING.wireValue &&
                        liveMoveCount == room.moveCount &&
                        liveTurnUid == room.currentTurnUid
                    ) {
                        val txPayload = updatePayload.toMutableMap()
                        if (replayEntryMap != null) {
                            val liveHistory = (liveSnap.get("moveHistory") as? List<*>)
                                ?.mapNotNull { it as? Map<*, *> }
                                .orEmpty()
                            if (liveHistory.size < MAX_REPLAY_HISTORY_MOVES) {
                                txPayload["moveHistory"] = liveHistory + replayEntryMap
                            } else {
                                txPayload.remove("moveHistory")
                            }
                        }
                        transaction.update(docRef, txPayload)
                        didUpdate = true
                    }
                    null
                }.await()
            } else {
                docRef.update(updatePayload).await()
            }

            if (didUpdate && room.parsedGameMode == GameMode.ARCANE) {
                val prevSeq = room.parsedArcaneState?.lastEvent?.seq ?: 0
                val ev = nextState.arcane?.lastEvent
                if (ev != null && ev.seq > prevSeq) {
                    val actorRec = records.firstOrNull { it.slot.toInt() == ev.actorSlot }
                        ?: records.firstOrNull { it.uid == uid }
                    runCatching {
                        sendChatMessage(
                            roomCode = code,
                            text = ev.toChatHistoryText(),
                            senderName = actorRec?.name?.take(18)?.ifBlank { ev.actorName } ?: ev.actorName,
                            senderCornerId = actorRec?.cornerId?.toInt() ?: 0,
                            senderAvatarId = actorRec?.avatarId.orEmpty()
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Submits a Batalla Arcano power cast before/during the active turn without advancing `moveCount`.
     */
    suspend fun submitArcanePower(
        room: OnlineRoom,
        nextState: GameState
    ): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida no está activa." }
            check(room.parsedGameMode == GameMode.ARCANE) { "Esta sala es de modo Clásico." }
            val nextArcane = nextState.arcane
                ?: return Result.failure(IllegalStateException("Estado arcano faltante."))
            val isBotTurn = room.isCurrentTurnBot
            if (isBotTurn) {
                check(uid in room.memberUids) { "No perteneces a esta sala." }
            } else {
                check(room.currentTurnUid == uid) { "No es tu turno." }
            }

            val encodedBoard = ChineseCheckersEngine.encodeBoardState(nextState.board)
            val updatePayload = mutableMapOf<String, Any>(
                "boardState" to encodedBoard,
                "arcaneState" to nextArcane.toFirestoreMap(),
                "status" to if (nextState.winner != null) OnlineRoomStatus.FINISHED.wireValue else OnlineRoomStatus.PLAYING.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val winner = nextState.winner
            if (winner != null) {
                updatePayload["winnerUid"] = room.currentTurnUid
                updatePayload["winnerName"] = winner.name.take(30).ifBlank { "Ganador" }
                updatePayload["endReason"] = "normal"
                updatePayload["expiresAt"] = expiresAtFinished()
            }

            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            var didUpdate = true
            if (isBotTurn) {
                didUpdate = false
                val expectedSeq = room.parsedArcaneState?.actionSeq?.toLong() ?: 0L
                db.runTransaction { transaction ->
                    val liveSnap = transaction.get(docRef)
                    val liveStatus = liveSnap.getString("status")
                    val liveMoveCount = liveSnap.getLong("moveCount") ?: -1L
                    val liveTurnUid = liveSnap.getString("currentTurnUid") ?: ""
                    val liveArcaneMap = liveSnap.get("arcaneState") as? Map<*, *>
                    val liveSeq = (liveArcaneMap?.get("seq") as? Number)?.toLong() ?: 0L
                    if (
                        liveStatus == OnlineRoomStatus.PLAYING.wireValue &&
                        liveMoveCount == room.moveCount &&
                        liveTurnUid == room.currentTurnUid &&
                        liveSeq == expectedSeq
                    ) {
                        transaction.update(docRef, updatePayload)
                        didUpdate = true
                    }
                    null
                }.await()
            } else {
                docRef.update(updatePayload).await()
            }

            if (didUpdate) {
                val prevSeq = room.parsedArcaneState?.lastEvent?.seq ?: 0
                val ev = nextArcane.lastEvent
                if (ev != null && ev.seq > prevSeq) {
                    val records = room.parsedPlayers
                    val actorRec = records.firstOrNull { it.slot.toInt() == ev.actorSlot }
                        ?: records.firstOrNull { it.uid == uid }
                    runCatching {
                        sendChatMessage(
                            roomCode = code,
                            text = ev.toChatHistoryText(),
                            senderName = actorRec?.name?.take(18)?.ifBlank { ev.actorName } ?: ev.actorName,
                            senderCornerId = actorRec?.cornerId?.toInt() ?: 0,
                            senderAvatarId = actorRec?.avatarId.orEmpty()
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Computes and atomically submits one CPU turn if [room] is currently on a bot's turn.
     * Returns the updated [OnlineRoom] snapshot from Firestore if the move was submitted, or null.
     */
    suspend fun tryAdvanceSingleBotTurn(room: OnlineRoom): Result<OnlineRoom?> {
        if (room.parsedStatus != OnlineRoomStatus.PLAYING || !room.isCurrentTurnBot) {
            return Result.success(null)
        }
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.success(null)
        if (uid !in room.memberUids || room.isMemberEliminated(uid)) return Result.success(null)

        var workingState = room.toGameState() ?: return Result.success(null)
        if (workingState.winner != null || !workingState.currentPlayer.isBot) return Result.success(null)

        val botPowerChoice = ChineseCheckersBot.chooseArcanePowerAction(
            state = workingState,
            difficulty = room.parsedCpuDifficulty
        )
        if (botPowerChoice != null) {
            val castResult = ArcaneEngine.applyPower(
                state = workingState,
                power = botPowerChoice.power,
                target = botPowerChoice.target
            )
            if (castResult != null) {
                val powerSubmit = submitArcanePower(room, castResult.nextState)
                if (powerSubmit.isFailure) return Result.failure(powerSubmit.exceptionOrNull()!!)
                workingState = castResult.nextState
                if (workingState.winner != null) {
                    return try {
                        val refreshed = db.collection(COLLECTION_ONLINE_ROOMS)
                            .document(room.roomCode)
                            .get()
                            .await()
                            .toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        Result.success(refreshed)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.success(null)
                    }
                }
            }
        }

        val bestMove = ChineseCheckersBot.chooseBestMove(
            state = workingState,
            difficulty = room.parsedCpuDifficulty
        ) ?: return Result.success(null)
        val botBlitzRemaining = if (workingState.gameMode == GameMode.BLITZ) {
            val stored = workingState.blitz?.remainingFor(workingState.currentPlayer.slot) ?: BlitzMatchState.INITIAL_CLOCK_SECONDS
            val startedMs = (room.turnStartedAt ?: room.updatedAt)?.toDate()?.time
            val elapsedSec = if (startedMs != null) {
                ((System.currentTimeMillis() - startedMs).coerceAtLeast(0L) / 1000L).toInt()
            } else {
                1
            }
            (stored - elapsedSec.coerceIn(0, stored)).coerceAtLeast(1)
        } else {
            null
        }
        val nextState = ChineseCheckersEngine.applyMove(
            state = workingState,
            from = bestMove.from,
            to = bestMove.to,
            providedPath = bestMove.path,
            activeRemainingSecondsBeforeMove = botBlitzRemaining
        ) ?: return Result.success(null)
        val appliedMove = nextState.lastMove ?: return Result.success(null)

        val submitResult = submitMove(room, nextState, appliedMove)
        if (submitResult.isFailure) return Result.failure(submitResult.exceptionOrNull()!!)

        return try {
            val refreshed = db.collection(COLLECTION_ONLINE_ROOMS)
                .document(room.roomCode)
                .get()
                .await()
                .toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.success(null)
        }
    }

    data class OnlineResignOutcome(
        val matchEnded: Boolean,
        val winnerName: String?,
        val surrenderedPlayerName: String
    )

    /**
     * Surrenders on behalf of the current signed-in member inside an active match:
     * - Removes all of their marbles from the board and marks them surrendered.
     * - If 2+ active humans still remain, the match continues cleanly (advancing turn if needed).
     * - If <= 1 active human remains (including 1 human + CPUs), finishes the match and awards victory
     *   to the last remaining human (or leading CPU if no humans remain).
     * - Posts a surrender notice into the room chat so everyone sees who withdrew.
     */
    suspend fun resignMatch(room: OnlineRoom): Result<OnlineResignOutcome> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida ya terminó." }
            check(uid in room.memberUids) { "No perteneces a esta sala." }
            check(!room.isMemberEliminated(uid)) { "Ya fuiste eliminado o te rendiste en esta partida." }

            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            var chatAuthorName = "Jugador"
            var chatAuthorCornerId = 0
            var chatAuthorAvatarId = ""

            val outcome = db.runTransaction { transaction ->
                val liveSnap = transaction.get(docRef)
                val liveRoom = liveSnap.toObject(
                    OnlineRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: throw IllegalStateException("No se encontró la sala.")

                check(liveRoom.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida ya terminó." }
                check(uid in liveRoom.memberUids) { "No perteneces a esta sala." }
                check(!liveRoom.isMemberEliminated(uid)) { "Ya fuiste eliminado o te rendiste en esta partida." }

                val records = liveRoom.parsedPlayers
                val me = records.firstOrNull { it.uid == uid }
                    ?: throw IllegalStateException("No se encontró tu jugador en la sala.")
                chatAuthorName = me.name.take(18).ifBlank { "Jugador" }
                chatAuthorCornerId = me.cornerId.toInt()
                chatAuthorAvatarId = me.avatarId

                val liveGameState = liveRoom.toGameState()
                    ?: throw IllegalStateException("No se pudo leer el estado del tablero.")
                val surrenderResult = ChineseCheckersEngine.applySurrender(
                    state = liveGameState,
                    playerSlot = me.slot.toInt()
                ) ?: throw IllegalStateException("No se pudo registrar la rendición.")

                val updatedRecords = records.map { rec ->
                    if (rec.uid == uid) rec.copy(surrendered = true) else rec
                }
                val nextSurrenderedUids = (liveRoom.surrenderedUids + uid).distinct()
                val nextEncodedBoard = ChineseCheckersEngine.encodeBoardState(surrenderResult.nextState.board)

                if (surrenderResult.matchEnded) {
                    val winnerInfo = surrenderResult.winner
                    val winnerRecord = winnerInfo?.let { w ->
                        updatedRecords.firstOrNull { it.slot.toInt() == w.slot }
                    } ?: updatedRecords.firstOrNull { it.uid != uid && !it.surrendered && !it.timedOut }
                        ?: throw IllegalStateException("No hay rival disponible para declarar ganador.")

                    val payload = mutableMapOf<String, Any>(
                        "status" to OnlineRoomStatus.FINISHED.wireValue,
                        "players" to updatedRecords.map { it.toFirestoreMap() },
                        "surrenderedUids" to nextSurrenderedUids,
                        "boardState" to nextEncodedBoard,
                        "winnerUid" to winnerRecord.uid,
                        "winnerName" to winnerRecord.name.take(30).ifBlank { "Ganador" },
                        "endReason" to "resign",
                        "endedByUid" to uid,
                        "endedByName" to me.name.take(30).ifBlank { "Jugador" },
                        "expiresAt" to expiresAtFinished(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    surrenderResult.nextState.arcane?.let { arcane ->
                        payload["arcaneState"] = arcane.toFirestoreMap()
                    }
                    surrenderResult.nextState.blitz?.let { blitz ->
                        payload["blitzState"] = blitz.toFirestoreMap()
                    }
                    transaction.update(docRef, payload)
                    OnlineResignOutcome(
                        matchEnded = true,
                        winnerName = winnerRecord.name.take(30).ifBlank { "Ganador" },
                        surrenderedPlayerName = chatAuthorName
                    )
                } else {
                    val nextTurnIdx = surrenderResult.nextState.currentTurnIndex.coerceIn(0, updatedRecords.lastIndex)
                    val nextTurnUid = updatedRecords[nextTurnIdx].uid
                    val payload = mutableMapOf<String, Any>(
                        "players" to updatedRecords.map { it.toFirestoreMap() },
                        "surrenderedUids" to nextSurrenderedUids,
                        "boardState" to nextEncodedBoard,
                        "currentTurnIndex" to nextTurnIdx.toLong(),
                        "currentTurnUid" to nextTurnUid,
                        "turnStartedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    surrenderResult.nextState.arcane?.let { arcane ->
                        payload["arcaneState"] = arcane.toFirestoreMap()
                    }
                    surrenderResult.nextState.blitz?.let { blitz ->
                        payload["blitzState"] = blitz.toFirestoreMap()
                    }
                    transaction.update(docRef, payload)
                    OnlineResignOutcome(
                        matchEnded = false,
                        winnerName = null,
                        surrenderedPlayerName = chatAuthorName
                    )
                }
            }.await()

            // Post automatic surrender notice in room chat (best-effort; never fails the surrender itself)
            val chatNotice = "🏳️ $chatAuthorName se rindió y se retiró de la partida."
            runCatching {
                sendChatMessage(
                    roomCode = code,
                    text = chatNotice,
                    senderName = chatAuthorName,
                    senderCornerId = chatAuthorCornerId,
                    senderAvatarId = chatAuthorAvatarId
                )
            }

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically skips the current active player's turn when the 60-second turn timer expires.
     * Transaction checks prevent duplicate skips if multiple clients detect 0:00 simultaneously.
     */
    suspend fun submitTurnTimeout(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida no está activa." }
            check(room.turnTimer == 60L) { "Esta sala no tiene límite de tiempo." }
            check(uid in room.memberUids && !room.isMemberEliminated(uid)) { "No perteneces activamente a esta sala." }

            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            db.runTransaction { transaction ->
                val liveSnap = transaction.get(docRef)
                val liveRoom = liveSnap.toObject(
                    OnlineRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@runTransaction null

                if (
                    liveRoom.parsedStatus != OnlineRoomStatus.PLAYING ||
                    liveRoom.turnTimer != 60L ||
                    liveRoom.moveCount != room.moveCount ||
                    liveRoom.currentTurnUid != room.currentTurnUid ||
                    liveRoom.timeoutCount != room.timeoutCount
                ) {
                    return@runTransaction null
                }

                val liveGame = liveRoom.toGameState() ?: return@runTransaction null
                if (liveGame.winner != null) return@runTransaction null

                val records = liveRoom.parsedPlayers
                val nextGame = ChineseCheckersEngine.applyTurnTimeout(liveGame) ?: return@runTransaction null
                val nextTurnIdx = nextGame.currentTurnIndex.coerceIn(0, records.lastIndex)
                val nextTurnUid = records[nextTurnIdx].uid
                val timedOutName = liveGame.currentPlayer.name.take(30).ifBlank { "Jugador" }

                val payload = mutableMapOf<String, Any>(
                    "currentTurnIndex" to nextTurnIdx.toLong(),
                    "currentTurnUid" to nextTurnUid,
                    "turnStartedAt" to FieldValue.serverTimestamp(),
                    "timeoutCount" to (liveRoom.timeoutCount + 1L),
                    "lastTimeoutName" to timedOutName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                nextGame.arcane?.let { arcane ->
                    payload["arcaneState"] = arcane.toFirestoreMap()
                }
                transaction.update(docRef, payload)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically resolves a player's Blitz global chess clock reaching 00:00:
     * - 2 players: instant defeat by time, opponent wins immediately.
     * - 3+ players: eliminates timed-out player, removes outer-triangle marbles, converts
     *   center-hex marbles into neutral gray stone obstacles, and advances the turn.
     */
    suspend fun submitBlitzTimeout(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida no está activa." }
            check(room.parsedGameMode == GameMode.BLITZ) { "Esta sala no es modo Relámpago." }
            check(uid in room.memberUids && !room.isMemberEliminated(uid)) { "No perteneces activamente a esta sala." }

            val docRef = db.collection(COLLECTION_ONLINE_ROOMS).document(code)
            var chatNoticeToSend: String? = null
            var reporterName = "Jugador"
            var reporterCornerId = 0
            var reporterAvatarId = ""

            db.runTransaction { transaction ->
                val liveSnap = transaction.get(docRef)
                val liveRoom = liveSnap.toObject(
                    OnlineRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@runTransaction null

                if (
                    liveRoom.parsedStatus != OnlineRoomStatus.PLAYING ||
                    liveRoom.parsedGameMode != GameMode.BLITZ ||
                    liveRoom.moveCount != room.moveCount ||
                    liveRoom.currentTurnUid != room.currentTurnUid ||
                    liveRoom.timeoutCount != room.timeoutCount
                ) {
                    return@runTransaction null
                }

                val liveGame = liveRoom.toGameState() ?: return@runTransaction null
                if (liveGame.winner != null) return@runTransaction null

                val records = liveRoom.parsedPlayers
                val timedOutRecord = records.firstOrNull { it.uid == liveRoom.currentTurnUid }
                    ?: records.getOrNull(liveRoom.currentTurnIndex.toInt())
                    ?: return@runTransaction null
                val meRecord = records.firstOrNull { it.uid == uid }
                reporterName = meRecord?.name?.take(18)?.ifBlank { "Jugador" } ?: "Jugador"
                reporterCornerId = meRecord?.cornerId?.toInt() ?: 0
                reporterAvatarId = meRecord?.avatarId.orEmpty()

                val res = ChineseCheckersEngine.applyBlitzTimeout(
                    state = liveGame,
                    timedOutSlot = timedOutRecord.slot.toInt()
                ) ?: return@runTransaction null

                val updatedRecords = records.map { rec ->
                    if (rec.uid == timedOutRecord.uid) rec.copy(timedOut = true) else rec
                }
                val nextTimedOutUids = (liveRoom.timedOutUids + timedOutRecord.uid).distinct()
                val nextEncodedBoard = ChineseCheckersEngine.encodeBoardState(res.nextState.board)
                val nextBlitzMap = res.nextState.blitz?.toFirestoreMap()
                val timedOutName = timedOutRecord.name.take(30).ifBlank { "Jugador" }

                if (res.matchEnded) {
                    val winnerInfo = res.winner
                    val winnerRecord = winnerInfo?.let { w ->
                        updatedRecords.firstOrNull { it.slot.toInt() == w.slot }
                    } ?: updatedRecords.firstOrNull { it.uid != timedOutRecord.uid && !it.surrendered && !it.timedOut }
                        ?: return@runTransaction null

                    val payload = mutableMapOf<String, Any>(
                        "status" to OnlineRoomStatus.FINISHED.wireValue,
                        "players" to updatedRecords.map { it.toFirestoreMap() },
                        "timedOutUids" to nextTimedOutUids,
                        "boardState" to nextEncodedBoard,
                        "winnerUid" to winnerRecord.uid,
                        "winnerName" to winnerRecord.name.take(30).ifBlank { "Ganador" },
                        "endReason" to "timeout",
                        "endedByUid" to timedOutRecord.uid,
                        "endedByName" to timedOutName,
                        "timeoutCount" to (liveRoom.timeoutCount + 1L),
                        "lastTimeoutName" to timedOutName,
                        "expiresAt" to expiresAtFinished(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (nextBlitzMap != null) payload["blitzState"] = nextBlitzMap
                    transaction.update(docRef, payload)
                    chatNoticeToSend = "⏱️ $timedOutName se quedó sin tiempo. ¡${winnerRecord.name} gana por tiempo!"
                } else {
                    val nextTurnIdx = res.nextState.currentTurnIndex.coerceIn(0, updatedRecords.lastIndex)
                    val nextTurnUid = updatedRecords[nextTurnIdx].uid
                    val payload = mutableMapOf<String, Any>(
                        "players" to updatedRecords.map { it.toFirestoreMap() },
                        "timedOutUids" to nextTimedOutUids,
                        "boardState" to nextEncodedBoard,
                        "currentTurnIndex" to nextTurnIdx.toLong(),
                        "currentTurnUid" to nextTurnUid,
                        "turnStartedAt" to FieldValue.serverTimestamp(),
                        "timeoutCount" to (liveRoom.timeoutCount + 1L),
                        "lastTimeoutName" to timedOutName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (nextBlitzMap != null) payload["blitzState"] = nextBlitzMap
                    transaction.update(docRef, payload)
                    val stoneDetail = if (res.convertedStoneCount > 0) {
                        " (${res.convertedStoneCount} piedra(s) neutrales en el centro)"
                    } else {
                        ""
                    }
                    chatNoticeToSend = "⏱️ $timedOutName se quedó sin tiempo y fue eliminado$stoneDetail."
                }
                null
            }.await()

            chatNoticeToSend?.let { notice ->
                runCatching {
                    sendChatMessage(
                        roomCode = code,
                        text = notice,
                        senderName = reporterName,
                        senderCornerId = reporterCornerId,
                        senderAvatarId = reporterAvatarId
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the host to terminate and close an active match cleanly without declaring a winner.
     */
    suspend fun terminateMatch(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.parsedStatus == OnlineRoomStatus.PLAYING) { "La partida ya terminó." }
            check(room.hostUid == uid) { "Solo el anfitrión puede finalizar la sala sin ganador." }

            val me = room.parsedPlayers.firstOrNull { it.uid == uid }
            val hostName = me?.name?.take(30)?.ifBlank { "Anfitrión" } ?: "Anfitrión"

            val payload = mapOf(
                "status" to OnlineRoomStatus.FINISHED.wireValue,
                "endReason" to "terminated",
                "endedByUid" to uid,
                "endedByName" to hostName,
                "expiresAt" to expiresAtFinished(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_ONLINE_ROOMS).document(code).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows the host to delete a waiting or finished room together with all of its
     * `/messages` documents in an atomic WriteBatch cascade so no orphan messages remain.
     */
    suspend fun deleteRoom(room: OnlineRoom): Result<Unit> {
        val code = room.roomCode
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            check(room.hostUid == uid) { "Solo el anfitrión puede eliminar esta sala." }
            check(room.parsedStatus != OnlineRoomStatus.PLAYING) {
                "Primero finaliza o ríndete en la partida antes de borrar la sala."
            }
            cascadeDeleteRoomAndMessages(code)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun cascadeDeleteRoomAndMessages(roomCode: String) {
        val roomRef = db.collection(COLLECTION_ONLINE_ROOMS).document(roomCode)
        val messagesSnap = roomRef.collection(COLLECTION_MESSAGES).get().await()
        val messageRefs = messagesSnap.documents.map { it.reference }

        if (messageRefs.isEmpty()) {
            val batch = db.batch()
            batch.delete(roomRef)
            batch.commit().await()
            return
        }

        val chunks = messageRefs.chunked(BATCH_DELETE_CHUNK_SIZE)
        chunks.forEachIndexed { index, chunk ->
            val batch = db.batch()
            chunk.forEach { msgRef -> batch.delete(msgRef) }
            if (index == chunks.lastIndex) {
                batch.delete(roomRef)
            }
            batch.commit().await()
        }
    }

    /**
     * Atomically updates only the current signed-in member's own presence heartbeat entry.
     * Uses dotted path `presence.<uid>` so concurrent updates from other players never conflict.
     */
    suspend fun updatePresence(roomCode: String, active: Boolean): Result<Unit> {
        val code = normalizeCode(roomCode)
        if (code.length != 6) return Result.success(Unit)
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.success(Unit)
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            db.collection(COLLECTION_ONLINE_ROOMS)
                .document(code)
                .update(
                    mapOf(
                        "presence.$uid" to mapOf(
                            "active" to active,
                            "seenAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Room may have finished or been deleted while a background heartbeat was in flight.
            Log.d("OnlineRoomRepo", "Presence update skipped for $path (active=$active): ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Atomically updates the current signed-in member's waiting-room readiness state.
     */
    suspend fun setPlayerReady(roomCode: String, ready: Boolean): Result<Unit> {
        val code = normalizeCode(roomCode)
        val path = "$COLLECTION_ONLINE_ROOMS/$code"
        return try {
            val uid = requireUserId()
            require(code.length == 6) { "Código de sala inválido." }
            db.collection(COLLECTION_ONLINE_ROOMS)
                .document(code)
                .update(mapOf("readyMap.$uid" to ready))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of up to the latest 80 chat messages in an online room.
     */
    fun observeChatMessages(roomCode: String): Flow<List<RoomChatMessage>> = flow {
        val uid = requireUserId()
        val normalized = normalizeCode(roomCode)
        val path = "$COLLECTION_ONLINE_ROOMS/$normalized/$COLLECTION_MESSAGES"
        emitAll(
            db.collection(COLLECTION_ONLINE_ROOMS)
                .document(normalized)
                .collection(COLLECTION_MESSAGES)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(80)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Posts a validated, immutable chat message into the room's `messages` subcollection.
     */
    suspend fun sendChatMessage(
        roomCode: String,
        text: String,
        senderName: String,
        senderCornerId: Int,
        senderAvatarId: String = ""
    ): Result<Unit> {
        val code = normalizeCode(roomCode)
        val path = "$COLLECTION_ONLINE_ROOMS/$code/$COLLECTION_MESSAGES"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(240)
            require(cleanText.isNotEmpty()) { "Escribe un mensaje antes de enviar." }
            val safeName = senderName.trim().take(18).ifBlank { "Jugador" }
            val safeCorner = senderCornerId.coerceIn(0, 5).toLong()
            val safeAvatar = senderAvatarId.trim().take(24)

            val payload = buildMap<String, Any> {
                put("roomCode", code)
                put("senderUid", uid)
                put("senderName", safeName)
                put("senderCornerId", safeCorner)
                if (safeAvatar.isNotBlank()) put("senderAvatarId", safeAvatar)
                put("text", cleanText)
                put("createdAt", FieldValue.serverTimestamp())
            }

            db.collection(COLLECTION_ONLINE_ROOMS)
                .document(code)
                .collection(COLLECTION_MESSAGES)
                .add(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun reconcilePlayersOnCorners(
        records: List<OnlinePlayerRecord>,
        activeCorners: List<StarCorner>
    ): List<OnlinePlayerRecord> {
        val used = mutableSetOf<StarCorner>()
        val kept = records.map { rec ->
            val current = StarCorner.fromId(rec.cornerId.toInt())
            if (current in activeCorners && used.add(current)) {
                rec to current
            } else {
                rec to null
            }
        }
        val free = activeCorners.filter { it !in used }.toMutableList()
        return kept.mapIndexed { idx, (rec, assigned) ->
            val finalCorner = assigned ?: free.removeFirstOrNull() ?: activeCorners[idx % activeCorners.size]
            rec.copy(
                slot = idx.toLong(),
                cornerId = finalCorner.id.toLong()
            )
        }
    }

    private fun normalizeCode(raw: String): String =
        raw.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

    private fun generateRoomCode(): String = buildString(6) {
        repeat(6) {
            append(CODE_ALPHABET[Random.nextInt(CODE_ALPHABET.length)])
        }
    }
}
