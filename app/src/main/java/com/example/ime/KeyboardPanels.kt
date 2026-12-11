package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.MonoCodeFamily

/**
 * Redesigned Emoji Browser without a cramped search bar:
 * - Labeled category pill switcher with instant jump & category counts
 * - Integrated skin-tone selector & long-press variant picker
 * - Quick-access frequent strip
 * - Spacious 7-column grid + compact bottom icon rail with ABC & Backspace
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmojiPickerPanel(
    palette: KeyboardThemePalette,
    recentEmojis: List<String>,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember {
        mutableStateOf(if (recentEmojis.isNotEmpty()) EmojiCategory.RECENT else EmojiCategory.SMILEYS)
    }
    var selectedTone by remember { mutableStateOf(EmojiSkinTone.DEFAULT) }
    var activeVariantChoices by remember { mutableStateOf<List<String>>(emptyList()) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedCategory) {
        activeVariantChoices = emptyList()
        gridState.scrollToItem(0)
    }

    val displayedEmojis: List<String> = remember(selectedCategory, selectedTone, recentEmojis) {
        if (selectedCategory == EmojiCategory.RECENT) {
            if (recentEmojis.isNotEmpty()) {
                recentEmojis
            } else {
                EmojiCatalog.byCategory[EmojiCategory.SMILEYS].orEmpty().take(42)
            }
        } else {
            EmojiCatalog.byCategory[selectedCategory].orEmpty().map { raw ->
                EmojiCatalog.applySkinTone(raw, selectedTone)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(294.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("emoji_picker_panel")
    ) {
        // Top Visual Category Pill Navigation Bar (replaces the old search bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiCategory.entries.forEach { category ->
                val active = selectedCategory == category
                val count = if (category == EmojiCategory.RECENT) {
                    recentEmojis.size
                } else {
                    EmojiCatalog.byCategory[category]?.size ?: 0
                }
                Surface(
                    color = if (active) palette.actionKeySurface else palette.chipSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (active) 1.dp else 0.75.dp,
                        color = if (active) palette.accent else palette.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedCategory = category }
                        .testTag("emoji_cat_${category.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = category.icon, fontSize = 14.sp)
                        Text(
                            text = category.shortLabel,
                            color = if (active) palette.actionKeyContent else palette.chipText,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                        if (active && count > 0) {
                            Text(
                                text = "$count",
                                color = palette.actionKeyContent.copy(alpha = 0.72f),
                                fontFamily = MonoCodeFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Contextual Skin-Tone Swatch Strip (shown on People & Gestures) or Frequent Strip
        Spacer(Modifier.height(6.dp))
        if (selectedCategory == EmojiCategory.PEOPLE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.chipSurface.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Skin Tone",
                    color = palette.chipText.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    EmojiSkinTone.entries.forEach { tone ->
                        val active = selectedTone == tone
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.accentSoft else Color.Transparent)
                                .border(
                                    width = if (active) 1.4.dp else 0.75.dp,
                                    color = if (active) palette.accent else palette.keyBorder,
                                    shape = CircleShape
                                )
                                .clickable { selectedTone = tone }
                                .testTag("emoji_tone_${tone.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = tone.swatch, fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
        } else if (selectedCategory != EmojiCategory.RECENT && recentEmojis.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent",
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                recentEmojis.take(9).forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.chipSurface.copy(alpha = 0.7f))
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 19.sp)
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
        }

        // Long-press instant skin-tone variant picker strip
        AnimatedVisibility(visible = activeVariantChoices.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.toolbarSurface)
                    .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeVariantChoices.forEach { variant ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.chipSurface)
                                .clickable {
                                    onEmojiSelected(variant)
                                    activeVariantChoices = emptyList()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = variant, fontSize = 22.sp)
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close variants",
                    tint = palette.chipText.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { activeVariantChoices = emptyList() }
                )
            }
        }

        // Spacious Crisp Emoji Grid (1,100+ emojis)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 44.dp),
            state = gridState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(displayedEmojis) { emoji ->
                val rawBase = EmojiCatalog.byCategory[selectedCategory]
                    ?.firstOrNull { EmojiCatalog.applySkinTone(it, selectedTone) == emoji }
                    ?: emoji
                val hasVariants = EmojiCatalog.supportsSkinTone(rawBase)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.chipSurface.copy(alpha = 0.34f))
                        .combinedClickable(
                            onClick = {
                                activeVariantChoices = emptyList()
                                onEmojiSelected(emoji)
                            },
                            onLongClick = if (hasVariants) {
                                { activeVariantChoices = EmojiCatalog.skinToneVariants(rawBase) }
                            } else null
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                    if (hasVariants) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.65f))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom Smart Category Icon Rail + ABC Return + Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = palette.specialKeySurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.75.dp, palette.keyBorder),
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .testTag("emoji_back_abc_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ABC",
                        color = palette.chipText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiCategory.entries.forEach { category ->
                    val active = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.accentSoft else Color.Transparent)
                            .border(
                                width = if (active) 1.2.dp else 0.dp,
                                color = if (active) palette.accent else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedCategory = category },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = category.icon, fontSize = 15.sp)
                    }
                }
            }

            Surface(
                color = palette.specialKeySurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.75.dp, palette.keyBorder),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBackspace)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Delete",
                        tint = palette.chipText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TextEditingPanel(
    palette: KeyboardThemePalette,
    isSensitiveField: Boolean,
    onMoveCursor: (dx: Int, dy: Int) -> Unit,
    onSelectAll: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("text_editing_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to keyboard",
                    tint = palette.chipText
                )
            }
            Text(
                text = "Cursor & Text Editing",
                color = palette.chipText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Directional D-Pad
            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditingActionKey(
                    palette = palette,
                    icon = Icons.Default.KeyboardArrowUp,
                    label = "Up",
                    onClick = { onMoveCursor(0, -1) },
                    modifier = Modifier.width(86.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditingActionKey(
                        palette = palette,
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        label = "Left",
                        onClick = { onMoveCursor(-1, 0) },
                        modifier = Modifier.width(74.dp)
                    )
                    EditingActionKey(
                        palette = palette,
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        label = "Right",
                        onClick = { onMoveCursor(1, 0) },
                        modifier = Modifier.width(74.dp)
                    )
                }
                EditingActionKey(
                    palette = palette,
                    icon = Icons.Default.KeyboardArrowDown,
                    label = "Down",
                    onClick = { onMoveCursor(0, 1) },
                    modifier = Modifier.width(86.dp)
                )
            }

            // Clipboard & Selection Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditingActionKey(
                    palette = palette,
                    icon = Icons.Default.SelectAll,
                    label = "Select All",
                    onClick = onSelectAll,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditingActionKey(
                        palette = palette,
                        icon = Icons.Default.ContentCut,
                        label = "Cut",
                        enabled = !isSensitiveField,
                        onClick = onCut,
                        modifier = Modifier.weight(1f)
                    )
                    EditingActionKey(
                        palette = palette,
                        icon = Icons.Default.ContentCopy,
                        label = "Copy",
                        enabled = !isSensitiveField,
                        onClick = onCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
                EditingActionKey(
                    palette = palette,
                    icon = Icons.Default.ContentPaste,
                    label = if (isSensitiveField) "Paste Disabled" else "Paste",
                    enabled = !isSensitiveField,
                    isAccent = !isSensitiveField,
                    onClick = onPaste,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EditingActionKey(
    palette: KeyboardThemePalette,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAccent: Boolean = false
) {
    val bg = when {
        !enabled -> palette.specialKeySurface.copy(alpha = 0.45f)
        isAccent -> palette.actionKeySurface
        else -> palette.keySurface
    }
    val fg = when {
        !enabled -> palette.keySubText.copy(alpha = 0.5f)
        isAccent -> palette.actionKeyContent
        else -> palette.keyText
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.keyBorder),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
