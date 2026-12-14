package com.example.game

enum class CpuDifficulty(
    val wireValue: String,
    val labelEs: String,
    val descriptionEs: String
) {
    EASY("easy", "Fácil", "Relajada · Ideal para aprender"),
    MEDIUM("medium", "Normal", "Táctica · Reto equilibrado"),
    HARD("hard", "Experto", "Maestra · Calcula cadenas de saltos");

    companion object {
        fun fromWire(raw: String?): CpuDifficulty =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: MEDIUM
    }
}

enum class AnimationSpeed(
    val wireValue: String,
    val labelEs: String,
    val hopDurationMs: Int,
    val pauseBetweenHopsMs: Int
) {
    SLOW("slow", "Lenta", 310, 48),
    NORMAL("normal", "Normal", 205, 28),
    FAST("fast", "Rápida", 115, 14);

    fun totalDurationMs(hopCount: Int): Long {
        val hops = hopCount.coerceAtLeast(1)
        return (hops.toLong() * hopDurationMs) + ((hops - 1).toLong() * pauseBetweenHopsMs) + 320L
    }

    companion object {
        fun fromWire(raw: String?): AnimationSpeed =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: NORMAL
    }
}

enum class PieceStyle(
    val wireValue: String,
    val labelEs: String,
    val descriptionEs: String
) {
    CAT_EYE("cat_eye", "Canicas", "Vidrio con reflejo ojo de gato"),
    FACETED_GEM("faceted_gem", "Gemas", "Cristal hexagonal tallado"),
    ROYAL_PAWN("royal_pawn", "Coronas", "Fichas con aro y estrella dorada"),
    COSMIC_ORB("cosmic_orb", "Neón", "Núcleo oscuro con halo luminoso");

    companion object {
        fun fromWire(raw: String?): PieceStyle =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: CAT_EYE
    }
}

enum class PlayerAvatar(
    val id: String,
    val labelEs: String
) {
    CROWN("crown", "Corona"),
    STAR("star", "Estrella"),
    FLAME("flame", "Fuego"),
    DIAMOND("diamond", "Diamante"),
    BOLT("bolt", "Rayo"),
    SHIELD("shield", "Escudo"),
    MOON("moon", "Luna"),
    LOTUS("lotus", "Loto"),
    COMPASS("compass", "Brújula"),
    PAW("paw", "Lobo");

    companion object {
        fun fromId(raw: String?): PlayerAvatar =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: CROWN
    }
}

data class UserPreferences(
    val playerName: String = "",
    val avatarId: String = PlayerAvatar.CROWN.id,
    val boardThemeName: String = "IMPERIAL_WALNUT",
    val pieceStyleName: String = PieceStyle.CAT_EYE.wireValue,
    val cpuDifficultyName: String = CpuDifficulty.MEDIUM.wireValue,
    val animationsEnabled: Boolean = true,
    val animationSpeedName: String = AnimationSpeed.NORMAL.wireValue,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.80f
) {
    val avatar: PlayerAvatar
        get() = PlayerAvatar.fromId(avatarId)

    val pieceStyle: PieceStyle
        get() = PieceStyle.fromWire(pieceStyleName)

    val cpuDifficulty: CpuDifficulty
        get() = CpuDifficulty.fromWire(cpuDifficultyName)

    val animationSpeed: AnimationSpeed
        get() = AnimationSpeed.fromWire(animationSpeedName)

    val clampedVolume: Float
        get() = soundVolume.coerceIn(0f, 1f)
}
