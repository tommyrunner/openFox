package com.example.openfox.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.openfox.manager.DebounceManager
import com.example.openfox.ui.theme.OpenFoxTheme

@OptIn(ExperimentalMaterial3Api::class)
class DebounceConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            OpenFoxTheme {
                var enabled by remember { mutableStateOf(DebounceManager.isEnabled()) }
                var delay by remember { mutableStateOf(DebounceManager.getDelay()) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("消息防抖设置") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                }
                            },
                            actions = {
                                TextButton(onClick = {
                                    DebounceManager.setEnabled(enabled, this@DebounceConfigActivity)
                                    DebounceManager.setDelay(delay, this@DebounceConfigActivity)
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
                            .padding(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { enabled = !enabled }
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "启用防抖",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = "避免短时间内重复触发AI回复",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { enabled = it }
                                )
                            }
                        }

                        if (enabled) {
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            Text(
                                text = "延迟时间: ${delay / 1000.0} 秒",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Slider(
                                value = delay.toFloat(),
                                onValueChange = { delay = it.toLong() },
                                valueRange = 500f..5000f,
                                steps = 9
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("0.5秒", style = MaterialTheme.typography.bodySmall)
                                Text("5秒", style = MaterialTheme.typography.bodySmall)
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text(
                                    text = "收到消息后，延迟${delay / 1000.0}秒再触发AI回复。如果此期间收到新消息，则重新计时。",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
