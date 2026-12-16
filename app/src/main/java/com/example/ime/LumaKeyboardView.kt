package com.example.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.model.ClipboardSession
import com.example.core.model.EnterActionType
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.OneHandedMode
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SmartPasteStatus
import com.example.core.model.SpacebarSwipeMode
import com.example.core.model.SuggestionCandidate
import com.example.data.db.ClipboardHistoryEntity
import com.example.ui.theme.BodySansFamily
import com.example.ui.theme.KeyboardThemeManager
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.MonoCodeFamily
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Complete Jetpack Compose keyboard view shared by [LumaTyperImeService] and
 * the in-app Dashboard interactive preview.
 */
@Composable
fun LumaKeyboardView(
    settings: KeyboardSettings,
    shiftState: ShiftState,
    page: KeyboardPage,
    panel: KeyboardPanel,
    composingDisplay: String,
    suggestions: List<SuggestionCandidate>,
    headerStatusMessage: String?,
    isSensitiveField: Boolean,
    enterActionType: EnterActionType,
    clipboardSessions: List<ClipboardSession>,
    activeSessionId: Long,
    smartPasteDraft: String,
    smartPasteState: SmartPasteState,
    smartPasteEtaMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    recentEmojis: List<String>,
    reducedMotion: Boolean,
    onCharacterKey: (String) -> Unit,
    onLongPressCharacter: (String) -> Unit,
    onShortcutCut: () -> Unit,
    onShortcutCopy: () -> Unit,
    onShortcutPaste: () -> Unit,
    onShortcutInstantPaste: () -> Unit,
    onBackspace: () -> Unit,
    onShiftTap: () -> Unit,
    onShiftDoubleTap: () -> Unit,
    onSpaceTap: () -> Unit,
    onEnterTap: () -> Unit,
    onToggleLanguage: () -> Unit,
    onMoveCursor: (dx: Int, dy: Int) -> Unit,
    onPageChange: (KeyboardPage) -> Unit,
    onPanelChange: (KeyboardPanel) -> Unit,
    onSuggestionTap: (SuggestionCandidate) -> Unit,
    onOpenSmartPaste: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onCreateSessionFromClipboard: () -> Unit,
    onCloseSession: (Long) -> Unit,
    onSmartPasteDraftChange: (String) -> Unit,
    onRefreshClipboard: () -> Unit,
    onSmartPasteProfileChange: (SmartPasteProfile) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    onPauseSmartPaste: () -> Unit,
    onResumeSmartPaste: () -> Unit,
    onStopSmartPaste: () -> Unit,
    onRestartSmartPaste: () -> Unit,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onQuickPasteText: (text: String, forceInstant: Boolean) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onSelectAll: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onVoiceInput: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = remember(settings) { KeyboardThemeManager.resolve(settings) }
    val animate = settings.animationsEnabled && !reducedMotion
    var activeLongPressOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var toolsExpanded by remember { mutableStateOf(false) }

    val baseRowHeight = (46f * settings.keyboardHeightScale).dp
    val keyFontSp = (18f * settings.keyFontSizeScale).sp
    val keyCornerDp = settings.keyCornerRadiusDp.dp
    val showBorders = settings.showKeyBorders
    val showHints = settings.showSubKeyHints
    val longPressMs = settings.longPressDelayMs.toLong()

    val oneHandedModifier = when (settings.oneHandedMode) {
        OneHandedMode.OFF -> Modifier.fillMaxWidth()
        OneHandedMode.LEFT -> Modifier.fillMaxWidth(0.86f)
        OneHandedMode.RIGHT -> Modifier.fillMaxWidth(0.86f)
    }
    val oneHandedAlignment = when (settings.oneHandedMode) {
        OneHandedMode.RIGHT -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.backgroundGradient)
            .testTag("luma_keyboard_root")
    ) {
        KeyboardBackdropLayer(palette = palette)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = settings.bottomPaddingDp.dp),
            contentAlignment = oneHandedAlignment
        ) {
            Column(modifier = oneHandedModifier) {
                // Minimal Single-Row 44dp Header
                if (panel == KeyboardPanel.KEYBOARD) {
                    MinimalKeyboardHeader(
                        palette = palette,
                        language = settings.language,
                        composingDisplay = composingDisplay,
                        suggestions = if (settings.showSuggestionStrip) suggestions else emptyList(),
                        headerStatusMessage = headerStatusMessage,
                        isSensitiveField = isSensitiveField,
                        smartPasteState = smartPasteState,
                        toolsExpanded = toolsExpanded,
                        onToggleTools = { toolsExpanded = !toolsExpanded },
                        onSuggestionTap = onSuggestionTap,
                        onOpenSmartPaste = onOpenSmartPaste,
                        onPauseSmartPaste = onPauseSmartPaste,
                        onResumeSmartPaste = onResumeSmartPaste,
                        onStopSmartPaste = onStopSmartPaste,
                        onToggleLanguage = {
                            toolsExpanded = false
                            onToggleLanguage()
                        },
                        onOpenEditing = {
                            toolsExpanded = false
                            onPanelChange(KeyboardPanel.TEXT_EDITING)
                        },
                        onVoiceInput = onVoiceInput,
                        onOpenSettings = onOpenSettings
                    )
                }

                // Long-press secondary character picker strip
                AnimatedVisibility(visible = activeLongPressOptions.isNotEmpty() && panel == KeyboardPanel.KEYBOARD) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.toolbarSurface)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeLongPressOptions.forEach { alt ->
                            Surface(
                                color = palette.keySurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.accent),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onLongPressCharacter(alt)
                                        activeLongPressOptions = emptyList()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = alt,
                                        color = palette.keyText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Surface(
                            color = palette.specialKeySurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeLongPressOptions = emptyList() }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✕", color = palette.chipText, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Main Content Panel
                when (panel) {
                    KeyboardPanel.SMART_PASTE -> {
                        SmartPasteImePanel(
                            palette = palette,
                            isSensitiveField = isSensitiveField,
                            sessions = clipboardSessions,
                            activeSessionId = activeSessionId,
                            onSelectSession = onSelectSession,
                            onCreateSessionFromClipboard = onCreateSessionFromClipboard,
                            onCloseSession = onCloseSession,
                            draftText = smartPasteDraft,
                            onDraftTextChange = onSmartPasteDraftChange,
                            onRefreshClipboard = onRefreshClipboard,
                            smartPasteConfig = settings.smartPasteConfig,
                            onSelectProfile = onSmartPasteProfileChange,
                            smartPasteState = smartPasteState,
                            estimatedDurationMs = smartPasteEtaMs,
                            clipboardHistory = clipboardHistory,
                            historyEnabled = settings.clipboardHistoryEnabled,
                            onSelectHistoryItem = onSelectHistoryItem,
                            onQuickPasteText = onQuickPasteText,
                            onTogglePinHistory = onTogglePinHistory,
                            onDeleteHistoryItem = onDeleteHistoryItem,
                            onStartSmartPaste = onStartSmartPaste,
                            onInstantPaste = onInstantPaste,
                            onPause = onPauseSmartPaste,
                            onResume = onResumeSmartPaste,
                            onStop = onStopSmartPaste,
                            onRestart = onRestartSmartPaste,
                            onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                        )
                    }

                    KeyboardPanel.EMOJI -> {
                        EmojiPickerPanel(
                            palette = palette,
                            recentEmojis = recentEmojis,
                            onEmojiSelected = onEmojiSelected,
                            onBackspace = onBackspace,
                            onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                        )
                    }

                    KeyboardPanel.TEXT_EDITING -> {
                        TextEditingPanel(
                            palette = palette,
                            isSensitiveField = isSensitiveField,
                            onMoveCursor = onMoveCursor,
                            onSelectAll = onSelectAll,
                            onCut = onCut,
                            onCopy = onCopy,
                            onPaste = onPaste,
                            onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                        )
                    }

                    KeyboardPanel.KEYBOARD -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Optional dedicated Number Row
                            if (settings.showNumberRow && page == KeyboardPage.LETTERS) {
                                val numRow = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                                    KeyboardLayouts.banglaNumbersRow
                                } else {
                                    KeyboardLayouts.englishNumbersRow
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    numRow.forEach { spec ->
                                        LumaKeyCap(
                                            label = spec.primary,
                                            subHint = if (showHints) spec.hint else null,
                                            palette = palette,
                                            height = (35f * settings.keyboardHeightScale).dp,
                                            fontSizeSp = (14f * settings.keyFontSizeScale).sp,
                                            cornerRadius = keyCornerDp,
                                            showBorder = showBorders,
                                            animate = animate,
                                            longPressDelayMs = longPressMs,
                                            onTap = {
                                                activeLongPressOptions = emptyList()
                                                onCharacterKey(spec.primary)
                                            },
                                            onInstantLongPress = if (spec.longPressOptions.size == 1) {
                                                {
                                                    activeLongPressOptions = emptyList()
                                                    onLongPressCharacter(spec.longPressOptions.first())
                                                }
                                            } else null,
                                            onLongPressShowOptions = if (spec.longPressOptions.size > 1) {
                                                { activeLongPressOptions = spec.longPressOptions }
                                            } else null,
                                            onQuickLongPressCommit = if (spec.longPressOptions.size > 1) {
                                                {
                                                    activeLongPressOptions = emptyList()
                                                    onLongPressCharacter(spec.longPressOptions.first())
                                                }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            when (page) {
                                KeyboardPage.LETTERS -> {
                                    val rows = KeyboardLayouts.letterRows(settings.language)
                                    // Row 1 (10 keys)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        rows[0].forEach { spec ->
                                            val display = applyShiftLabel(spec.primary, shiftState)
                                            val hintText = when {
                                                !showHints -> null
                                                settings.language == KeyboardLanguage.BANGLA_AVRO && shiftState != ShiftState.OFF ->
                                                    spec.shiftedHint ?: spec.hint
                                                settings.showNumberRow && settings.language == KeyboardLanguage.ENGLISH -> null
                                                else -> spec.hint
                                            }
                                            val instantSingle = spec.longPressOptions.size == 1
                                            val multiOptions = spec.longPressOptions.size > 1
                                            LumaKeyCap(
                                                label = display,
                                                subHint = hintText,
                                                palette = palette,
                                                height = baseRowHeight,
                                                fontSizeSp = keyFontSp,
                                                cornerRadius = keyCornerDp,
                                                showBorder = showBorders,
                                                animate = animate,
                                                longPressDelayMs = longPressMs,
                                                onTap = {
                                                    activeLongPressOptions = emptyList()
                                                    onCharacterKey(display)
                                                },
                                                onInstantLongPress = if (instantSingle) {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                } else null,
                                                onLongPressShowOptions = if (multiOptions) {
                                                    { activeLongPressOptions = spec.longPressOptions }
                                                } else null,
                                                onQuickLongPressCommit = if (multiOptions) {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    // Row 2 (9 keys centered)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        rows[1].forEach { spec ->
                                            val display = applyShiftLabel(spec.primary, shiftState)
                                            val hintText = when {
                                                !showHints -> null
                                                settings.language == KeyboardLanguage.BANGLA_AVRO && shiftState != ShiftState.OFF ->
                                                    spec.shiftedHint ?: spec.hint
                                                else -> spec.hint
                                            }
                                            val instantSingle = spec.longPressOptions.size == 1
                                            val multiOptions = spec.longPressOptions.size > 1
                                            LumaKeyCap(
                                                label = display,
                                                subHint = hintText,
                                                palette = palette,
                                                height = baseRowHeight,
                                                fontSizeSp = keyFontSp,
                                                cornerRadius = keyCornerDp,
                                                showBorder = showBorders,
                                                animate = animate,
                                                longPressDelayMs = longPressMs,
                                                onTap = {
                                                    activeLongPressOptions = emptyList()
                                                    onCharacterKey(display)
                                                },
                                                onInstantLongPress = if (instantSingle) {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                } else null,
                                                onLongPressShowOptions = if (multiOptions) {
                                                    { activeLongPressOptions = spec.longPressOptions }
                                                } else null,
                                                onQuickLongPressCommit = if (multiOptions) {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    // Row 3 (Zero-Latency Shift + 7 keys with X/C/V/B shortcuts + Backspace)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ShiftKeyCap(
                                            shiftState = shiftState,
                                            palette = palette,
                                            height = baseRowHeight,
                                            cornerRadius = keyCornerDp,
                                            showBorder = showBorders,
                                            onTap = onShiftTap,
                                            onDoubleTap = onShiftDoubleTap,
                                            modifier = Modifier.weight(1.45f)
                                        )
                                        rows[2].forEach { spec ->
                                            val display = applyShiftLabel(spec.primary, shiftState)
                                            val useShortcut = settings.longPressShortcutsEnabled &&
                                                spec.shortcutAction != KeyShortcutAction.NONE
                                            val hintText = when {
                                                !showHints -> null
                                                settings.language == KeyboardLanguage.BANGLA_AVRO && shiftState != ShiftState.OFF ->
                                                    spec.shiftedHint ?: spec.hint
                                                useShortcut -> spec.shortcutHint
                                                else -> spec.hint
                                            }
                                            val shortcutHandler: (() -> Unit)? = when {
                                                useShortcut && spec.shortcutAction == KeyShortcutAction.CUT -> {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onShortcutCut()
                                                    }
                                                }
                                                useShortcut && spec.shortcutAction == KeyShortcutAction.COPY -> {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onShortcutCopy()
                                                    }
                                                }
                                                useShortcut && spec.shortcutAction == KeyShortcutAction.PASTE -> {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onShortcutPaste()
                                                    }
                                                }
                                                useShortcut && spec.shortcutAction == KeyShortcutAction.INSTANT_PASTE -> {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onShortcutInstantPaste()
                                                    }
                                                }
                                                spec.longPressOptions.size == 1 -> {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                }
                                                else -> null
                                            }
                                            val multiOptions = !useShortcut && spec.longPressOptions.size > 1
                                            LumaKeyCap(
                                                label = display,
                                                subHint = hintText,
                                                palette = palette,
                                                height = baseRowHeight,
                                                fontSizeSp = keyFontSp,
                                                cornerRadius = keyCornerDp,
                                                showBorder = showBorders,
                                                animate = animate,
                                                longPressDelayMs = longPressMs,
                                                onTap = {
                                                    activeLongPressOptions = emptyList()
                                                    onCharacterKey(display)
                                                },
                                                onInstantLongPress = shortcutHandler,
                                                onLongPressShowOptions = if (multiOptions) {
                                                    { activeLongPressOptions = spec.longPressOptions }
                                                } else null,
                                                onQuickLongPressCommit = if (multiOptions) {
                                                    {
                                                        activeLongPressOptions = emptyList()
                                                        onLongPressCharacter(spec.longPressOptions.first())
                                                    }
                                                } else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("key_${spec.primary}")
                                            )
                                        }
                                        RepeatableBackspaceKey(
                                            palette = palette,
                                            height = baseRowHeight,
                                            cornerRadius = keyCornerDp,
                                            showBorder = showBorders,
                                            onBackspace = onBackspace,
                                            modifier = Modifier.weight(1.45f)
                                        )
                                    }
                                }

                                KeyboardPage.SYMBOLS_1, KeyboardPage.SYMBOLS_2 -> {
                                    val symRows = if (page == KeyboardPage.SYMBOLS_1) {
                                        KeyboardLayouts.symbolsPage1(settings.language)
                                    } else {
                                        KeyboardLayouts.symbolsPage2
                                    }
                                    symRows.forEachIndexed { rowIndex, row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (rowIndex == 2) {
                                                SpecialLabelKey(
                                                    label = if (page == KeyboardPage.SYMBOLS_1) "=\\<" else "123",
                                                    palette = palette,
                                                    height = baseRowHeight,
                                                    cornerRadius = keyCornerDp,
                                                    showBorder = showBorders,
                                                    onTap = {
                                                        onPageChange(
                                                            if (page == KeyboardPage.SYMBOLS_1) KeyboardPage.SYMBOLS_2 else KeyboardPage.SYMBOLS_1
                                                        )
                                                    },
                                                    modifier = Modifier.weight(1.4f)
                                                )
                                            }
                                            row.forEach { spec ->
                                                val multi = spec.longPressOptions.size > 1
                                                LumaKeyCap(
                                                    label = spec.primary,
                                                    subHint = null,
                                                    palette = palette,
                                                    height = baseRowHeight,
                                                    fontSizeSp = (16f * settings.keyFontSizeScale).sp,
                                                    cornerRadius = keyCornerDp,
                                                    showBorder = showBorders,
                                                    animate = animate,
                                                    longPressDelayMs = longPressMs,
                                                    onTap = {
                                                        activeLongPressOptions = emptyList()
                                                        onCharacterKey(spec.primary)
                                                    },
                                                    onInstantLongPress = if (spec.longPressOptions.size == 1) {
                                                        {
                                                            activeLongPressOptions = emptyList()
                                                            onLongPressCharacter(spec.longPressOptions.first())
                                                        }
                                                    } else null,
                                                    onLongPressShowOptions = if (multi) {
                                                        { activeLongPressOptions = spec.longPressOptions }
                                                    } else null,
                                                    onQuickLongPressCommit = if (multi) {
                                                        {
                                                            activeLongPressOptions = emptyList()
                                                            onLongPressCharacter(spec.longPressOptions.first())
                                                        }
                                                    } else null,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (rowIndex == 2) {
                                                RepeatableBackspaceKey(
                                                    palette = palette,
                                                    height = baseRowHeight,
                                                    cornerRadius = keyCornerDp,
                                                    showBorder = showBorders,
                                                    onBackspace = onBackspace,
                                                    modifier = Modifier.weight(1.4f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Bottom Row: ?123 | Dedicated Comma (,) | Dedicated Emoji | Spacebar | Period/Dari | Smart Enter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SpecialLabelKey(
                                    label = if (page == KeyboardPage.LETTERS) {
                                        if (settings.language == KeyboardLanguage.BANGLA_AVRO) "১২৩" else "?123"
                                    } else {
                                        if (settings.language == KeyboardLanguage.BANGLA_AVRO) "অভ্র" else "ABC"
                                    },
                                    palette = palette,
                                    height = baseRowHeight,
                                    cornerRadius = keyCornerDp,
                                    showBorder = showBorders,
                                    onTap = {
                                        onPageChange(
                                            if (page == KeyboardPage.LETTERS) KeyboardPage.SYMBOLS_1 else KeyboardPage.LETTERS
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("symbols_toggle_key")
                                )

                                // Dedicated Comma (,) Button with instant ';' long-press
                                LumaKeyCap(
                                    label = ",",
                                    subHint = if (showHints) ";" else null,
                                    palette = palette,
                                    height = baseRowHeight,
                                    fontSizeSp = (18f * settings.keyFontSizeScale).sp,
                                    cornerRadius = keyCornerDp,
                                    showBorder = showBorders,
                                    animate = animate,
                                    longPressDelayMs = longPressMs,
                                    onTap = {
                                        activeLongPressOptions = emptyList()
                                        onCharacterKey(",")
                                    },
                                    onInstantLongPress = null,
                                    onLongPressShowOptions = {
                                        activeLongPressOptions = KeyboardLayouts.commaLongPressOptions
                                    },
                                    onQuickLongPressCommit = {
                                        activeLongPressOptions = emptyList()
                                        onLongPressCharacter(";")
                                    },
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("comma_key")
                                )

                                // Dedicated 1-tap Emoji key (replaces globe key; language switches via spacebar swipe/hold or tools)
                                SpecialIconKey(
                                    icon = Icons.Default.EmojiEmotions,
                                    contentDescription = "Emoji picker",
                                    palette = palette,
                                    height = baseRowHeight,
                                    cornerRadius = keyCornerDp,
                                    showBorder = showBorders,
                                    onTap = {
                                        activeLongPressOptions = emptyList()
                                        toolsExpanded = false
                                        onPanelChange(KeyboardPanel.EMOJI)
                                    },
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("emoji_key")
                                )

                                SpacebarKey(
                                    language = settings.language,
                                    swipeMode = settings.spacebarSwipeMode,
                                    palette = palette,
                                    height = baseRowHeight,
                                    cornerRadius = keyCornerDp,
                                    showBorder = showBorders,
                                    animate = animate,
                                    onTap = onSpaceTap,
                                    onSwipeLanguage = onToggleLanguage,
                                    onMoveCursorX = { dx -> onMoveCursor(dx, 0) },
                                    modifier = Modifier
                                        .weight(3.85f)
                                        .testTag("spacebar_key")
                                )

                                val periodLabel = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "।" else "."
                                LumaKeyCap(
                                    label = periodLabel,
                                    subHint = if (showHints) "?" else null,
                                    palette = palette,
                                    height = baseRowHeight,
                                    fontSizeSp = (18f * settings.keyFontSizeScale).sp,
                                    cornerRadius = keyCornerDp,
                                    showBorder = showBorders,
                                    animate = animate,
                                    longPressDelayMs = longPressMs,
                                    onTap = {
                                        activeLongPressOptions = emptyList()
                                        onCharacterKey(periodLabel)
                                    },
                                    onInstantLongPress = null,
                                    onLongPressShowOptions = {
                                        activeLongPressOptions = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                                            KeyboardLayouts.punctuationLongPressBangla
                                        } else {
                                            KeyboardLayouts.punctuationLongPressEnglish
                                        }
                                    },
                                    onQuickLongPressCommit = {
                                        activeLongPressOptions = emptyList()
                                        onLongPressCharacter("?")
                                    },
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("period_key")
                                )

                                EnterActionKey(
                                    actionType = enterActionType,
                                    palette = palette,
                                    height = baseRowHeight,
                                    cornerRadius = keyCornerDp,
                                    showEmojiHint = showHints,
                                    animate = animate,
                                    longPressDelayMs = longPressMs,
                                    onTap = onEnterTap,
                                    onLongPressEmoji = {
                                        activeLongPressOptions = emptyList()
                                        toolsExpanded = false
                                        onPanelChange(KeyboardPanel.EMOJI)
                                    },
                                    modifier = Modifier
                                        .weight(1.50f)
                                        .testTag("enter_action_key")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.KeyboardBackdropLayer(palette: KeyboardThemePalette) {
    Box(modifier = Modifier.matchParentSize()) {
        if (palette.customBackgroundUri != null) {
            AsyncImage(
                model = palette.customBackgroundUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropScrim)
            )
        } else if (palette.backgroundDrawableRes != null) {
            Image(
                painter = painterResource(id = palette.backgroundDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropScrim)
            )
        }
    }
}

/**
 * Single minimal 44dp keyboard header combining Smart Paste trigger, live suggestions,
 * inline Smart Paste progress bar, and collapsible utility icons.
 */
@Composable
private fun MinimalKeyboardHeader(
    palette: KeyboardThemePalette,
    language: KeyboardLanguage,
    composingDisplay: String,
    suggestions: List<SuggestionCandidate>,
    headerStatusMessage: String?,
    isSensitiveField: Boolean,
    smartPasteState: SmartPasteState,
    toolsExpanded: Boolean,
    onToggleTools: () -> Unit,
    onSuggestionTap: (SuggestionCandidate) -> Unit,
    onOpenSmartPaste: () -> Unit,
    onPauseSmartPaste: () -> Unit,
    onResumeSmartPaste: () -> Unit,
    onStopSmartPaste: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenEditing: () -> Unit,
    onVoiceInput: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(palette.toolbarSurface)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Left: Smart Paste minimal icon button
        IconButton(
            onClick = onOpenSmartPaste,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (smartPasteState.isActive) palette.accentSoft else Color.Transparent)
                .testTag("toolbar_smart_paste_button")
        ) {
            Icon(
                imageVector = Icons.Default.ContentPasteGo,
                contentDescription = "Smart Paste",
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }

        // Center: Inline Smart Paste progress | Expanded Tools | Status Pill | Live Suggestions
        when {
            smartPasteState.isActive -> {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (smartPasteState.physicalKeyboardMode) {
                                    Icon(
                                        imageVector = Icons.Default.Keyboard,
                                        contentDescription = "Physical keyboard mode",
                                        tint = palette.accent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        smartPasteState.status == SmartPasteStatus.PAUSED -> "Paused"
                                        smartPasteState.targetAppName.isNotBlank() ->
                                            "Smart Pasting → ${smartPasteState.targetAppName}"
                                        else -> "Smart Pasting"
                                    },
                                    color = palette.chipText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${smartPasteState.charsDone}/${smartPasteState.totalChars}",
                                color = palette.accent,
                                fontFamily = MonoCodeFamily,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { smartPasteState.progress },
                            color = palette.accent,
                            trackColor = palette.keyBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                    IconButton(
                        onClick = {
                            if (smartPasteState.status == SmartPasteStatus.PAUSED) {
                                onResumeSmartPaste()
                            } else {
                                onPauseSmartPaste()
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (smartPasteState.status == SmartPasteStatus.PAUSED) {
                                Icons.Default.PlayArrow
                            } else {
                                Icons.Default.Pause
                            },
                            contentDescription = "Pause or Resume Smart Paste",
                            tint = palette.chipText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onStopSmartPaste,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop Smart Paste",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            toolsExpanded -> {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("toolbar_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Switch language",
                            tint = palette.chipText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenEditing,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("toolbar_editing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Cursor and text editing",
                            tint = palette.chipText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onVoiceInput,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("toolbar_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice typing",
                            tint = palette.chipText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("toolbar_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "LumaTyper settings",
                            tint = palette.chipText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            !headerStatusMessage.isNullOrBlank() -> {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = palette.accentSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = headerStatusMessage,
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            isSensitiveField -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Private field",
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Private mode",
                        color = palette.chipText.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                }
            }

            else -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (language == KeyboardLanguage.BANGLA_AVRO && composingDisplay.isNotEmpty()) {
                        Surface(
                            color = palette.accentSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = composingDisplay,
                                color = palette.accent,
                                fontFamily = MonoCodeFamily,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    suggestions.forEach { candidate ->
                        Surface(
                            color = if (candidate.isPrimary) palette.accentSoft else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onSuggestionTap(candidate) }
                                .testTag("suggestion_chip_${candidate.text}")
                        ) {
                            Text(
                                text = candidate.text,
                                color = if (candidate.isPrimary) palette.accent else palette.chipText,
                                fontWeight = if (candidate.isPrimary) FontWeight.Bold else FontWeight.Medium,
                                fontSize = if (candidate.isEmoji) 16.sp else 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right: Minimal More Tools toggle (Emoji now has a dedicated key on the bottom row)
        if (!smartPasteState.isActive) {
            IconButton(
                onClick = onToggleTools,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("toolbar_more_button")
            ) {
                Icon(
                    imageVector = if (toolsExpanded) Icons.Default.Close else Icons.Default.MoreHoriz,
                    contentDescription = if (toolsExpanded) "Close tools" else "More keyboard tools",
                    tint = palette.chipText.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Low-latency keycap with instant symbol & shortcut long-press (~185ms default vs Android's 450ms).
 * - Single-action keys (shortcuts X/C/V/B or single symbol hints like 1, $, %, &) trigger immediately
 *   at [longPressDelayMs] without requiring a second tap.
 * - Multi-variant keys (e.g. a -> @/á/à) open the variant bar at [longPressDelayMs]; releasing quickly
 *   auto-commits the primary hint symbol immediately, while holding slightly longer keeps variants open.
 */
@Composable
private fun LumaKeyCap(
    label: String,
    subHint: String?,
    palette: KeyboardThemePalette,
    height: Dp,
    fontSizeSp: TextUnit,
    cornerRadius: Dp,
    showBorder: Boolean,
    animate: Boolean,
    longPressDelayMs: Long,
    onTap: () -> Unit,
    onInstantLongPress: (() -> Unit)?,
    onLongPressShowOptions: (() -> Unit)?,
    onQuickLongPressCommit: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnInstantLongPress by rememberUpdatedState(onInstantLongPress)
    val latestOnLongPressShowOptions by rememberUpdatedState(onLongPressShowOptions)
    val latestOnQuickLongPressCommit by rememberUpdatedState(onQuickLongPressCommit)
    val latestDelayMs by rememberUpdatedState(longPressDelayMs)

    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .shadow(elevation = if (pressed || !showBorder) 0.dp else 1.5.dp, shape = shape)
            .clip(shape)
            .background(if (pressed) palette.keyPressedSurface else palette.keySurface)
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(listOf(palette.keyHighlight, palette.keyBorder)),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        val downTime = System.currentTimeMillis()
                        var longPressTriggered = false
                        var instantFired = false

                        val hasLongPress = latestOnInstantLongPress != null || latestOnLongPressShowOptions != null
                        val timerJob = if (hasLongPress) {
                            launch {
                                delay(latestDelayMs)
                                longPressTriggered = true
                                val instantAction = latestOnInstantLongPress
                                if (instantAction != null) {
                                    instantFired = true
                                    instantAction()
                                } else {
                                    latestOnLongPressShowOptions?.invoke()
                                }
                            }
                        } else null

                        val up = waitForUpOrCancellation()
                        timerJob?.cancel()
                        pressed = false

                        if (up != null) {
                            if (!longPressTriggered) {
                                latestOnTap()
                            } else if (!instantFired) {
                                val heldMs = System.currentTimeMillis() - downTime
                                // Quick hold-release commits the primary hint symbol immediately!
                                // Longer hold keeps the alternate accent bar open for selection.
                                if (heldMs <= latestDelayMs + 340L) {
                                    latestOnQuickLongPressCommit?.invoke()
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (subHint != null) {
            Text(
                text = subHint,
                color = palette.keySubText,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            color = palette.keyText,
            fontFamily = BodySansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSizeSp,
            maxLines = 1
        )
    }
}

/**
 * Zero-latency Shift key: fires immediately on touch DOWN (0ms wait — no 300ms double-tap pause!).
 * A second rapid press within 320ms (or holding Shift for 260ms) smoothly engages Caps Lock.
 */
@Composable
private fun ShiftKeyCap(
    shiftState: ShiftState,
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showBorder: Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    var lastDownMs by remember { mutableLongStateOf(0L) }
    val latestShiftState by rememberUpdatedState(shiftState)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)

    val active = shiftState != ShiftState.OFF
    val bg = when {
        active -> palette.actionKeySurface
        pressed -> palette.keyPressedSurface
        else -> palette.specialKeySurface
    }
    val fg = if (active) palette.actionKeyContent else palette.chipText
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        val now = System.currentTimeMillis()
                        val isRapidSecondTap = (now - lastDownMs) <= 320L && latestShiftState == ShiftState.SINGLE
                        lastDownMs = now

                        if (isRapidSecondTap) {
                            latestOnDoubleTap()
                        } else {
                            latestOnTap()
                        }

                        // Holding Shift for 260ms also locks Caps Lock cleanly
                        val capsJob = launch {
                            delay(260L)
                            if (latestShiftState != ShiftState.CAPS_LOCK) {
                                latestOnDoubleTap()
                            }
                        }

                        waitForUpOrCancellation()
                        capsJob.cancel()
                        pressed = false
                    }
                }
            }
            .testTag("shift_key"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                Icons.Default.KeyboardCapslock
            } else {
                Icons.Outlined.KeyboardArrowUp
            },
            contentDescription = when (shiftState) {
                ShiftState.OFF -> "Shift off"
                ShiftState.SINGLE -> "Shift active"
                ShiftState.CAPS_LOCK -> "Caps Lock active"
            },
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RepeatableBackspaceKey(
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showBorder: Boolean,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isHolding by remember { mutableStateOf(false) }
    val latestOnBackspace by rememberUpdatedState(onBackspace)
    val shape = RoundedCornerShape(cornerRadius)

    LaunchedEffect(isHolding) {
        if (isHolding) {
            delay(380L)
            while (isHolding) {
                latestOnBackspace()
                delay(55L)
            }
        }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (isHolding) palette.keyPressedSurface else palette.specialKeySurface)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        latestOnBackspace()
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            }
            .testTag("backspace_key"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace",
            tint = palette.chipText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpacebarKey(
    language: KeyboardLanguage,
    swipeMode: SpacebarSwipeMode,
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showBorder: Boolean,
    animate: Boolean,
    onTap: () -> Unit,
    onSwipeLanguage: () -> Unit,
    onMoveCursorX: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var switchedInGesture by remember { mutableStateOf(false) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnSwipeLanguage by rememberUpdatedState(onSwipeLanguage)
    val latestOnMoveCursorX by rememberUpdatedState(onMoveCursorX)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .shadow(if (showBorder) 1.5.dp else 0.dp, shape)
            .clip(shape)
            .background(palette.keySurface)
            .then(
                if (showBorder) {
                    Modifier.border(
                        0.75.dp,
                        Brush.verticalGradient(listOf(palette.keyHighlight, palette.keyBorder)),
                        shape
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(swipeMode) {
                detectTapGestures(
                    onTap = { latestOnTap() },
                    onLongPress = { latestOnSwipeLanguage() }
                )
            }
            .pointerInput(swipeMode) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        switchedInGesture = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += dragAmount
                        if (swipeMode == SpacebarSwipeMode.SWITCH_LANGUAGE) {
                            if (!switchedInGesture && kotlin.math.abs(accumulatedDrag) > 56f) {
                                switchedInGesture = true
                                latestOnSwipeLanguage()
                            }
                        } else {
                            val step = 28f
                            while (accumulatedDrag >= step) {
                                latestOnMoveCursorX(1)
                                accumulatedDrag -= step
                            }
                            while (accumulatedDrag <= -step) {
                                latestOnMoveCursorX(-1)
                                accumulatedDrag += step
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = language,
            transitionSpec = {
                if (animate) {
                    (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut())
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            label = "spacebar_lang_indicator"
        ) { lang ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "‹",
                    color = palette.keySubText.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = lang.spacebarLabel,
                    color = palette.keySubText,
                    fontFamily = BodySansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "›",
                    color = palette.keySubText.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun SpecialLabelKey(
    label: String,
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showBorder: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(palette.specialKeySurface)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.chipText,
            fontFamily = BodySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun SpecialIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showBorder: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(palette.specialKeySurface)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.chipText,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun EnterActionKey(
    actionType: EnterActionType,
    palette: KeyboardThemePalette,
    height: Dp,
    cornerRadius: Dp,
    showEmojiHint: Boolean,
    animate: Boolean,
    longPressDelayMs: Long,
    onTap: () -> Unit,
    onLongPressEmoji: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnLongPressEmoji by rememberUpdatedState(onLongPressEmoji)
    val latestDelayMs by rememberUpdatedState(longPressDelayMs)

    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "enter_key_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val icon = when (actionType) {
        EnterActionType.RETURN -> Icons.AutoMirrored.Filled.KeyboardReturn
        EnterActionType.DONE -> Icons.Default.Check
        EnterActionType.SEARCH -> Icons.Default.Search
        EnterActionType.SEND -> Icons.AutoMirrored.Filled.Send
        EnterActionType.GO, EnterActionType.NEXT -> Icons.AutoMirrored.Filled.ArrowForward
        EnterActionType.PREVIOUS -> Icons.AutoMirrored.Filled.KeyboardReturn
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .shadow(if (pressed) 0.dp else 1.5.dp, shape)
            .clip(shape)
            .background(
                if (pressed) palette.actionKeySurface.copy(alpha = 0.84f) else palette.actionKeySurface
            )
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        var longPressTriggered = false

                        val timerJob = launch {
                            delay(latestDelayMs)
                            longPressTriggered = true
                            latestOnLongPressEmoji()
                        }

                        val up = waitForUpOrCancellation()
                        timerJob.cancel()
                        pressed = false

                        if (up != null && !longPressTriggered) {
                            latestOnTap()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (showEmojiHint) {
            Icon(
                imageVector = Icons.Default.EmojiEmotions,
                contentDescription = null,
                tint = palette.actionKeyContent.copy(alpha = 0.58f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 4.dp)
                    .size(10.dp)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = "${actionType.label.ifEmpty { "Enter" }} (hold for emoji)",
            tint = palette.actionKeyContent,
            modifier = Modifier.size(21.dp)
        )
    }
}

private fun applyShiftLabel(raw: String, shiftState: ShiftState): String {
    return if (shiftState == ShiftState.OFF) raw else raw.uppercase()
}
