package com.example.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LumaTyperApplication
import com.example.core.model.AutocorrectLevel
import com.example.core.model.AvroResult
import com.example.core.model.HapticStrength
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType
import com.example.core.model.OneHandedMode
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SpacebarSwipeMode
import com.example.data.db.ClipboardHistoryEntity
import com.example.data.db.PersonalWordEntity
import com.example.engine.smartpaste.SmartPasteEngine
import com.example.engine.smartpaste.TextCommitTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app: LumaTyperApplication = application as LumaTyperApplication

    val settings: StateFlow<KeyboardSettings> = app.settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KeyboardSettings())

    val clipboardHistory: StateFlow<List<ClipboardHistoryEntity>> = app.clipboardRepository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalWords: StateFlow<List<PersonalWordEntity>> = app.database.personalWordDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentEmojis: StateFlow<List<String>> = app.database.recentEmojiDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _imeStatus = MutableStateFlow(ImeStatusHelper.checkStatus(application))
    val imeStatus: StateFlow<ImeActivationStatus> = _imeStatus.asStateFlow()

    // Interactive Smart Paste bench inside the dashboard
    private val sandboxEngine = SmartPasteEngine(viewModelScope)
    val sandboxPasteState: StateFlow<SmartPasteState> = sandboxEngine.state

    private val _sandboxSourceText = MutableStateFlow(
        "Hello from LumaTyper!\nআমি বাংলা ভালোবাসি 🇧🇩✨ — Type beautifully, paste naturally."
    )
    val sandboxSourceText: StateFlow<String> = _sandboxSourceText.asStateFlow()

    private val _sandboxOutputText = MutableStateFlow("")
    val sandboxOutputText: StateFlow<String> = _sandboxOutputText.asStateFlow()

    private val _clipboardNotice = MutableStateFlow<String?>(null)
    val clipboardNotice: StateFlow<String?> = _clipboardNotice.asStateFlow()

    fun refreshImeStatus() {
        _imeStatus.value = ImeStatusHelper.checkStatus(app)
    }

    fun transliterateAvroSentence(input: String): String = app.avroEngine.transliterateText(input)

    fun transliterateAvroWord(word: String): AvroResult = app.avroEngine.transliterateWord(word)

    fun estimateSmartPasteMs(text: String, config: SmartPasteConfig): Long =
        sandboxEngine.estimateDurationMs(text, config)

    fun setSandboxSourceText(text: String) {
        _sandboxSourceText.value = text
    }

    fun loadSystemClipboardIntoSandbox() {
        val clip = app.clipboardRepository.readSystemClipboardNow()
        if (clip.text.isNullOrEmpty()) {
            _clipboardNotice.value = "System clipboard is currently empty."
        } else {
            _sandboxSourceText.value = clip.text
            _clipboardNotice.value = "Loaded ${clip.text.length} characters from system clipboard."
            val current = settings.value
            viewModelScope.launch {
                app.clipboardRepository.recordToHistoryIfAllowed(
                    text = clip.text,
                    historyEnabled = current.clipboardHistoryEnabled,
                    historyLimit = current.clipboardHistoryLimit,
                    isSensitiveClip = clip.isSensitive,
                    isSensitiveField = false
                )
            }
        }
    }

    fun copySampleToSystemClipboard(sample: String) {
        app.clipboardRepository.writeSystemClipboard(sample, "LumaTyper Sample")
        _sandboxSourceText.value = sample
        _clipboardNotice.value = "Copied sample to Android system clipboard."
    }

    fun startSandboxSmartPaste(forceInstant: Boolean = false) {
        _sandboxOutputText.value = ""
        val base = settings.value.smartPasteConfig
        val config = if (forceInstant) {
            base.copy(profile = SmartPasteProfile.INSTANT, instantPasteOverride = true)
        } else {
            base
        }
        sandboxEngine.start(
            text = _sandboxSourceText.value,
            config = config,
            target = TextCommitTarget { chunk ->
                _sandboxOutputText.value += chunk
                true
            }
        )
    }

    fun pauseSandboxSmartPaste() = sandboxEngine.pause()
    fun resumeSandboxSmartPaste() = sandboxEngine.resume()
    fun stopSandboxSmartPaste() = sandboxEngine.stop()
    fun clearSandboxOutput() {
        sandboxEngine.reset()
        _sandboxOutputText.value = ""
    }

    // --- Settings Mutations ---

    fun setLanguage(language: KeyboardLanguage) = viewModelScope.launch {
        app.settingsRepository.setLanguage(language)
    }

    fun setThemeType(themeType: KeyboardThemeType) = viewModelScope.launch {
        app.settingsRepository.setThemeType(themeType)
    }

    fun setCustomColors(bg: Long, key: Long, accent: Long, text: Long) = viewModelScope.launch {
        app.settingsRepository.setCustomColors(bg, key, accent, text)
    }

    fun setCustomBackgroundUri(uri: String?) = viewModelScope.launch {
        app.settingsRepository.setCustomBackgroundUri(uri)
    }

    fun setCustomOverlayOpacity(opacity: Float) = viewModelScope.launch {
        app.settingsRepository.setCustomOverlayOpacity(opacity)
    }

    fun setKeyboardHeightScale(scale: Float) = viewModelScope.launch {
        app.settingsRepository.setKeyboardHeightScale(scale)
    }

    fun setKeyFontSizeScale(scale: Float) = viewModelScope.launch {
        app.settingsRepository.setKeyFontSizeScale(scale)
    }

    fun setShowNumberRow(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setShowNumberRow(enabled)
    }

    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setAnimationsEnabled(enabled)
    }

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setSoundEnabled(enabled)
    }

    fun setHapticEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setHapticEnabled(enabled)
    }

    fun setKeyCornerRadiusDp(radius: Float) = viewModelScope.launch {
        app.settingsRepository.setKeyCornerRadiusDp(radius)
    }

    fun setShowKeyBorders(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setShowKeyBorders(enabled)
    }

    fun setShowSubKeyHints(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setShowSubKeyHints(enabled)
    }

    fun setOneHandedMode(mode: OneHandedMode) = viewModelScope.launch {
        app.settingsRepository.setOneHandedMode(mode)
    }

    fun setBottomPaddingDp(dp: Float) = viewModelScope.launch {
        app.settingsRepository.setBottomPaddingDp(dp)
    }

    fun setLongPressShortcutsEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setLongPressShortcutsEnabled(enabled)
    }

    fun setLongPressDelayMs(delayMs: Int) = viewModelScope.launch {
        app.settingsRepository.setLongPressDelayMs(delayMs)
    }

    fun setHapticStrength(strength: HapticStrength) = viewModelScope.launch {
        app.settingsRepository.setHapticStrength(strength)
    }

    fun setAutoCapitalization(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setAutoCapitalization(enabled)
    }

    fun setIntelligentPunctuation(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setIntelligentPunctuation(enabled)
    }

    fun setAutocorrectEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setAutocorrectEnabled(enabled)
    }

    fun setAutocorrectLevel(level: AutocorrectLevel) = viewModelScope.launch {
        app.settingsRepository.setAutocorrectLevel(level)
    }

    fun setSpellCheckSuggestionsEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setSpellCheckSuggestionsEnabled(enabled)
    }

    fun setShowSuggestionStrip(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setShowSuggestionStrip(enabled)
    }

    fun setEmojiSuggestionsEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setEmojiSuggestionsEnabled(enabled)
    }

    fun setAutoSpaceAfterSuggestion(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setAutoSpaceAfterSuggestion(enabled)
    }

    fun setNextWordSuggestions(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setNextWordSuggestions(enabled)
    }

    fun setSpacebarSwipeMode(mode: SpacebarSwipeMode) = viewModelScope.launch {
        app.settingsRepository.setSpacebarSwipeMode(mode)
    }

    fun updateSmartPasteConfig(config: SmartPasteConfig) = viewModelScope.launch {
        app.settingsRepository.updateSmartPasteConfig(config)
    }

    fun setClipboardHistoryEnabled(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setClipboardHistoryEnabled(enabled)
    }

    fun setClipboardHistoryLimit(limit: Int) = viewModelScope.launch {
        app.settingsRepository.setClipboardHistoryLimit(limit)
    }

    fun setPersonalDictionaryLearning(enabled: Boolean) = viewModelScope.launch {
        app.settingsRepository.setPersonalDictionaryLearning(enabled)
    }

    fun togglePinClip(entry: ClipboardHistoryEntity) = viewModelScope.launch {
        app.clipboardRepository.togglePin(entry)
    }

    fun deleteClip(id: Long) = viewModelScope.launch {
        app.clipboardRepository.deleteEntry(id)
    }

    fun clearClipboardHistory() = viewModelScope.launch {
        app.clipboardRepository.clearHistory()
    }

    fun deletePersonalWord(word: String) = viewModelScope.launch {
        app.database.personalWordDao().deleteWord(word)
    }

    fun clearPersonalDictionary() = viewModelScope.launch {
        app.database.personalWordDao().clearAll()
    }

    fun clearAllStoredData() = viewModelScope.launch {
        app.clearAllLocalUserData()
        app.settingsRepository.resetAllSettings()
    }

    override fun onCleared() {
        sandboxEngine.stop()
        super.onCleared()
    }
}
