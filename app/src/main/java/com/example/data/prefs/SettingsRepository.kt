package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AutocorrectLevel
import com.example.core.model.HapticStrength
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType
import com.example.core.model.OneHandedMode
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SpacebarSwipeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lumatyper_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_TYPE = stringPreferencesKey("theme_type")
        val CUSTOM_BG_COLOR = longPreferencesKey("custom_bg_color")
        val CUSTOM_KEY_COLOR = longPreferencesKey("custom_key_color")
        val CUSTOM_ACCENT_COLOR = longPreferencesKey("custom_accent_color")
        val CUSTOM_TEXT_COLOR = longPreferencesKey("custom_text_color")
        val CUSTOM_BG_URI = stringPreferencesKey("custom_bg_uri")
        val CUSTOM_OVERLAY_OPACITY = floatPreferencesKey("custom_overlay_opacity")
        val HEIGHT_SCALE = floatPreferencesKey("height_scale")
        val FONT_SIZE_SCALE = floatPreferencesKey("font_size_scale")
        val KEY_CORNER_RADIUS = floatPreferencesKey("key_corner_radius")
        val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val SHOW_SUB_KEY_HINTS = booleanPreferencesKey("show_sub_key_hints")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val BOTTOM_PADDING_DP = floatPreferencesKey("bottom_padding_dp")
        val LONG_PRESS_SHORTCUTS = booleanPreferencesKey("long_press_shortcuts")
        val LONG_PRESS_DELAY_MS = intPreferencesKey("long_press_delay_ms")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
        val AUTO_CAP = booleanPreferencesKey("auto_cap")
        val INTELLIGENT_PUNCT = booleanPreferencesKey("intelligent_punct")
        val AUTOCORRECT = booleanPreferencesKey("autocorrect")
        val AUTOCORRECT_LEVEL = stringPreferencesKey("autocorrect_level")
        val SPELL_CHECK_SUGGESTIONS = booleanPreferencesKey("spell_check_suggestions")
        val SHOW_SUGGESTION_STRIP = booleanPreferencesKey("show_suggestion_strip")
        val EMOJI_SUGGESTIONS = booleanPreferencesKey("emoji_suggestions")
        val AUTO_SPACE_AFTER_SUGGESTION = booleanPreferencesKey("auto_space_after_suggestion")
        val NEXT_WORD = booleanPreferencesKey("next_word")
        val SPACEBAR_SWIPE_MODE = stringPreferencesKey("spacebar_swipe_mode")
        val SMART_PASTE_PROFILE = stringPreferencesKey("smart_paste_profile")
        val CUSTOM_WPM = intPreferencesKey("custom_wpm")
        val TIMING_VARIATION = floatPreferencesKey("timing_variation")
        val PUNCT_MULTIPLIER = floatPreferencesKey("punct_multiplier")
        val PARAGRAPH_DELAY = longPreferencesKey("paragraph_delay")
        val INSTANT_OVERRIDE = booleanPreferencesKey("instant_override")
        val SIMULATE_PHYSICAL_KEYBOARD = booleanPreferencesKey("simulate_physical_keyboard")
        val CLIPBOARD_HISTORY_ENABLED = booleanPreferencesKey("clipboard_history_enabled")
        val CLIPBOARD_HISTORY_LIMIT = intPreferencesKey("clipboard_history_limit")
        val PERSONAL_LEARNING = booleanPreferencesKey("personal_learning")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.lumaDataStore.data.map { prefs ->
        KeyboardSettings(
            language = KeyboardLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeType = KeyboardThemeType.fromId(prefs[Keys.THEME_TYPE]),
            customBgColor = prefs[Keys.CUSTOM_BG_COLOR] ?: 0xFF1D2838,
            customKeyColor = prefs[Keys.CUSTOM_KEY_COLOR] ?: 0xFF2B3A4E,
            customAccentColor = prefs[Keys.CUSTOM_ACCENT_COLOR] ?: 0xFFD4AF37,
            customTextColor = prefs[Keys.CUSTOM_TEXT_COLOR] ?: 0xFFF7F2E8,
            customBackgroundUri = prefs[Keys.CUSTOM_BG_URI],
            customOverlayOpacity = prefs[Keys.CUSTOM_OVERLAY_OPACITY] ?: 0.42f,
            keyboardHeightScale = prefs[Keys.HEIGHT_SCALE] ?: 1.0f,
            keyFontSizeScale = prefs[Keys.FONT_SIZE_SCALE] ?: 1.0f,
            keyCornerRadiusDp = prefs[Keys.KEY_CORNER_RADIUS] ?: 9f,
            showKeyBorders = prefs[Keys.SHOW_KEY_BORDERS] ?: true,
            showSubKeyHints = prefs[Keys.SHOW_SUB_KEY_HINTS] ?: true,
            oneHandedMode = OneHandedMode.fromId(prefs[Keys.ONE_HANDED_MODE]),
            bottomPaddingDp = prefs[Keys.BOTTOM_PADDING_DP] ?: 4f,
            longPressShortcutsEnabled = prefs[Keys.LONG_PRESS_SHORTCUTS] ?: true,
            longPressDelayMs = (prefs[Keys.LONG_PRESS_DELAY_MS] ?: 185).coerceIn(140, 360),
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            hapticStrength = HapticStrength.fromId(prefs[Keys.HAPTIC_STRENGTH]),
            autoCapitalization = prefs[Keys.AUTO_CAP] ?: true,
            intelligentPunctuation = prefs[Keys.INTELLIGENT_PUNCT] ?: true,
            autocorrectEnabled = prefs[Keys.AUTOCORRECT] ?: true,
            autocorrectLevel = AutocorrectLevel.fromId(prefs[Keys.AUTOCORRECT_LEVEL]),
            spellCheckSuggestionsEnabled = prefs[Keys.SPELL_CHECK_SUGGESTIONS] ?: true,
            showSuggestionStrip = prefs[Keys.SHOW_SUGGESTION_STRIP] ?: true,
            emojiSuggestionsEnabled = prefs[Keys.EMOJI_SUGGESTIONS] ?: true,
            autoSpaceAfterSuggestion = prefs[Keys.AUTO_SPACE_AFTER_SUGGESTION] ?: true,
            nextWordSuggestions = prefs[Keys.NEXT_WORD] ?: true,
            spacebarSwipeMode = SpacebarSwipeMode.fromId(prefs[Keys.SPACEBAR_SWIPE_MODE]),
            smartPasteConfig = SmartPasteConfig(
                profile = SmartPasteProfile.fromId(prefs[Keys.SMART_PASTE_PROFILE]),
                customWpm = prefs[Keys.CUSTOM_WPM] ?: 48,
                timingVariation = prefs[Keys.TIMING_VARIATION] ?: 0.30f,
                punctuationPauseMultiplier = prefs[Keys.PUNCT_MULTIPLIER] ?: 2.6f,
                paragraphDelayMs = prefs[Keys.PARAGRAPH_DELAY] ?: 650L,
                instantPasteOverride = prefs[Keys.INSTANT_OVERRIDE] ?: false,
                simulatePhysicalKeyboard = prefs[Keys.SIMULATE_PHYSICAL_KEYBOARD] ?: true
            ),
            clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_HISTORY_ENABLED] ?: true,
            clipboardHistoryLimit = prefs[Keys.CLIPBOARD_HISTORY_LIMIT] ?: 25,
            personalDictionaryLearning = prefs[Keys.PERSONAL_LEARNING] ?: true
        )
    }

    suspend fun setLanguage(language: KeyboardLanguage) {
        context.lumaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeType(themeType: KeyboardThemeType) {
        context.lumaDataStore.edit { it[Keys.THEME_TYPE] = themeType.id }
    }

    suspend fun setCustomColors(bg: Long, key: Long, accent: Long, text: Long) {
        context.lumaDataStore.edit {
            it[Keys.CUSTOM_BG_COLOR] = bg
            it[Keys.CUSTOM_KEY_COLOR] = key
            it[Keys.CUSTOM_ACCENT_COLOR] = accent
            it[Keys.CUSTOM_TEXT_COLOR] = text
        }
    }

    suspend fun setCustomBackgroundUri(uri: String?) {
        context.lumaDataStore.edit {
            if (uri == null) it.remove(Keys.CUSTOM_BG_URI) else it[Keys.CUSTOM_BG_URI] = uri
        }
    }

    suspend fun setCustomOverlayOpacity(opacity: Float) {
        context.lumaDataStore.edit { it[Keys.CUSTOM_OVERLAY_OPACITY] = opacity.coerceIn(0.1f, 0.85f) }
    }

    suspend fun setKeyboardHeightScale(scale: Float) {
        context.lumaDataStore.edit { it[Keys.HEIGHT_SCALE] = scale.coerceIn(0.75f, 1.35f) }
    }

    suspend fun setKeyFontSizeScale(scale: Float) {
        context.lumaDataStore.edit { it[Keys.FONT_SIZE_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setKeyCornerRadiusDp(radius: Float) {
        context.lumaDataStore.edit { it[Keys.KEY_CORNER_RADIUS] = radius.coerceIn(4f, 16f) }
    }

    suspend fun setShowKeyBorders(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_KEY_BORDERS] = enabled }
    }

    suspend fun setShowSubKeyHints(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_SUB_KEY_HINTS] = enabled }
    }

    suspend fun setOneHandedMode(mode: OneHandedMode) {
        context.lumaDataStore.edit { it[Keys.ONE_HANDED_MODE] = mode.id }
    }

    suspend fun setBottomPaddingDp(dp: Float) {
        context.lumaDataStore.edit { it[Keys.BOTTOM_PADDING_DP] = dp.coerceIn(0f, 24f) }
    }

    suspend fun setLongPressShortcutsEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.LONG_PRESS_SHORTCUTS] = enabled }
    }

    suspend fun setLongPressDelayMs(delayMs: Int) {
        context.lumaDataStore.edit { it[Keys.LONG_PRESS_DELAY_MS] = delayMs.coerceIn(140, 360) }
    }

    suspend fun setShowNumberRow(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_NUMBER_ROW] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setHapticStrength(strength: HapticStrength) {
        context.lumaDataStore.edit { it[Keys.HAPTIC_STRENGTH] = strength.id }
    }

    suspend fun setAutoCapitalization(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.AUTO_CAP] = enabled }
    }

    suspend fun setIntelligentPunctuation(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.INTELLIGENT_PUNCT] = enabled }
    }

    suspend fun setAutocorrectEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.AUTOCORRECT] = enabled }
    }

    suspend fun setAutocorrectLevel(level: AutocorrectLevel) {
        context.lumaDataStore.edit {
            it[Keys.AUTOCORRECT_LEVEL] = level.id
            it[Keys.AUTOCORRECT] = level != AutocorrectLevel.OFF
        }
    }

    suspend fun setSpellCheckSuggestionsEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SPELL_CHECK_SUGGESTIONS] = enabled }
    }

    suspend fun setShowSuggestionStrip(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_SUGGESTION_STRIP] = enabled }
    }

    suspend fun setEmojiSuggestionsEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.EMOJI_SUGGESTIONS] = enabled }
    }

    suspend fun setAutoSpaceAfterSuggestion(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.AUTO_SPACE_AFTER_SUGGESTION] = enabled }
    }

    suspend fun setNextWordSuggestions(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.NEXT_WORD] = enabled }
    }

    suspend fun setSpacebarSwipeMode(mode: SpacebarSwipeMode) {
        context.lumaDataStore.edit { it[Keys.SPACEBAR_SWIPE_MODE] = mode.id }
    }

    suspend fun updateSmartPasteConfig(config: SmartPasteConfig) {
        context.lumaDataStore.edit {
            it[Keys.SMART_PASTE_PROFILE] = config.profile.id
            it[Keys.CUSTOM_WPM] = config.customWpm.coerceIn(10, 150)
            it[Keys.TIMING_VARIATION] = config.timingVariation.coerceIn(0f, 0.65f)
            it[Keys.PUNCT_MULTIPLIER] = config.punctuationPauseMultiplier.coerceIn(1.0f, 5.0f)
            it[Keys.PARAGRAPH_DELAY] = config.paragraphDelayMs.coerceIn(0L, 3000L)
            it[Keys.INSTANT_OVERRIDE] = config.instantPasteOverride
            it[Keys.SIMULATE_PHYSICAL_KEYBOARD] = config.simulatePhysicalKeyboard
        }
    }

    suspend fun setClipboardHistoryEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.CLIPBOARD_HISTORY_ENABLED] = enabled }
    }

    suspend fun setClipboardHistoryLimit(limit: Int) {
        context.lumaDataStore.edit { it[Keys.CLIPBOARD_HISTORY_LIMIT] = limit.coerceIn(5, 100) }
    }

    suspend fun setPersonalDictionaryLearning(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.PERSONAL_LEARNING] = enabled }
    }

    suspend fun resetAllSettings() {
        context.lumaDataStore.edit { it.clear() }
    }
}
