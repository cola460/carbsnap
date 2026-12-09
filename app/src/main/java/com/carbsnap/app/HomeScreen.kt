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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onCamera: () -> Unit,
    onSubmitText: (String) -> Unit,
    onSettings: () -> Unit,
    history: List<HistoryEntry>,
    onHistoryClick: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf("") }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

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
                        contentDescription = "Настройки",
                        tint = GeminiMuted
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Сколько углеводов?",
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
                                        text = "Опиши, что съел",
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
                                text = "Посчитать",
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
                    text = "Сфотографировать",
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
                        text = "История",
                        style = MaterialTheme.typography.titleMedium,
                        color = GeminiText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showClearDialog = true }) {
                        Text(
                            text = "Очистить",
                            style = MaterialTheme.typography.labelLarge,
                            color = GeminiMuted
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                history.forEach { entry ->
                    HistoryRow(
                        entry = entry,
                        onClick = { onHistoryClick(entry) }
                    )
                    Spacer(Modifier.height(8.dp))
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
                    text = "Очистить историю?",
                    color = GeminiText
                )
            },
            text = {
                Text(
                    text = "Все записи исчезнут.",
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
                        text = "Очистить",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit
) {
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
                text = "${historyGrams(entry.result.totalCarbsG)} г",
                style = MaterialTheme.typography.labelMedium,
                color = GeminiText
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                color = GeminiText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.historySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = GeminiMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = GeminiMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

private val HistoryEntry.historySubtitle: String
    get() {
        val source = when {
            photoCount > 1 -> "$photoCount фото"
            photoCount == 1 -> "Фото"
            else -> "Текст"
        }
        return "$source · ${historyDate(createdAt)}"
    }

private fun historyDate(timestamp: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("ru"))
        .format(Date(timestamp))

private fun historyGrams(value: Double): String {
    if (value <= 0.0) return "0"
    if (value < 1.0) return "<1"
    return value.roundToInt().toString()
}
