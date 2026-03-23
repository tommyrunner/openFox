package com.example.openfox.manager

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.openfox.config.Constants
import com.example.openfox.model.PermissionsStatus
import com.example.openfox.service.KeepAliveService
import com.example.openfox.service.NotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 应用状态管理器
 *
 * 核心职责：
 * 1. 管理应用权限状态（通知监听、悬浮窗）
 * 2. 管理服务运行状态
 * 3. 提供权限设置界面跳转
 * 4. 追踪 NotificationListener 连接状态
 * 5. 提供 NotificationListener 重新绑定能力
 *
 * 使用 StateFlow 实现响应式状态更新
 */
object AppState {

    const val CHANNEL_ID = Constants.Notification.SERVICE_CHANNEL_ID
    const val NOTIFICATION_ID = Constants.Notification.SERVICE_NOTIFICATION_ID

    var isNotificationPermissionGranted = false
    var isOverlayPermissionGranted = false

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _permissionsStatus = MutableStateFlow(PermissionsStatus(false, false, false))
    val permissionsStatus: StateFlow<PermissionsStatus> = _permissionsStatus.asStateFlow()

    private var isNotificationListenerConnected = false

    /**
     * 检查并更新权限状态
     *
     * @return 当前权限状态
     */
    fun checkPermissions(context: Context): PermissionsStatus {
        val notificationEnabled = isNotificationListenerEnabled(context)
        val overlayEnabled = Settings.canDrawOverlays(context)

        isNotificationPermissionGranted = notificationEnabled
        isOverlayPermissionGranted = overlayEnabled

        val status = PermissionsStatus(
            notificationEnabled = notificationEnabled,
            overlayEnabled = overlayEnabled,
            allGranted = notificationEnabled && overlayEnabled
        )
        _permissionsStatus.value = status
        return status
    }

    /**
     * 检查通知监听权限是否授予
     * 通过检查 enabled_notification_listeners 设置实现
     */
    private fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        val listenerId = ComponentName(context, NotificationService::class.java).flattenToString()
        return enabledListeners?.contains(listenerId) == true
    }

    /**
     * 检查 NotificationListener 是否已连接
     */
    fun isNotificationListenerConnected(): Boolean = isNotificationListenerConnected

    /**
     * 设置 NotificationListener 连接状态
     */
    fun setNotificationListenerConnected(connected: Boolean) {
        isNotificationListenerConnected = connected
    }

    /**
     * 打开通知权限设置页面
     */
    fun openNotificationPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        context.startActivity(intent)
    }

    /**
     * 打开悬浮窗权限设置页面
     */
    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        intent.data = Uri.parse("package:${context.packageName}")
        context.startActivity(intent)
    }

    /**
     * 启动前台服务
     * Android 8.0+ 需要使用 startForegroundService
     */
    fun startService(context: Context) {
        val intent = Intent(context, KeepAliveService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        _isServiceRunning.value = true
    }

    /**
     * 停止前台服务
     */
    fun stopService(context: Context) {
        val intent = Intent(context, KeepAliveService::class.java)
        context.stopService(intent)
        _isServiceRunning.value = false
    }

    /**
     * 手动设置服务运行状态
     */
    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    /**
     * 强制重新绑定 NotificationListenerService
     *
     * Android 的 NotificationListenerService 由系统管理，权限开启后不一定立即绑定。
     * 通过禁用再启用组件，可以触发系统重新绑定服务，解决权限已开启但监听不工作的问题。
     *
     * @param context 上下文
     * @param onComplete 重新绑定完成后的回调（可选）
     */
    fun rebindNotificationListener(context: Context, onComplete: (() -> Unit)? = null) {
        if (!isNotificationPermissionGranted) {
            return
        }

        val componentName = ComponentName(context, NotificationService::class.java)
        val packageManager = context.packageManager

        try {
            packageManager.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )

            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    packageManager.setComponentEnabledSetting(
                        componentName,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP
                    )
                    onComplete?.invoke()
                } catch (_: Exception) {
                }
            }, 500)

        } catch (_: Exception) {
        }
    }

    /**
     * 打开微信应用
     */
    fun openWeChat(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage("com.tencent.mm")
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage("com.tencent.mm")

        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }
}