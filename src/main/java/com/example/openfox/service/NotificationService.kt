package com.example.openfox.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.openfox.R
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.manager.AIService
import com.example.openfox.manager.AppState
import com.example.openfox.manager.DebounceManager
import com.example.openfox.manager.MessageState
import com.example.openfox.manager.MessageStorage
import com.example.openfox.model.MessageSource
import com.example.openfox.tts.XunFeiTTS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.regex.Pattern

/**
 * 消息内容清理工具
 *
 * 用于从通知文本中提取干净的对话内容
 * 处理微信等应用通知中的前缀（如 [2条]、发送者名字等）
 */
object MessageCleaner {
    private val notificationCountPattern = Pattern.compile("^\\[\\d+条?\\]\\s*")
    private val senderPrefixPattern = Pattern.compile("^[^:：]+[:：]\\s*")

    /**
     * 清理消息内容
     * 1. 去除通知数量前缀（如 [2条]、[3条通知]）
     * 2. 去除发送者前缀（如 "浪哥明:"、"浪哥明："）
     */
    fun cleanMessageContent(content: String): String {
        var cleaned = notificationCountPattern.matcher(content).replaceFirst("")
        cleaned = senderPrefixPattern.matcher(cleaned).replaceFirst("")
        return cleaned.trim()
    }

    /**
     * 仅清理通知数量前缀
     */
    fun cleanNotificationCount(content: String): String {
        return notificationCountPattern.matcher(content).replaceFirst("").trim()
    }
}

/**
 * 通知监听服务
 *
 * 核心功能：
 * 1. 监听系统通知，拦截聊天应用的消息
 * 2. 根据配置过滤消息（黑名单/白名单）
 * 3. 调用 AI 生成回复或触发 TTS 语音播报
 *
 * 工作机制：
 * - NotificationListenerService 由系统管理，当通知访问权限开启时自动绑定
 * - 通过 onListenerConnected/onListenerDisconnected 追踪连接状态
 * - 使用 rebindNotificationListener() 主动触发服务重新绑定，解决系统绑定延迟问题
 */
class NotificationService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val TAG = "NotificationService"
    }

    /**
     * NotificationListener 连接成功回调
     * 同步服务运行状态，初始化存储和防抖管理器
     */
    override fun onListenerConnected() {
        super.onListenerConnected()
        AppState.setServiceRunning(true)
        AppState.setNotificationListenerConnected(true)
        MessageStorage.init(this)
        DebounceManager.init(this)
        Log.i(TAG, "NotificationListener connected")
    }

    /**
     * NotificationListener 断开连接回调
     * 更新服务运行状态
     */
    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        AppState.setServiceRunning(false)
        AppState.setNotificationListenerConnected(false)
        Log.w(TAG, "NotificationListener disconnected")
    }

    /**
     * 通知 posted 时的回调
     *
     * @param sbn 被发布的状态栏通知
     */
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val pkg = sbn.packageName
        if (pkg == this.packageName) {
            return
        }

        val notification = sbn.notification
        val extras: Bundle = notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE)
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)

        val selectedPackages = ChatAppConfig.getSelectedPackages()
        val isKnownChatApp = ChatAppConfig.isKnownChatApp(pkg)
        val isSelectedChatApp = selectedPackages.contains(pkg)

        when {
            isSelectedChatApp -> {
                processChatAppMessage(pkg, title, text)
            }
            isKnownChatApp -> {
                // 已知聊天应用但未选择，忽略
            }
            else -> {
                if (ChatAppConfig.isSystemMessageEnabled()) {
                    processSystemMessage(pkg, title, text)
                }
            }
        }
    }

    /**
     * 获取应用显示名称
     * 用于系统消息（未知应用）的发送者显示
     */
    private fun getAppDisplayName(packageName: String): String {
        return ChatAppConfig.getAppName(packageName)
    }

    /**
     * 处理系统消息（来自非聊天应用的通知）
     *
     * @param packageName 包名
     * @param title 通知标题
     * @param text 通知正文
     */
    private fun processSystemMessage(packageName: String, title: String?, text: CharSequence?) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val sender = title ?: getAppDisplayName(packageName)
        val rawContent = text?.toString() ?: ""
        val content = MessageCleaner.cleanMessageContent(rawContent)

        if (content.isNotBlank()) {
            MessageStorage.addMessage(this, packageName, sender, content)
            MessageState.setMessage(sender, content, packageName, MessageSource.SYSTEM)

            if (DebounceManager.isEnabled()) {
                DebounceManager.onMessageReceived(packageName, sender)
                DebounceManager.processAfterDelay { pkg, senderName ->
                    processAiForMessage(pkg, senderName)
                }
            } else {
                processAiForMessage(packageName, sender)
            }
        }
    }

    /**
     * 处理聊天应用消息
     *
     * @param packageName 包名
     * @param title 通知标题（通常为发送者）
     * @param text 通知正文（消息内容）
     */
    private fun processChatAppMessage(packageName: String, title: String?, text: CharSequence?) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val sender = title ?: getAppDisplayName(packageName)
        val rawContent = text?.toString() ?: ""
        val content = MessageCleaner.cleanMessageContent(rawContent)

        if (content.isNotBlank()) {
            processIncomingMessage(sender, content, packageName)
        }
    }

    /**
     * 处理接收到的消息
     * 包含黑名单/白名单过滤逻辑
     *
     * @param sender 发送者名称
     * @param content 消息内容
     * @param packageName 应用包名
     */
    private fun processIncomingMessage(sender: String, content: String, packageName: String) {
        // 黑名单检查
        if (ChatAppConfig.isInBlacklist(sender)) {
            return
        }

        // 白名单检查
        if (ChatAppConfig.isWhitelistEnabled()) {
            val whitelistSender = ChatAppConfig.getWhitelistSender()
            if (sender != whitelistSender) {
                return
            }
        }

        MessageStorage.addMessage(this, packageName, sender, content)
        MessageState.setMessage(sender, content, packageName, MessageSource.CHAT_APP)

        if (DebounceManager.isEnabled()) {
            DebounceManager.onMessageReceived(packageName, sender)
            DebounceManager.processAfterDelay { pkg, senderName ->
                processAiForMessage(pkg, senderName)
            }
        } else {
            processAiForMessage(packageName, sender)
        }
    }

    /**
     * AI 消息处理入口
     * 根据 AI 配置决定：
     * - 有 AI 配置：调用 AI 生成回复
     * - 无 AI 配置但有 TTS：直接 TTS 播报消息内容
     *
     * @param packageName 包名
     * @param sender 发送者名称
     */
    private fun processAiForMessage(packageName: String, sender: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val hasAiConfig = AIConfigManager.isEnabled && AIConfigManager.isConfigured()

        if (hasAiConfig) {
            serviceScope.launch {
                try {
                    val context = MessageStorage.getChatContext(packageName, sender)
                    val reply = AIService.generateReplyWithContext(sender, context)
                    handleAiReply(packageName, sender, reply)
                } catch (e: Exception) {
                    Log.e(TAG, "Error generating AI reply", e)
                    handleTtsOnly(packageName, sender)
                }
            }
        } else {
            handleTtsOnly(packageName, sender)
        }
    }

    /**
     * 仅 TTS 播报（无 AI 时）
     * 直接播报「名字:内容」格式
     *
     * @param packageName 包名
     * @param sender 发送者名称
     */
    private fun handleTtsOnly(packageName: String, sender: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        if (!AIConfigManager.isTtsEnabled) {
            return
        }

        val message = MessageState.currentMessage.value
        val content = message?.content ?: return

        val textToSpeak = "「$sender」:$content"
        XunFeiTTS.speak(textToSpeak)
    }

    /**
     * 处理 AI 回复
     * 存储回复、显示通知、TTS 播报
     *
     * @param packageName 包名
     * @param sender 发送者名称
     * @param reply AI 回复内容
     */
    private fun handleAiReply(packageName: String, sender: String, reply: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        MessageStorage.updateAiReply(this, packageName, sender, reply)
        MessageState.updateAiReply(reply)
        showAiReplyNotification(sender, reply)

        if (AIConfigManager.isTtsEnabled && AIConfigManager.isTtsAutoPlay) {
            XunFeiTTS.speak(reply)
        }
    }

    /**
     * 显示 AI 回复通知
     *
     * @param sender 发送者名称
     * @param reply AI 回复内容
     */
    private fun showAiReplyNotification(sender: String, reply: String) {
        val manager = getSystemService(NotificationManager::class.java)
        val channelId = "ai_reply_channel"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "AI 回复通知",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val notification = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("来自 $sender 的消息")
                .setContentText("AI 智能回复：$reply")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("来自 $sender 的消息")
                .setContentText("AI 智能回复：$reply")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setAutoCancel(true)
                .build()
        }

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}