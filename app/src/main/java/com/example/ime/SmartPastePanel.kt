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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashOn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/**
 * Minimal, intuitive Smart Paste workspace supporting multiple clipboard sessions.
 * Automatically dismisses back to the keyboard upon completion without an extra "Done" step.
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("smart_paste_ime_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Minimal 1-Row Session & Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(36.dp)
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
                // Multi-session pill strip
                Row(
                    modifier = Modifier
                        .weight(1f)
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

                    // Add new clipboard session button
                    Surface(
                        color = palette.chipSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, palette.keyBorder),
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCreateSessionFromClipboard)
                            .testTag("add_clipboard_session_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New clipboard session",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRefreshClipboard,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("refresh_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Read latest system clipboard",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Text(
                    text = if (isSensitiveField) "Private Field" else "Smart Pasting…",
                    color = palette.chipText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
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

        // Only show active progress view while actively RUNNING or PAUSED.
        // When COMPLETED, LumaTyperImeService closes the panel immediately—no redundant "Done" button!
        AnimatedContent(
            targetState = smartPasteState.isActive,
            label = "smart_paste_active_switch"
        ) { isActive ->
            if (isActive) {
                SmartPasteActiveProgressView(
                    palette = palette,
                    state = smartPasteState,
                    onPause = onPause,
                    onResume = onResume,
                    onStop = onStop,
                    onRestart = onRestart
                )
            } else {
                SmartPasteMinimalPreview(
                    palette = palette,
                    draftText = draftText,
                    onDraftTextChange = onDraftTextChange,
                    config = smartPasteConfig,
                    estimatedDurationMs = estimatedDurationMs,
                    clipboardHistory = clipboardHistory,
                    historyEnabled = historyEnabled,
                    onSelectProfile = onSelectProfile,
                    onSelectHistoryItem = onSelectHistoryItem,
                    onTogglePinHistory = onTogglePinHistory,
                    onDeleteHistoryItem = onDeleteHistoryItem,
                    onStartSmartPaste = onStartSmartPaste,
                    onInstantPaste = onInstantPaste,
                    errorMessage = smartPasteState.errorMessage
                )
            }
        }
    }
}

@Composable
private fun SmartPasteMinimalPreview(
    palette: KeyboardThemePalette,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    config: SmartPasteConfig,
    estimatedDurationMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    historyEnabled: Boolean,
    onSelectProfile: (SmartPasteProfile) -> Unit,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    errorMessage: String?
) {
    val wordCount = GraphemeSegmenter.countWords(draftText)
    val charCount = draftText.length
    val isInstant = config.effectiveProfile == SmartPasteProfile.INSTANT

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Clean Editable Text Box with inline stat footer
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
                    .heightIn(min = 52.dp, max = 82.dp)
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$charCount chars · $wordCount words",
                    color = palette.chipText.copy(alpha = 0.65f),
                    fontFamily = MonoCodeFamily,
                    fontSize = 10.sp
                )
                Text(
                    text = if (isInstant) "Instant" else "~${formatDuration(estimatedDurationMs)}",
                    color = palette.accent,
                    fontFamily = MonoCodeFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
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

        // Clean Action Row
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

        // Compact Recent Clips Strip (opens in current/new session on tap)
        if (historyEnabled && clipboardHistory.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                clipboardHistory.take(8).forEach { entry ->
                    Surface(
                        color = palette.chipSurface,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.75.dp, palette.keyBorder),
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectHistoryItem(entry) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (entry.isPinned) Icons.Default.PushPin else Icons.Default.ContentPaste,
                                contentDescription = "Pin clip",
                                tint = if (entry.isPinned) palette.accent else palette.chipText.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { onTogglePinHistory(entry) }
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = entry.content.replace("\n", " "),
                                color = palette.chipText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete clip",
                                tint = palette.chipText.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onDeleteHistoryItem(entry.id) }
                            )
                        }
                    }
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
                Text(
                    text = if (state.status == SmartPasteStatus.PAUSED) "Paused" else "Typing…",
                    color = palette.chipText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${state.charsDone}/${state.totalChars} · ${formatDuration(state.estimatedRemainingMs)}",
                    color = palette.accent,
                    fontFamily = MonoCodeFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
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
