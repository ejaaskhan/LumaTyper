package com.example.core.model

enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val shortBadge: String,
    val spacebarLabel: String
) {
    ENGLISH(
        code = "en",
        displayName = "English",
        shortBadge = "EN",
        spacebarLabel = "English"
    ),
    BANGLA_AVRO(
        code = "bn_avro",
        displayName = "Bangla (Avro)",
        shortBadge = "বাংলা",
        spacebarLabel = "বাংলা · Avro"
    );

    fun toggle(): KeyboardLanguage = when (this) {
        ENGLISH -> BANGLA_AVRO
        BANGLA_AVRO -> ENGLISH
    }

    companion object {
        fun fromCode(code: String?): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class SmartPasteProfile(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val wpmRangeLabel: String,
    val defaultWpm: Int,
    val variationFraction: Float,
    val punctuationMultiplier: Float,
    val paragraphDelayMs: Long,
    val description: String
) {
    FAST_HUMAN(
        id = "fast_human",
        displayName = "Fast Human",
        shortLabel = "Fast",
        wpmRangeLabel = "55–75 WPM",
        defaultWpm = 65,
        variationFraction = 0.25f,
        punctuationMultiplier = 2.0f,
        paragraphDelayMs = 420L,
        description = "Brisk intervals with natural human rhythm"
    ),
    MODERATE_HUMAN(
        id = "moderate_human",
        displayName = "Moderate Human",
        shortLabel = "Balanced",
        wpmRangeLabel = "35–50 WPM",
        defaultWpm = 42,
        variationFraction = 0.32f,
        punctuationMultiplier = 2.8f,
        paragraphDelayMs = 680L,
        description = "Balanced pace with word & sentence pauses"
    ),
    SLOW_HUMAN(
        id = "slow_human",
        displayName = "Slow Human",
        shortLabel = "Slow",
        wpmRangeLabel = "20–30 WPM",
        defaultWpm = 25,
        variationFraction = 0.38f,
        punctuationMultiplier = 3.6f,
        paragraphDelayMs = 1050L,
        description = "Deliberate intervals with clear punctuation pauses"
    ),
    INSTANT(
        id = "instant",
        displayName = "Instant",
        shortLabel = "Instant",
        wpmRangeLabel = "Immediate",
        defaultWpm = 0,
        variationFraction = 0f,
        punctuationMultiplier = 1.0f,
        paragraphDelayMs = 0L,
        description = "Insert all text in a single commit"
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom",
        shortLabel = "Custom",
        wpmRangeLabel = "User WPM",
        defaultWpm = 48,
        variationFraction = 0.30f,
        punctuationMultiplier = 2.5f,
        paragraphDelayMs = 600L,
        description = "Fine-tuned WPM, jitter, and pause timing"
    );

    companion object {
        fun fromId(id: String?): SmartPasteProfile =
            entries.firstOrNull { it.id == id } ?: MODERATE_HUMAN
    }
}

data class SmartPasteConfig(
    val profile: SmartPasteProfile = SmartPasteProfile.MODERATE_HUMAN,
    val customWpm: Int = 48,
    val timingVariation: Float = 0.30f,
    val punctuationPauseMultiplier: Float = 2.6f,
    val paragraphDelayMs: Long = 650L,
    val instantPasteOverride: Boolean = false,
    val simulatePhysicalKeyboard: Boolean = true
) {
    val effectiveProfile: SmartPasteProfile
        get() = if (instantPasteOverride) SmartPasteProfile.INSTANT else profile

    val isInstantMode: Boolean
        get() = effectiveProfile == SmartPasteProfile.INSTANT

    val effectiveWpm: Int
        get() = when (effectiveProfile) {
            SmartPasteProfile.CUSTOM -> customWpm.coerceIn(10, 150)
            else -> effectiveProfile.defaultWpm
        }

    val effectiveVariation: Float
        get() = when (effectiveProfile) {
            SmartPasteProfile.CUSTOM -> timingVariation.coerceIn(0f, 0.65f)
            else -> effectiveProfile.variationFraction
        }

    val effectivePunctuationMultiplier: Float
        get() = when (effectiveProfile) {
            SmartPasteProfile.CUSTOM -> punctuationPauseMultiplier.coerceIn(1.0f, 5.0f)
            else -> effectiveProfile.punctuationMultiplier
        }

    val effectiveParagraphDelayMs: Long
        get() = when (effectiveProfile) {
            SmartPasteProfile.CUSTOM -> paragraphDelayMs.coerceIn(0L, 3000L)
            else -> effectiveProfile.paragraphDelayMs
        }
}

enum class SmartPasteStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    STOPPED,
    ERROR
}

data class SmartPasteState(
    val status: SmartPasteStatus = SmartPasteStatus.IDLE,
    val fullText: String = "",
    val clustersDone: Int = 0,
    val totalClusters: Int = 0,
    val charsDone: Int = 0,
    val totalChars: Int = 0,
    val estimatedRemainingMs: Long = 0L,
    val activeProfile: SmartPasteProfile = SmartPasteProfile.MODERATE_HUMAN,
    val targetAppName: String = "",
    val physicalKeyboardMode: Boolean = false,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (totalClusters <= 0) 0f else (clustersDone.toFloat() / totalClusters.toFloat()).coerceIn(0f, 1f)

    val isActive: Boolean
        get() = status == SmartPasteStatus.RUNNING || status == SmartPasteStatus.PAUSED
}

/**
 * Represents one editable clipboard session inside the Smart Paste workspace.
 */
data class ClipboardSession(
    val id: Long,
    val label: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class KeyboardThemeType(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    CLASSIC_ART(
        id = "classic_art",
        displayName = "Classic Art",
        subtitle = "Impressionist museum canvas & antique gold"
    ),
    RENAISSANCE_GOLD(
        id = "renaissance_gold",
        displayName = "Renaissance Gold",
        subtitle = "Warm chiaroscuro gallery oil & gilded bronze"
    ),
    INDIGO_WOODBLOCK(
        id = "indigo_woodblock",
        displayName = "Indigo Woodblock",
        subtitle = "Ukiyo-e ink wash waves on warm washi paper"
    ),
    PARCHMENT(
        id = "parchment",
        displayName = "Parchment",
        subtitle = "Handmade cotton paper & espresso ink"
    ),
    MIDNIGHT(
        id = "midnight",
        displayName = "Midnight",
        subtitle = "Starry indigo gallery with brass highlights"
    ),
    AMOLED_BLACK(
        id = "amoled_black",
        displayName = "AMOLED Black",
        subtitle = "True #000000 OLED canvas & luminous gold accents"
    ),
    OBSIDIAN_TEAL(
        id = "obsidian_teal",
        displayName = "Obsidian Teal",
        subtitle = "Deep ocean slate with bioluminescent cyan ink"
    ),
    VELVET_ROSE(
        id = "velvet_rose",
        displayName = "Velvet Rose",
        subtitle = "Warm plum noir with champagne rose highlights"
    ),
    NORDIC_FROST(
        id = "nordic_frost",
        displayName = "Nordic Frost",
        subtitle = "Crisp glacial alabaster with cobalt ink"
    ),
    BOTANICAL_SAGE(
        id = "botanical_sage",
        displayName = "Botanical Sage",
        subtitle = "Herbarium sage watercolor & muted terracotta"
    ),
    MINIMAL(
        id = "minimal",
        displayName = "Minimal",
        subtitle = "Clean modern architectural ivory"
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom",
        subtitle = "Your palette & optional photo backdrop"
    );

    companion object {
        fun fromId(id: String?): KeyboardThemeType =
            entries.firstOrNull { it.id == id } ?: CLASSIC_ART
    }
}

enum class SpacebarSwipeMode(val id: String, val label: String) {
    SWITCH_LANGUAGE("switch_language", "Switch Language"),
    MOVE_CURSOR("move_cursor", "Move Cursor");

    companion object {
        fun fromId(id: String?): SpacebarSwipeMode =
            entries.firstOrNull { it.id == id } ?: SWITCH_LANGUAGE
    }
}

enum class OneHandedMode(val id: String, val label: String) {
    OFF("off", "Full Width"),
    LEFT("left", "Left-Handed"),
    RIGHT("right", "Right-Handed");

    companion object {
        fun fromId(id: String?): OneHandedMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class HapticStrength(val id: String, val label: String, val durationMs: Long, val amplitude: Int) {
    LIGHT("light", "Light", 8L, 65),
    MEDIUM("medium", "Medium", 14L, 125),
    STRONG("strong", "Strong", 22L, 200);

    companion object {
        fun fromId(id: String?): HapticStrength =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class EnterActionType(val label: String) {
    RETURN(""),
    DONE("Done"),
    SEARCH("Search"),
    SEND("Send"),
    GO("Go"),
    NEXT("Next"),
    PREVIOUS("Prev")
}

enum class AutocorrectLevel(
    val id: String,
    val label: String,
    val maxAutoFixScore: Float
) {
    OFF("off", "Off", 0f),
    MILD("mild", "Gentle", 0.90f),
    MODERATE("moderate", "Balanced", 1.32f),
    AGGRESSIVE("aggressive", "Strong", 1.85f);

    companion object {
        fun fromId(id: String?): AutocorrectLevel =
            entries.firstOrNull { it.id == id } ?: MODERATE
    }
}

data class KeyboardSettings(
    val language: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val themeType: KeyboardThemeType = KeyboardThemeType.CLASSIC_ART,
    val customBgColor: Long = 0xFF1D2838,
    val customKeyColor: Long = 0xFF2B3A4E,
    val customAccentColor: Long = 0xFFD4AF37,
    val customTextColor: Long = 0xFFF7F2E8,
    val customBackgroundUri: String? = null,
    val customOverlayOpacity: Float = 0.42f,
    val keyboardHeightScale: Float = 1.0f, // 0.75f..1.35f
    val keyFontSizeScale: Float = 1.0f, // 0.85f..1.25f
    val keyCornerRadiusDp: Float = 9f, // 4f..16f
    val showKeyBorders: Boolean = true,
    val showSubKeyHints: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val bottomPaddingDp: Float = 4f, // 0f..24f
    val longPressShortcutsEnabled: Boolean = true, // Long-press X/C/V/B -> Cut/Copy/Paste/Instant Paste
    val longPressDelayMs: Int = 185, // 140..360ms instant symbol & shortcut response
    val showNumberRow: Boolean = true,
    val animationsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val autoCapitalization: Boolean = true,
    val intelligentPunctuation: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val autocorrectLevel: AutocorrectLevel = AutocorrectLevel.MODERATE,
    val spellCheckSuggestionsEnabled: Boolean = true,
    val showSuggestionStrip: Boolean = true,
    val emojiSuggestionsEnabled: Boolean = true,
    val autoSpaceAfterSuggestion: Boolean = true,
    val nextWordSuggestions: Boolean = true,
    val spacebarSwipeMode: SpacebarSwipeMode = SpacebarSwipeMode.SWITCH_LANGUAGE,
    val smartPasteConfig: SmartPasteConfig = SmartPasteConfig(),
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardHistoryLimit: Int = 25,
    val personalDictionaryLearning: Boolean = true
)

enum class ShiftState {
    OFF,
    SINGLE,
    CAPS_LOCK
}

enum class KeyboardPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
}

enum class KeyboardPanel {
    KEYBOARD,
    SMART_PASTE,
    EMOJI,
    TEXT_EDITING
}

data class SuggestionCandidate(
    val text: String,
    val isPrimary: Boolean = false,
    val isCorrection: Boolean = false,
    val isEmoji: Boolean = false,
    val subtitle: String? = null
)

data class AvroResult(
    val primary: String,
    val alternatives: List<String>
)
