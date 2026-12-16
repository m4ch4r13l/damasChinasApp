package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.UserPreferences
import com.example.ui.components.BoardVisualTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.damasDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "damas_chinas_user_prefs"
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val AVATAR_ID = stringPreferencesKey("avatar_id")
        val UI_THEME = stringPreferencesKey("ui_theme")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val PIECE_STYLE = stringPreferencesKey("piece_style")
        val CPU_DIFFICULTY = stringPreferencesKey("cpu_difficulty")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val TROPHIES_COUNT = intPreferencesKey("trophies_count")
    }

    val preferencesFlow: Flow<UserPreferences> = context.damasDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                playerName = prefs[Keys.PLAYER_NAME].orEmpty(),
                avatarId = PlayerAvatar.fromId(prefs[Keys.AVATAR_ID] ?: PlayerAvatar.MOON.id).id,
                uiThemeName = AppUiTheme.fromWire(prefs[Keys.UI_THEME]).wireValue,
                boardThemeName = BoardVisualTheme.fromName(prefs[Keys.BOARD_THEME] ?: BoardVisualTheme.GALAXY.name).name,
                pieceStyleName = PieceStyle.fromWire(prefs[Keys.PIECE_STYLE]).wireValue,
                cpuDifficultyName = CpuDifficulty.fromWire(prefs[Keys.CPU_DIFFICULTY]).wireValue,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                animationSpeedName = AnimationSpeed.fromWire(prefs[Keys.ANIMATION_SPEED]).wireValue,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.80f).coerceIn(0f, 1f),
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                trophiesCount = (prefs[Keys.TROPHIES_COUNT] ?: 0).coerceAtLeast(0)
            )
        }

    suspend fun saveAll(prefs: UserPreferences) {
        context.damasDataStore.edit { mutable ->
            mutable[Keys.PLAYER_NAME] = prefs.playerName.take(18)
            mutable[Keys.AVATAR_ID] = PlayerAvatar.fromId(prefs.avatarId).id
            mutable[Keys.UI_THEME] = AppUiTheme.fromWire(prefs.uiThemeName).wireValue
            mutable[Keys.BOARD_THEME] = BoardVisualTheme.fromName(prefs.boardThemeName).name
            mutable[Keys.PIECE_STYLE] = PieceStyle.fromWire(prefs.pieceStyleName).wireValue
            mutable[Keys.CPU_DIFFICULTY] = CpuDifficulty.fromWire(prefs.cpuDifficultyName).wireValue
            mutable[Keys.ANIMATIONS_ENABLED] = prefs.animationsEnabled
            mutable[Keys.ANIMATION_SPEED] = AnimationSpeed.fromWire(prefs.animationSpeedName).wireValue
            mutable[Keys.SOUND_ENABLED] = prefs.soundEnabled
            mutable[Keys.SOUND_VOLUME] = prefs.clampedVolume
            mutable[Keys.VIBRATION_ENABLED] = prefs.vibrationEnabled
            mutable[Keys.TROPHIES_COUNT] = prefs.trophiesCount.coerceAtLeast(0)
        }
    }

    suspend fun savePlayerName(name: String) {
        context.damasDataStore.edit { it[Keys.PLAYER_NAME] = name.take(18) }
    }

    suspend fun saveAvatar(avatar: PlayerAvatar) {
        context.damasDataStore.edit { it[Keys.AVATAR_ID] = avatar.id }
    }

    suspend fun saveUiTheme(theme: AppUiTheme) {
        context.damasDataStore.edit { it[Keys.UI_THEME] = theme.wireValue }
    }

    suspend fun saveBoardTheme(theme: BoardVisualTheme) {
        context.damasDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun savePieceStyle(style: PieceStyle) {
        context.damasDataStore.edit { it[Keys.PIECE_STYLE] = style.wireValue }
    }

    suspend fun saveCpuDifficulty(difficulty: CpuDifficulty) {
        context.damasDataStore.edit { it[Keys.CPU_DIFFICULTY] = difficulty.wireValue }
    }

    suspend fun saveAnimationsEnabled(enabled: Boolean) {
        context.damasDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun saveAnimationSpeed(speed: AnimationSpeed) {
        context.damasDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.wireValue }
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.damasDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun saveSoundVolume(volume: Float) {
        context.damasDataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun saveVibrationEnabled(enabled: Boolean) {
        context.damasDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun incrementTrophies() {
        context.damasDataStore.edit { mutable ->
            val current = mutable[Keys.TROPHIES_COUNT] ?: 0
            mutable[Keys.TROPHIES_COUNT] = current + 1
        }
    }
}
