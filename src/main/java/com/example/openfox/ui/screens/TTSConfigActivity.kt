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
import androidx.compose.ui.unit.dp
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.TTSConfigManager
import com.example.openfox.config.TTSConfigManager.Preset
import com.example.openfox.ui.theme.OpenFoxTheme

@OptIn(ExperimentalMaterial3Api::class)
class TTSConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        TTSConfigManager.init(this)

        val initialPreset = TTSConfigManager.ttsPreset
        val initialTtsEnabled = TTSConfigManager.isTtsEnabled
        val initialXunfeiAppId = TTSConfigManager.xunfeiAppId
        val initialXunfeiApiKey = TTSConfigManager.xunfeiApiKey
        val initialXunfeiApiSecret = TTSConfigManager.xunfeiApiSecret

        setContent {
            OpenFoxTheme {
                var selectedPreset by remember { mutableStateOf(initialPreset) }
                var ttsEnabled by remember { mutableStateOf(initialTtsEnabled) }
                var xunfeiAppId by remember { mutableStateOf(initialXunfeiAppId) }
                var xunfeiApiKey by remember { mutableStateOf(initialXunfeiApiKey) }
                var xunfeiApiSecret by remember { mutableStateOf(initialXunfeiApiSecret) }
                var showApiKey by remember { mutableStateOf(false) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("语音播报配置") },
                            navigationIcon = {
                                IconButton(onClick = {
                                    TTSConfigManager.ttsPreset = selectedPreset
                                    TTSConfigManager.isTtsEnabled = ttsEnabled
                                    AIConfigManager.isTtsEnabled = ttsEnabled
                                    TTSConfigManager.xunfeiAppId = xunfeiAppId
                                    TTSConfigManager.xunfeiApiKey = xunfeiApiKey
                                    TTSConfigManager.xunfeiApiSecret = xunfeiApiSecret
                                    finish()
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                }
                            },
                            actions = {
                                TextButton(onClick = {
                                    TTSConfigManager.ttsPreset = selectedPreset
                                    TTSConfigManager.isTtsEnabled = ttsEnabled
                                    AIConfigManager.isTtsEnabled = ttsEnabled
                                    TTSConfigManager.xunfeiAppId = xunfeiAppId
                                    TTSConfigManager.xunfeiApiKey = xunfeiApiKey
                                    TTSConfigManager.xunfeiApiSecret = xunfeiApiSecret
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
                        Text(
                            text = "语音播报",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (!ttsEnabled) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { ttsEnabled = false }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "关闭",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (!ttsEnabled) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = "不启用语音播报",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = !ttsEnabled,
                                onClick = { ttsEnabled = false }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        listOf(Preset.XUNFEI).forEach { preset ->
                            val isSelected = selectedPreset == preset && ttsEnabled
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
                                        ttsEnabled = true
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
                                    Text(
                                        text = "讯飞语音合成",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        selectedPreset = preset
                                        ttsEnabled = true
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        if (ttsEnabled) {
                            when (selectedPreset) {
                                Preset.XUNFEI -> {
                                    Text(
                                        text = "讯飞语音配置",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )

                                    OutlinedTextField(
                                        value = xunfeiAppId,
                                        onValueChange = { xunfeiAppId = it },
                                        label = { Text("AppID") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = xunfeiApiKey,
                                        onValueChange = { xunfeiApiKey = it },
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
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = xunfeiApiSecret,
                                    onValueChange = { xunfeiApiSecret = it },
                                    label = { Text("API Secret") },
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
        }
    }
}