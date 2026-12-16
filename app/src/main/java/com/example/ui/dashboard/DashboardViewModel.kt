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
import com.example.update.ApkVerificationResult
import com.example.update.AppUpdateManager
import com.example.update.GitHubReleaseInfo
import com.example.update.UpdateCheckResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUiState {
    data class Idle(val currentVersion: String) : UpdateUiState
    data class Checking(val currentVersion: String) : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo
    ) : UpdateUiState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : UpdateUiState {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class Verifying(val release: GitHubReleaseInfo) : UpdateUiState
    data class NeedsInstallPermission(
        val release: GitHubReleaseInfo,
        val apkFile: File
    ) : UpdateUiState
    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File,
        val statusMessage: String? = null
    ) : UpdateUiState
    data class Error(
        val currentVersion: String,
        val message: String,
        val retryRelease: GitHubReleaseInfo? = null
    ) : UpdateUiState
}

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

    private val _sandboxSourceText = MutableStateFlow("")
    val sandboxSourceText: StateFlow<String> = _sandboxSourceText.asStateFlow()

    private val _sandboxOutputText = MutableStateFlow("")
    val sandboxOutputText: StateFlow<String> = _sandboxOutputText.asStateFlow()

    private val _clipboardNotice = MutableStateFlow<String?>(null)
    val clipboardNotice: StateFlow<String?> = _clipboardNotice.asStateFlow()

    // In-app GitHub Releases updater
    val updateManager = AppUpdateManager(application)
    private val _updateUiState = MutableStateFlow<UpdateUiState>(
        UpdateUiState.Idle(updateManager.installedVersionName())
    )
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _pendingInstallApk = MutableStateFlow<File?>(null)
    val pendingInstallApk: StateFlow<File?> = _pendingInstallApk.asStateFlow()

    private var updateJob: Job? = null
    private var waitingForUnknownSourcesPermission = false

    fun checkForUpdates() {
        updateJob?.cancel()
        val currentVersion = updateManager.installedVersionName()
        _updateUiState.value = UpdateUiState.Checking(currentVersion)
        updateJob = viewModelScope.launch {
            when (val result = updateManager.checkForUpdate()) {
                is UpdateCheckResult.UpToDate -> {
                    _updateUiState.value = UpdateUiState.UpToDate(result.currentVersion)
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateUiState.value = UpdateUiState.UpdateAvailable(
                        currentVersion = result.currentVersion,
                        release = result.release
                    )
                }
                is UpdateCheckResult.Error -> {
                    _updateUiState.value = UpdateUiState.Error(
                        currentVersion = currentVersion,
                        message = result.message
                    )
                }
            }
        }
    }

    fun startUpdateDownload(release: GitHubReleaseInfo) {
        updateJob?.cancel()
        _updateUiState.value = UpdateUiState.Downloading(
            release = release,
            bytesDownloaded = 0L,
            totalBytes = release.apkSizeBytes
        )
        updateJob = viewModelScope.launch {
            try {
                val downloadResult = updateManager.downloadReleaseApk(release) { done, total ->
                    _updateUiState.value = UpdateUiState.Downloading(
                        release = release,
                        bytesDownloaded = done,
                        totalBytes = total
                    )
                }
                val apkFile = downloadResult.getOrElse { err ->
                    _updateUiState.value = UpdateUiState.Error(
                        currentVersion = updateManager.installedVersionName(),
                        message = err.message ?: "Download failed. Please try again.",
                        retryRelease = release
                    )
                    return@launch
                }

                _updateUiState.value = UpdateUiState.Verifying(release)
                when (val verification = updateManager.verifyDownloadedApk(apkFile)) {
                    is ApkVerificationResult.Valid -> {
                        if (updateManager.canRequestPackageInstalls()) {
                            _updateUiState.value = UpdateUiState.ReadyToInstall(
                                release = release,
                                apkFile = verification.apkFile
                            )
                            _pendingInstallApk.value = verification.apkFile
                        } else {
                            waitingForUnknownSourcesPermission = true
                            _updateUiState.value = UpdateUiState.NeedsInstallPermission(
                                release = release,
                                apkFile = verification.apkFile
                            )
                        }
                    }
                    is ApkVerificationResult.Failed -> {
                        _updateUiState.value = UpdateUiState.Error(
                            currentVersion = updateManager.installedVersionName(),
                            message = verification.reason,
                            retryRelease = release
                        )
                    }
                }
            } catch (_: CancellationException) {
                _updateUiState.value = UpdateUiState.UpdateAvailable(
                    currentVersion = updateManager.installedVersionName(),
                    release = release
                )
            }
        }
    }

    fun cancelUpdateDownload() {
        updateJob?.cancel()
        updateJob = null
    }

    fun consumePendingInstallApk() {
        _pendingInstallApk.value = null
    }

    fun triggerVerifiedInstall(release: GitHubReleaseInfo, apkFile: File) {
        if (!apkFile.exists()) {
            _updateUiState.value = UpdateUiState.Error(
                currentVersion = updateManager.installedVersionName(),
                message = "Downloaded APK was cleared from cache. Please download again.",
                retryRelease = release
            )
            return
        }
        if (updateManager.canRequestPackageInstalls()) {
            _updateUiState.value = UpdateUiState.ReadyToInstall(release = release, apkFile = apkFile)
            _pendingInstallApk.value = apkFile
        } else {
            waitingForUnknownSourcesPermission = true
            _updateUiState.value = UpdateUiState.NeedsInstallPermission(release = release, apkFile = apkFile)
        }
    }

    /**
     * Automatically continues the official APK installation as soon as the user returns
     * to LumaTyper after enabling "Allow from this source" in Android Settings.
     */
    fun onHostResumed() {
        refreshImeStatus()
        val state = _updateUiState.value
        if (waitingForUnknownSourcesPermission && state is UpdateUiState.NeedsInstallPermission) {
            if (updateManager.canRequestPackageInstalls()) {
                waitingForUnknownSourcesPermission = false
                if (state.apkFile.exists()) {
                    _updateUiState.value = UpdateUiState.ReadyToInstall(
                        release = state.release,
                        apkFile = state.apkFile,
                        statusMessage = "Permission granted — launching Android installer..."
                    )
                    _pendingInstallApk.value = state.apkFile
                }
            }
        }
    }

    fun onInstallerReturned(resultCode: Int) {
        val state = _updateUiState.value
        if (state is UpdateUiState.ReadyToInstall) {
            val message = when (resultCode) {
                android.app.Activity.RESULT_OK -> "Update installed successfully."
                android.app.Activity.RESULT_CANCELED -> "Installation was cancelled. You can tap Install Now whenever you're ready."
                else -> "Android could not complete installation. Make sure storage is available and try again."
            }
            _updateUiState.value = state.copy(statusMessage = message)
        }
    }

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
        updateJob?.cancel()
        sandboxEngine.stop()
        super.onCleared()
    }
}
