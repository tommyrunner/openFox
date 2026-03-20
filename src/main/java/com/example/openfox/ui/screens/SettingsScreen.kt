package com.example.openfox.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.AIConfigManager.Preset
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.config.PersonalityConfig
import com.example.openfox.manager.AppState
import com.example.openfox.manager.DebounceManager
import com.example.openfox.manager.MessageStorage
import com.example.openfox.model.ChatApp
import com.example.openfox.model.ChatHistory
import com.example.openfox.util.BatteryOptimization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    context: Context,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToAiConfig: () -> Unit = {},
    onNavigateToAppSelection: () -> Unit = {},
    onNavigateToAuthManagement: () -> Unit = {},
    onNavigateToDebounceConfig: () -> Unit = {},
    onNavigateToPersonality: () -> Unit = {},
    onNavigateToTTSConfig: () -> Unit = {}
) {
    val currentPreset = AIConfigManager.preset

    var selectedPreset by remember { mutableStateOf(currentPreset) }
    var apiKey by remember(currentPreset) {
        mutableStateOf(
            when (currentPreset) {
                Preset.CUSTOM -> AIConfigManager.apiKey
                else -> ""
            }
        )
    }
    var customUrl by remember(currentPreset) {
        mutableStateOf(AIConfigManager.getEffectiveUrl())
    }
    var customModel by remember(currentPreset) {
        mutableStateOf(
            when (currentPreset) {
                Preset.CUSTOM -> AIConfigManager.customModel
                else -> AIConfigManager.getEffectiveModel()
            }
        )
    }

    LaunchedEffect(selectedPreset) {
        when (selectedPreset) {
            Preset.DEEPSEEK -> {
                apiKey = ""
                customUrl = Preset.DEEPSEEK.url
                customModel = Preset.DEEPSEEK.model
            }
            Preset.OPENAI -> {
                apiKey = ""
                customUrl = Preset.OPENAI.url
                customModel = Preset.OPENAI.model
            }
            Preset.CUSTOM -> {
                customUrl = AIConfigManager.apiUrl.ifEmpty { "" }
                customModel = AIConfigManager.customModel.ifEmpty { "" }
                apiKey = AIConfigManager.apiKey.ifEmpty { "" }
            }
        }
    }
    var showApiKey by remember { mutableStateOf(false) }
    var saveSuccess by remember { mutableStateOf(false) }

    val currentPresets = listOf(Preset.DEEPSEEK, Preset.OPENAI, Preset.CUSTOM)

    var selectedAppsState by remember { mutableStateOf(ChatAppConfig.getAllAppsWithStatus()) }
    var systemMessageEnabled by remember { mutableStateOf(ChatAppConfig.isSystemMessageEnabled()) }

    var debounceEnabled by remember { mutableStateOf(DebounceManager.isEnabled()) }
    var debounceDelay by remember { mutableStateOf(DebounceManager.getDelay()) }

    var refreshKey by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val aiEnabled by remember(refreshKey) { mutableStateOf(AIConfigManager.isEnabled) }
    var ttsEnabled by remember(refreshKey) { mutableStateOf(AIConfigManager.isTtsEnabled) }
    val selectedAppsRefresh by remember(refreshKey) { mutableStateOf(ChatAppConfig.getAllAppsWithStatus()) }
    val systemMessageRefresh by remember(refreshKey) { mutableStateOf(ChatAppConfig.isSystemMessageEnabled()) }
    val debounceEnabledRefresh by remember(refreshKey) { mutableStateOf(DebounceManager.isEnabled()) }
    val debounceDelayRefresh by remember(refreshKey) { mutableStateOf(DebounceManager.getDelay()) }

    LaunchedEffect(Unit) {
        selectedAppsState = ChatAppConfig.getAllAppsWithStatus()
        systemMessageEnabled = ChatAppConfig.isSystemMessageEnabled()
        debounceEnabled = DebounceManager.isEnabled()
        debounceDelay = DebounceManager.getDelay()
    }

    LaunchedEffect(selectedAppsRefresh, systemMessageRefresh, debounceEnabledRefresh, debounceDelayRefresh, refreshKey) {
        selectedAppsState = selectedAppsRefresh
        systemMessageEnabled = systemMessageRefresh
        debounceEnabled = debounceEnabledRefresh
        debounceDelay = debounceDelayRefresh
        ttsEnabled = AIConfigManager.isTtsEnabled
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val aiConfigured = AIConfigManager.isConfigured()
                    SettingsItem(
                        title = "AI 配置",
                        subtitle = when {
                            !aiEnabled -> "已关闭"
                            !aiConfigured -> "未配置模型，请点击设置"
                            else -> "${AIConfigManager.preset.displayName} • 已开启"
                        },
                        showArrow = true,
                        onClick = onNavigateToAiConfig
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsItem(
                        title = "语音播报",
                        subtitle = if (ttsEnabled) "已开启" else "已关闭",
                        showArrow = true,
                        onClick = onNavigateToTTSConfig
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    val selectedCount = selectedAppsState.count { it.isSelected }
                    SettingsItem(
                        title = "应用管理",
                        subtitle = "已选择 $selectedCount 个应用",
                        showArrow = true,
                        onClick = onNavigateToAppSelection
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsItem(
                        title = "授权管理",
                        subtitle = "通知监听、悬浮窗等权限",
                        showArrow = true,
                        onClick = onNavigateToAuthManagement
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsItem(
                        title = "历史记录",
                        subtitle = "${MessageStorage.getTotalMessageCount()} 条消息",
                        showArrow = true,
                        onClick = { onNavigateToHistory() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsItem(
                        title = "消息防抖",
                        subtitle = if (debounceEnabled) "${debounceDelay / 1000.0}秒后触发" else "已关闭",
                        showArrow = true,
                        onClick = onNavigateToDebounceConfig
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsItem(
                        title = "人格配置",
                        subtitle = PersonalityConfig.getSelectedPersonality()?.name ?: "妲己",
                        showArrow = true,
                        onClick = onNavigateToPersonality
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsItem(
    title: String,
    subtitle: String,
    showStatus: Boolean = false,
    isEnabled: Boolean = false,
    showArrow: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showStatus) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            if (isEnabled) Color(0xFF4CAF50) else Color(0xFFE53935),
                            CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            if (showArrow) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AiConfigDialog(
    selectedPreset: Preset,
    onPresetSelected: (Preset) -> Unit,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    customUrl: String,
    onCustomUrlChange: (String) -> Unit,
    customModel: String,
    onCustomModelChange: (String) -> Unit,
    showApiKey: Boolean,
    onShowApiKeyChange: (Boolean) -> Unit,
    aiEnabled: Boolean,
    onAiEnabledChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentPresets = listOf(Preset.DEEPSEEK, Preset.OPENAI, Preset.CUSTOM)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI 配置") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (!aiEnabled) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable { onAiEnabledChange(false) }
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
                        onClick = { onAiEnabledChange(false) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                currentPresets.forEach { preset ->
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
                                onPresetSelected(preset)
                                onAiEnabledChange(true)
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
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
                                onPresetSelected(preset)
                                onAiEnabledChange(true)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (selectedPreset == Preset.CUSTOM) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = onCustomUrlChange,
                        label = { Text("API URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customModel,
                        onValueChange = onCustomModelChange,
                        label = { Text("模型名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = onApiKeyChange,
                    label = { Text("API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = selectedPreset == Preset.CUSTOM,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        if (selectedPreset == Preset.CUSTOM) {
                            TextButton(onClick = { onShowApiKeyChange(!showApiKey) }) {
                                Text(if (showApiKey) "隐藏" else "显示")
                            }
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave()
                onDismiss()
            }) {
                Text("完成")
            }
        }
    )
}

@Composable
private fun HistoryDialog(
    context: Context,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit
) {
    val histories = remember { MessageStorage.getAllChatHistories() }
    var showConfirmClear by remember { mutableStateOf(false) }
    var selectedHistory by remember { mutableStateOf<ChatHistory?>(null) }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("确认清空") },
            text = { Text("确定要清空所有聊天记录吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确定清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (selectedHistory != null) {
        ChatHistoryDetailDialog(
            history = selectedHistory!!,
            onDismiss = { selectedHistory = null },
            onClearHistory = {
                MessageStorage.clearHistory(context, selectedHistory!!.packageName, selectedHistory!!.sender)
                selectedHistory = null
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("聊天记录") },
            text = {
                if (histories.isEmpty()) {
                    Text("暂无聊天记录")
                } else {
                    LazyColumn {
                        items(histories) { history ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedHistory = history }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = history.sender,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${history.messages.size} 条消息",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (histories.isNotEmpty()) {
                    TextButton(
                        onClick = { showConfirmClear = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("清空全部")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("关闭")
                }
            }
        )
    }
}

@Composable
private fun ChatHistoryDetailDialog(
    history: ChatHistory,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(history.sender) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp)
            ) {
                items(history.messages.reversed()) { message ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = if (message.isFromMe) "我: ${message.content}" else "${history.sender}: ${message.content}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (message.isFromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        if (message.aiReply != null) {
                            Text(
                                text = "AI: ${message.aiReply}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onClearHistory,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("删除记录")
            }
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

@Composable
private fun DebounceConfigDialog(
    enabled: Boolean,
    delay: Long,
    onEnabledChange: (Boolean) -> Unit,
    onDelayChange: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var localDelay by remember { mutableStateOf(delay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("消息防抖设置") },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEnabledChange(!enabled) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("启用防抖")
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onEnabledChange(it) }
                    )
                }

                if (enabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "延迟时间: ${localDelay / 1000.0} 秒",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = localDelay.toFloat(),
                        onValueChange = { localDelay = it.toLong() },
                        onValueChangeFinished = { onDelayChange(localDelay) },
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "收到消息后，延迟${localDelay / 1000.0}秒再触发AI回复。如果此期间收到新消息，则重新计时。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        }
    )
}

@Composable
private fun AuthManagementDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    var permissionsStatus by remember { mutableStateOf(AppState.checkPermissions(context)) }
    val batteryStatus = remember { BatteryOptimization.getBatteryStatus(context) }
    val isBatteryUnrestricted = batteryStatus == BatteryOptimization.BatteryStatus.UNRESTRICTED

    LaunchedEffect(Unit) {
        permissionsStatus = AppState.checkPermissions(context)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("授权管理") },
        text = {
            Column {
                AuthStatusItem(
                    title = "通知监听权限",
                    isGranted = permissionsStatus.notificationEnabled,
                    description = if (permissionsStatus.notificationEnabled) "已授权" else "未授权，点击前往授权",
                    onClick = {
                        if (!permissionsStatus.notificationEnabled) {
                            AppState.openNotificationPermissionSettings(context)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                AuthStatusItem(
                    title = "悬浮窗权限",
                    isGranted = permissionsStatus.overlayEnabled,
                    description = if (permissionsStatus.overlayEnabled) "已授权" else "未授权，点击前往授权",
                    onClick = {
                        if (!permissionsStatus.overlayEnabled) {
                            AppState.openOverlayPermissionSettings(context)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                AuthStatusItem(
                    title = "后台运行保护",
                    isGranted = isBatteryUnrestricted,
                    description = if (isBatteryUnrestricted) "已开启" else "未开启，点击前往设置",
                    onClick = {
                        if (!isBatteryUnrestricted) {
                            BatteryOptimization.requestIgnoreBatteryOptimization(context)?.let {
                                (context as? android.app.Activity)?.startActivity(it)
                            }
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

@Composable
private fun AuthStatusItem(
    title: String,
    isGranted: Boolean,
    description: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .background(
                if (isGranted) Color(0xFF4CAF50).copy(alpha = 0.1f)
                else Color(0xFFFF9800).copy(alpha = 0.1f),
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (isGranted) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = if (isGranted) Color(0xFF4CAF50) else Color(0xFFFF9800)
        )
    }
}

@Composable
private fun AppSelectionDialog(
    apps: List<ChatApp>,
    systemMessageEnabled: Boolean,
    onSystemMessageToggle: (Boolean) -> Unit,
    onAppToggle: (ChatApp) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("应用管理") },
        text = {
            LazyColumn {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSystemMessageToggle(!systemMessageEnabled) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "系统消息",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "监听其他应用通知",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = systemMessageEnabled,
                            onCheckedChange = { onSystemMessageToggle(it) }
                        )
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }

                items(apps) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAppToggle(app) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = app.isSelected,
                            onCheckedChange = { onAppToggle(app) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        }
    )
}
