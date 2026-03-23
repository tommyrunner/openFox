package com.example.openfox.ui.screens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.openfox.manager.AppState
import com.example.openfox.manager.FloatingWindowManager
import com.example.openfox.ui.theme.OpenFoxTheme
import com.example.openfox.ui.screens.HistoryDetailActivity
import com.example.openfox.ui.screens.ChatListActivity
import com.example.openfox.util.BatteryOptimization

/**
 * 主界面 Activity
 * 渲染 MainScreen composable
 */
class MainScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        context = this,
                        permissionsStatusFlow = AppState.permissionsStatus,
                        isServiceEnabledFlow = AppState.isServiceRunning,
                        onRequestNotificationPermission = {
                            AppState.openNotificationPermissionSettings(this)
                        },
                        onRequestOverlayPermission = {
                            AppState.openOverlayPermissionSettings(this)
                        },
                        onToggleService = { enabled ->
                            if (enabled) {
                                // 检查电池优化
                                val batteryStatus = BatteryOptimization.getBatteryStatus(this)
                                if (batteryStatus != BatteryOptimization.BatteryStatus.UNRESTRICTED) {
                                    BatteryOptimization.requestIgnoreBatteryOptimization(this)?.let {
                                        startActivity(it)
                                    }
                                }
                                // 启动服务
                                AppState.startService(this)
                                AppState.rebindNotificationListener(this)
                                // 显示悬浮窗
                                if (AppState.checkPermissions(this).overlayEnabled) {
                                    FloatingWindowManager.show(this)
                                }
                            } else {
                                // 停止服务
                                AppState.stopService(this)
                                FloatingWindowManager.hide()
                            }
                        },
                        onNavigateToSettings = {
                            startActivity(Intent(this, SettingsScreenActivity::class.java))
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppState.checkPermissions(this)
    }
}

/**
 * 设置界面 Activity
 * 包含：
 * - AI 配置
 * - 应用选择
 * - 人格选择
 * - 历史记录
 * - 防抖配置
 */
class SettingsScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SettingsScreen(
                        context = this,
                        onNavigateBack = { finish() },
                        onNavigateToHistory = {
                            startActivity(Intent(this, HistoryScreenActivity::class.java))
                        },
                        onNavigateToAiConfig = {
                            startActivity(Intent(this, AiConfigActivity::class.java))
                        },
                        onNavigateToAppSelection = {
                            startActivity(Intent(this, AppSelectionActivity::class.java))
                        },
                        onNavigateToAuthManagement = {
                            startActivity(Intent(this, AuthManagementActivity::class.java))
                        },
                        onNavigateToDebounceConfig = {
                            startActivity(Intent(this, DebounceConfigActivity::class.java))
                        },
                        onNavigateToPersonality = {
                            startActivity(Intent(this, PersonalitySelectionActivity::class.java))
                        },
                        onNavigateToTTSConfig = {
                            startActivity(Intent(this, com.example.openfox.ui.screens.TTSConfigActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * 人格选择界面 Activity
 */
class PersonalitySelectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PersonalitySelectionScreen(
                        context = this,
                        onNavigateBack = { finish() },
                        onNavigateToCustom = {
                            startActivity(Intent(this, CustomPersonalityActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * 自定义人格界面 Activity
 */
class CustomPersonalityActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CustomPersonalityScreen(
                        context = this,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}

/**
 * 历史记录总览界面 Activity
 */
class HistoryScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HistoryScreen(
                        context = this,
                        onNavigateBack = { finish() },
                        onNavigateToHistoryDetail = { packageName, sender ->
                            startActivity(Intent(this, HistoryDetailActivity::class.java).apply {
                                putExtra("package_name", packageName)
                                putExtra("sender", sender)
                            })
                        },
                        onNavigateToChatList = { packageName, appName ->
                            startActivity(Intent(this, ChatListActivity::class.java).apply {
                                putExtra("package_name", packageName)
                                putExtra("app_name", appName)
                            })
                        }
                    )
                }
            }
        }
    }
}
