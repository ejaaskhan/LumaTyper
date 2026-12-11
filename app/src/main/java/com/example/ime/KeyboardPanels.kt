package com.example.ime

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BodySansFamily
import com.example.ui.theme.KeyboardThemePalette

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
    var searchQuery by remember { mutableStateOf("") }

    val displayedEmojis: List<String> = remember(selectedCategory, searchQuery, recentEmojis) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery).map { it.emoji }
        } else if (selectedCategory == EmojiCategory.RECENT) {
            if (recentEmojis.isNotEmpty()) recentEmojis else EmojiCatalog.byCategory[EmojiCategory.SMILEYS]!!.map { it.emoji }
        } else {
            EmojiCatalog.byCategory[selectedCategory].orEmpty().map { it.emoji }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(282.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("emoji_picker_panel")
    ) {
        // Sleek Search Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.chipSurface)
                .border(1.dp, palette.keyBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search emojis",
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search 300+ emojis (love, সকাল, fire, flag)…",
                        color = palette.chipText.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.chipText,
                        fontFamily = BodySansFamily,
                        fontSize = 12.sp
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emoji_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = palette.chipText.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { searchQuery = "" }
                )
            }
        }

        // Quick-access Frequent Strip when browsing other categories
        if (searchQuery.isBlank() && selectedCategory != EmojiCategory.RECENT && recentEmojis.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Frequent",
                    color = palette.chipText.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 4.dp)
                )
                recentEmojis.take(8).forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.chipSurface.copy(alpha = 0.65f))
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 19.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Section Title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (searchQuery.isNotBlank()) "Search Results (${displayedEmojis.size})" else selectedCategory.label,
                color = palette.chipText.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Spacious Crisp Emoji Grid
        if (displayedEmojis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching emojis found",
                    color = palette.chipText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 46.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(displayedEmojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.chipSurface.copy(alpha = 0.35f))
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 25.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom Smart Category Rail + ABC Return + Backspace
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
                    val active = searchQuery.isBlank() && selectedCategory == category
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.accentSoft else palette.chipSurface.copy(alpha = 0.3f))
                            .border(
                                width = if (active) 1.2.dp else 0.dp,
                                color = if (active) palette.accent else palette.keyBorder.copy(alpha = 0f),
                                shape = CircleShape
                            )
                            .clickable {
                                searchQuery = ""
                                selectedCategory = category
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = category.icon, fontSize = 16.sp)
                    }
                }
            }

            Surface(
                color = palette.specialKeySurface,
                shape = RoundedCornerShape(10.dp),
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
