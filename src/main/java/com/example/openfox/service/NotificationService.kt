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
import com.example.openfox.config.TTSConfigManager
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
 * 消息通知监听服务
 *
 * Android NotificationListenerService 实现
 * 监听系统通知，拦截聊天应用的消息
 * 根据配置决定是否触发 AI 回复或 TTS 播报
 */
object MessageCleaner {
    // 匹配通知数量前缀，如 [2条] [3条通知]
    private val notificationCountPattern = Pattern.compile("^\\[\\d+条?\\]\\s*")
    // 匹配发送者前缀，如 "浪哥明:" "浪哥明: " "浪哥明："
    private val senderPrefixPattern = Pattern.compile("^[^:：]+[:：]\\s*")

    /**
     * 清理消息内容
     * 1. 去除通知数量前缀
     * 2. 去除发送者前缀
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
 * 核心职责：
 * 1. 监听已选聊天应用的通知
 * 2. 根据白名单/黑名单过滤消息
 * 3. 调用 AI 生成回复
 * 4. 控制 TTS 语音播报
 */
class NotificationService : NotificationListenerService() {

    // 用于协程作用域，在 IO 线程处理耗时操作
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        MessageStorage.init(this)
        DebounceManager.init(this)
        Log.d("notify", "NotificationListener connected")
    }

    /**
     * 通知 posted 时的回调
     * 这是消息拦截的入口点
     */
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // 服务未运行则忽略
        if (!AppState.isServiceRunning.value) {
            return
        }

        val pkg = sbn.packageName
        Log.d("notify", "package=$pkg")

        val selectedPackages = ChatAppConfig.getSelectedPackages()

        // 忽略自己的通知
        if (pkg == this.packageName) {
            return
        }

        // 判断应用类型并分别处理
        val isKnownChatApp = ChatAppConfig.isKnownChatApp(pkg)
        val isSelectedChatApp = selectedPackages.contains(pkg)

        when {
            // 已选择的聊天应用
            isSelectedChatApp -> {
                processChatAppMessage(pkg, sbn)
            }
            // 已知的聊天应用但未选择
            isKnownChatApp -> {
                Log.d("notify", "Known chat app but not selected, ignoring: $pkg")
            }
            // 其他应用（系统消息）
            else -> {
                if (ChatAppConfig.isSystemMessageEnabled()) {
                    processSystemMessage(pkg, sbn)
                } else {
                    Log.d("notify", "System messages disabled, ignoring: $pkg")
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
     */
    private fun processSystemMessage(packageName: String, sbn: StatusBarNotification) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val notification = sbn.notification
        val extras: Bundle = notification.extras

        val title = extras.getString(Notification.EXTRA_TITLE)
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)

        val sender = title ?: getAppDisplayName(packageName)
        val rawContent = text?.toString() ?: ""
        val content = MessageCleaner.cleanMessageContent(rawContent)

        if (content.isNotBlank()) {
            Log.d("notify", "System message from $sender: $content")
            MessageStorage.addMessage(this, packageName, sender, content)
            MessageState.setMessage(sender, content, packageName, MessageSource.SYSTEM)

            // 根据防抖配置决定处理时机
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
     * 从通知中提取发送者和内容，调用 processIncomingMessage
     */
    private fun processChatAppMessage(packageName: String, sbn: StatusBarNotification) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val notification = sbn.notification
        val extras: Bundle = notification.extras

        val title = extras.getString(Notification.EXTRA_TITLE)
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)

        Log.d("notify", "title=$title")
        Log.d("notify", "text=$text")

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
     */
    private fun processIncomingMessage(sender: String, content: String, packageName: String) {
        Log.d("notify", "Processing message from $sender ($packageName): $content")

        // 黑名单检查
        if (ChatAppConfig.isInBlacklist(sender)) {
            Log.d("notify", "Message from $sender is in blacklist, ignoring")
            return
        }

        // 白名单检查
        if (ChatAppConfig.isWhitelistEnabled()) {
            val whitelistSender = ChatAppConfig.getWhitelistSender()
            if (sender != whitelistSender) {
                Log.d("notify", "Whitelist enabled, $sender is not the whitelisted sender, ignoring")
                return
            }
        }

        // 存储消息并更新 UI 状态
        MessageStorage.addMessage(this, packageName, sender, content)
        MessageState.setMessage(sender, content, packageName, MessageSource.CHAT_APP)

        // 根据防抖配置决定处理时机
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
     */
    private fun processAiForMessage(packageName: String, sender: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        val hasAiConfig = AIConfigManager.isEnabled && AIConfigManager.isConfigured()

        if (hasAiConfig) {
            // 有 AI 配置，生成智能回复
            serviceScope.launch {
                try {
                    val context = MessageStorage.getChatContext(packageName, sender)
                    val reply = AIService.generateReplyWithContext(sender, context)
                    handleAiReply(packageName, sender, reply)
                } catch (e: Exception) {
                    Log.e("notify", "Error generating AI reply", e)
                    handleTtsOnly(packageName, sender)
                }
            }
        } else {
            // 无 AI 配置，检查是否需要 TTS 播报
            handleTtsOnly(packageName, sender)
        }
    }

    /**
     * 仅 TTS 播报（无 AI 时）
     * 直接播报「名字:内容」格式
     */
    private fun handleTtsOnly(packageName: String, sender: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        // 检查 TTS 是否开启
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
     */
    private fun handleAiReply(packageName: String, sender: String, reply: String) {
        if (!AppState.isServiceRunning.value) {
            return
        }

        // 更新存储和 UI 状态
        MessageStorage.updateAiReply(this, packageName, sender, reply)
        MessageState.updateAiReply(reply)

        // 显示 AI 回复通知
        showAiReplyNotification(sender, reply)

        // TTS 播报（如已开启自动播放）
        if (AIConfigManager.isTtsEnabled && AIConfigManager.isTtsAutoPlay) {
            XunFeiTTS.speak(reply)
        }
    }

    /**
     * 显示 AI 回复通知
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
