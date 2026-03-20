package com.example.openfox.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.manager.MessageStorage
import com.example.openfox.model.ChatHistory
import com.example.openfox.ui.theme.OpenFoxTheme
import java.text.SimpleDateFormat
import java.util.*

private const val SYSTEM_PACKAGE_NAME = "__SYSTEM__"

@OptIn(ExperimentalMaterial3Api::class)
class ChatListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val packageName = intent.getStringExtra("package_name") ?: ""
        val appName = intent.getStringExtra("app_name") ?: ""
        
        setContent {
            OpenFoxTheme {
                var refreshKey by remember { mutableIntStateOf(0) }
                
                val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            refreshKey++
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }
                
                var histories by remember(refreshKey) { 
                    mutableStateOf(
                        if (packageName == SYSTEM_PACKAGE_NAME) {
                            val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                            MessageStorage.getAllChatHistories().filter { it.packageName !in knownApps }
                        } else {
                            MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                        }
                    )
                }
                
                var historyToDelete by remember { mutableStateOf<ChatHistory?>(null) }
                var historyToBlacklist by remember { mutableStateOf<ChatHistory?>(null) }
                var blacklistConfirmStep by remember { mutableStateOf(0) }
                var showBlacklistAllConfirm by remember { mutableStateOf(false) }
                var showWhitelistDialog by remember { mutableStateOf(false) }
                var whitelistText by remember { mutableStateOf(ChatAppConfig.getWhitelistSender() ?: "") }

                val allHistoriesForSystem = if (packageName == SYSTEM_PACKAGE_NAME) {
                    val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                    val selectedPackages = ChatAppConfig.getSelectedPackages()
                    MessageStorage.getAllChatHistories().filter { 
                        it.packageName !in knownApps && it.packageName !in selectedPackages 
                    }
                } else {
                    MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                }

                LaunchedEffect(histories, refreshKey) {
                    histories = allHistoriesForSystem
                }

                if (historyToDelete != null) {
                    AlertDialog(
                        onDismissRequest = { historyToDelete = null },
                        title = { Text("确认删除") },
                        text = { Text("确定要删除与 ${historyToDelete!!.sender} 的聊天记录吗？") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    MessageStorage.clearHistory(this, historyToDelete!!.packageName, historyToDelete!!.sender)
                                    historyToDelete = null
                                    histories = if (packageName == SYSTEM_PACKAGE_NAME) {
                                        val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                                        MessageStorage.getAllChatHistories().filter { it.packageName !in knownApps }
                                    } else {
                                        MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("确定删除")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { historyToDelete = null }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (historyToBlacklist != null && blacklistConfirmStep == 1) {
                    AlertDialog(
                        onDismissRequest = { 
                            historyToBlacklist = null
                            blacklistConfirmStep = 0
                        },
                        title = { Text("加入黑名单") },
                        text = { Text("确定要将 ${historyToBlacklist!!.sender} 加入黑名单吗？") },
                        confirmButton = {
                            TextButton(
                                onClick = { blacklistConfirmStep = 2 }
                            ) {
                                Text("确定加入")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { 
                                historyToBlacklist = null
                                blacklistConfirmStep = 0
                            }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (historyToBlacklist != null && blacklistConfirmStep == 2) {
                    AlertDialog(
                        onDismissRequest = { 
                            historyToBlacklist = null
                            blacklistConfirmStep = 0
                        },
                        title = { Text("再次确认") },
                        text = { Text("加入黑名单后将不再监听此人的消息，确定要继续吗？") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    ChatAppConfig.addToBlacklist(historyToBlacklist!!.sender, this)
                                    historyToBlacklist = null
                                    blacklistConfirmStep = 0
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("确认加入")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { 
                                historyToBlacklist = null
                                blacklistConfirmStep = 0
                            }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (showBlacklistAllConfirm) {
                    AlertDialog(
                        onDismissRequest = { showBlacklistAllConfirm = false },
                        title = { Text("一键全拉黑") },
                        text = { Text("确定要将当前列表中的所有人加入黑名单吗？加入后将不再监听这些人的消息。") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val senders = histories.map { it.sender }.toSet()
                                    senders.forEach { sender ->
                                        ChatAppConfig.addToBlacklist(sender, this)
                                    }
                                    showBlacklistAllConfirm = false
                                    histories = if (packageName == SYSTEM_PACKAGE_NAME) {
                                        val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                                        MessageStorage.getAllChatHistories().filter { it.packageName !in knownApps }
                                    } else {
                                        MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("确定")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showBlacklistAllConfirm = false }) {
                                Text("取消")
                            }
                        }
                    )
                }

                if (showWhitelistDialog) {
                    AlertDialog(
                        onDismissRequest = { showWhitelistDialog = false },
                        title = { Text("设置只监听一人") },
                        text = {
                            Column {
                                Text("设置后只监听此人的消息，其他人的消息将不记录")
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = whitelistText,
                                    onValueChange = { whitelistText = it },
                                    label = { Text("输入对方昵称") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val sender = whitelistText.trim().ifEmpty { null }
                                    ChatAppConfig.setWhitelistSender(sender, this)
                                    showWhitelistDialog = false
                                }
                            ) {
                                Text("保存")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showWhitelistDialog = false }) {
                                Text("取消")
                            }
                        }
                    )
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(appName) },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                }
                            },
                            actions = {
                                if (packageName != SYSTEM_PACKAGE_NAME) {
                                    IconButton(onClick = { showBlacklistAllConfirm = true }) {
                                        Icon(Icons.Default.Info, contentDescription = "一键全拉黑")
                                    }
                                    IconButton(onClick = { showWhitelistDialog = true }) {
                                        Icon(Icons.Default.Add, contentDescription = "只监听一人")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                ) { paddingValues ->
                    val isSystemMessages = packageName == SYSTEM_PACKAGE_NAME
                    val blacklist = if (isSystemMessages) emptySet() else ChatAppConfig.getBlacklist()
                    val whitelistSender = if (isSystemMessages) null else ChatAppConfig.getWhitelistSender()
                    val isWhitelistEnabled = if (isSystemMessages) false else ChatAppConfig.isWhitelistEnabled()
                    
                    val normalHistories = if (isSystemMessages) {
                        histories
                    } else {
                        histories.filter { it.sender !in blacklist && (!isWhitelistEnabled || it.sender == whitelistSender) }
                    }
                    val blacklistedHistories = if (isSystemMessages) emptyList() else histories.filter { it.sender in blacklist }
                    val otherHistories = if (isSystemMessages || !isWhitelistEnabled) emptyList() else histories.filter { it.sender != whitelistSender && it.sender !in blacklist }

                    if (histories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("暂无聊天记录", style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (normalHistories.isNotEmpty()) {
                                items(normalHistories.sortedByDescending { it.messages.lastOrNull()?.timestamp ?: 0 }) { history ->
                                    ChatHistoryCard(
                                        history = history,
                                        isBlacklisted = false,
                                        isWhitelisted = isWhitelistEnabled && history.sender == whitelistSender,
                                        refreshKey = refreshKey,
                                        onClick = { 
                                            startActivity(android.content.Intent(this@ChatListActivity, HistoryDetailActivity::class.java).apply {
                                                putExtra("package_name", history.packageName)
                                                putExtra("sender", history.sender)
                                            })
                                        },
                                        onLongClick = { historyToBlacklist = history }
                                    )
                                }
                            }

                            if (otherHistories.isNotEmpty()) {
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text(
                                        text = "其他（未监听）",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                items(otherHistories.sortedByDescending { it.messages.lastOrNull()?.timestamp ?: 0 }) { history ->
                                    ChatHistoryCard(
                                        history = history,
                                        isBlacklisted = false,
                                        isWhitelisted = false,
                                        refreshKey = refreshKey,
                                        onClick = { },
                                        onLongClick = { historyToBlacklist = history },
                                        enabled = false
                                    )
                                }
                            }

                            if (blacklistedHistories.isNotEmpty()) {
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text(
                                        text = "黑名单",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                items(blacklistedHistories.sortedByDescending { it.messages.lastOrNull()?.timestamp ?: 0 }) { history ->
                                    ChatHistoryCard(
                                        history = history,
                                        isBlacklisted = true,
                                        isWhitelisted = false,
                                        refreshKey = refreshKey,
                                        onClick = { 
                                            startActivity(android.content.Intent(this@ChatListActivity, HistoryDetailActivity::class.java).apply {
                                                putExtra("package_name", history.packageName)
                                                putExtra("sender", history.sender)
                                            })
                                        },
                                        onLongClick = { 
                                            ChatAppConfig.removeFromBlacklist(history.sender, this@ChatListActivity)
                                            histories = if (packageName == SYSTEM_PACKAGE_NAME) {
                                                val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                                                MessageStorage.getAllChatHistories().filter { it.packageName !in knownApps }
                                            } else {
                                                MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                                            }
                                        },
                                        onRemoveFromBlacklist = {
                                            ChatAppConfig.removeFromBlacklist(history.sender, this@ChatListActivity)
                                            histories = if (packageName == SYSTEM_PACKAGE_NAME) {
                                                val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
                                                MessageStorage.getAllChatHistories().filter { it.packageName !in knownApps }
                                            } else {
                                                MessageStorage.getAllChatHistories().filter { it.packageName == packageName }
                                            }
                                        },
                                        enabled = true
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

@Composable
private fun ChatHistoryCard(
    history: ChatHistory,
    isBlacklisted: Boolean,
    isWhitelisted: Boolean,
    refreshKey: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveFromBlacklist: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val lastMessage = history.messages.lastOrNull()
    val nickname = remember(refreshKey) { ChatAppConfig.getSenderNickname(history.sender) }
    val displayName = if (nickname != null) "${history.sender} ($nickname)" else history.sender

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isWhitelisted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isWhitelisted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isBlacklisted) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    lastMessage?.let {
                        Text(
                            text = formatTimestamp(it.timestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lastMessage?.content ?: "无消息",
                style = MaterialTheme.typography.bodySmall,
                color = if (isBlacklisted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textDecoration = if (isBlacklisted) TextDecoration.LineThrough else null
            )
            Text(
                text = "${history.messages.size} 条消息",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60 * 1000 -> "刚刚"
        diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} 分钟前"
        diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} 小时前"
        diff < 7 * 24 * 60 * 60 * 1000 -> "${diff / (24 * 60 * 60 * 1000)} 天前"
        else -> SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(timestamp))
    }
}
