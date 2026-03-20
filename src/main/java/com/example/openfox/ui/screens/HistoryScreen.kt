package com.example.openfox.ui.screens

import android.content.Context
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.manager.MessageStorage
import com.example.openfox.model.ChatHistory
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    context: Context,
    onNavigateBack: () -> Unit,
    onNavigateToHistoryDetail: (String, String) -> Unit = { _, _ -> },
    onNavigateToChatList: (String, String) -> Unit = { _, _ -> }
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val histories by remember(refreshKey) { mutableStateOf(MessageStorage.getAllChatHistories()) }
    val appGroups = remember(histories) {
        val selectedPackages = ChatAppConfig.getSelectedPackages()
        val knownApps = ChatAppConfig.getKnownApps().map { it.packageName }.toSet()
        
        val selectedAppHistories = histories.filter { selectedPackages.contains(it.packageName) }
        val systemHistories = histories.filter { 
            !knownApps.contains(it.packageName) && !selectedPackages.contains(it.packageName) 
        }

        val chatAppGroups = selectedAppHistories.groupBy { it.packageName }
            .map { (packageName, chats) ->
                AppGroup(
                    packageName = packageName,
                    appName = ChatAppConfig.getAppName(packageName),
                    chatCount = chats.size,
                    lastMessageTime = chats.maxOfOrNull { chat ->
                        chat.messages.lastOrNull()?.timestamp ?: 0
                    } ?: 0,
                    isSystemMessage = false
                )
            }
            .sortedByDescending { it.lastMessageTime }

        val systemGroup = if (systemHistories.isNotEmpty()) {
            listOf(
                AppGroup(
                    packageName = SYSTEM_PACKAGE_NAME,
                    appName = "系统消息",
                    chatCount = systemHistories.size,
                    lastMessageTime = systemHistories.maxOfOrNull { chat ->
                        chat.messages.lastOrNull()?.timestamp ?: 0
                    } ?: 0,
                    isSystemMessage = true
                )
            )
        } else {
            emptyList()
        }

        chatAppGroups + systemGroup
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("确认清空") },
            text = { Text("确定要清空所有聊天记录吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        MessageStorage.clearAllHistory(context)
                        showClearConfirm = false
                        refreshKey++
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确定清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("历史记录") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (histories.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "清空全部",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        if (appGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无聊天记录",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(appGroups) { appGroup ->
                    AppGroupCard(
                        appGroup = appGroup,
                        onClick = { onNavigateToChatList(appGroup.packageName, appGroup.appName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppGroupCard(
    appGroup: AppGroup,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appGroup.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${appGroup.chatCount} 个对话",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (appGroup.lastMessageTime > 0) {
                    Text(
                        text = formatTimestamp(appGroup.lastMessageTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatListScreen(
    appName: String,
    histories: List<ChatHistory>,
    onNavigateBack: () -> Unit,
    onClearHistory: (ChatHistory) -> Unit,
    onNavigateToHistoryDetail: (String, String) -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(appName) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(histories.sortedByDescending { it.messages.lastOrNull()?.timestamp ?: 0 }) { history ->
                ChatHistoryCard(
                    history = history,
                    onClick = { onNavigateToHistoryDetail(history.packageName, history.sender) },
                    onLongClick = { showClearConfirm = true }
                )
            }
        }
    }
}

@Composable
private fun ChatHistoryCard(
    history: ChatHistory,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val lastMessage = history.messages.lastOrNull()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = history.sender,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (lastMessage != null) {
                    Text(
                        text = formatTimestamp(lastMessage.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lastMessage?.content ?: "",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${history.messages.size} 条消息",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatDetailScreen(
    history: ChatHistory,
    onNavigateBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("确认删除") },
            text = { Text("确定要删除与 ${history.sender} 的聊天记录吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                        onNavigateBack()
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(history.sender) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "删除记录",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            reverseLayout = true
        ) {
            items(history.messages.reversed()) { message ->
                MessageBubble(
                    content = message.content,
                    isFromMe = message.isFromMe,
                    timestamp = message.timestamp,
                    aiReply = message.aiReply
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    content: String,
    isFromMe: Boolean,
    timestamp: Long,
    aiReply: String?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isFromMe) Arrangement.End else Arrangement.Start
        ) {
            if (!isFromMe) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .padding(8.dp)
                )
            } else {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .padding(8.dp)
                )
            }
        }
        if (aiReply != null) {
            Text(
                text = "AI: $aiReply",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        Text(
            text = formatTimestamp(timestamp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

private data class AppGroup(
    val packageName: String,
    val appName: String,
    val chatCount: Int,
    val lastMessageTime: Long,
    val isSystemMessage: Boolean = false
)

private const val SYSTEM_PACKAGE_NAME = "__SYSTEM__"

private fun formatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
