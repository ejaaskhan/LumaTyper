package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType

@Composable
fun HomeDashboardScreen(
    settings: KeyboardSettings,
    imeStatus: ImeActivationStatus,
    onRefreshStatus: () -> Unit,
    onNavigateToSmartPaste: () -> Unit,
    onNavigateToLanguages: () -> Unit,
    onNavigateToThemes: () -> Unit,
    onCheckUpdatesFromHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var liveTypingTest by remember { mutableStateOf("") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Artistic Hero Banner
            item {
                HeroAtelierBanner(
                    imeStatus = imeStatus,
                    activeTheme = settings.themeType,
                    onCustomizeClick = onNavigateToThemes
                )
            }

            // Guided Setup Flow
            item {
                GuidedSetupCard(
                    imeStatus = imeStatus,
                    onEnableClick = {
                        ImeStatusHelper.openEnableKeyboardSettings(context)
                        onRefreshStatus()
                    },
                    onSelectClick = {
                        ImeStatusHelper.showInputMethodPicker(context)
                        onRefreshStatus()
                    }
                )
            }

            // Quick Status Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusMetricCard(
                        icon = Icons.Default.Translate,
                        label = "Language",
                        value = settings.language.displayName,
                        onClick = onNavigateToLanguages,
                        modifier = Modifier.weight(1f)
                    )
                    StatusMetricCard(
                        icon = Icons.Default.Speed,
                        label = "Smart Paste",
                        value = settings.smartPasteConfig.effectiveProfile.displayName,
                        onClick = onNavigateToSmartPaste,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusMetricCard(
                        icon = Icons.Default.Palette,
                        label = "Active Theme",
                        value = settings.themeType.displayName,
                        onClick = onNavigateToThemes,
                        modifier = Modifier.weight(1f)
                    )
                    StatusMetricCard(
                        icon = Icons.Default.ContentPasteGo,
                        label = "Clipboard",
                        value = if (settings.clipboardHistoryEnabled) "Local (${settings.clipboardHistoryLimit})" else "Live Only",
                        onClick = onNavigateToSmartPaste,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Input Test Area (triggers the real system LumaTyper IME once activated!)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Keyboard Input",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        OutlinedTextField(
                            value = liveTypingTest,
                            onValueChange = { liveTypingTest = it },
                            placeholder = {
                                Text("Type here")
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_live_test_input")
                        )
                    }
                }
            }

            // Quick App Version & Check for Updates shortcut
            item {
                Card(
                    onClick = onCheckUpdatesFromHome,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_check_updates_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "Check for updates",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "LumaTyper v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Check GitHub Releases for new updates",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onCheckUpdatesFromHome,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text("Check")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAtelierBanner(
    imeStatus: ImeActivationStatus,
    activeTheme: KeyboardThemeType,
    onCustomizeClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_classic_art_bg_1796925654758),
            contentDescription = "Classic artwork gallery header",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x88111824),
                            Color(0xDD141D2B)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Pill
                val statusColor = when {
                    imeStatus.isDefault -> Color(0xFF4CAF7D)
                    imeStatus.isEnabled -> Color(0xFFE5BE5E)
                    else -> Color(0xFFE08573)
                }
                val statusLabel = when {
                    imeStatus.isDefault -> "Active Default IME"
                    imeStatus.isEnabled -> "Enabled · Select Default"
                    else -> "Setup Required"
                }
                Surface(
                    color = Color(0xAA172130),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = statusLabel,
                            color = Color(0xFFF6F1E6),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = Color(0x33E5BE5E),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0x99E5BE5E)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCustomizeClick)
                        .testTag("hero_customize_theme_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Customize theme",
                            tint = Color(0xFFE5BE5E),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = activeTheme.displayName,
                            color = Color(0xFFF6F1E6),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = "LumaTyper",
                style = MaterialTheme.typography.displaySmall,
                color = Color(0xFFF9F3E6)
            )
        }
    }
}

@Composable
private fun GuidedSetupCard(
    imeStatus: ImeActivationStatus,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Guided Keyboard Setup",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Activate LumaTyper in Android settings so it works in WhatsApp, Messenger, Chrome, Notes, and every app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Step 1
            SetupStepRow(
                completed = imeStatus.isEnabled,
                title = "1. Enable LumaTyper Keyboard",
                description = "Turn on LumaTyper in Android On-Screen Keyboard settings."
            ) {
                Button(
                    onClick = onEnableClick,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("setup_enable_ime_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imeStatus.isEnabled) "Opened" else "Enable")
                }
            }

            // Step 2
            SetupStepRow(
                completed = imeStatus.isDefault,
                title = "2. Select as Active Keyboard",
                description = "Switch Android's active input method to LumaTyper."
            ) {
                OutlinedButton(
                    onClick = onSelectClick,
                    enabled = imeStatus.isEnabled,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(),
                    modifier = Modifier.testTag("setup_select_ime_button")
                ) {
                    Text(if (imeStatus.isDefault) "Active" else "Choose")
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    completed: Boolean,
    title: String,
    description: String,
    action: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (completed) "Completed" else "Pending",
            tint = if (completed) Color(0xFF3E8E63) else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        action()
    }
}

@Composable
private fun StatusMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
        }
    }
}
