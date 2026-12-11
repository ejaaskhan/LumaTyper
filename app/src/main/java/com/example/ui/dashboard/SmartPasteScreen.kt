package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SmartPasteStatus
import com.example.engine.smartpaste.GraphemeSegmenter
import com.example.ime.formatDuration
import kotlin.math.roundToInt

@Composable
fun SmartPasteSettingsScreen(
    config: SmartPasteConfig,
    sandboxSource: String,
    sandboxOutput: String,
    sandboxState: SmartPasteState,
    clipboardNotice: String?,
    estimatedDurationMs: Long,
    onUpdateConfig: (SmartPasteConfig) -> Unit,
    onSourceChange: (String) -> Unit,
    onReadSystemClipboard: () -> Unit,
    onLoadSample: (String) -> Unit,
    onStartSandbox: (Boolean) -> Unit,
    onPauseSandbox: () -> Unit,
    onResumeSandbox: () -> Unit,
    onStopSandbox: () -> Unit,
    onClearOutput: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    Text(
                        text = "Smart Paste Engine",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Natural human-paced text insertion with Unicode-safe Bangla & emoji segmentation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Smart Mode vs Instant Mode Selector (also governs Long-press V shortcut)
            item {
                val isInstantMode = config.instantPasteOverride || config.profile == SmartPasteProfile.INSTANT
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Paste Mode (Panel & Long-Press V)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Choose how LumaTyper pastes when you trigger Smart Paste or long-press V on the keyboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = if (!isInstantMode) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (!isInstantMode) 1.5.dp else 1.dp,
                                    color = if (!isInstantMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        val nextProfile = if (config.profile == SmartPasteProfile.INSTANT) {
                                            SmartPasteProfile.MODERATE_HUMAN
                                        } else {
                                            config.profile
                                        }
                                        onUpdateConfig(
                                            config.copy(
                                                profile = nextProfile,
                                                instantPasteOverride = false
                                            )
                                        )
                                    }
                                    .testTag("mode_smart_paste_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("Smart Mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Human-paced streaming paste",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                color = if (isInstantMode) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isInstantMode) 1.5.dp else 1.dp,
                                    color = if (isInstantMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        onUpdateConfig(
                                            config.copy(
                                                profile = SmartPasteProfile.INSTANT,
                                                instantPasteOverride = true
                                            )
                                        )
                                    }
                                    .testTag("mode_instant_paste_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("Instant Mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Immediate one-shot paste",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Physical Keyboard Event Mode & Target App Awareness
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Keyboard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(8.dp).size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Physical Keyboard Event Mode",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Dispatches hardware-style key events to the active target app and displays which app is receiving Smart Paste.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Switch(
                                checked = config.simulatePhysicalKeyboard,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig(config.copy(simulatePhysicalKeyboard = enabled))
                                },
                                modifier = Modifier.testTag("switch_physical_keyboard_mode")
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "When enabled, ASCII letters, numbers, spaces, and Enter are sent via hardware KeyEvent signals (InputDevice.SOURCE_KEYBOARD), while Bangla and emoji clusters automatically use Unicode-safe commits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Speed Profiles
            item {
                Text("Default Speed Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartPasteProfile.entries.forEach { profile ->
                        val selected = if (config.instantPasteOverride) {
                            profile == SmartPasteProfile.INSTANT
                        } else {
                            config.profile == profile
                        }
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
                                .clickable {
                                    onUpdateConfig(
                                        config.copy(
                                            profile = profile,
                                            instantPasteOverride = profile == SmartPasteProfile.INSTANT
                                        )
                                    )
                                }
                                .testTag("dashboard_profile_${profile.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        profile.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (profile == SmartPasteProfile.CUSTOM) {
                                            "${config.customWpm} WPM"
                                        } else {
                                            profile.wpmRangeLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Advanced Custom Controller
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
                        Text("Custom Cadence Controller", style = MaterialTheme.typography.titleMedium)

                        LabeledSlider(
                            label = "Custom Speed",
                            valueLabel = "${config.customWpm} WPM",
                            value = config.customWpm.toFloat(),
                            range = 10f..140f,
                            onValueChange = {
                                onUpdateConfig(
                                    config.copy(
                                        profile = SmartPasteProfile.CUSTOM,
                                        instantPasteOverride = false,
                                        customWpm = it.roundToInt()
                                    )
                                )
                            }
                        )

                        LabeledSlider(
                            label = "Natural Timing Variation",
                            valueLabel = "${(config.timingVariation * 100).roundToInt()}%",
                            value = config.timingVariation,
                            range = 0f..0.60f,
                            onValueChange = {
                                onUpdateConfig(
                                    config.copy(
                                        profile = SmartPasteProfile.CUSTOM,
                                        instantPasteOverride = false,
                                        timingVariation = it
                                    )
                                )
                            }
                        )

                        LabeledSlider(
                            label = "Punctuation Pause Multiplier",
                            valueLabel = String.format("%.1fx", config.punctuationPauseMultiplier),
                            value = config.punctuationPauseMultiplier,
                            range = 1.0f..4.5f,
                            onValueChange = {
                                onUpdateConfig(
                                    config.copy(
                                        profile = SmartPasteProfile.CUSTOM,
                                        instantPasteOverride = false,
                                        punctuationPauseMultiplier = it
                                    )
                                )
                            }
                        )

                        LabeledSlider(
                            label = "Paragraph & Newline Delay",
                            valueLabel = "${config.paragraphDelayMs} ms",
                            value = config.paragraphDelayMs.toFloat(),
                            range = 100f..2200f,
                            onValueChange = {
                                onUpdateConfig(
                                    config.copy(
                                        profile = SmartPasteProfile.CUSTOM,
                                        instantPasteOverride = false,
                                        paragraphDelayMs = (it / 50f).roundToInt() * 50L
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Interactive Smart Paste Bench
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Smart Paste Live Tester", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = onReadSystemClipboard,
                                modifier = Modifier.testTag("dashboard_read_clipboard_button")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Read Clipboard")
                            }
                        }

                        if (!clipboardNotice.isNullOrBlank()) {
                            Text(
                                text = clipboardNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        // Sample Test Chips (Bangla + Emoji + Multiline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onLoadSample("আমি বাংলা ভালোবাসি। পৃথিবী অনেক সুন্দর 🇧🇩🌸✨\nকেমন আছো বন্ধু?")
                                },
                                label = { Text("Bangla + Emoji") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onLoadSample(
                                        "Dear Team,\n\nThanks for reviewing the notes. Everything is ready for tomorrow's launch!\n\nWarm regards,\nLumaTyper"
                                    )
                                },
                                label = { Text("Multiline Letter") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onLoadSample("বৃষ্টি, শিক্ষা, বিজ্ঞান, স্বাধীনতা — যুক্তাক্ষর ও ইমোজি টেস্ট 👨‍👩‍👧‍👦👍🏽")
                                },
                                label = { Text("যুক্তাক্ষর + ZWJ") }
                            )
                        }

                        OutlinedTextField(
                            value = sandboxSource,
                            onValueChange = onSourceChange,
                            label = { Text("Source Text to Smart Paste") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val words = GraphemeSegmenter.countWords(sandboxSource)
                        val clusters = GraphemeSegmenter.segment(sandboxSource).size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${sandboxSource.length} chars · $words words · $clusters clusters",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Est: ${formatDuration(estimatedDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (sandboxState.isActive || sandboxState.status == SmartPasteStatus.COMPLETED) {
                            LinearProgressIndicator(
                                progress = { sandboxState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${sandboxState.charsDone}/${sandboxState.totalChars} chars (${sandboxState.activeProfile.displayName})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "Remaining: ${formatDuration(sandboxState.estimatedRemainingMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sandboxState.status == SmartPasteStatus.RUNNING) {
                                Button(
                                    onClick = onPauseSandbox,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pause")
                                }
                                OutlinedButton(onClick = onStopSandbox) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            } else if (sandboxState.status == SmartPasteStatus.PAUSED) {
                                Button(
                                    onClick = onResumeSandbox,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resume")
                                }
                                OutlinedButton(onClick = onStopSandbox) {
                                    Text("Stop")
                                }
                            } else {
                                Button(
                                    onClick = { onStartSandbox(false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_start_smart_paste_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Smart Paste")
                                }
                                OutlinedButton(
                                    onClick = { onStartSandbox(true) },
                                    modifier = Modifier.testTag("dashboard_instant_paste_button")
                                ) {
                                    Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Instant")
                                }
                            }
                        }

                        // Live Output Display
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Live Output Preview",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sandboxOutput.isNotEmpty() && !sandboxState.isActive) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.clickable(onClick = onClearOutput)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (sandboxOutput.isEmpty()) "Tap \"Test Smart Paste\" to observe human-paced progressive entry…" else sandboxOutput,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (sandboxOutput.isEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.testTag("sandbox_paste_output")
                                )
                            }
                        }
                    }
                }
            }

            // Honest Technical Transparency Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.smart_paste_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
