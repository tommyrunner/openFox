package com.example.openfox.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * 电池优化管理工具
 *
 * 职责：
 * 1. 检查应用是否在电池优化白名单中
 * 2. 提供跳转到电池优化设置页面的 Intent
 * 3. 管理 BatteryStatus 状态枚举
 *
 * Android 后台限制：
 * - 未加入白名单：锁屏后可能被系统杀死，无法接收消息
 * - 已加入白名单：可以在锁屏后正常运行
 */
object BatteryOptimization {

    /**
     * 检查是否已忽略电池优化
     * 使用 PowerManager.isIgnoringBatteryOptimizations() API
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * 获取电池优化状态
     * @return UNRESTRICTED（已开启白名单）或 RESTRICTED（未开启）
     */
    fun getBatteryStatus(context: Context): BatteryStatus {
        val ignoring = isIgnoringBatteryOptimizations(context)

        return if (ignoring) {
            BatteryStatus.UNRESTRICTED
        } else {
            BatteryStatus.RESTRICTED
        }
    }

    /**
     * 电池优化状态枚举
     * - UNRESTRICTED: 已加入白名单，锁屏后也能接收消息
     * - RESTRICTED: 未加入白名单，锁屏后可能收不到消息
     */
    enum class BatteryStatus(val desc: String) {
        UNRESTRICTED("已开启，锁屏后也能接收消息"),
        RESTRICTED("未开启，锁屏后可能收不到消息")
    }

    @SuppressLint("BatteryLife")
    fun requestIgnoreBatteryOptimization(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            null
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
