package com.example.openfox.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.openfox.config.AIConfigManager
import com.example.openfox.manager.AppState
import com.example.openfox.manager.MessageState
import com.example.openfox.model.MessageSource
import com.example.openfox.model.PermissionsStatus
import com.example.openfox.model.WeChatMessage
import com.example.openfox.util.BatteryOptimization
import kotlinx.coroutines.flow.StateFlow

/**
 * 主界面
 *
 * 功能：
 * 1. 权限检查与引导（通知监听、悬浮窗）
 * 2. 服务启停控制（开启/停止监听按钮）
 * 3. 当前消息状态显示
 * 4. 消息历史展示（最新一条）
 * 5. 设置页面入口
 *
 * 状态依赖：
 * - permissionsStatusFlow: 权限状态（通知、悬浮窗）
 * - isServiceEnabledFlow: 服务运行状态
 * - messageHistory: 消息历史（来自 MessageState）
 */
@Composable
fun MainScreen(
    context: Context,
    permissionsStatusFlow: StateFlow<PermissionsStatus>,
    isServiceEnabledFlow: StateFlow<Boolean>,
    onRequestNotificationPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleService: (Boolean) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val permissionsStatus by permissionsStatusFlow.collectAsState()
    val isServiceEnabled by isServiceEnabledFlow.collectAsState()
    var showPermissionDialog by remember { mutableStateOf(!permissionsStatus.allGranted) }

    LaunchedEffect(permissionsStatus) {
        if (!permissionsStatus.allGranted) {
            showPermissionDialog = true
        }
    }

    if (showPermissionDialog && !permissionsStatus.allGranted) {
        PermissionDialogContent(
            context = context,
            permissionsStatus = permissionsStatus,
            onRequestNotificationPermission = {
                onRequestNotificationPermission()
            },
            onRequestOverlayPermission = {
                onRequestOverlayPermission()
            },
            onConfirm = {
                showPermissionDialog = false
            },
            onDismiss = {
                showPermissionDialog = false
            }
        )
    } else {
        MainContent(
            permissionsStatus = permissionsStatus,
            isServiceEnabled = isServiceEnabled,
            onToggleService = onToggleService,
            onNavigateToSettings = onNavigateToSettings,
            onRequestPermissions = {
                showPermissionDialog = true
            }
        )
    }
}

@Composable
private fun MainContent(
    permissionsStatus: PermissionsStatus,
    isServiceEnabled: Boolean,
    onToggleService: (Boolean) -> Unit,
    onNavigateToSettings: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val messageHistory by MessageState.messageHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Image(
            painter = painterResource(id = com.example.openfox.R.drawable.ic_fox),
            contentDescription = "Fox Icon",
            modifier = Modifier.size(80.dp),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "openFox",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        if (isServiceEnabled) Color(0xFF4CAF50) else Color(0xFFE53935),
                        CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isServiceEnabled) "运行中" else "已停止",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isServiceEnabled) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (permissionsStatus.allGranted) {
                    onToggleService(!isServiceEnabled)
                }
            },
            enabled = permissionsStatus.allGranted,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isServiceEnabled) Color(0xFFE53935) else Color(0xFF4CAF50),
                disabledContainerColor = Color(0xFF9E9E9E)
            )
        ) {
            Text(
                text = if (isServiceEnabled) "■ 停止监听" else "▶ 开启监听",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (!permissionsStatus.allGranted) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "请先授权所有权限",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(16.dp))

        if (messageHistory.isNotEmpty()) {
            val latestMessage = messageHistory.first()
            MessageCard(message = latestMessage, isSimplified = true, modifier = Modifier.fillMaxWidth())
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "等待新消息...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MessageCard(message: WeChatMessage, isSimplified: Boolean = false, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message.sender,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (message.source == MessageSource.SYSTEM) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "[系统]",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Text(
                    text = if (message.isProcessing) "处理中..." else "已完成",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (isSimplified) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (message.aiReply != null && !isSimplified) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "AI 回复：",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (message.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = message.aiReply,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 权限状态区域
 * 显示各项权限的授权状态
 */
@Composable
private fun PermissionStatusSection(
    permissionsStatus: PermissionsStatus,
    onRequestPermissions: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "权限状态",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 通知监听权限状态
                PermissionStatusItem(
                    title = "通知监听",
                    isGranted = permissionsStatus.notificationEnabled,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                // 悬浮窗权限状态
                PermissionStatusItem(
                    title = "悬浮窗",
                    isGranted = permissionsStatus.overlayEnabled,
                    modifier = Modifier.weight(1f)
                )
            }

            // 授权剩余权限按钮
            if (!permissionsStatus.allGranted) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("授权剩余权限")
                }
            }
        }
    }
}

/**
 * 权限状态项
 * 显示单个权限的授权状态
 */
@Composable
private fun PermissionStatusItem(
    title: String,
    isGranted: Boolean,
    modifier: Modifier = Modifier
) {
    // 根据授权状态选择颜色
    val backgroundColor = if (isGranted) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color(0xFFE53935).copy(alpha = 0.1f)
    val contentColor = if (isGranted) Color(0xFF4CAF50) else Color(0xFFE53935)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // 状态图标
        Icon(
            imageVector = if (isGranted) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 权限对话框内容
 * 首次进入或权限未授权时显示，引导用户授权
 */
@Composable
private fun PermissionDialogContent(
    context: Context,
    permissionsStatus: PermissionsStatus,
    onRequestNotificationPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val allGranted = permissionsStatus.notificationEnabled && permissionsStatus.overlayEnabled
    val batteryStatus = BatteryOptimization.getBatteryStatus(context)

    // 半透明背景
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 对话框标题
                Text(
                    text = "权限授权",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "使用本应用需要以下权限：",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 通知权限项
                PermissionDialogItem(
                    title = "通知监听权限",
                    description = "用于监听微信新消息通知",
                    isGranted = permissionsStatus.notificationEnabled,
                    onRequest = onRequestNotificationPermission
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 悬浮窗权限项
                PermissionDialogItem(
                    title = "悬浮窗权限",
                    description = "用于显示悬浮窗控制开关",
                    isGranted = permissionsStatus.overlayEnabled,
                    onRequest = onRequestOverlayPermission
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 电池优化权限项
                val isBatteryUnrestricted = batteryStatus == BatteryOptimization.BatteryStatus.UNRESTRICTED
                PermissionDialogItem(
                    title = "后台运行保护",
                    description = if (isBatteryUnrestricted) "已开启，锁屏后也能接收消息" else "未开启，锁屏后可能收不到消息",
                    isGranted = isBatteryUnrestricted,
                    onRequest = {
                        BatteryOptimization.requestIgnoreBatteryOptimization(context)?.let {
                            (context as? android.app.Activity)?.startActivity(it)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 操作按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 稍后按钮（权限未全部授权时显示）
                    if (!allGranted) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("稍后")
                        }
                    }

                    // 确认按钮
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        enabled = allGranted,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (allGranted) "开始使用" else "请完成授权")
                    }
                }
            }
        }
    }
}

/**
 * 权限对话框项
 * 显示单个权限的信息和授权按钮
 */
@Composable
private fun PermissionDialogItem(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit
) {
    // 边框颜色
    val borderColor = if (isGranted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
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
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 已授权显示勾号，否则显示授权按钮
        if (isGranted) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "已授权",
                tint = Color(0xFF4CAF50),
                modifier = Modifier
                    .size(24.dp)
                    .background(Color(0xFF4CAF50).copy(alpha = 0.1f), CircleShape)
                    .padding(4.dp)
            )
        } else {
            Button(
                onClick = onRequest,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("授权")
            }
        }
    }
}
