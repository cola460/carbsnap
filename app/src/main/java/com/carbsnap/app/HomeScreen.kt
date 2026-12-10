package com.carbsnap.app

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onCamera: () -> Unit,
    onSubmitText: (String) -> Unit,
    onSettings: () -> Unit,
    history: List<HistoryEntry>,
    onHistoryClick: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onDeleteHistory: (String) -> Unit = {},
    onRepeatHistory: (HistoryEntry) -> Unit = {},
    historyTranslating: Boolean = false,
    historyTranslationFailed: Boolean = false,
    onRetryHistoryTranslation: () -> Unit = {}
) {
    val strings = LocalStrings.current
    var text by rememberSaveable { mutableStateOf("") }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }

    Scaffold(containerColor = Color.Transparent) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settings,
                        tint = GeminiMuted
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = strings.headline,
                style = MaterialTheme.typography.headlineLarge,
                color = GeminiText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(GeminiSurface.copy(alpha = 0.94f))
                    .padding(18.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = GeminiText),
                        cursorBrush = SolidColor(GeminiBlue),
                        maxLines = 4,
                        decorationBox = { innerTextField ->
                            Box(Modifier.fillMaxSize()) {
                                if (text.isEmpty()) {
                                    Text(
                                        text = strings.inputPlaceholder,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = GeminiMuted
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (text.isNotBlank()) onSubmitText(text.trim())
                            },
                            enabled = text.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GeminiButton,
                                contentColor = OnGeminiButton,
                                disabledContainerColor = GeminiSurfaceVariant,
                                disabledContentColor = GeminiMuted
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.calculate,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onCamera,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeminiButton,
                    contentColor = OnGeminiButton
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.takePhoto,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (history.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.history,
                        style = MaterialTheme.typography.titleMedium,
                        color = GeminiText,
                        modifier = Modifier.weight(1f)
                    )
                    if (historyTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(15.dp)
                                .semantics { contentDescription = strings.historyTranslating },
                            strokeWidth = 2.dp,
                            color = GeminiMuted
                        )
                        Spacer(Modifier.width(8.dp))
                    } else if (historyTranslationFailed) {
                        TextButton(
                            onClick = onRetryHistoryTranslation,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = strings.retry,
                                style = MaterialTheme.typography.labelLarge,
                                color = GeminiBlue
                            )
                        }
                    }
                    TextButton(onClick = { showClearDialog = true }) {
                        Text(
                            text = strings.clear,
                            style = MaterialTheme.typography.labelLarge,
                            color = GeminiMuted
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                history.groupBy { dayKey(it.createdAt) }.forEach { (_, entries) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.historyDay(entries.first().createdAt),
                            style = MaterialTheme.typography.labelLarge,
                            color = GeminiMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = strings.grams(historyGrams(entries.sumOf { it.result.totalCarbsG })),
                            style = MaterialTheme.typography.labelLarge,
                            color = GeminiText
                        )
                    }
                    entries.forEach { entry ->
                        HistoryRow(
                            entry = entry,
                            strings = strings,
                            onClick = { onHistoryClick(entry) },
                            onRepeat = { onRepeatHistory(entry) },
                            onDelete = { pendingDelete = entry }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = GeminiSurface,
            title = {
                Text(
                    text = strings.clearHistoryTitle,
                    color = GeminiText
                )
            },
            text = {
                Text(
                    text = strings.clearHistoryText,
                    color = GeminiMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text(
                        text = strings.clear,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = GeminiSurface,
            title = {
                Text(
                    text = strings.deleteEntryTitle,
                    color = GeminiText
                )
            },
            text = {
                Text(
                    text = strings.deleteEntryText,
                    color = GeminiMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteHistory(entry.id)
                    }
                ) {
                    Text(
                        text = strings.delete,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    strings: Strings,
    onClick: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GeminiSurface.copy(alpha = 0.9f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(GeminiSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.grams(historyGrams(entry.result.totalCarbsG)),
                style = MaterialTheme.typography.labelMedium,
                color = GeminiText
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title(strings),
                style = MaterialTheme.typography.bodyMedium,
                color = GeminiText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.historySubtitle(strings),
                style = MaterialTheme.typography.bodySmall,
                color = GeminiMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = strings.more,
                    tint = GeminiMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(strings.repeat)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = GeminiMuted
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onRepeat()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = strings.delete,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private fun HistoryEntry.historySubtitle(strings: Strings): String {
    val source = when {
        photoCount > 1 -> strings.photos(photoCount)
        photoCount == 1 -> strings.photo
        !text.isNullOrBlank() -> strings.text
        else -> strings.calculation
    }
    return "$source · ${strings.historyTime(createdAt)}"
}

private fun historyGrams(value: Double): String {
    if (value <= 0.0) return "0"
    if (value < 1.0) return "<1"
    return value.roundToInt().toString()
}

private fun dayKey(timestamp: Long): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
