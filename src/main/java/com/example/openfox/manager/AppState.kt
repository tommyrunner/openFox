package com.example.openfox.manager

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.net.Uri
import com.example.openfox.config.Constants
import com.example.openfox.model.PermissionsStatus
import com.example.openfox.service.KeepAliveService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 应用状态管理器
 *
 * 职责：
 * 1. 管理应用权限状态（通知监听、悬浮窗）
 * 2. 管理服务运行状态
 * 3. 提供权限设置界面跳转
 * 4. 使用 StateFlow 实现响应式状态更新
 */
object AppState {
    // 通知渠道和通知ID（用于前台服务通知）
    const val CHANNEL_ID = Constants.Notification.SERVICE_CHANNEL_ID
    const val NOTIFICATION_ID = Constants.Notification.SERVICE_NOTIFICATION_ID

    // 权限状态标记
    var isNotificationPermissionGranted = false
    var isOverlayPermissionGranted = false

    // 服务运行状态（使用 StateFlow 实现响应式更新）
    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    // 权限状态（组合了通知和悬浮窗权限）
    private val _permissionsStatus = MutableStateFlow(PermissionsStatus(false, false, false))
    val permissionsStatus: StateFlow<PermissionsStatus> = _permissionsStatus.asStateFlow()

    /**
     * 检查并更新权限状态
     * @return 当前权限状态
     */
    fun checkPermissions(context: Context): PermissionsStatus {
        // 检查通知监听权限
        val notificationEnabled = isNotificationListenerEnabled(context)
        // 检查悬浮窗权限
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
        val listenerId = ComponentName(context, com.example.openfox.service.NotificationService::class.java).flattenToString()
        return enabledListeners?.contains(listenerId) == true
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
