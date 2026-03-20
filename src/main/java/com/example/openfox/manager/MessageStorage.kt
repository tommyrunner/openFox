package com.example.openfox.manager

import android.content.Context
import android.util.Log
import com.example.openfox.config.ChatAppConfig
import com.example.openfox.config.Constants
import com.example.openfox.model.ChatHistory
import com.example.openfox.model.ChatMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 消息存储管理
 *
 * 职责：
 * 1. 存储聊天历史到 SharedPreferences
 * 2. 提供对话上下文构建（用于 AI 回复）
 * 3. 管理每个联系人的消息列表
 *
 * 存储结构：
 * - 每个联系人一个 ChatHistory
 * - 每个 ChatHistory 包含多条 ChatMessage
 * - 超过 MAX_MESSAGES_PER_CHAT 时删除最旧消息
 */
object MessageStorage {
    private const val PREFS_NAME = Constants.Preference.MESSAGE_STORAGE
    private const val KEY_CHAT_HISTORIES = "chat_histories"

    // 每个联系人最大保存消息数
    private const val MAX_MESSAGES_PER_CHAT = 50

    // 内存缓存
    private var histories: MutableMap<String, ChatHistory> = mutableMapOf()
    private var isInitialized = false

    /**
     * 初始化存储
     * 从磁盘加载已保存的历史记录
     */
    fun init(context: Context) {
        if (isInitialized) return
        loadFromDisk(context)
        isInitialized = true
    }

    /**
     * 生成唯一键：包名 + 发送者
     */
    private fun generateKey(packageName: String, sender: String): String {
        return "${packageName}_$sender"
    }

    /**
     * 从磁盘加载历史记录
     */
    private fun loadFromDisk(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonString = prefs.getString(KEY_CHAT_HISTORIES, null) ?: return

            val jsonArray = org.json.JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val json = jsonArray.getJSONObject(i)
                val history = ChatHistory.fromJson(json)
                val key = generateKey(history.packageName, history.sender)
                histories[key] = history
            }
            android.util.Log.d("MessageStorage", "Loaded ${histories.size} chat histories")
        } catch (e: Exception) {
            android.util.Log.e("MessageStorage", "Error loading from disk", e)
        }
    }

    /**
     * 保存历史记录到磁盘
     */
    private fun saveToDisk(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonArray = org.json.JSONArray()

            histories.values.forEach { history ->
                jsonArray.put(history.toJson())
            }

            prefs.edit().putString(KEY_CHAT_HISTORIES, jsonArray.toString()).apply()
        } catch (e: Exception) {
            android.util.Log.e("MessageStorage", "Error saving to disk", e)
        }
    }

    /**
     * 添加消息
     * @param context 上下文
     * @param packageName 应用包名
     * @param sender 发送者名称
     * @param content 消息内容
     * @param isFromMe 是否为我发送的消息
     * @param aiReply AI 回复内容（可选）
     */
    fun addMessage(context: Context, packageName: String, sender: String, content: String, isFromMe: Boolean = false, aiReply: String? = null) {
        val key = generateKey(packageName, sender)
        val history = histories.getOrPut(key) {
            ChatHistory(packageName, sender)
        }

        history.messages.add(
            ChatMessage(
                content = content,
                timestamp = System.currentTimeMillis(),
                isFromMe = isFromMe,
                aiReply = aiReply
            )
        )

        // 超过最大消息数时移除最旧的消息
        if (history.messages.size > MAX_MESSAGES_PER_CHAT) {
            history.messages.removeAt(0)
        }

        saveToDisk(context)
    }

    /**
     * 更新 AI 回复
     * 追加到上一条用户消息
     */
    fun updateAiReply(context: Context, packageName: String, sender: String, aiReply: String) {
        val key = generateKey(packageName, sender)
        val history = histories[key] ?: return

        if (history.messages.isNotEmpty()) {
            val lastMessage = history.messages.last()
            val index = history.messages.indexOf(lastMessage)
            history.messages[index] = lastMessage.copy(aiReply = aiReply)
            saveToDisk(context)
        }
    }

    /** 获取某个联系人的聊天历史 */
    fun getChatHistory(packageName: String, sender: String): ChatHistory? {
        val key = generateKey(packageName, sender)
        return histories[key]
    }

    /** 获取所有聊天历史，按最新消息时间排序 */
    fun getAllChatHistories(): List<ChatHistory> {
        return histories.values.sortedByDescending { history ->
            history.messages.lastOrNull()?.timestamp ?: 0
        }
    }

    /**
     * 构建发送给 AI 的对话上下文
     *
     * 格式示例：
     * 【张三(小张)】:
     * 【2024-01-01 12:30:00】: 张三: 吃了没？
     * 【2024-01-01 12:30:05】: 张三: 怎么不说话？
     *
     * @param packageName 应用包名
     * @param sender 发送者名称
     * @param maxMessages 最多包含的消息数（默认10条）
     */
    fun getChatContext(packageName: String, sender: String, maxMessages: Int = 10): String {
        val history = getChatHistory(packageName, sender) ?: return ""
        val recentMessages = history.messages.takeLast(maxMessages)
        // 完整时间格式：年-月-日 时:分:秒
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())

        // 构建标题：名字(昵称)
        val nickname = ChatAppConfig.getSenderNickname(sender)
        val header = if (nickname.isNullOrBlank()) {
            "【$sender】:\n"
        } else {
            "【$sender($nickname)】:\n"
        }

        // 构建消息列表，格式：【时间】: 发送者: 消息内容
        val messagesText = recentMessages.joinToString("\n") { msg ->
            val time = dateFormat.format(java.util.Date(msg.timestamp))
            "【$time】: $sender: ${msg.content}"
        }

        return header + messagesText
    }

    /** 清除某个联系人的历史 */
    fun clearHistory(context: Context, packageName: String, sender: String) {
        val key = generateKey(packageName, sender)
        histories.remove(key)
        saveToDisk(context)
    }

    /** 清除所有历史 */
    fun clearAllHistory(context: Context) {
        histories.clear()
        saveToDisk(context)
    }

    /** 获取总消息数 */
    fun getTotalMessageCount(): Int {
        return histories.values.sumOf { it.messages.size }
    }
}
