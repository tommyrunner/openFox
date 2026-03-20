package com.example.openfox.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.model.ChatApp
import com.example.openfox.ui.theme.OpenFoxTheme

/**
 * 应用选择界面
 *
 * 功能：
 * 1. 显示支持的聊天应用列表（微信、QQ、微博等）
 * 2. 允许用户勾选要监听的应用
 * 3. 提供系统消息开关（监听非聊天应用通知）
 * 4. 保存选择结果到 ChatAppConfig
 */
@OptIn(ExperimentalMaterial3Api::class)
class AppSelectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            OpenFoxTheme {
                var apps by remember { 
                    mutableStateOf(ChatAppConfig.getAllAppsWithStatus()) 
                }
                var systemMessageEnabled by remember {
                    mutableStateOf(ChatAppConfig.isSystemMessageEnabled())
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("选择应用") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                }
                            },
                            actions = {
                                TextButton(onClick = {
                                    apps.forEach { app ->
                                        ChatAppConfig.setAppSelected(app.packageName, app.isSelected, this@AppSelectionActivity)
                                    }
                                    ChatAppConfig.setSystemMessageEnabled(systemMessageEnabled, this@AppSelectionActivity)
                                    finish()
                                }) {
                                    Text("完成")
                                }
                            }
                        )
                    }
                ) { paddingValues ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { systemMessageEnabled = !systemMessageEnabled }
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "系统消息",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = "监听系统通知（非聊天消息）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = systemMessageEnabled,
                                    onCheckedChange = { systemMessageEnabled = it }
                                )
                            }
                            HorizontalDivider()
                            Text(
                                text = "选择要监听的聊天应用",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                            HorizontalDivider()
                        }
                        
                        items(apps) { app ->
                            AppSelectionItem(
                                app = app,
                                onToggle = { enabled ->
                                    apps = apps.map { 
                                        if (it.packageName == app.packageName) {
                                            it.copy(isSelected = enabled)
                                        } else it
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

@Composable
private fun AppSelectionItem(
    app: ChatApp,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!app.isSelected) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Checkbox(
            checked = app.isSelected,
            onCheckedChange = onToggle
        )
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}
