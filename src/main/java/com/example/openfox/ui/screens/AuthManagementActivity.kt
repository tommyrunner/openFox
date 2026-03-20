package com.example.openfox.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.openfox.manager.AppState
import com.example.openfox.ui.theme.OpenFoxTheme
import com.example.openfox.util.BatteryOptimization

@OptIn(ExperimentalMaterial3Api::class)
class AuthManagementActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            OpenFoxTheme {
                var permissionsStatus by remember { 
                    mutableStateOf(AppState.checkPermissions(this@AuthManagementActivity)) 
                }
                val batteryStatus = remember { BatteryOptimization.getBatteryStatus(this@AuthManagementActivity) }
                val isBatteryUnrestricted = batteryStatus == BatteryOptimization.BatteryStatus.UNRESTRICTED

                LaunchedEffect(Unit) {
                    permissionsStatus = AppState.checkPermissions(this@AuthManagementActivity)
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("授权管理") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                        Text(
                            text = "权限状态",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        AuthStatusCard(
                            title = "通知监听权限",
                            description = "读取微信等应用的消息通知",
                            isGranted = permissionsStatus.notificationEnabled,
                            onClick = {
                                AppState.openNotificationPermissionSettings(this@AuthManagementActivity)
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AuthStatusCard(
                            title = "悬浮窗权限",
                            description = "显示AI回复悬浮窗",
                            isGranted = permissionsStatus.overlayEnabled,
                            onClick = {
                                AppState.openOverlayPermissionSettings(this@AuthManagementActivity)
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "电池优化",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        AuthStatusCard(
                            title = "关闭电池优化",
                            description = "锁屏后也能接收消息",
                            isGranted = isBatteryUnrestricted,
                            onClick = {
                                if (!isBatteryUnrestricted) {
                                    BatteryOptimization.requestIgnoreBatteryOptimization(this@AuthManagementActivity)?.let {
                                        startActivity(it)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppState.checkPermissions(this@AuthManagementActivity)
    }
}

@Composable
private fun AuthStatusCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (isGranted) "已授权" else description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .padding(end = 8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = if (isGranted) Color(0xFF4CAF50) else Color(0xFFE53935)
                    ) {}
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
