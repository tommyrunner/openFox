package com.example.openfox.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.example.openfox.MainActivity
import com.example.openfox.R
import com.example.openfox.config.Constants
import com.example.openfox.manager.AppState
import com.example.openfox.manager.FloatingWindowManager

/**
 * 应用保活前台服务
 *
 * 核心功能：
 * 1. 作为前台服务运行，确保应用在后台不被系统杀死
 * 2. 显示永久通知，提醒用户服务正在运行
 * 3. 管理悬浮窗的显示/隐藏
 * 4. 使用 AlarmManager 实现进程被杀死后的自动重启
 *
 * 工作机制：
 * - START_STICKY：服务被杀死后会自动重启
 * - onTaskRemoved：进程被移除时通过 AlarmManager 延迟 1 秒重启服务
 * - 前台通知：使用低优先级通知，避免打扰用户
 */
class KeepAliveService : Service() {

    companion object {
        const val CHANNEL_ID = Constants.Notification.KEEPALIVE_CHANNEL_ID
        const val NOTIFICATION_ID = Constants.Notification.KEEPALIVE_NOTIFICATION_ID
    }

    override fun onCreate() {
        super.onCreate()
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        AppState.setServiceRunning(true)

        if (FloatingWindowManager.canDraw(this)) {
            FloatingWindowManager.show(this)
            FloatingWindowManager.setEnabled(this, true)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (FloatingWindowManager.canDraw(this)) {
            FloatingWindowManager.show(this)
            FloatingWindowManager.setEnabled(this, true)
        }
        AppState.setServiceRunning(true)
        
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val restartIntent = Intent(applicationContext, KeepAliveService::class.java)
        
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        
        val pendingIntent = PendingIntent.getService(applicationContext, 1, restartIntent, flags)
        
        val alarmManager = getSystemService(AlarmManager::class.java)
        val triggerAt = SystemClock.elapsedRealtime() + 1000L
        alarmManager.setExact(AlarmManager.ELAPSED_REALTIME, triggerAt, pendingIntent)
        
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?) = null

    override fun onDestroy() {
        AppState.setServiceRunning(false)
        FloatingWindowManager.hide()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "微信助手后台运行"
            val channel = NotificationChannel(
                CHANNEL_ID,
                channelName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持微信助手在后台运行"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("微信助手")
                .setContentText("服务运行中，点击打开主界面")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("微信助手")
                .setContentText("服务运行中，点击打开主界面")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()
        }
    }
}
