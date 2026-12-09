@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbsnap.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    initialKey: String,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalStrings.current
    var key by remember(initialKey) { mutableStateOf(initialKey) }
    var revealed by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.settings,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back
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
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = GeminiMuted
                )
                Spacer(Modifier.height(6.dp))

                AppLanguage.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLanguageChange(option) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = language == option,
                            onClick = { onLanguageChange(option) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = GeminiBlue,
                                unselectedColor = GeminiMuted
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when (option) {
                                AppLanguage.SYSTEM -> strings.systemLanguage
                                AppLanguage.RUSSIAN -> strings.russian
                                AppLanguage.ENGLISH -> strings.english
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = GeminiText
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it.trim() },
                    label = { Text(strings.apiKey) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    visualTransformation = if (revealed) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { revealed = !revealed }) {
                            Icon(
                                imageVector = if (revealed) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (revealed) {
                                    strings.hideKey
                                } else {
                                    strings.showKey
                                }
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GeminiSurface.copy(alpha = 0.92f),
                        unfocusedContainerColor = GeminiSurface.copy(alpha = 0.92f),
                        focusedBorderColor = GeminiBlue,
                        unfocusedBorderColor = GeminiOutline,
                        focusedLabelColor = GeminiBlue,
                        unfocusedLabelColor = GeminiMuted,
                        cursorColor = GeminiBlue,
                        focusedTextColor = GeminiText,
                        unfocusedTextColor = GeminiText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { onSave(key.trim()) },
                    enabled = key.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GeminiButton,
                        contentColor = OnGeminiButton
                    )
                ) {
                    Text(strings.save, style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
