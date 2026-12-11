package com.example.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ClipboardSession
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SmartPasteStatus
import com.example.data.db.ClipboardHistoryEntity
import com.example.engine.smartpaste.GraphemeSegmenter
import com.example.ui.theme.BodySansFamily
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.MonoCodeFamily
import java.util.Locale

private enum class ClipboardWorkspaceTab(val label: String) {
    CLIPBOARD("Clipboard"),
    SMART_PASTE("Smart Paste")
}

/**
 * Clean, decorative, well-organized Clipboard & Smart Paste workspace:
 * - Clipboard tab: Organized Pinned & Recent clip gallery with 1-tap Paste, Smart Paste, Pin, and Delete.
 * - Smart Paste tab: Multi-session composer, speed profile picker, and live target-app progress.
 * Automatically closes back to keyboard upon paste completion (no extra "Done" step).
 */
@Composable
fun SmartPasteImePanel(
    palette: KeyboardThemePalette,
    isSensitiveField: Boolean,
    sessions: List<ClipboardSession>,
    activeSessionId: Long,
    onSelectSession: (Long) -> Unit,
    onCreateSessionFromClipboard: () -> Unit,
    onCloseSession: (Long) -> Unit,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    onRefreshClipboard: () -> Unit,
    smartPasteConfig: SmartPasteConfig,
    onSelectProfile: (SmartPasteProfile) -> Unit,
    smartPasteState: SmartPasteState,
    estimatedDurationMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    historyEnabled: Boolean,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onQuickPasteText: (text: String, forceInstant: Boolean) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(ClipboardWorkspaceTab.CLIPBOARD) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(294.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("smart_paste_ime_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Segmented Header Bar: Back | [Clipboard | Smart Paste] | Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("smart_paste_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to keyboard",
                    tint = palette.chipText,
                    modifier = Modifier.size(19.dp)
                )
            }

            if (!isSensitiveField && !smartPasteState.isActive) {
                Surface(
                    color = palette.chipSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, palette.keyBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ClipboardWorkspaceTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) palette.actionKeySurface else Color.Transparent)
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 6.dp)
                                    .testTag("workspace_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tab == ClipboardWorkspaceTab.CLIPBOARD) {
                                            Icons.Default.ContentPaste
                                        } else {
                                            Icons.Default.ContentPasteGo
                                        },
                                        contentDescription = null,
                                        tint = if (selected) palette.actionKeyContent else palette.chipText.copy(alpha = 0.75f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        color = if (selected) palette.actionKeyContent else palette.chipText,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onRefreshClipboard,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.chipSurface)
                        .testTag("refresh_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh system clipboard",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Text(
                    text = if (isSensitiveField) {
                        "Private Field"
                    } else if (smartPasteState.targetAppName.isNotBlank()) {
                        "Smart Pasting → ${smartPasteState.targetAppName}"
                    } else {
                        "Smart Pasting…"
                    },
                    color = palette.chipText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isSensitiveField) {
            Surface(
                color = palette.chipSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Privacy shield",
                        tint = palette.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Clipboard & Smart Paste are paused in password fields for your privacy.",
                        color = palette.chipText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            return
        }

        AnimatedContent(
            targetState = Pair(smartPasteState.isActive, activeTab),
            label = "clipboard_workspace_content",
            modifier = Modifier.weight(1f)
        ) { (isActive, tab) ->
            when {
                isActive -> {
                    SmartPasteActiveProgressView(
                        palette = palette,
                        state = smartPasteState,
                        onPause = onPause,
                        onResume = onResume,
                        onStop = onStop,
                        onRestart = onRestart
                    )
                }

                tab == ClipboardWorkspaceTab.CLIPBOARD -> {
                    ClipboardGalleryView(
                        palette = palette,
                        latestClipboardText = draftText,
                        clipboardHistory = clipboardHistory,
                        historyEnabled = historyEnabled,
                        isInstantMode = smartPasteConfig.isInstantMode,
                        onQuickPaste = onQuickPasteText,
                        onOpenInSmartPaste = { entry ->
                            onSelectHistoryItem(entry)
                            activeTab = ClipboardWorkspaceTab.SMART_PASTE
                        },
                        onTogglePin = onTogglePinHistory,
                        onDelete = onDeleteHistoryItem,
                        onSwitchToSmartPaste = { activeTab = ClipboardWorkspaceTab.SMART_PASTE }
                    )
                }

                else -> {
                    SmartPasteComposerView(
                        palette = palette,
                        sessions = sessions,
                        activeSessionId = activeSessionId,
                        onSelectSession = onSelectSession,
                        onCreateSessionFromClipboard = onCreateSessionFromClipboard,
                        onCloseSession = onCloseSession,
                        draftText = draftText,
                        onDraftTextChange = onDraftTextChange,
                        config = smartPasteConfig,
                        estimatedDurationMs = estimatedDurationMs,
                        onSelectProfile = onSelectProfile,
                        onStartSmartPaste = onStartSmartPaste,
                        onInstantPaste = onInstantPaste,
                        errorMessage = smartPasteState.errorMessage
                    )
                }
            }
        }
    }
}

/**
 * Clean, decorative, well-organized Clipboard Gallery:
 * - Current Clipboard Hero Card
 * - Organized Pinned & Recent Clip Cards with 1-tap Instant Paste, Smart Paste, Pin, and Delete
 */
@Composable
private fun ClipboardGalleryView(
    palette: KeyboardThemePalette,
    latestClipboardText: String,
    clipboardHistory: List<ClipboardHistoryEntity>,
    historyEnabled: Boolean,
    isInstantMode: Boolean,
    onQuickPaste: (text: String, forceInstant: Boolean) -> Unit,
    onOpenInSmartPaste: (ClipboardHistoryEntity) -> Unit,
    onTogglePin: (ClipboardHistoryEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onSwitchToSmartPaste: () -> Unit
) {
    val pinned = remember(clipboardHistory) { clipboardHistory.filter { it.isPinned } }
    val recent = remember(clipboardHistory) { clipboardHistory.filterNot { it.isPinned } }

    if (latestClipboardText.isBlank() && clipboardHistory.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = palette.chipSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Your Clipboard is Clear",
                        color = palette.chipText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Copy text in any app or hold C on the keyboard to save clips here.",
                        color = palette.chipText.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clipboard_gallery_list"),
        contentPadding = PaddingValues(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Featured Latest Clipboard Card
        if (latestClipboardText.isNotBlank()) {
            item(key = "latest_hero") {
                Surface(
                    color = palette.chipSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onQuickPaste(latestClipboardText, isInstantMode) }
                        .testTag("clipboard_latest_card")
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.accentSoft.copy(alpha = 0.45f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = palette.actionKeySurface,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "LATEST",
                                        color = palette.actionKeyContent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${latestClipboardText.length} chars · ${GraphemeSegmenter.countWords(latestClipboardText)} words",
                                    color = palette.chipText.copy(alpha = 0.65f),
                                    fontFamily = MonoCodeFamily,
                                    fontSize = 10.sp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = palette.actionKeySurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onQuickPaste(latestClipboardText, true) }
                                        .testTag("clipboard_latest_instant_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FlashOn,
                                            contentDescription = "Instant paste",
                                            tint = palette.actionKeyContent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Paste",
                                            color = palette.actionKeyContent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    color = palette.specialKeySurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onSwitchToSmartPaste)
                                        .testTag("clipboard_latest_smart_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Smart paste options",
                                            tint = palette.accent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Smart",
                                            color = palette.accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = latestClipboardText.trim(),
                            color = palette.chipText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (historyEnabled && pinned.isNotEmpty()) {
            item(key = "section_pinned") {
                ClipboardSectionLabel(
                    title = "PINNED CLIPS",
                    count = pinned.size,
                    palette = palette
                )
            }
            items(pinned, key = { "pin_${it.id}" }) { entry ->
                DecorativeClipCard(
                    entry = entry,
                    palette = palette,
                    onTapPaste = { onQuickPaste(entry.content, isInstantMode) },
                    onSmartPaste = { onOpenInSmartPaste(entry) },
                    onTogglePin = { onTogglePin(entry) },
                    onDelete = { onDelete(entry.id) }
                )
            }
        }

        if (historyEnabled && recent.isNotEmpty()) {
            item(key = "section_recent") {
                ClipboardSectionLabel(
                    title = "RECENT HISTORY",
                    count = recent.size,
                    palette = palette
                )
            }
            items(recent, key = { "rec_${it.id}" }) { entry ->
                DecorativeClipCard(
                    entry = entry,
                    palette = palette,
                    onTapPaste = { onQuickPaste(entry.content, isInstantMode) },
                    onSmartPaste = { onOpenInSmartPaste(entry) },
                    onTogglePin = { onTogglePin(entry) },
                    onDelete = { onDelete(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun ClipboardSectionLabel(
    title: String,
    count: Int,
    palette: KeyboardThemePalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = palette.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "$count",
            color = palette.chipText.copy(alpha = 0.55f),
            fontFamily = MonoCodeFamily,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun DecorativeClipCard(
    entry: ClipboardHistoryEntity,
    palette: KeyboardThemePalette,
    onTapPaste: () -> Unit,
    onSmartPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = palette.chipSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (entry.isPinned) 1.dp else 0.75.dp,
            color = if (entry.isPinned) palette.accent.copy(alpha = 0.55f) else palette.keyBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onTapPaste)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Decorative vertical accent marker
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (entry.isPinned) palette.accent else palette.keyBorder)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.content.trim().replace("\n", " · "),
                    color = palette.chipText,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.content.length} chars",
                    color = palette.chipText.copy(alpha = 0.52f),
                    fontFamily = MonoCodeFamily,
                    fontSize = 9.sp
                )
            }

            // Compact Action Controls: Smart Paste | Pin | Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .clickable(onClick = onSmartPaste),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPasteGo,
                        contentDescription = "Open in Smart Paste",
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (entry.isPinned) palette.accentSoft else Color.Transparent)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (entry.isPinned) "Unpin clip" else "Pin clip",
                        tint = if (entry.isPinned) palette.accent else palette.chipText.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete clip",
                        tint = palette.chipText.copy(alpha = 0.55f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartPasteComposerView(
    palette: KeyboardThemePalette,
    sessions: List<ClipboardSession>,
    activeSessionId: Long,
    onSelectSession: (Long) -> Unit,
    onCreateSessionFromClipboard: () -> Unit,
    onCloseSession: (Long) -> Unit,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    config: SmartPasteConfig,
    estimatedDurationMs: Long,
    onSelectProfile: (SmartPasteProfile) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    errorMessage: String?
) {
    val wordCount = GraphemeSegmenter.countWords(draftText)
    val charCount = draftText.length
    val isInstant = config.effectiveProfile == SmartPasteProfile.INSTANT

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Multi-Session Pill Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sessions.forEach { session ->
                val selected = session.id == activeSessionId
                Surface(
                    color = if (selected) palette.accentSoft else palette.chipSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.accent else palette.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSession(session.id) }
                        .testTag("clipboard_session_${session.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = session.label,
                            color = if (selected) palette.accent else palette.chipText,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        if (sessions.size > 1) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close session",
                                tint = palette.chipText.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onCloseSession(session.id) }
                            )
                        }
                    }
                }
            }

            Surface(
                color = palette.chipSurface,
                shape = CircleShape,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCreateSessionFromClipboard)
                    .testTag("add_clipboard_session_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New clipboard session",
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Clean Editable Text Box with inline stat & HW keyboard badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.chipSurface)
                .border(1.dp, palette.keyBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp, max = 82.dp)
            ) {
                if (draftText.isEmpty()) {
                    Text(
                        text = "Copy text in any app or tap Refresh to load your clipboard…",
                        color = palette.chipText.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
                BasicTextField(
                    value = draftText,
                    onValueChange = onDraftTextChange,
                    textStyle = TextStyle(
                        color = palette.chipText,
                        fontFamily = BodySansFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_paste_preview_input")
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$charCount chars · $wordCount words",
                    color = palette.chipText.copy(alpha = 0.65f),
                    fontFamily = MonoCodeFamily,
                    fontSize = 10.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (config.simulatePhysicalKeyboard && !isInstant) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Physical keyboard event mode",
                                tint = palette.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "HW",
                                color = palette.accent,
                                fontFamily = MonoCodeFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (isInstant) "Instant" else "~${formatDuration(estimatedDurationMs)}",
                        color = palette.accent,
                        fontFamily = MonoCodeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Single Compact Speed Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmartPasteProfile.entries.forEach { profile ->
                val selected = config.effectiveProfile == profile
                Surface(
                    color = if (selected) palette.actionKeySurface else palette.chipSurface,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.accent else palette.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectProfile(profile) }
                        .testTag("profile_chip_${profile.id}")
                ) {
                    Text(
                        text = if (profile == SmartPasteProfile.CUSTOM) {
                            "${config.customWpm}wpm"
                        } else {
                            profile.shortLabel
                        },
                        color = if (selected) palette.actionKeyContent else palette.chipText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(text = errorMessage, color = palette.accent, fontSize = 11.sp)
        }

        // Primary Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartSmartPaste,
                enabled = draftText.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.actionKeySurface,
                    contentColor = palette.actionKeyContent
                ),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("smart_paste_start_button")
            ) {
                Icon(
                    imageVector = if (isInstant) Icons.Default.FlashOn else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isInstant) "Paste Now" else "Smart Paste",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            if (!isInstant) {
                OutlinedButton(
                    onClick = onInstantPaste,
                    enabled = draftText.isNotEmpty(),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("smart_paste_instant_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = "Instant paste",
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Instant", color = palette.chipText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SmartPasteActiveProgressView(
    palette: KeyboardThemePalette,
    state: SmartPasteState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 120),
        label = "smart_paste_progress"
    )

    Surface(
        color = palette.chipSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.status == SmartPasteStatus.PAUSED) "Paused" else "Typing",
                        color = palette.chipText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (state.physicalKeyboardMode) {
                        Surface(
                            color = palette.accentSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Keyboard,
                                    contentDescription = "Physical keyboard mode",
                                    tint = palette.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Physical Key Mode",
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${state.charsDone}/${state.totalChars} · ${formatDuration(state.estimatedRemainingMs)}",
                    color = palette.accent,
                    fontFamily = MonoCodeFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (state.targetAppName.isNotBlank()) {
                Text(
                    text = "Active target app: ${state.targetAppName}",
                    color = palette.chipText.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = palette.accent,
                trackColor = palette.keyBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("smart_paste_progress_bar")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.status == SmartPasteStatus.RUNNING) {
                    Button(
                        onClick = onPause,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionKeySurface,
                            contentColor = palette.actionKeyContent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("smart_paste_pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionKeySurface,
                            contentColor = palette.actionKeyContent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("smart_paste_resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resume", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("smart_paste_restart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Restart Smart Paste",
                        tint = palette.chipText,
                        modifier = Modifier.size(17.dp)
                    )
                }

                OutlinedButton(
                    onClick = onStop,
                    border = BorderStroke(1.dp, palette.accent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("smart_paste_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Stop Smart Paste",
                        tint = palette.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Stop", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0s"
    val totalSeconds = (ms / 1000L).coerceAtLeast(1L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) {
        String.format(Locale.US, "%dm %02ds", minutes, seconds)
    } else {
        "${seconds}s"
    }
}
