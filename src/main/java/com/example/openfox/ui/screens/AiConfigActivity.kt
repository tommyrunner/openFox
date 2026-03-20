package com.example.openfox.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.ui.unit.dp
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.AIConfigManager.Preset
import com.example.openfox.ui.theme.OpenFoxTheme

@OptIn(ExperimentalMaterial3Api::class)
class AiConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val initialPreset = AIConfigManager.preset
        val initialAiEnabled = AIConfigManager.isEnabled
        val initialApiKey = AIConfigManager.apiKey
        val initialCustomUrl = AIConfigManager.apiUrl
        val initialCustomModel = AIConfigManager.customModel
        
        setContent {
            OpenFoxTheme {
                var selectedPreset by remember { mutableStateOf(initialPreset) }
                var aiEnabled by remember { mutableStateOf(initialAiEnabled) }
                var apiKey by remember { mutableStateOf(initialApiKey) }
                var customUrl by remember { mutableStateOf(initialCustomUrl) }
                var customModel by remember { mutableStateOf(initialCustomModel) }
                var showApiKey by remember { mutableStateOf(false) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("AI 配置") },
                            navigationIcon = {
                                IconButton(onClick = {
                                    AIConfigManager.preset = selectedPreset
                                    AIConfigManager.isEnabled = aiEnabled
                                    AIConfigManager.apiKey = apiKey
                                    AIConfigManager.apiUrl = customUrl
                                    AIConfigManager.customModel = customModel
                                    finish()
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                }
                            },
                            actions = {
                                TextButton(onClick = {
                                    AIConfigManager.preset = selectedPreset
                                    AIConfigManager.isEnabled = aiEnabled
                                    AIConfigManager.apiKey = apiKey
                                    AIConfigManager.apiUrl = customUrl
                                    AIConfigManager.customModel = customModel
                                    finish()
                                }) {
                                    Text("保存")
                                }
                            }
                        )
                    }
                ) { paddingValues ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (!aiEnabled) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { aiEnabled = false }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "关闭",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (!aiEnabled) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = "不启用 AI 配置",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = !aiEnabled,
                                onClick = { aiEnabled = false }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        listOf(Preset.DEEPSEEK, Preset.OPENAI, Preset.CUSTOM).forEach { preset ->
                            val isSelected = selectedPreset == preset && aiEnabled
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable {
                                        selectedPreset = preset
                                        aiEnabled = true
                                    }
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (preset != Preset.CUSTOM) {
                                        Text(
                                            text = preset.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        selectedPreset = preset
                                        aiEnabled = true
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (selectedPreset == Preset.CUSTOM) {
                            OutlinedTextField(
                                value = customUrl,
                                onValueChange = { customUrl = it },
                                label = { Text("API URL") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customModel,
                                onValueChange = { customModel = it },
                                label = { Text("模型名称") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Key") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                TextButton(onClick = { showApiKey = !showApiKey }) {
                                    Text(if (showApiKey) "隐藏" else "显示")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
