@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbsnap.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    result: CarbResult,
    photoCount: Int = 1,
    historyView: Boolean = false,
    onAddText: (String) -> Unit,
    onAnother: () -> Unit,
    onHome: () -> Unit,
    onRepeat: () -> Unit = {},
    onUpdateItem: (Int, String, Double) -> Unit = { _, _, _ -> },
    onDeleteItem: (Int) -> Unit = {},
    onAddItem: (String, Double, Double) -> Unit = { _, _, _ -> }
) {
    val strings = LocalStrings.current
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddText by remember { mutableStateOf(false) }
    var showAddItem by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }

    val scaleMax = max(
        50.0,
        ceil(max(result.rangeMaxG, result.totalCarbsG) / 50.0) * 50.0
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (historyView) strings.fromHistory else strings.result,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onHome) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.home
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 150.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = GeminiSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                        Column(Modifier.padding(24.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.carbs,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GeminiMuted
                                )
                                if (photoCount > 1) {
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = strings.photosTogether(photoCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GeminiMuted
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = result.totalCarbsG.roundToInt().toString(),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = GeminiText,
                                    maxLines = 1
                                )
                                Text(
                                    text = " ${strings.gramUnit}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = GeminiMuted,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val (icon, tint) = when (result.confidence.lowercase()) {
                                    "high" -> Icons.Rounded.Verified to GeminiBlue
                                    "low" -> Icons.Rounded.WarningAmber to MaterialTheme.colorScheme.error
                                    else -> Icons.Rounded.Info to GeminiYellow
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.confidenceText(result.confidence),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GeminiText
                                )
                            }

                            if (result.rangeMaxG > 0) {
                                Spacer(Modifier.height(20.dp))
                                CarbScale(
                                    total = result.totalCarbsG,
                                    rangeMin = result.rangeMinG,
                                    rangeMax = result.rangeMaxG,
                                    scaleMax = scaleMax,
                                    trackColor = GeminiOutline.copy(alpha = 0.55f),
                                    labelColor = GeminiMuted,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = strings.range(
                                        formatGrams(result.rangeMinG),
                                        formatGrams(result.rangeMaxG)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GeminiMuted
                                )
                            }
                        }
                    }

                if (result.items.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.breakdown,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp)
                        )
                        result.items.forEachIndexed { index, item ->
                            ListItem(
                                modifier = Modifier.clickable { editIndex = index },
                                headlineContent = {
                                    Text(
                                        text = item.name.ifBlank { strings.component },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = buildString {
                                            append(strings.grams(formatGrams(item.grams)))
                                            if (item.carbsPer100g > 0) {
                                                append(" · ")
                                                append(formatGrams(item.carbsPer100g))
                                                append(" ")
                                                append(strings.per100gUnit)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = strings.grams(formatGrams(item.carbsG)),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editComponent,
                                            tint = GeminiMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                )
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.total,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = strings.grams(formatGrams(result.totalCarbsG)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { showAddItem = true },
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.addComponent,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (result.note.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = result.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }

            val scrimBase = LocalCarbColors.current.background
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to scrimBase.copy(alpha = 0.30f),
                            1f to scrimBase.copy(alpha = 0.88f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (historyView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRepeat,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GeminiButton,
                                contentColor = OnGeminiButton
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.repeat,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onHome,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GeminiSurfaceVariant,
                                contentColor = GeminiText
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.home,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddMenu = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GeminiButton,
                                contentColor = OnGeminiButton
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.addMore,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onHome,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.startOver,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddMenu) {
        ModalBottomSheet(
            onDismissRequest = { showAddMenu = false },
            containerColor = GeminiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = strings.addMore,
                    style = MaterialTheme.typography.titleLarge,
                    color = GeminiText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
                AddOption(
                    icon = Icons.Rounded.PhotoCamera,
                    title = strings.takePhoto,
                    subtitle = strings.addMorePhotoSubtitle,
                    onClick = {
                        showAddMenu = false
                        onAnother()
                    }
                )
                AddOption(
                    icon = Icons.Rounded.EditNote,
                    title = strings.describe,
                    subtitle = strings.addMoreTextSubtitle,
                    onClick = {
                        showAddMenu = false
                        showAddText = true
                    }
                )
            }
        }
    }

    if (showAddText) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddText = false },
            containerColor = GeminiSurface,
            title = {
                Text(
                    text = strings.describe,
                    color = GeminiText
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(strings.whatElse) },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                        unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                        focusedBorderColor = GeminiBlue,
                        unfocusedBorderColor = GeminiOutline,
                        cursorColor = GeminiBlue,
                        focusedTextColor = GeminiText,
                        unfocusedTextColor = GeminiText
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAddText = false
                        onAddText(text.trim())
                    },
                    enabled = text.isNotBlank()
                ) {
                    Text(strings.add)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddText = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val editItem = editIndex?.let { result.items.getOrNull(it) }
    if (editItem != null) {
        var editName by remember(editIndex, editItem.name) { mutableStateOf(editItem.name) }
        var editGrams by remember(editIndex, editItem.grams) {
            mutableStateOf(editableGrams(editItem.grams))
        }
        val gramsValue = editGrams.toDoubleOrNull()
        val previewCarbs = editItem.carbsPer100g * (gramsValue ?: 0.0) / 100.0
        AlertDialog(
            onDismissRequest = { editIndex = null },
            containerColor = GeminiSurface,
            title = {
                Text(
                    text = strings.editComponent,
                    color = GeminiText
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.componentName) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = GeminiOutline,
                            cursorColor = GeminiBlue,
                            focusedTextColor = GeminiText,
                            unfocusedTextColor = GeminiText
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editGrams,
                        onValueChange = { value ->
                            editGrams = value
                                .filter { it.isDigit() || it == '.' || it == ',' }
                                .replace(',', '.')
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.gramsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = GeminiOutline,
                            cursorColor = GeminiBlue,
                            focusedTextColor = GeminiText,
                            unfocusedTextColor = GeminiText
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "≈ ${strings.grams(formatGrams(previewCarbs))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GeminiMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            val index = editIndex
                            if (index != null) {
                                onDeleteItem(index)
                                editIndex = null
                            }
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text(
                            text = strings.delete,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val index = editIndex
                        if (index != null) {
                            onUpdateItem(index, editName.trim(), gramsValue ?: 0.0)
                            editIndex = null
                        }
                    },
                    enabled = editName.isNotBlank() && gramsValue != null && gramsValue > 0.0
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editIndex = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showAddItem) {
        var addName by remember { mutableStateOf("") }
        var addGrams by remember { mutableStateOf("") }
        var addPer100 by remember { mutableStateOf("") }
        val gramsValue = addGrams.toDoubleOrNull()
        val per100Value = addPer100.toDoubleOrNull()
        val previewCarbs = (per100Value ?: 0.0) * (gramsValue ?: 0.0) / 100.0
        AlertDialog(
            onDismissRequest = { showAddItem = false },
            containerColor = GeminiSurface,
            title = {
                Text(
                    text = strings.addComponent,
                    color = GeminiText
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = addName,
                        onValueChange = { addName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.componentName) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = GeminiOutline,
                            cursorColor = GeminiBlue,
                            focusedTextColor = GeminiText,
                            unfocusedTextColor = GeminiText
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = addGrams,
                        onValueChange = { value ->
                            addGrams = value
                                .filter { it.isDigit() || it == '.' || it == ',' }
                                .replace(',', '.')
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.gramsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = GeminiOutline,
                            cursorColor = GeminiBlue,
                            focusedTextColor = GeminiText,
                            unfocusedTextColor = GeminiText
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = addPer100,
                        onValueChange = { value ->
                            addPer100 = value
                                .filter { it.isDigit() || it == '.' || it == ',' }
                                .replace(',', '.')
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.carbsPer100gLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = GeminiSurfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = GeminiBlue,
                            unfocusedBorderColor = GeminiOutline,
                            cursorColor = GeminiBlue,
                            focusedTextColor = GeminiText,
                            unfocusedTextColor = GeminiText
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "≈ ${strings.grams(formatGrams(previewCarbs))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GeminiMuted
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddItem(
                            addName.trim(),
                            gramsValue ?: 0.0,
                            per100Value ?: 0.0
                        )
                        showAddItem = false
                    },
                    enabled = addName.isNotBlank() &&
                        gramsValue != null && gramsValue > 0.0 &&
                        per100Value != null && per100Value >= 0.0
                ) {
                    Text(strings.add)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItem = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun editableGrams(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(Locale.US, value)

@Composable
private fun AddOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(GeminiSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GeminiText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GeminiText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = GeminiMuted
            )
        }
    }
}

@Composable
private fun CarbScale(
    total: Double,
    rangeMin: Double,
    rangeMax: Double,
    scaleMax: Double,
    trackColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val rangeGradient = GeminiRangeGradient
    val accent = GeminiBlueStrong
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
        ) {
            val trackHeight = 10.dp.toPx()
            val trackTop = 12.dp.toPx()
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f)
            )

            val startX = (rangeMin / scaleMax).coerceIn(0.0, 1.0).toFloat() * size.width
            val endX = (rangeMax / scaleMax).coerceIn(0.0, 1.0).toFloat() * size.width
            if (endX - startX > trackHeight) {
                drawRoundRect(
                    brush = rangeGradient,
                    topLeft = Offset(startX, trackTop),
                    size = Size(endX - startX, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f)
                )
            } else {
                drawCircle(
                    color = accent,
                    radius = trackHeight / 2f,
                    center = Offset(startX, trackTop + trackHeight / 2f)
                )
            }

            val markerX = (total / scaleMax).coerceIn(0.0, 1.0).toFloat() * size.width
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = Offset(markerX, trackTop + trackHeight / 2f)
            )
            drawCircle(
                color = accent,
                radius = 7.dp.toPx(),
                center = Offset(markerX, trackTop + trackHeight / 2f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = labelColor)
            Text(
                formatGrams(scaleMax / 2.0),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            Text(
                strings.grams(formatGrams(scaleMax)),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
    }
}

private fun formatGrams(value: Double): String {
    if (value <= 0.0) return "0"
    if (value < 1.0) return "<1"
    return value.roundToInt().toString()
}
