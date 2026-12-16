package com.example.online

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.UserPreferences
import com.example.ui.components.BoardVisualTheme
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val avatarId: String = PlayerAvatar.CROWN.id,
    val uiTheme: String = AppUiTheme.CLASSIC_GOLD.wireValue,
    val boardTheme: String = BoardVisualTheme.IMPERIAL_WALNUT.name,
    val pieceStyle: String = PieceStyle.CAT_EYE.wireValue,
    val cpuDifficulty: String = CpuDifficulty.MEDIUM.wireValue,
    val animationsEnabled: Boolean = true,
    val animationSpeed: String = AnimationSpeed.NORMAL.wireValue,
    val soundEnabled: Boolean = true,
    val soundVolumePercent: Long = 80L,
    val vibrationEnabled: Boolean = true,
    val trophiesCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUserPreferences(): UserPreferences = UserPreferences(
        playerName = displayName.take(18),
        avatarId = PlayerAvatar.fromId(avatarId).id,
        uiThemeName = AppUiTheme.fromWire(uiTheme).wireValue,
        boardThemeName = BoardVisualTheme.fromName(boardTheme).name,
        pieceStyleName = PieceStyle.fromWire(pieceStyle).wireValue,
        cpuDifficultyName = CpuDifficulty.fromWire(cpuDifficulty).wireValue,
        animationsEnabled = animationsEnabled,
        animationSpeedName = AnimationSpeed.fromWire(animationSpeed).wireValue,
        soundEnabled = soundEnabled,
        soundVolume = (soundVolumePercent.toFloat() / 100f).coerceIn(0f, 1f),
        vibrationEnabled = vibrationEnabled,
        trophiesCount = trophiesCount.toInt().coerceAtLeast(0)
    )
}

class UserProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_USERS = "users"
    }

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Inicia sesión con Google para sincronizar tu cuenta.")
    }

    fun observeProfile(userId: String): Flow<UserCloudProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "$COLLECTION_USERS/$userId"
        emitAll(
            db.collection(COLLECTION_USERS)
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserCloudProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private fun buildProfileBaseMap(prefs: UserPreferences): MutableMap<String, Any> = mutableMapOf(
        "displayName" to prefs.playerName.trim().take(18).ifBlank { "Jugador" },
        "avatarId" to PlayerAvatar.fromId(prefs.avatarId).id,
        "uiTheme" to AppUiTheme.fromWire(prefs.uiThemeName).wireValue,
        "boardTheme" to BoardVisualTheme.fromName(prefs.boardThemeName).name,
        "pieceStyle" to PieceStyle.fromWire(prefs.pieceStyleName).wireValue,
        "cpuDifficulty" to CpuDifficulty.fromWire(prefs.cpuDifficultyName).wireValue,
        "animationsEnabled" to prefs.animationsEnabled,
        "animationSpeed" to AnimationSpeed.fromWire(prefs.animationSpeedName).wireValue,
        "soundEnabled" to prefs.soundEnabled,
        "soundVolumePercent" to (prefs.clampedVolume * 100f).roundToInt().coerceIn(0, 100),
        "vibrationEnabled" to prefs.vibrationEnabled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    suspend fun saveProfile(prefs: UserPreferences): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.success(Unit)
        val path = "$COLLECTION_USERS/$uid"
        return try {
            val checkedUid = requireSignedInUid()
            val payload = buildProfileBaseMap(prefs).apply {
                put("trophiesCount", prefs.trophiesCount.coerceAtLeast(0))
            }
            db.collection(COLLECTION_USERS).document(checkedUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementTrophies(prefs: UserPreferences): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.success(Unit)
        val path = "$COLLECTION_USERS/$uid"
        return try {
            val checkedUid = requireSignedInUid()
            val payload = buildProfileBaseMap(prefs).apply {
                put("trophiesCount", FieldValue.increment(1L))
            }
            db.collection(COLLECTION_USERS)
                .document(checkedUid)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
