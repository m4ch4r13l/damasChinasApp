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

enum class AppUiTheme(
    val wireValue: String,
    val labelEs: String,
    val subtitleEs: String
) {
    OBSIDIAN_NEON("obsidian_neon", "Obsidiana Neón", "Obsidiana · Morado y cian"),
    CLASSIC_GOLD("classic_gold", "Madera Clásica", "Nogal oscuro y ámbar cálido"),
    FOREST_EMERALD("forest_emerald", "Esmeralda", "Bosque profundo y menta"),
    ROYAL_NAVY("royal_navy", "Azul Real", "Medianoche y celeste"),
    VELVET_ROSE("velvet_rose", "Rosa Terciopelo", "Ciruela mate y rosa coral"),
    LIGHT_MINIMAL("light_minimal", "Claro Minimal", "Superficie clara y violeta");

    companion object {
        fun fromWire(raw: String?): AppUiTheme =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: OBSIDIAN_NEON
    }
}

enum class PieceStyleCategory(val labelEs: String) {
    CLASSICS_FANTASY("Clásicos y Fantasía"),
    GIRLY_FLORAL("Girly y Floral")
}

enum class PieceStyle(
    val wireValue: String,
    val labelEs: String,
    val descriptionEs: String,
    val category: PieceStyleCategory
) {
    CAT_EYE("cat_eye", "Canicas", "Vidrio con reflejo ojo de gato", PieceStyleCategory.CLASSICS_FANTASY),
    FACETED_GEM("faceted_gem", "Gemas", "Cristal hexagonal tallado", PieceStyleCategory.CLASSICS_FANTASY),
    ROYAL_PAWN("royal_pawn", "Coronas", "Fichas con aro y estrella dorada", PieceStyleCategory.CLASSICS_FANTASY),
    COSMIC_ORB("cosmic_orb", "Neón", "Núcleo oscuro con halo luminoso", PieceStyleCategory.CLASSICS_FANTASY),

    PEARL("pearl", "Perlas", "Brillo satinado con reflejo nacarado", PieceStyleCategory.CLASSICS_FANTASY),
    MEDALLION("medallion", "Medallones", "Disco metálico con símbolo grabado", PieceStyleCategory.CLASSICS_FANTASY),
    RUNE("rune", "Runas", "Piedra mística con glifo luminoso", PieceStyleCategory.CLASSICS_FANTASY),
    PYRAMID("pyramid", "Pirámides", "Cristal tallado de cuatro caras", PieceStyleCategory.CLASSICS_FANTASY),
    PLANET("planet", "Planetas", "Orbe cósmico con anillo orbital", PieceStyleCategory.CLASSICS_FANTASY),
    DEWDROP("dewdrop", "Gotas", "Rocío translúcido con brillo puro", PieceStyleCategory.CLASSICS_FANTASY),
    GEAR("gear", "Engranajes", "Pieza mecánica con núcleo metálico", PieceStyleCategory.CLASSICS_FANTASY),

    FLOWER("flower", "Flores", "Flor de cinco pétalos con centro dorado", PieceStyleCategory.GIRLY_FLORAL),
    HEART("heart", "Corazones", "Cristal dulce con brillo especular", PieceStyleCategory.GIRLY_FLORAL),
    BUTTERFLY("butterfly", "Mariposas", "Alas extendidas con borde luminoso", PieceStyleCategory.GIRLY_FLORAL),
    BOW("bow", "Moños", "Lazo coquette con nudo brillante", PieceStyleCategory.GIRLY_FLORAL);

    companion object {
        fun fromWire(raw: String?): PieceStyle =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: CAT_EYE

        fun byCategory(category: PieceStyleCategory): List<PieceStyle> =
            entries.filter { it.category == category }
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
    val avatarId: String = PlayerAvatar.MOON.id,
    val uiThemeName: String = AppUiTheme.OBSIDIAN_NEON.wireValue,
    val boardThemeName: String = "GALAXY",
    val pieceStyleName: String = PieceStyle.CAT_EYE.wireValue,
    val cpuDifficultyName: String = CpuDifficulty.MEDIUM.wireValue,
    val animationsEnabled: Boolean = true,
    val animationSpeedName: String = AnimationSpeed.NORMAL.wireValue,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.80f,
    val vibrationEnabled: Boolean = true,
    val trophiesCount: Int = 7
) {
    val avatar: PlayerAvatar
        get() = PlayerAvatar.fromId(avatarId)

    val uiTheme: AppUiTheme
        get() = AppUiTheme.fromWire(uiThemeName)

    val pieceStyle: PieceStyle
        get() = PieceStyle.fromWire(pieceStyleName)

    val cpuDifficulty: CpuDifficulty
        get() = CpuDifficulty.fromWire(cpuDifficultyName)

    val animationSpeed: AnimationSpeed
        get() = AnimationSpeed.fromWire(animationSpeedName)

    val clampedVolume: Float
        get() = soundVolume.coerceIn(0f, 1f)
}
