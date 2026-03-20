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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.manager.MessageStorage
import com.example.openfox.model.ChatHistory
import com.example.openfox.model.ChatMessage
import com.example.openfox.ui.theme.OpenFoxTheme
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
class HistoryDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val packageName = intent.getStringExtra("package_name") ?: ""
        val sender = intent.getStringExtra("sender") ?: ""
        
        setContent {
            OpenFoxTheme {
                var showClearConfirm by remember { mutableStateOf(false) }
                var showRemoveBlacklistConfirm by remember { mutableStateOf(false) }
                var showAddBlacklistConfirm by remember { mutableStateOf(false) }
                var showNicknameDialog by remember { mutableStateOf(false) }
                var refreshKey by remember { mutableStateOf(0) }
                
                val history = remember(packageName, sender, refreshKey) {
                    MessageStorage.getChatHistory(packageName, sender)
                }

                if (history == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("聊天记录不存在")
                    }
                    return@OpenFoxTheme
                }

                if (showClearConfirm) {
                    AlertDialog(
                        onDismissRequest = { showClearConfirm = false },
                        title = { Text("确认删除") },
                        text = { Text("确定要删除与 ${history.sender} 的聊天记录吗？") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    MessageStorage.clearHistory(this, history.packageName, history.sender)
                                    showClearConfirm = false
                                    finish()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("确定删除")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showClearConfirm = false }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (showRemoveBlacklistConfirm) {
                    AlertDialog(
                        onDismissRequest = { showRemoveBlacklistConfirm = false },
                        title = { Text("解除黑名单") },
                        text = { Text("确定要解除 $sender 的黑名单吗？解除后将恢复监听此人的消息。") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    ChatAppConfig.removeFromBlacklist(sender, this)
                                    showRemoveBlacklistConfirm = false
                                    finish()
                                }
                            ) {
                                Text("确定")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRemoveBlacklistConfirm = false }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (showAddBlacklistConfirm) {
                    AlertDialog(
                        onDismissRequest = { showAddBlacklistConfirm = false },
                        title = { Text("加入黑名单") },
                        text = { Text("确定要将 $sender 加入黑名单吗？加入后将不再监听此人的消息。") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    ChatAppConfig.addToBlacklist(sender, this)
                                    showAddBlacklistConfirm = false
                                    finish()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("确定")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddBlacklistConfirm = false }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (showNicknameDialog) {
                    NicknameDialog(
                        currentNickname = ChatAppConfig.getSenderNickname(sender),
                        onDismiss = { showNicknameDialog = false },
                        onConfirm = { nickname ->
                            ChatAppConfig.setSenderNickname(sender, nickname, this)
                            showNicknameDialog = false
                            finish()
                        }
                    )
                }

                ChatHistoryDetailContent(
                    history = history,
                    onBack = { finish() },
                    onClearHistory = { showClearConfirm = true },
                    onRemoveFromBlacklist = { showRemoveBlacklistConfirm = true },
                    onAddToBlacklist = { showAddBlacklistConfirm = true },
                    onSetNickname = { showNicknameDialog = true }
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ChatHistoryDetailContent(
    history: ChatHistory,
    onBack: () -> Unit,
    onClearHistory: () -> Unit,
    onRemoveFromBlacklist: (() -> Unit)? = null,
    onAddToBlacklist: (() -> Unit)? = null,
    onSetNickname: (() -> Unit)? = null
) {
    val isBlacklisted = remember { ChatAppConfig.isInBlacklist(history.sender) }
    val nickname = remember { ChatAppConfig.getSenderNickname(history.sender) }
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }  
  
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (nickname != null) "${history.sender} ($nickname)" else history.sender) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (onSetNickname != null) {
                        IconButton(onClick = onSetNickname) {
                            Icon(
                                Icons.Default.Face,
                                contentDescription = "设置昵称"
                            )
                        }
                    }
                    if (isBlacklisted && onRemoveFromBlacklist != null) {
                        IconButton(onClick = onRemoveFromBlacklist) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "移除黑名单",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (!isBlacklisted && onAddToBlacklist != null) {
                        IconButton(onClick = onAddToBlacklist) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "加入黑名单"
                            )
                        }
                    }
                    IconButton(onClick = onClearHistory) {
                        Icon(Icons.Default.Delete, contentDescription = "删除记录", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { paddingValues ->
        if (history.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无消息", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(history.messages) { message ->
                    MessageItem(message = message, dateFormat = dateFormat)
                }
            }
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    dateFormat: SimpleDateFormat
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (message.isFromMe) "我" else "对方",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = dateFormat.format(Date(message.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message.content,
            style = MaterialTheme.typography.bodyMedium
        )
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun NicknameDialog(
    currentNickname: String?,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var nickname by remember { mutableStateOf(currentNickname ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置昵称") },
        text = {
            Column {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { newValue ->
                        if (newValue.length <= 8) {
                            nickname = newValue
                            errorMessage = null
                        }
                    },
                    label = { Text("昵称（2-8字）") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = if (errorMessage != null) {
                        { Text(errorMessage!!, color = MaterialTheme.colorScheme.error) }
                    } else null
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = nickname.trim()
                    when {
                        trimmed.length in 1..1 -> {
                            errorMessage = "昵称至少需要2个字"
                        }
                        trimmed.length > 8 -> {
                            errorMessage = "昵称不能超过8个字"
                        }
                        else -> {
                            onConfirm(trimmed.ifEmpty { null })
                        }
                    }
                }
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
