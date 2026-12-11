package com.example.ui.dashboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AutocorrectLevel
import com.example.core.model.AvroResult
import com.example.core.model.ClipboardSession
import com.example.core.model.EnterActionType
import com.example.core.model.HapticStrength
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType
import com.example.core.model.OneHandedMode
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteState
import com.example.core.model.SpacebarSwipeMode
import com.example.core.model.SuggestionCandidate
import com.example.data.db.ClipboardHistoryEntity
import com.example.ime.LumaKeyboardView
import com.example.ui.theme.MonoCodeFamily
import kotlin.math.roundToInt

@Composable
fun LanguagesSettingsScreen(
    settings: KeyboardSettings,
    onSelectLanguage: (KeyboardLanguage) -> Unit,
    onSpacebarModeChange: (SpacebarSwipeMode) -> Unit,
    onAutoCapChange: (Boolean) -> Unit,
    onIntelligentPunctChange: (Boolean) -> Unit,
    onAutocorrectChange: (Boolean) -> Unit,
    onAutocorrectLevelChange: (AutocorrectLevel) -> Unit,
    onSpellCheckSuggestionsChange: (Boolean) -> Unit,
    onShowSuggestionStripChange: (Boolean) -> Unit,
    onEmojiSuggestionsChange: (Boolean) -> Unit,
    onAutoSpaceAfterSuggestionChange: (Boolean) -> Unit,
    onNextWordChange: (Boolean) -> Unit,
    transliterateSentence: (String) -> String,
    transliterateWord: (String) -> AvroResult,
    modifier: Modifier = Modifier
) {
    var avroInput by remember { mutableStateOf("ami bangla bhalobashi, kemon acho? prithibi") }
    val avroOutput = remember(avroInput) { transliterateSentence(avroInput) }
    val lastWord = remember(avroInput) {
        avroInput.trim().split(Regex("\\s+")).lastOrNull().orEmpty()
    }
    val wordAlternatives = remember(lastWord) {
        if (lastWord.isNotEmpty()) transliterateWord(lastWord) else AvroResult("", emptyList())
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Languages & Bangla Avro", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Switch seamlessly between English QWERTY and Bangla Avro Phonetic via spacebar swipe or the globe key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Language Selector
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Active Keyboard Language", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KeyboardLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                Surface(
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("lang_card_${lang.code}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = lang.shortBadge,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Bangla Avro Phonetic Tester
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Bangla Avro Phonetic Tester", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ami" to "আমি",
                                "bangla" to "বাংলা",
                                "kemon acho" to "কেমন আছো",
                                "bhalobashi" to "ভালোবাসি",
                                "prithibi" to "পৃথিবী",
                                "shikkha" to "শিক্ষা",
                                "brriShTi" to "বৃষ্টি"
                            ).forEach { (roman, _) ->
                                FilterChip(
                                    selected = avroInput == roman,
                                    onClick = { avroInput = roman },
                                    label = { Text(roman, fontFamily = MonoCodeFamily, fontSize = 12.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = avroInput,
                            onValueChange = { avroInput = it },
                            label = { Text("Type Roman Avro Phonetic") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("avro_tester_input")
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Bangla Unicode Output",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = avroOutput,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.testTag("avro_tester_output")
                                )
                                if (wordAlternatives.alternatives.isNotEmpty()) {
                                    Text(
                                        text = "Alternatives for \"$lastWord\": ${wordAlternatives.alternatives.joinToString(" · ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Avro Tips: Use T/D/N/Sh for ট/ড/ণ/ষ, O for ও-কার (ো), rri for ঋ/ৃ, Z for য-ফলা (্য), w after consonant for ব-ফলা (্ব), ng for ং, and '.' for দাড়ি (।). Clean-room Kotlin engine inspired by the open OmicronLab Avro Phonetic specification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Spacebar Swipe & Advanced Text Correction / Predictions
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Text Correction & Predictions", style = MaterialTheme.typography.titleMedium)

                        Text(
                            text = "Spacebar Horizontal Swipe Gesture",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpacebarSwipeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.spacebarSwipeMode == mode,
                                    onClick = { onSpacebarModeChange(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "Show Suggestion Strip",
                            subtitle = "Display live word corrections, Avro alternatives, and predictions above the keys",
                            checked = settings.showSuggestionStrip,
                            onCheckedChange = onShowSuggestionStripChange
                        )

                        SettingSwitchRow(
                            title = "Auto-Correction",
                            subtitle = "Automatically replace misspelled English words and shorthands on space",
                            checked = settings.autocorrectEnabled && settings.autocorrectLevel != AutocorrectLevel.OFF,
                            onCheckedChange = { enabled ->
                                onAutocorrectChange(enabled)
                                if (enabled && settings.autocorrectLevel == AutocorrectLevel.OFF) {
                                    onAutocorrectLevelChange(AutocorrectLevel.MODERATE)
                                }
                            }
                        )

                        Text(
                            text = "Autocorrect Aggressiveness",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val activeLevel = if (!settings.autocorrectEnabled) {
                                AutocorrectLevel.OFF
                            } else {
                                settings.autocorrectLevel
                            }
                            AutocorrectLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = activeLevel == level,
                                    onClick = {
                                        onAutocorrectLevelChange(level)
                                        onAutocorrectChange(level != AutocorrectLevel.OFF)
                                    },
                                    label = { Text(level.label) },
                                    modifier = Modifier.testTag("autocorrect_level_${level.id}")
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "Spell-Check Suggestions",
                            subtitle = "Smart QWERTY typo detection, transposition fixes, and Bangla Avro variants",
                            checked = settings.spellCheckSuggestionsEnabled,
                            onCheckedChange = onSpellCheckSuggestionsChange
                        )
                        SettingSwitchRow(
                            title = "Next-Word & Phrase Predictions",
                            subtitle = "Context-aware bigram & trigram predictions in English and Bangla",
                            checked = settings.nextWordSuggestions,
                            onCheckedChange = onNextWordChange
                        )
                        SettingSwitchRow(
                            title = "Contextual Emoji Suggestions",
                            subtitle = "Offer matching emojis in the suggestion strip as you type",
                            checked = settings.emojiSuggestionsEnabled,
                            onCheckedChange = onEmojiSuggestionsChange
                        )
                        SettingSwitchRow(
                            title = "Auto-Space After Suggestion",
                            subtitle = "Automatically insert a space after tapping a predicted word",
                            checked = settings.autoSpaceAfterSuggestion,
                            onCheckedChange = onAutoSpaceAfterSuggestionChange
                        )
                        SettingSwitchRow(
                            title = "Auto-Capitalization",
                            subtitle = "Capitalize the first letter of each English sentence",
                            checked = settings.autoCapitalization,
                            onCheckedChange = onAutoCapChange
                        )
                        SettingSwitchRow(
                            title = "Intelligent Punctuation",
                            subtitle = "Double-tap space to insert '.' (English) or '।' (Bangla)",
                            checked = settings.intelligentPunctuation,
                            onCheckedChange = onIntelligentPunctChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsScreen(
    settings: KeyboardSettings,
    clipboardHistory: List<ClipboardHistoryEntity>,
    onThemeSelect: (KeyboardThemeType) -> Unit,
    onCustomColorsSelect: (bg: Long, key: Long, accent: Long, text: Long) -> Unit,
    onCustomBackgroundUriChange: (String?) -> Unit,
    onCustomOverlayOpacityChange: (Float) -> Unit,
    onHeightScaleChange: (Float) -> Unit,
    onFontSizeScaleChange: (Float) -> Unit,
    onKeyCornerRadiusChange: (Float) -> Unit,
    onShowKeyBordersChange: (Boolean) -> Unit,
    onShowSubKeyHintsChange: (Boolean) -> Unit,
    onOneHandedModeChange: (OneHandedMode) -> Unit,
    onBottomPaddingChange: (Float) -> Unit,
    onLongPressShortcutsChange: (Boolean) -> Unit,
    onLongPressDelayChange: (Int) -> Unit,
    onNumberRowChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onHapticStrengthChange: (HapticStrength) -> Unit,
    onTogglePreviewLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var previewShift by remember { mutableStateOf(ShiftState.OFF) }
    var previewPage by remember { mutableStateOf(KeyboardPage.LETTERS) }
    var previewPanel by remember { mutableStateOf(KeyboardPanel.KEYBOARD) }
    var previewStatus by remember { mutableStateOf<String?>(null) }
    var previewSessions by remember {
        mutableStateOf(
            listOf(
                ClipboardSession(
                    id = 1L,
                    label = "Session 1",
                    text = "Preview: আমি বাংলা ভালোবাসি ✨",
                    createdAt = 1L
                ),
                ClipboardSession(
                    id = 2L,
                    label = "Session 2",
                    text = "Hello from LumaTyper Smart Paste!",
                    createdAt = 2L
                )
            )
        )
    }
    var previewActiveSessionId by remember { mutableStateOf(1L) }

    // Zero-permission Android Photo Picker for custom keyboard artwork
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI still works for active session
            }
            onThemeSelect(KeyboardThemeType.CUSTOM)
            onCustomBackgroundUriChange(uri.toString())
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Themes & Personalization", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Museum-inspired canvases, flexible sizing, key geometry, and tactile customization.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Interactive Keyboard Preview!
            item {
                val activePreviewSession = previewSessions.firstOrNull { it.id == previewActiveSessionId }
                    ?: previewSessions.first()
                val previewClips = remember(clipboardHistory) {
                    if (clipboardHistory.isNotEmpty()) {
                        clipboardHistory
                    } else {
                        listOf(
                            ClipboardHistoryEntity(
                                id = 1L,
                                content = "আমি বাংলা ভালোবাসি 🇧🇩✨ — LumaTyper",
                                timestamp = System.currentTimeMillis() - 60_000L,
                                isPinned = true
                            ),
                            ClipboardHistoryEntity(
                                id = 2L,
                                content = "Meeting link ready for 4:30 PM today.",
                                timestamp = System.currentTimeMillis() - 180_000L,
                                isPinned = false
                            )
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LumaKeyboardView(
                        settings = settings,
                        shiftState = previewShift,
                        page = previewPage,
                        panel = previewPanel,
                        composingDisplay = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "bangla" else "",
                        suggestions = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                            listOf(
                                SuggestionCandidate("বাংলা", isPrimary = true),
                                SuggestionCandidate("বাঙলা"),
                                SuggestionCandidate("বাংলাদেশ")
                            )
                        } else {
                            listOf(
                                SuggestionCandidate("LumaTyper", isPrimary = true),
                                SuggestionCandidate("beautiful"),
                                SuggestionCandidate("keyboard")
                            )
                        },
                        headerStatusMessage = previewStatus,
                        isSensitiveField = false,
                        enterActionType = EnterActionType.RETURN,
                        clipboardSessions = previewSessions,
                        activeSessionId = activePreviewSession.id,
                        smartPasteDraft = activePreviewSession.text,
                        smartPasteState = SmartPasteState(),
                        smartPasteEtaMs = 3200L,
                        clipboardHistory = previewClips,
                        recentEmojis = listOf("❤️", "😊", "🇧🇩", "✨", "🔥", "👍"),
                        reducedMotion = false,
                        onCharacterKey = { previewStatus = null },
                        onLongPressCharacter = { previewStatus = "Symbol $it" },
                        onShortcutCut = { previewStatus = "Smart Cut (Hold X) ✂" },
                        onShortcutCopy = { previewStatus = "Smart Copy (Hold C) ⧉" },
                        onShortcutPaste = {
                            previewStatus = if (settings.smartPasteConfig.isInstantMode) {
                                "Instant Paste (Hold V)"
                            } else {
                                "Smart Paste (Hold V)"
                            }
                        },
                        onShortcutInstantPaste = { previewStatus = "Instant Paste (Hold B) ⚡" },
                        onBackspace = {},
                        onShiftTap = {
                            previewShift = if (previewShift == ShiftState.OFF) ShiftState.SINGLE else ShiftState.OFF
                        },
                        onShiftDoubleTap = { previewShift = ShiftState.CAPS_LOCK },
                        onSpaceTap = {},
                        onEnterTap = {},
                        onToggleLanguage = onTogglePreviewLanguage,
                        onMoveCursor = { _, _ -> },
                        onPageChange = { previewPage = it },
                        onPanelChange = { previewPanel = it },
                        onSuggestionTap = {},
                        onOpenSmartPaste = {
                            previewPanel = if (previewPanel == KeyboardPanel.SMART_PASTE) {
                                KeyboardPanel.KEYBOARD
                            } else {
                                KeyboardPanel.SMART_PASTE
                            }
                        },
                        onSelectSession = { previewActiveSessionId = it },
                        onCreateSessionFromClipboard = {
                            val nextId = (previewSessions.maxOfOrNull { it.id } ?: 0L) + 1L
                            previewSessions = previewSessions + ClipboardSession(
                                id = nextId,
                                label = "Session $nextId",
                                text = "New session clip #$nextId",
                                createdAt = nextId
                            )
                            previewActiveSessionId = nextId
                        },
                        onCloseSession = { id ->
                            if (previewSessions.size > 1) {
                                previewSessions = previewSessions.filterNot { it.id == id }
                                if (previewActiveSessionId == id) {
                                    previewActiveSessionId = previewSessions.first().id
                                }
                            }
                        },
                        onSmartPasteDraftChange = { newText ->
                            previewSessions = previewSessions.map {
                                if (it.id == previewActiveSessionId) it.copy(text = newText) else it
                            }
                        },
                        onRefreshClipboard = {},
                        onSmartPasteProfileChange = {},
                        onStartSmartPaste = {
                            previewPanel = KeyboardPanel.KEYBOARD
                            previewStatus = "Pasted ✓"
                        },
                        onInstantPaste = {
                            previewPanel = KeyboardPanel.KEYBOARD
                            previewStatus = "Pasted ✓"
                        },
                        onPauseSmartPaste = {},
                        onResumeSmartPaste = {},
                        onStopSmartPaste = {},
                        onRestartSmartPaste = {},
                        onQuickPasteText = { _, forceInstant ->
                            previewPanel = KeyboardPanel.KEYBOARD
                            previewStatus = if (forceInstant) "Instant Pasted ⚡" else "Pasted ✓"
                        },
                        onSelectHistoryItem = {},
                        onTogglePinHistory = {},
                        onDeleteHistoryItem = {},
                        onEmojiSelected = { previewStatus = "Inserted $it" },
                        onSelectAll = {},
                        onCut = { previewStatus = "Cut" },
                        onCopy = { previewStatus = "Copied" },
                        onPaste = { previewStatus = "Pasted" },
                        onVoiceInput = {},
                        onOpenSettings = {}
                    )
                }
            }

            // Theme Gallery
            item {
                Text("Select Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyboardThemeType.entries.forEach { theme ->
                        val selected = settings.themeType == theme
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onThemeSelect(theme) }
                                .testTag("theme_option_${theme.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ThemeSwatchDot(theme = theme, customAccent = settings.customAccentColor)
                                    Column {
                                        Text(theme.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            theme.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom Colors & Background Picker
            if (settings.themeType == KeyboardThemeType.CUSTOM) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Custom Palette & Backdrop", style = MaterialTheme.typography.titleMedium)

                            val curatedPalettes = listOf(
                                Triple("Prussian Gold", 0xFF1A2535L, 0xFF2A3B52L) to Pair(0xFFD4AF37L, 0xFFF7F1E5L),
                                Triple("Emerald Botanical", 0xFF132620L, 0xFF213C33L) to Pair(0xFF9AC99EL, 0xFFF2F7F4L),
                                Triple("Burgundy Velvet", 0xFF2A141CL, 0xFF42212DL) to Pair(0xFFE5A482L, 0xFFFCF3EFL),
                                Triple("Warm Sandstone", 0xFFEDE2CEL, 0xFFFFFBF2L) to Pair(0xFF9E4B3BL, 0xFF261E16L)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                curatedPalettes.forEach { (meta, accentAndText) ->
                                    val (name, bg, key) = meta
                                    val (accent, text) = accentAndText
                                    Surface(
                                        color = Color(bg),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.5.dp, Color(accent)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onCustomColorsSelect(bg, key, accent, text) }
                                    ) {
                                        Text(
                                            text = name,
                                            color = Color(text),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_custom_bg_button")
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Choose Photo Backdrop")
                                }
                                if (settings.customBackgroundUri != null) {
                                    OutlinedButton(onClick = { onCustomBackgroundUriChange(null) }) {
                                        Text("Remove")
                                    }
                                }
                            }

                            if (settings.customBackgroundUri != null) {
                                LabeledSlider(
                                    label = "Readability Scrim",
                                    valueLabel = "${(settings.customOverlayOpacity * 100).roundToInt()}%",
                                    value = settings.customOverlayOpacity,
                                    range = 0.15f..0.80f,
                                    onValueChange = onCustomOverlayOpacityChange
                                )
                            }
                        }
                    }
                }
            }

            // Layout, Sizing & Ergonomics
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Height, Layout & Key Geometry", style = MaterialTheme.typography.titleMedium)

                        // Quick Height Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Compact" to 0.80f,
                                "Standard" to 1.00f,
                                "Tall" to 1.15f,
                                "Extra Tall" to 1.30f
                            ).forEach { (label, preset) ->
                                val isClose = kotlin.math.abs(settings.keyboardHeightScale - preset) < 0.03f
                                FilterChip(
                                    selected = isClose,
                                    onClick = { onHeightScaleChange(preset) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("height_preset_${label.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        LabeledSlider(
                            label = "Keyboard Height",
                            valueLabel = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                            value = settings.keyboardHeightScale,
                            range = 0.75f..1.35f,
                            onValueChange = onHeightScaleChange
                        )
                        LabeledSlider(
                            label = "Key Letter Size",
                            valueLabel = "${(settings.keyFontSizeScale * 100).roundToInt()}%",
                            value = settings.keyFontSizeScale,
                            range = 0.85f..1.25f,
                            onValueChange = onFontSizeScaleChange
                        )
                        LabeledSlider(
                            label = "Key Corner Roundness",
                            valueLabel = "${settings.keyCornerRadiusDp.roundToInt()} dp",
                            value = settings.keyCornerRadiusDp,
                            range = 4f..16f,
                            onValueChange = onKeyCornerRadiusChange
                        )
                        LabeledSlider(
                            label = "Bottom Chin Padding",
                            valueLabel = "${settings.bottomPaddingDp.roundToInt()} dp",
                            value = settings.bottomPaddingDp,
                            range = 0f..24f,
                            onValueChange = onBottomPaddingChange
                        )

                        // One-Handed Ergonomic Mode
                        Text(
                            text = "One-Handed Layout",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OneHandedMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.oneHandedMode == mode,
                                    onClick = { onOneHandedModeChange(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("one_handed_${mode.id}")
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "Dedicated Number Row",
                            subtitle = "Show 1–0 (or ১–০) permanently above the letter keys",
                            checked = settings.showNumberRow,
                            onCheckedChange = onNumberRowChange
                        )
                        SettingSwitchRow(
                            title = "Key Borders & Elevation",
                            subtitle = "Subtle keycap borders for crisp visual separation",
                            checked = settings.showKeyBorders,
                            onCheckedChange = onShowKeyBordersChange
                        )
                        SettingSwitchRow(
                            title = "Show Sub-Key Hints",
                            subtitle = "Display tiny number, symbol, and ✂/⧉/📋 shortcut hints on keys",
                            checked = settings.showSubKeyHints,
                            onCheckedChange = onShowSubKeyHintsChange
                        )
                    }
                }
            }

            // Shortcuts, Animations & Tactile Feedback
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Shortcuts & Tactile Feedback", style = MaterialTheme.typography.titleMedium)

                        SettingSwitchRow(
                            title = "Long-Press X / C / V / B Shortcuts",
                            subtitle = "Hold X for Smart Cut, C for Smart Copy, V for Smart/Instant Paste, and B to Instant Paste ⚡ immediately",
                            checked = settings.longPressShortcutsEnabled,
                            onCheckedChange = onLongPressShortcutsChange
                        )

                        // Instant Symbol & Shortcut Long-Press Response Speed
                        LabeledSlider(
                            label = "Symbol & Shortcut Long-Press Delay",
                            valueLabel = "${settings.longPressDelayMs} ms",
                            value = settings.longPressDelayMs.toFloat(),
                            range = 140f..320f,
                            onValueChange = { onLongPressDelayChange(it.roundToInt()) }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Instant (150ms)" to 150,
                                "Fast (185ms)" to 185,
                                "Balanced (240ms)" to 240
                            ).forEach { (label, ms) ->
                                FilterChip(
                                    selected = kotlin.math.abs(settings.longPressDelayMs - ms) <= 10,
                                    onClick = { onLongPressDelayChange(ms) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("long_press_preset_$ms")
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "Lightweight Animations",
                            subtitle = "Smooth key scaling and language transitions (respects system reduced motion)",
                            checked = settings.animationsEnabled,
                            onCheckedChange = onAnimationsChange
                        )
                        SettingSwitchRow(
                            title = "Haptic Key Vibration",
                            subtitle = "Subtle tactile pulse on keypress",
                            checked = settings.hapticEnabled,
                            onCheckedChange = onHapticChange
                        )
                        if (settings.hapticEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HapticStrength.entries.forEach { strength ->
                                    FilterChip(
                                        selected = settings.hapticStrength == strength,
                                        onClick = { onHapticStrengthChange(strength) },
                                        label = { Text(strength.label) },
                                        modifier = Modifier.testTag("haptic_strength_${strength.id}")
                                    )
                                }
                            }
                        }
                        SettingSwitchRow(
                            title = "Keypress Sound",
                            subtitle = "Soft system click sound when typing",
                            checked = settings.soundEnabled,
                            onCheckedChange = onSoundChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchDot(theme: KeyboardThemeType, customAccent: Long) {
    val (bg, ring) = when (theme) {
        KeyboardThemeType.CLASSIC_ART -> Color(0xFF223346) to Color(0xFFD4AF37)
        KeyboardThemeType.RENAISSANCE_GOLD -> Color(0xFF3E1920) to Color(0xFFE6BE5C)
        KeyboardThemeType.INDIGO_WOODBLOCK -> Color(0xFF152742) to Color(0xFF83BCE8)
        KeyboardThemeType.MIDNIGHT -> Color(0xFF0E1522) to Color(0xFFDFB553)
        KeyboardThemeType.AMOLED_BLACK -> Color(0xFF000000) to Color(0xFFE8C15A)
        KeyboardThemeType.OBSIDIAN_TEAL -> Color(0xFF0B1F28) to Color(0xFF38D9C0)
        KeyboardThemeType.VELVET_ROSE -> Color(0xFF27131F) to Color(0xFFF0A6B8)
        KeyboardThemeType.NORDIC_FROST -> Color(0xFFECF2F8) to Color(0xFF235789)
        KeyboardThemeType.PARCHMENT -> Color(0xFFF3EBD8) to Color(0xFF8C3D2E)
        KeyboardThemeType.BOTANICAL_SAGE -> Color(0xFFE6EFE8) to Color(0xFF2F6A4F)
        KeyboardThemeType.MINIMAL -> Color(0xFFF4F5F7) to Color(0xFF1F354D)
        KeyboardThemeType.CUSTOM -> Color(0xFF28364A) to Color(customAccent)
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bg)
            .border(3.dp, ring, CircleShape)
    )
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
