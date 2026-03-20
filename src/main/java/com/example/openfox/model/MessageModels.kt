package com.example.openfox.model

/**
 * 消息来源枚举
 * - CHAT_APP: 来自已选择的聊天应用（微信、QQ等）
 * - SYSTEM: 来自系统通知
 */
enum class MessageSource {
    CHAT_APP,
    SYSTEM
}

/**
 * 微信消息（用于 UI 展示）
 *
 * @param sender 发送者名称
 * @param content 消息内容
 * @param timestamp 时间戳
 * @param aiReply AI 回复内容
 * @param isProcessing 是否正在处理（AI 生成中）
 * @param packageName 来源应用包名
 * @param source 消息来源（聊天应用/系统通知）
 */
data class WeChatMessage(
    val sender: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val aiReply: String? = null,
    val isProcessing: Boolean = false,
    val packageName: String = "",
    val source: MessageSource = MessageSource.CHAT_APP
)

/**
 * 聊天消息（用于存储）
 *
 * @param content 消息内容
 * @param timestamp 时间戳
 * @param isFromMe 是否为用户发送
 * @param aiReply AI 回复内容
 */
data class ChatMessage(
    val content: String,
    val timestamp: Long,
    val isFromMe: Boolean = false,
    val aiReply: String? = null
)

/**
 * 聊天历史（用于持久化存储）
 *
 * @param packageName 应用包名
 * @param sender 发送者名称
 * @param messages 消息列表
 */
data class ChatHistory(
    val packageName: String,
    val sender: String,
    val messages: MutableList<ChatMessage> = mutableListOf()
) {
    fun toJson(): org.json.JSONObject {
        val json = org.json.JSONObject()
        json.put("packageName", packageName)
        json.put("sender", sender)
        val messagesArray = org.json.JSONArray()
        messages.forEach { msg ->
            val msgJson = org.json.JSONObject()
            msgJson.put("content", msg.content)
            msgJson.put("timestamp", msg.timestamp)
            msgJson.put("isFromMe", msg.isFromMe)
            msgJson.put("aiReply", msg.aiReply ?: "")
            messagesArray.put(msgJson)
        }
        json.put("messages", messagesArray)
        return json
    }

    companion object {
        fun fromJson(json: org.json.JSONObject): ChatHistory {
            val packageName = json.getString("packageName")
            val sender = json.getString("sender")
            val messagesArray = json.getJSONArray("messages")
            val messages = mutableListOf<ChatMessage>()

            for (i in 0 until messagesArray.length()) {
                val msgJson = messagesArray.getJSONObject(i)
                messages.add(
                    ChatMessage(
                        content = msgJson.getString("content"),
                        timestamp = msgJson.getLong("timestamp"),
                        isFromMe = msgJson.optBoolean("isFromMe", false),
                        aiReply = msgJson.optString("aiReply").takeIf { it.isNotEmpty() }
                    )
                )
            }
            return ChatHistory(packageName, sender, messages)
        }
    }
}

data class PermissionsStatus(
    val notificationEnabled: Boolean,
    val overlayEnabled: Boolean,
    val allGranted: Boolean
)

data class ChatApp(
    val packageName: String,
    val name: String,
    val isSelected: Boolean = false
)
