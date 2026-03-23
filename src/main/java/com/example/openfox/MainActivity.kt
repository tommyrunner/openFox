package com.example.openfox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.config.PersonalityConfig
import com.example.openfox.config.TTSConfigManager
import com.example.openfox.manager.AIService
import com.example.openfox.manager.AppState
import com.example.openfox.manager.DebounceManager
import com.example.openfox.manager.FloatingWindowManager
import com.example.openfox.manager.MessageStorage
import com.example.openfox.ui.screens.MainScreen
import com.example.openfox.ui.screens.SettingsScreenActivity
import com.example.openfox.ui.theme.OpenFoxTheme
import com.example.openfox.util.BatteryOptimization

/**
 * 应用主入口
 *
 * 职责：
 * 1. 初始化各模块配置（AI配置、人格配置、消息存储等）
 * 2. 启用边缘到边缘显示
 * 3. 检查权限状态
 * 4. 渲染主界面
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ========== 模块初始化 ==========
        // 初始化 AI 配置管理器
        AIConfigManager.init(this)
        // 初始化人格配置（从资源文件加载预定义人格）
        PersonalityConfig.init(this, resources)
        // 加载系统提示词（AI 回复规则）
        AIService.loadSystemPrompt(this)
        // 初始化聊天应用配置
        ChatAppConfig.init(this)
        // 初始化消息存储
        MessageStorage.init(this)
        // 初始化防抖管理器
        DebounceManager.init(this)
        // 初始化 TTS 配置管理器
        TTSConfigManager.init(this)

        // 启用边缘到边缘显示（沉浸式体验）
        enableEdgeToEdge()

        // 检查权限状态
        AppState.checkPermissions(this)

        setContent {
            OpenFoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        context = this@MainActivity,
                        permissionsStatusFlow = AppState.permissionsStatus,
                        isServiceEnabledFlow = AppState.isServiceRunning,
                        onRequestNotificationPermission = {
                            AppState.openNotificationPermissionSettings(this@MainActivity)
                        },
                        onRequestOverlayPermission = {
                            AppState.openOverlayPermissionSettings(this@MainActivity)
                        },
                        onToggleService = { enabled ->
                            if (enabled) {
                                val batteryStatus = BatteryOptimization.getBatteryStatus(this@MainActivity)
                                if (batteryStatus != BatteryOptimization.BatteryStatus.UNRESTRICTED) {
                                    BatteryOptimization.requestIgnoreBatteryOptimization(this@MainActivity)?.let {
                                        startActivity(it)
                                    }
                                }
                                AppState.startService(this@MainActivity)
                                AppState.rebindNotificationListener(this@MainActivity)
                                if (AppState.checkPermissions(this@MainActivity).overlayEnabled) {
                                    FloatingWindowManager.show(this@MainActivity)
                                }
                            } else {
                                AppState.stopService(this@MainActivity)
                                FloatingWindowManager.hide()
                            }
                        },
                        onNavigateToSettings = {
                            startActivity(Intent(this@MainActivity, SettingsScreenActivity::class.java))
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
