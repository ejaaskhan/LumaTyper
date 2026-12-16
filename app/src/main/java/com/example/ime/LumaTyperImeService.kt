package com.example.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.InputType
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.LumaTyperApplication
import com.example.MainActivity
import com.example.core.model.ClipboardSession
import com.example.core.model.EnterActionType
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteStatus
import com.example.core.model.SuggestionCandidate
import com.example.data.db.ClipboardHistoryEntity
import com.example.engine.smartpaste.GraphemeSegmenter
import com.example.engine.smartpaste.SmartPasteEngine
import com.example.engine.smartpaste.TextCommitTarget
import com.example.ui.theme.LumaTyperTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Native Android InputMethodService for LumaTyper.
 *
 * Key guarantees:
 * - Cursor/selection sync via [onUpdateSelection] so tapping or editing mid-sentence never jumps
 *   to stale composing spans and Cut/Copy always operate on the exact active selection.
 * - Intelligent Enter/Done action resolution matching single-line, multiline, search, send, go, next, and done fields.
 * - Multi-session Smart Paste that auto-closes cleanly upon completion (no redundant Done button).
 * - Long-press X/C/V shortcuts for Cut, Copy, and Smart/Instant Paste.
 */
class LumaTyperImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: LumaTyperApplication
    private lateinit var smartPasteEngine: SmartPasteEngine

    // Reactive settings & Room state
    private val settingsState = MutableStateFlow(KeyboardSettings())
    private val clipboardHistoryState = MutableStateFlow<List<ClipboardHistoryEntity>>(emptyList())
    private val recentEmojisState = MutableStateFlow<List<String>>(emptyList())
    private val englishPersonalWords = MutableStateFlow<List<String>>(emptyList())
    private val banglaPersonalWords = MutableStateFlow<List<String>>(emptyList())

    // Live IME UI state
    private val shiftState = mutableStateOf(ShiftState.OFF)
    private val pageState = mutableStateOf(KeyboardPage.LETTERS)
    private val panelState = mutableStateOf(KeyboardPanel.KEYBOARD)
    private val composingBuffer = mutableStateOf("")
    private val previousWord = mutableStateOf("")
    private val previousTwoWords = mutableStateOf("")
    private val suggestionsState = mutableStateOf<List<SuggestionCandidate>>(emptyList())
    private val headerStatusMessage = mutableStateOf<String?>(null)
    private val isSensitiveField = mutableStateOf(false)
    private val enterActionType = mutableStateOf(EnterActionType.RETURN)

    // Multi-session Smart Paste state
    private var nextSessionCounter = 1L
    private val clipboardSessions = mutableStateOf(
        listOf(ClipboardSession(id = 1L, label = "Clip 1", text = ""))
    )
    private val activeSessionId = mutableStateOf(1L)
    private val smartPasteEtaMs = mutableStateOf(0L)

    private val virtualKeyCharacterMap: KeyCharacterMap by lazy {
        KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
    }

    private var statusClearJob: Job? = null
    private var lastSpaceTapTimestamp = 0L
    private var currentImeAction = EditorInfo.IME_ACTION_NONE
    private var currentActionId = 0
    private var isMultiLineField = false
    private var hasNoEnterActionFlag = false

    private val activeDraftText: String
        get() = clipboardSessions.value.firstOrNull { it.id == activeSessionId.value }?.text.orEmpty()

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        app = application as LumaTyperApplication
        smartPasteEngine = SmartPasteEngine(serviceScope)

        serviceScope.launch {
            app.settingsRepository.settingsFlow.collect { updated ->
                val langChanged = settingsState.value.language != updated.language
                settingsState.value = updated
                if (langChanged) {
                    commitPendingComposing()
                    if (updated.language == KeyboardLanguage.BANGLA_AVRO) {
                        shiftState.value = ShiftState.OFF
                    }
                }
                refreshSuggestions()
                recomputeSmartPasteEta()
            }
        }
        serviceScope.launch {
            app.clipboardRepository.historyFlow.collect { clipboardHistoryState.value = it }
        }
        serviceScope.launch {
            app.database.recentEmojiDao().observeRecent().collect { recentEmojisState.value = it }
        }
        serviceScope.launch {
            app.database.personalWordDao()
                .observeWordsForLanguage(KeyboardLanguage.ENGLISH.code)
                .collect { englishPersonalWords.value = it }
        }
        serviceScope.launch {
            app.database.personalWordDao()
                .observeWordsForLanguage(KeyboardLanguage.BANGLA_AVRO.code)
                .collect { banglaPersonalWords.value = it }
        }

        // Auto-return to keyboard cleanly once Smart Paste finishes — no redundant "Done" button!
        serviceScope.launch {
            smartPasteEngine.state.collect { state ->
                if (state.status == SmartPasteStatus.COMPLETED) {
                    if (panelState.value == KeyboardPanel.SMART_PASTE) {
                        panelState.value = KeyboardPanel.KEYBOARD
                    }
                    showTransientStatus("Pasted ✓")
                    smartPasteEngine.reset()
                } else if (state.status == SmartPasteStatus.STOPPED) {
                    showTransientStatus("Stopped")
                    smartPasteEngine.reset()
                }
            }
        }
    }

    override fun onCreateInputView(): View {
        attachViewTreeOwnersToWindow()

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@LumaTyperImeService)
            setViewTreeViewModelStoreOwner(this@LumaTyperImeService)
            setViewTreeSavedStateRegistryOwner(this@LumaTyperImeService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val settings by settingsState.collectAsState()
                val pasteState by smartPasteEngine.state.collectAsState()
                val history by clipboardHistoryState.collectAsState()
                val recents by recentEmojisState.collectAsState()

                LumaTyperTheme {
                    LumaKeyboardView(
                        settings = settings,
                        shiftState = shiftState.value,
                        page = pageState.value,
                        panel = panelState.value,
                        composingDisplay = composingBuffer.value,
                        suggestions = suggestionsState.value,
                        headerStatusMessage = headerStatusMessage.value,
                        isSensitiveField = isSensitiveField.value,
                        enterActionType = enterActionType.value,
                        clipboardSessions = clipboardSessions.value,
                        activeSessionId = activeSessionId.value,
                        smartPasteDraft = activeDraftText,
                        smartPasteState = pasteState,
                        smartPasteEtaMs = smartPasteEtaMs.value,
                        clipboardHistory = history,
                        recentEmojis = recents,
                        reducedMotion = isReducedMotionEnabled(),
                        onCharacterKey = { key -> handleCharacterKey(key) },
                        onLongPressCharacter = { alt -> handleLongPressKey(alt) },
                        onShortcutCut = { handleCut() },
                        onShortcutCopy = { handleCopy() },
                        onShortcutPaste = { handleShortcutPaste() },
                        onShortcutInstantPaste = { handleInstantPasteShortcut() },
                        onBackspace = { handleBackspace() },
                        onShiftTap = { handleShiftTap() },
                        onShiftDoubleTap = { handleShiftDoubleTap() },
                        onSpaceTap = { handleSpaceTap() },
                        onEnterTap = { handleEnterTap() },
                        onToggleLanguage = { toggleLanguage() },
                        onMoveCursor = { dx, dy -> moveCursor(dx, dy) },
                        onPageChange = { newPage ->
                            triggerFeedback()
                            pageState.value = newPage
                        },
                        onPanelChange = { newPanel ->
                            triggerFeedback()
                            panelState.value = newPanel
                        },
                        onSuggestionTap = { candidate -> handleSuggestionTap(candidate) },
                        onOpenSmartPaste = { openSmartPastePanel() },
                        onSelectSession = { id ->
                            activeSessionId.value = id
                            recomputeSmartPasteEta()
                        },
                        onCreateSessionFromClipboard = { createNewClipboardSession() },
                        onCloseSession = { id -> closeClipboardSession(id) },
                        onSmartPasteDraftChange = { newDraft ->
                            updateActiveSessionText(newDraft)
                            recomputeSmartPasteEta()
                        },
                        onRefreshClipboard = { refreshClipboardIntoActiveOrNewSession(createNewIfDifferent = false) },
                        onSmartPasteProfileChange = { profile ->
                            val updated = settingsState.value.smartPasteConfig.copy(
                                profile = profile,
                                instantPasteOverride = profile == SmartPasteProfile.INSTANT
                            )
                            serviceScope.launch {
                                app.settingsRepository.updateSmartPasteConfig(updated)
                            }
                        },
                        onStartSmartPaste = { startSmartPasteFromDraft(forceInstant = false) },
                        onInstantPaste = { startSmartPasteFromDraft(forceInstant = true) },
                        onPauseSmartPaste = { smartPasteEngine.pause() },
                        onResumeSmartPaste = { smartPasteEngine.resume() },
                        onStopSmartPaste = { smartPasteEngine.stop() },
                        onRestartSmartPaste = { startSmartPasteFromDraft(forceInstant = false) },
                        onSelectHistoryItem = { item ->
                            updateActiveSessionText(item.content)
                            recomputeSmartPasteEta()
                        },
                        onQuickPasteText = { text, forceInstant ->
                            triggerFeedback()
                            startSmartPasteWithText(text = text, forceInstant = forceInstant)
                        },
                        onTogglePinHistory = { item ->
                            serviceScope.launch { app.clipboardRepository.togglePin(item) }
                        },
                        onDeleteHistoryItem = { id ->
                            serviceScope.launch { app.clipboardRepository.deleteEntry(id) }
                        },
                        onEmojiSelected = { emoji -> handleEmojiInsert(emoji) },
                        onSelectAll = { handleSelectAll() },
                        onCut = { handleCut() },
                        onCopy = { handleCopy() },
                        onPaste = { handleShortcutPaste() },
                        onVoiceInput = { triggerVoiceInput() },
                        onOpenSettings = { openDashboardApp() }
                    )
                }
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachViewTreeOwnersToWindow()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        smartPasteEngine.stop()
        clearComposingSafely()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachViewTreeOwnersToWindow()

        if (!restarting) {
            smartPasteEngine.stop()
        }

        composingBuffer.value = ""
        pageState.value = KeyboardPage.LETTERS
        panelState.value = KeyboardPanel.KEYBOARD
        isSensitiveField.value = detectSensitiveField(info)

        val imeOptions = info?.imeOptions ?: 0
        val inputType = info?.inputType ?: 0
        currentImeAction = imeOptions and EditorInfo.IME_MASK_ACTION
        currentActionId = info?.actionId ?: 0
        isMultiLineField = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        hasNoEnterActionFlag = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        enterActionType.value = resolveEnterAction(info)

        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    /**
     * CRITICAL FIX for mid-sentence editing and text selection/cut reliability:
     * Whenever the user taps another position in the text field, drags the cursor, or highlights a
     * selection range outside our active composing span, immediately drop our stale composing buffer
     * and finish composing text so subsequent typing, backspace, or Cut/Copy act strictly at the
     * user's real cursor/selection!
     */
    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )

        val hasSelectionRange = newSelStart != newSelEnd
        val cursorLeftComposing = composingBuffer.value.isNotEmpty() && (
            hasSelectionRange ||
                candidatesStart == -1 ||
                candidatesEnd == -1 ||
                newSelStart != candidatesEnd ||
                newSelEnd != candidatesEnd
            )

        if (cursorLeftComposing) {
            composingBuffer.value = ""
            currentInputConnection?.finishComposingText()
        }

        if (composingBuffer.value.isEmpty()) {
            syncContextFromCursor()
            updateAutoCapitalization()
            refreshSuggestions()
        }
    }

    override fun onFinishInput() {
        super.onFinishInput()
        smartPasteEngine.stop()
        composingBuffer.value = ""
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        smartPasteEngine.stop()
        composingBuffer.value = ""
    }

    override fun onDestroy() {
        smartPasteEngine.stop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun attachViewTreeOwnersToWindow() {
        val decorView = window?.window?.decorView ?: return
        decorView.setViewTreeLifecycleOwner(this)
        decorView.setViewTreeViewModelStoreOwner(this)
        decorView.setViewTreeSavedStateRegistryOwner(this)
    }

    // --- Core Typing Engine (Cursor-Safe!) ---

    private fun handleCharacterKey(charText: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        // If user highlighted a text range and starts typing, clear stale composing so typing replaces the selection cleanly!
        val hasSelection = !ic.getSelectedText(0).isNullOrEmpty()
        if (hasSelection) {
            composingBuffer.value = ""
            ic.finishComposingText()
        }

        if (pageState.value != KeyboardPage.LETTERS) {
            commitPendingComposing()
            ic.commitText(charText, 1)
            syncContextFromCursor()
            refreshSuggestions()
            return
        }

        val isAvroWordChar = charText.length == 1 &&
            (charText[0].isLetter() || charText[0] == '^' || charText[0] == ':' || charText[0] == '`')
        val isEnglishWordLetter = charText.length == 1 && (charText[0].isLetter() || charText[0] == '\'')

        // Check if user is inserting characters strictly inside an existing word (letter immediately to the right)
        val charAfterCursor = ic.getTextAfterCursor(1, 0)?.firstOrNull()
        val editingInsideWord = charAfterCursor != null && charAfterCursor.isLetterOrDigit()

        if (settings.language == KeyboardLanguage.BANGLA_AVRO && isAvroWordChar) {
            composingBuffer.value += charText
            val avro = app.avroEngine.transliterateWord(composingBuffer.value)
            ic.setComposingText(avro.primary, 1)
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            refreshSuggestions()
            return
        }

        // Ridmik / Avro punctuation: tapping '।' immediately after '।' turns it into '.'
        if (settings.language == KeyboardLanguage.BANGLA_AVRO &&
            (charText == "।" || charText == ".")
        ) {
            commitPendingComposing()
            val prevChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
            if (prevChar == '।') {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(".", 1)
            } else {
                ic.commitText("।", 1)
            }
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            syncContextFromCursor()
            updateAutoCapitalization()
            refreshSuggestions()
            return
        }

        if (settings.language == KeyboardLanguage.ENGLISH &&
            isEnglishWordLetter &&
            !isSensitiveField.value &&
            !editingInsideWord
        ) {
            composingBuffer.value += charText
            ic.setComposingText(composingBuffer.value, 1)
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            refreshSuggestions()
            return
        }

        // Direct cursor-exact commit for punctuation, digits, sensitive fields, or mid-word edits
        commitPendingComposing()
        ic.commitText(charText, 1)
        if (shiftState.value == ShiftState.SINGLE) {
            shiftState.value = ShiftState.OFF
        }
        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleLongPressKey(altText: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        val isRomanAvroSequence = settings.language == KeyboardLanguage.BANGLA_AVRO &&
            altText.all { it.isLetter() || it == '`' || it == '^' || it == ':' }

        if (isRomanAvroSequence) {
            composingBuffer.value += altText
            val avro = app.avroEngine.transliterateWord(composingBuffer.value)
            ic.setComposingText(avro.primary, 1)
        } else {
            commitPendingComposing()
            ic.commitText(altText, 1)
        }
        refreshSuggestions()
    }

    private fun handleSpaceTap() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value
        val now = System.currentTimeMillis()

        // Double-space intelligent punctuation
        if (composingBuffer.value.isEmpty() &&
            settings.intelligentPunctuation &&
            now - lastSpaceTapTimestamp in 1..420L
        ) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                ic.deleteSurroundingText(1, 0)
                val punct = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "। " else ". "
                ic.commitText(punct, 1)
                lastSpaceTapTimestamp = 0L
                syncContextFromCursor()
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        commitPendingComposing()
        ic.commitText(" ", 1)
        lastSpaceTapTimestamp = now
        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        // If text is highlighted, always delete the exact highlighted selection first!
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            composingBuffer.value = ""
            ic.finishComposingText()
            ic.commitText("", 1)
            syncContextFromCursor()
            updateAutoCapitalization()
            refreshSuggestions()
            return
        }

        if (composingBuffer.value.isNotEmpty()) {
            val next = composingBuffer.value.dropLast(1)
            composingBuffer.value = next
            if (next.isEmpty()) {
                ic.commitText("", 1)
            } else {
                val display = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                    app.avroEngine.transliterateWord(next).primary
                } else {
                    next
                }
                ic.setComposingText(display, 1)
            }
            refreshSuggestions()
            return
        }

        // Grapheme-aware deletion for emojis, codepoint-exact deletion for text/Bangla kars
        val before = ic.getTextBeforeCursor(16, 0)?.toString()
        if (!before.isNullOrEmpty()) {
            val lastCluster = GraphemeSegmenter.segment(before).lastOrNull()
            val deleteCount = if (lastCluster != null && isEmojiCluster(lastCluster)) {
                lastCluster.length
            } else {
                val lastCodePoint = Character.codePointBefore(before, before.length)
                Character.charCount(lastCodePoint)
            }
            ic.deleteSurroundingText(deleteCount, 0)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    /**
     * Intelligent Enter / Done / Search / Send / Go / Next handler adapted to the active EditorInfo.
     */
    private fun handleEnterTap() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        commitPendingComposing()

        when (enterActionType.value) {
            EnterActionType.RETURN -> {
                if (isMultiLineField || hasNoEnterActionFlag) {
                    ic.commitText("\n", 1)
                } else {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                }
            }

            EnterActionType.DONE -> {
                val performed = if (currentActionId != 0) {
                    ic.performEditorAction(currentActionId)
                } else {
                    ic.performEditorAction(EditorInfo.IME_ACTION_DONE)
                }
                if (!performed) {
                    requestHideSelf(0)
                }
            }

            EnterActionType.SEARCH,
            EnterActionType.SEND,
            EnterActionType.GO,
            EnterActionType.NEXT,
            EnterActionType.PREVIOUS -> {
                val targetAction = if (currentActionId != 0) currentActionId else currentImeAction
                val performed = ic.performEditorAction(targetAction)
                if (!performed) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                }
            }
        }
        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleSuggestionTap(candidate: SuggestionCandidate) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value
        val trailingSpace = if (settings.autoSpaceAfterSuggestion) " " else ""

        if (candidate.isEmoji) {
            commitPendingComposing()
            ic.commitText(candidate.text, 1)
            serviceScope.launch { app.recordRecentEmoji(candidate.text) }
        } else if (composingBuffer.value.isNotEmpty()) {
            ic.commitText(candidate.text + trailingSpace, 1)
            previousWord.value = candidate.text
            learnWordIfAllowed(candidate.text)
            composingBuffer.value = ""
        } else {
            // Next-word prediction: insert leading space only if cursor is right after a non-space char
            val charBefore = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
            val prefix = if (charBefore != null && !charBefore.isWhitespace()) " " else ""
            ic.commitText("$prefix${candidate.text}$trailingSpace", 1)
            previousWord.value = candidate.text
            learnWordIfAllowed(candidate.text)
        }
        syncContextFromCursor()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun commitPendingComposing() {
        val ic = currentInputConnection ?: return
        val raw = composingBuffer.value
        if (raw.isEmpty()) return

        val settings = settingsState.value
        val finalWord = when (settings.language) {
            KeyboardLanguage.BANGLA_AVRO -> app.avroEngine.transliterateWord(raw).primary
            KeyboardLanguage.ENGLISH -> app.suggestionEngine.autoCorrectEnglishWord(
                word = raw,
                autocorrectEnabled = settings.autocorrectEnabled && !isSensitiveField.value,
                personalWords = englishPersonalWords.value,
                autocorrectLevel = settings.autocorrectLevel
            )
        }
        ic.commitText(finalWord, 1)
        previousWord.value = finalWord
        learnWordIfAllowed(finalWord)
        composingBuffer.value = ""
    }

    private fun clearComposingSafely() {
        if (composingBuffer.value.isNotEmpty()) {
            composingBuffer.value = ""
            currentInputConnection?.finishComposingText()
        }
    }

    private fun handleShiftTap() {
        triggerFeedback()
        shiftState.value = when (shiftState.value) {
            ShiftState.OFF -> ShiftState.SINGLE
            ShiftState.SINGLE, ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    private fun handleShiftDoubleTap() {
        triggerFeedback()
        shiftState.value = ShiftState.CAPS_LOCK
    }

    private fun toggleLanguage() {
        triggerFeedback()
        commitPendingComposing()
        val next = settingsState.value.language.toggle()
        if (next == KeyboardLanguage.BANGLA_AVRO) {
            shiftState.value = ShiftState.OFF
        }
        serviceScope.launch {
            app.settingsRepository.setLanguage(next)
        }
    }

    private fun handleEmojiInsert(emoji: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        commitPendingComposing()
        ic.commitText(emoji, 1)
        serviceScope.launch { app.recordRecentEmoji(emoji) }
    }

    private fun moveCursor(dx: Int, dy: Int) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        // Finish composing without mutating unrelated text before moving cursor!
        clearComposingSafely()
        val keyCode = when {
            dx < 0 -> KeyEvent.KEYCODE_DPAD_LEFT
            dx > 0 -> KeyEvent.KEYCODE_DPAD_RIGHT
            dy < 0 -> KeyEvent.KEYCODE_DPAD_UP
            dy > 0 -> KeyEvent.KEYCODE_DPAD_DOWN
            else -> return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    // --- Smart Auto-Detecting Cut (X), Copy (C), Settings Paste (V), and Instant Paste (B) ---

    private fun handleSelectAll() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        clearComposingSafely()
        ic.performContextMenuAction(android.R.id.selectAll)
        showTransientStatus("Selected all")
    }

    /**
     * Smart Cut (Long-press X):
     * - If text is highlighted -> cuts exact highlighted selection.
     * - If nothing is selected -> automatically cuts the current line (or full field if single-line
     *   or if the current line is already on the clipboard), without requiring manual selection!
     */
    private fun handleCut() {
        if (isSensitiveField.value) {
            showTransientStatus("Disabled in private field")
            return
        }
        val ic = currentInputConnection ?: return
        triggerFeedback()

        // Never overwrite selection with stale composing text!
        composingBuffer.value = ""
        ic.finishComposingText()

        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            val handled = ic.performContextMenuAction(android.R.id.cut)
            if (!handled) {
                app.clipboardRepository.writeSystemClipboard(selected, "LumaTyper Cut")
                ic.commitText("", 1)
            }
            recordClipToHistory(selected, isSensitiveClip = false)
            syncContextFromCursor()
            showTransientStatus("Cut selection ✂")
            return
        }

        // Smart automatic target detection when nothing is manually selected
        val before = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val fullText = before + after
        if (fullText.isBlank()) {
            showTransientStatus("Nothing to cut")
            return
        }

        val isMultiLine = fullText.contains('\n')
        val existingClip = app.clipboardRepository.readSystemClipboardNow().text.orEmpty()

        if (!isMultiLine) {
            app.clipboardRepository.writeSystemClipboard(fullText, "LumaTyper Cut")
            ic.deleteSurroundingText(before.length, after.length)
            recordClipToHistory(fullText, isSensitiveClip = false)
            syncContextFromCursor()
            showTransientStatus("Cut all ✂")
        } else {
            val lastNlBefore = before.lastIndexOf('\n')
            val lineBefore = if (lastNlBefore >= 0) before.substring(lastNlBefore + 1) else before
            val firstNlAfter = after.indexOf('\n')
            val lineAfter = if (firstNlAfter >= 0) after.substring(0, firstNlAfter) else after
            val currentLine = lineBefore + lineAfter

            if (currentLine.isNotBlank() && existingClip != currentLine) {
                app.clipboardRepository.writeSystemClipboard(currentLine, "LumaTyper Cut")
                ic.deleteSurroundingText(lineBefore.length, lineAfter.length)
                recordClipToHistory(currentLine, isSensitiveClip = false)
                syncContextFromCursor()
                showTransientStatus("Cut line ✂")
            } else {
                app.clipboardRepository.writeSystemClipboard(fullText, "LumaTyper Cut")
                ic.deleteSurroundingText(before.length, after.length)
                recordClipToHistory(fullText, isSensitiveClip = false)
                syncContextFromCursor()
                showTransientStatus("Cut all ✂")
            }
        }
    }

    /**
     * Smart Copy (Long-press C):
     * - If text is highlighted -> copies exact highlighted selection.
     * - If nothing is selected -> automatically copies current line (or full field if single-line).
     *   Holding C a second time on a multiline field auto-escalates to copying ALL text!
     */
    private fun handleCopy() {
        if (isSensitiveField.value) {
            showTransientStatus("Disabled in private field")
            return
        }
        val ic = currentInputConnection ?: return
        triggerFeedback()

        composingBuffer.value = ""
        ic.finishComposingText()

        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            val handled = ic.performContextMenuAction(android.R.id.copy)
            if (!handled) {
                app.clipboardRepository.writeSystemClipboard(selected, "LumaTyper Copy")
            }
            recordClipToHistory(selected, isSensitiveClip = false)
            showTransientStatus("Copied selection ⧉")
            return
        }

        val before = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val fullText = before + after
        val existingClip = app.clipboardRepository.readSystemClipboardNow().text.orEmpty()

        if (fullText.isBlank()) {
            showTransientStatus(if (existingClip.isNotEmpty()) "Clipboard ready" else "Nothing to copy")
            return
        }

        val isMultiLine = fullText.contains('\n')
        if (!isMultiLine) {
            app.clipboardRepository.writeSystemClipboard(fullText, "LumaTyper Copy")
            recordClipToHistory(fullText, isSensitiveClip = false)
            showTransientStatus("Copied all ⧉")
        } else {
            val lastNlBefore = before.lastIndexOf('\n')
            val lineBefore = if (lastNlBefore >= 0) before.substring(lastNlBefore + 1) else before
            val firstNlAfter = after.indexOf('\n')
            val lineAfter = if (firstNlAfter >= 0) after.substring(0, firstNlAfter) else after
            val currentLine = lineBefore + lineAfter

            if (currentLine.isNotBlank() && existingClip != currentLine) {
                app.clipboardRepository.writeSystemClipboard(currentLine, "LumaTyper Copy")
                recordClipToHistory(currentLine, isSensitiveClip = false)
                showTransientStatus("Copied line ⧉")
            } else {
                app.clipboardRepository.writeSystemClipboard(fullText, "LumaTyper Copy")
                recordClipToHistory(fullText, isSensitiveClip = false)
                showTransientStatus("Copied all ⧉")
            }
        }
    }

    /**
     * Long-press V shortcut:
     * - If Settings has Instant mode selected -> pastes immediately.
     * - If Settings has Smart mode (Fast/Moderate/Slow/Custom) selected -> runs Smart Paste!
     */
    private fun handleShortcutPaste() {
        if (isSensitiveField.value) {
            showTransientStatus("Disabled in private field")
            return
        }
        val ic = currentInputConnection ?: return
        triggerFeedback()

        val clip = app.clipboardRepository.readSystemClipboardNow()
        val text = clip.text
        if (text.isNullOrEmpty()) {
            showTransientStatus("Clipboard empty")
            return
        }

        recordClipToHistory(text, isSensitiveClip = clip.isSensitive)

        if (!ic.getSelectedText(0).isNullOrEmpty()) {
            composingBuffer.value = ""
            ic.finishComposingText()
        } else {
            commitPendingComposing()
        }

        val config = settingsState.value.smartPasteConfig
        if (config.effectiveProfile == SmartPasteProfile.INSTANT) {
            ic.commitText(text, 1)
            showTransientStatus("Pasted ✓")
            syncContextFromCursor()
            refreshSuggestions()
        } else {
            startSmartPasteWithText(text = text, forceInstant = false)
        }
    }

    /**
     * Long-press B shortcut: ALWAYS pastes clipboard immediately in one shot,
     * regardless of whether Smart Mode or Instant Mode is active in Settings.
     */
    private fun handleInstantPasteShortcut() {
        if (isSensitiveField.value) {
            showTransientStatus("Disabled in private field")
            return
        }
        val ic = currentInputConnection ?: return
        triggerFeedback()

        val clip = app.clipboardRepository.readSystemClipboardNow()
        val text = clip.text
        if (text.isNullOrEmpty()) {
            showTransientStatus("Clipboard empty")
            return
        }

        recordClipToHistory(text, isSensitiveClip = clip.isSensitive)

        if (!ic.getSelectedText(0).isNullOrEmpty()) {
            composingBuffer.value = ""
            ic.finishComposingText()
        } else {
            commitPendingComposing()
        }

        ic.commitText(text, 1)
        showTransientStatus("Instant Pasted ⚡")
        syncContextFromCursor()
        refreshSuggestions()
    }

    // --- Multi-Session Smart Paste ---

    private fun openSmartPastePanel() {
        triggerFeedback()
        commitPendingComposing()
        if (panelState.value == KeyboardPanel.SMART_PASTE) {
            panelState.value = KeyboardPanel.KEYBOARD
            return
        }
        panelState.value = KeyboardPanel.SMART_PASTE
        if (!isSensitiveField.value && !smartPasteEngine.state.value.isActive) {
            refreshClipboardIntoActiveOrNewSession(createNewIfDifferent = true)
        }
    }

    private fun refreshClipboardIntoActiveOrNewSession(createNewIfDifferent: Boolean) {
        if (isSensitiveField.value) return
        val clip = app.clipboardRepository.readSystemClipboardNow()
        val text = clip.text ?: return

        recordClipToHistory(text, isSensitiveClip = clip.isSensitive)

        val currentSessions = clipboardSessions.value
        val existingMatch = currentSessions.firstOrNull { it.text == text }
        if (existingMatch != null) {
            activeSessionId.value = existingMatch.id
            recomputeSmartPasteEta()
            return
        }

        val currentActive = currentSessions.firstOrNull { it.id == activeSessionId.value }
        if (createNewIfDifferent && currentActive != null && currentActive.text.isNotBlank()) {
            nextSessionCounter++
            val newSession = ClipboardSession(
                id = nextSessionCounter,
                label = "Clip $nextSessionCounter",
                text = text
            )
            clipboardSessions.value = (currentSessions + newSession).takeLast(6)
            activeSessionId.value = newSession.id
        } else {
            updateActiveSessionText(text)
        }
        recomputeSmartPasteEta()
    }

    private fun createNewClipboardSession() {
        triggerFeedback()
        val clipText = if (isSensitiveField.value) "" else app.clipboardRepository.readSystemClipboardNow().text.orEmpty()
        nextSessionCounter++
        val newSession = ClipboardSession(
            id = nextSessionCounter,
            label = "Clip $nextSessionCounter",
            text = clipText
        )
        clipboardSessions.value = (clipboardSessions.value + newSession).takeLast(6)
        activeSessionId.value = newSession.id
        recomputeSmartPasteEta()
    }

    private fun closeClipboardSession(id: Long) {
        val remaining = clipboardSessions.value.filterNot { it.id == id }
        if (remaining.isEmpty()) {
            nextSessionCounter++
            val fresh = ClipboardSession(id = nextSessionCounter, label = "Clip 1", text = "")
            clipboardSessions.value = listOf(fresh)
            activeSessionId.value = fresh.id
        } else {
            clipboardSessions.value = remaining
            if (activeSessionId.value == id) {
                activeSessionId.value = remaining.last().id
            }
        }
        recomputeSmartPasteEta()
    }

    private fun updateActiveSessionText(newText: String) {
        val currentId = activeSessionId.value
        clipboardSessions.value = clipboardSessions.value.map { session ->
            if (session.id == currentId) session.copy(text = newText) else session
        }
    }

    private fun startSmartPasteFromDraft(forceInstant: Boolean) {
        val text = activeDraftText
        if (text.isEmpty()) return
        startSmartPasteWithText(text = text, forceInstant = forceInstant)
    }

    private fun startSmartPasteWithText(text: String, forceInstant: Boolean) {
        if (isSensitiveField.value || text.isEmpty()) return
        commitPendingComposing()

        val baseConfig = settingsState.value.smartPasteConfig
        val config = if (forceInstant) {
            baseConfig.copy(profile = SmartPasteProfile.INSTANT, instantPasteOverride = true)
        } else {
            baseConfig
        }
        val usePhysicalKeys = !forceInstant &&
            config.effectiveProfile != SmartPasteProfile.INSTANT &&
            config.simulatePhysicalKeyboard
        val targetApp = resolveTargetAppLabel()

        val target = TextCommitTarget { chunk ->
            val ic: InputConnection = currentInputConnection ?: return@TextCommitTarget false
            if (isSensitiveField.value) return@TextCommitTarget false
            if (usePhysicalKeys && dispatchPhysicalKeyboardCluster(ic, chunk)) {
                true
            } else {
                ic.commitText(chunk, 1)
            }
        }
        smartPasteEngine.start(
            text = text,
            config = config,
            target = target,
            targetAppName = targetApp
        )
    }

    /**
     * Dispatches hardware-style [KeyEvent]s tagged with [InputDevice.SOURCE_KEYBOARD]
     * (without [KeyEvent.FLAG_SOFT_KEYBOARD]) for ASCII characters, digits, punctuation,
     * spaces, and Enter so target apps observe physical-keyboard-style key events where
     * technically supported by Android's [KeyCharacterMap].
     * Returns false for non-ASCII Unicode (e.g. Bangla or emojis) so the caller seamlessly
     * falls back to Unicode-safe [InputConnection.commitText].
     */
    private fun dispatchPhysicalKeyboardCluster(ic: InputConnection, cluster: String): Boolean {
        if (cluster.length != 1) return false
        val ch = cluster[0]
        if (ch == '\n') {
            val now = SystemClock.uptimeMillis()
            val down = KeyEvent(
                now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER,
                0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_KEEP_TOUCH_MODE, InputDevice.SOURCE_KEYBOARD
            )
            val up = KeyEvent(
                now, now + 12L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER,
                0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_KEEP_TOUCH_MODE, InputDevice.SOURCE_KEYBOARD
            )
            return ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
        }

        // Only dispatch KeyEvents for standard printable ASCII; Bangla & emojis always use commitText
        if (ch.code !in 32..126) return false

        val events = virtualKeyCharacterMap.getEvents(charArrayOf(ch)) ?: return false
        if (events.isEmpty()) return false

        val now = SystemClock.uptimeMillis()
        var allSent = true
        events.forEachIndexed { idx, raw ->
            val hwEvent = KeyEvent(
                now,
                now + (idx * 6L),
                raw.action,
                raw.keyCode,
                raw.repeatCount,
                raw.metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                raw.scanCode,
                KeyEvent.FLAG_KEEP_TOUCH_MODE,
                InputDevice.SOURCE_KEYBOARD
            )
            if (!ic.sendKeyEvent(hwEvent)) {
                allSent = false
            }
        }
        return allSent
    }

    private fun resolveTargetAppLabel(): String {
        val pkg = currentInputEditorInfo?.packageName ?: return ""
        if (pkg == packageName) return "LumaTyper"
        return try {
            val appInfo = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(appInfo)?.toString().orEmpty()
        } catch (_: Exception) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercaseChar() }
        }
    }

    private fun recomputeSmartPasteEta() {
        smartPasteEtaMs.value = smartPasteEngine.estimateDurationMs(
            text = activeDraftText,
            config = settingsState.value.smartPasteConfig
        )
    }

    private fun recordClipToHistory(text: String, isSensitiveClip: Boolean) {
        val settings = settingsState.value
        serviceScope.launch {
            app.clipboardRepository.recordToHistoryIfAllowed(
                text = text,
                historyEnabled = settings.clipboardHistoryEnabled,
                historyLimit = settings.clipboardHistoryLimit,
                isSensitiveClip = isSensitiveClip,
                isSensitiveField = isSensitiveField.value
            )
        }
    }

    // --- Context, Status, Voice, Settings & Feedback ---

    private fun syncContextFromCursor() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        val words = before.trimEnd().split(Regex("\\s+")).filter { it.isNotEmpty() }
        previousWord.value = words.lastOrNull().orEmpty()
        previousTwoWords.value = if (words.size >= 2) {
            "${words[words.size - 2]} ${words[words.size - 1]}"
        } else {
            ""
        }
    }

    private fun showTransientStatus(message: String) {
        headerStatusMessage.value = message
        statusClearJob?.cancel()
        statusClearJob = serviceScope.launch {
            delay(1400L)
            headerStatusMessage.value = null
        }
    }

    private fun triggerVoiceInput() {
        triggerFeedback()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm == null) {
            Toast.makeText(this, "Voice input is unavailable on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val voiceIme = imm.enabledInputMethodList.firstOrNull { imi ->
            imm.getEnabledInputMethodSubtypeList(imi, true).any { it.mode.equals("voice", ignoreCase = true) }
        }
        if (voiceIme != null) {
            val token = window?.window?.attributes?.token
            if (token != null) {
                @Suppress("DEPRECATION")
                imm.setInputMethod(token, voiceIme.id)
                return
            }
        }
        Toast.makeText(
            this,
            "Enable Google Voice Typing in Android Input Settings to use voice input.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun openDashboardApp() {
        triggerFeedback()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun refreshSuggestions() {
        if (isSensitiveField.value || !settingsState.value.showSuggestionStrip) {
            suggestionsState.value = emptyList()
            return
        }
        val settings = settingsState.value
        val personal = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
            banglaPersonalWords.value
        } else {
            englishPersonalWords.value
        }
        suggestionsState.value = app.suggestionEngine.suggest(
            language = settings.language,
            composingWord = composingBuffer.value,
            previousWord = previousWord.value,
            previousTwoWords = previousTwoWords.value,
            personalWords = personal,
            autocorrectEnabled = settings.autocorrectEnabled,
            autocorrectLevel = settings.autocorrectLevel,
            spellCheckEnabled = settings.spellCheckSuggestionsEnabled,
            emojiSuggestionsEnabled = settings.emojiSuggestionsEnabled,
            nextWordEnabled = settings.nextWordSuggestions
        )
    }

    private fun updateAutoCapitalization() {
        val settings = settingsState.value
        if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
            // Ridmik/Avro uses Shift strictly for explicit Bangla retroflex/long characters (T, D, N, O, I, U...)
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            return
        }
        if (!settings.autoCapitalization || shiftState.value == ShiftState.CAPS_LOCK) {
            return
        }
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        val shouldCap = before.isEmpty() ||
            before.endsWith("\n") ||
            before.endsWith(". ") ||
            before.endsWith("! ") ||
            before.endsWith("? ")
        if (shouldCap) {
            shiftState.value = ShiftState.SINGLE
        }
    }

    private fun learnWordIfAllowed(word: String) {
        val settings = settingsState.value
        if (isSensitiveField.value || !settings.personalDictionaryLearning) return
        if (word.length < 2) return
        serviceScope.launch {
            app.recordLearnedWord(word, settings.language.code)
        }
    }

    private fun detectSensitiveField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputType = info.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
        val noPersonalized = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        return isPassword || noPersonalized
    }

    private fun isEmojiCluster(cluster: String): Boolean {
        if (cluster.length <= 1) return false
        val firstCp = Character.codePointAt(cluster, 0)
        return firstCp >= 0x1F000 || firstCp in 0x2600..0x27BF || cluster.contains('\u200D') || cluster.contains('\uFE0F')
    }

    private fun triggerFeedback() {
        val settings = settingsState.value
        if (settings.soundEnabled) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.45f)
        }
        if (settings.hapticEnabled) {
            val strength = settings.hapticStrength
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(strength.durationMs, strength.amplitude)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(strength.durationMs)
                }
            }
        }
    }

    private fun isReducedMotionEnabled(): Boolean {
        val scale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        return scale == 0f
    }

    companion object {
        /**
         * Pure resolver tested by unit tests to determine the right Enter/Done button icon & behavior
         * from Android's [EditorInfo].
         */
        fun resolveEnterAction(info: EditorInfo?): EnterActionType {
            if (info == null) return EnterActionType.RETURN
            return resolveEnterActionFromOptions(info.imeOptions)
        }

        fun resolveEnterActionFromOptions(imeOptions: Int): EnterActionType {
            if ((imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
                return EnterActionType.RETURN
            }
            return when (imeOptions and EditorInfo.IME_MASK_ACTION) {
                EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
                EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
                EditorInfo.IME_ACTION_GO -> EnterActionType.GO
                EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
                EditorInfo.IME_ACTION_PREVIOUS -> EnterActionType.PREVIOUS
                EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
                else -> EnterActionType.RETURN
            }
        }
    }
}
