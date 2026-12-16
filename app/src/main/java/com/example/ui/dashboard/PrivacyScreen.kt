package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.KeyboardSettings
import com.example.data.db.ClipboardHistoryEntity
import com.example.data.db.PersonalWordEntity
import com.example.update.GitHubReleaseInfo
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacySettingsScreen(
    settings: KeyboardSettings,
    clipboardHistory: List<ClipboardHistoryEntity>,
    personalWords: List<PersonalWordEntity>,
    updateState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onInstallVerifiedApk: (GitHubReleaseInfo, File) -> Unit,
    onClipboardHistoryEnabledChange: (Boolean) -> Unit,
    onClipboardHistoryLimitChange: (Int) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearClipboardHistory: () -> Unit,
    onPersonalLearningChange: (Boolean) -> Unit,
    onDeletePersonalWord: (String) -> Unit,
    onClearPersonalDictionary: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmResetAll by remember { mutableStateOf(false) }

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
                    Text("Privacy & App Updates", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Everything you type and paste stays strictly on your device. Network access is used solely when you manually check GitHub Releases for app updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // In-App GitHub Releases Updater Card
            item {
                AppUpdateCard(
                    updateState = updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onDownloadUpdate = onDownloadUpdate,
                    onCancelDownload = onCancelDownload,
                    onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
                    onInstallVerifiedApk = onInstallVerifiedApk
                )
            }

            // Core Privacy Architecture Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Built-In Safeguards", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "• Offline Typing & On-Demand Updates: Typing, Bangla Avro, and spelling suggestions run 100% offline. Network requests happen only when you manually tap Check for Updates.\n" +
                                "• Explicit Clipboard Access: System clipboard is read only when you tap Smart Paste / Clipboard.\n" +
                                "• Password Shield: Word learning, suggestions, and clipboard tools automatically lock inside password and incognito fields.\n" +
                                "• Android 13+ Sensitive Flag: Clips marked sensitive by password managers are never stored in history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Clipboard History Controls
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
                        SettingSwitchRow(
                            title = "Optional Local Clipboard History",
                            subtitle = "Keep recent non-sensitive clips you previewed in Smart Paste",
                            checked = settings.clipboardHistoryEnabled,
                            onCheckedChange = onClipboardHistoryEnabledChange
                        )

                        if (settings.clipboardHistoryEnabled) {
                            Text(
                                text = "Retention Limit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(10, 25, 50).forEach { limit ->
                                    FilterChip(
                                        selected = settings.clipboardHistoryLimit == limit,
                                        onClick = { onClipboardHistoryLimitChange(limit) },
                                        label = { Text("$limit clips") }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Saved Clips (${clipboardHistory.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = onClearClipboardHistory,
                                enabled = clipboardHistory.isNotEmpty(),
                                modifier = Modifier.testTag("clear_clipboard_history_button")
                            ) {
                                Text("Clear History")
                            }
                        }

                        if (clipboardHistory.isEmpty()) {
                            Text(
                                text = "No local clips saved yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            clipboardHistory.take(8).forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = entry.content.replace("\n", " "),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onDeleteClip(entry.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete clip",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Personal Dictionary Controls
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
                        SettingSwitchRow(
                            title = "Personal Dictionary Learning",
                            subtitle = "Learn frequently typed English and Bangla words locally (always paused in passwords)",
                            checked = settings.personalDictionaryLearning,
                            onCheckedChange = onPersonalLearningChange
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Learned Words (${personalWords.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = onClearPersonalDictionary,
                                enabled = personalWords.isNotEmpty(),
                                modifier = Modifier.testTag("clear_personal_dictionary_button")
                            ) {
                                Text("Clear Words")
                            }
                        }

                        if (personalWords.isEmpty()) {
                            Text(
                                text = "No custom words learned yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                personalWords.take(24).forEach { entity ->
                                    InputChip(
                                        selected = false,
                                        onClick = { onDeletePersonalWord(entity.word) },
                                        label = { Text("${entity.word} (${entity.frequency})") },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove word",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clear All Data
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Reset All Stored Local Data", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Deletes all clipboard history, learned personal dictionary words, recent emojis, and resets LumaTyper preferences to defaults.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { confirmResetAll = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.testTag("clear_all_local_data_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear All Stored Data")
                        }
                    }
                }
            }
        }
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Clear all LumaTyper data?") },
            text = {
                Text("This permanently erases local clipboard history, learned words, recent emojis, and restores default keyboard settings.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmResetAll = false
                        onClearAllData()
                    }
                ) {
                    Text("Clear Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetAll = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
