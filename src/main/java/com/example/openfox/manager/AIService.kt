package com.example.openfox.manager

import android.content.Context
import android.util.Log
import com.example.openfox.config.AIConfigManager
import com.example.openfox.config.PersonalityConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * AI 服务核心类
 *
 * 负责调用 AI API 生成回复消息
 * 支持多种 AI 模型（DeepSeek、通义千问等）
 * 使用协程进行异步网络请求
 */
object AIService {
    private const val TAG = "AIService"

    // OkHttp 客户端，配置 30 秒超时
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    // 系统提示词，从 raw 资源文件加载
    @Volatile
    private var systemPrompt: String? = null

    /**
     * 加载系统提示词
     * 从 res/raw/ai_prompt.md 文件读取，并拼接人格配置
     */
    fun loadSystemPrompt(context: Context) {
        if (systemPrompt == null) {
            try {
                // 加载核心规则
                val inputStream = context.resources.openRawResource(
                    context.resources.getIdentifier("ai_prompt", "raw", context.packageName)
                )
                val corePrompt = inputStream.bufferedReader().use { it.readText() }
                inputStream.close()

                // 拼接人格配置
                val selectedPersonality = PersonalityConfig.getSelectedPersonality()
                val personalitySection = if (selectedPersonality != null) {
                    """
                    |---
                    |
                    |# 🎭 人格配置
                    |
                    |## 👤 角色名称
                    |${selectedPersonality.name}
                    |
                    |${selectedPersonality.prompt}
                    """.trimMargin()
                } else {
                    ""
                }

                systemPrompt = corePrompt + personalitySection
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load system prompt", e)
                systemPrompt = "你是微信消息助手，请生成合适的回复。"
            }
        }
    }

    /**
     * 重新加载系统提示词（切换人格后调用）
     */
    fun reloadSystemPrompt(context: Context) {
        systemPrompt = null
        loadSystemPrompt(context)
    }

    private fun getSystemPrompt(): String {
        return systemPrompt ?: "你是微信消息助手，请生成合适的回复。"
    }

    // ========== 数据模型 ==========

    data class Message(
        val role: String,      // system/user/assistant
        val content: String     // 消息内容
    )

    data class ChatRequest(
        val model: String = "qwen-plus",
        val messages: List<Message>,
        val max_tokens: Int = 500,
        val temperature: Float = 0.7f
    )

    data class ChatResponse(
        val id: String?,
        val choices: List<Choice>?,
        val usage: Usage?,
        val message: String?,
        val error: JsonObject?
    )

    data class Choice(
        val message: Message?,
        val finish_reason: String?
    )

    data class Usage(
        val prompt_tokens: Int?,
        val completion_tokens: Int?,
        val total_tokens: Int?
    )

    // ========== 对外接口 ==========

    /**
     * 生成单条消息的 AI 回复
     * @param sender 发送者名称
     * @param messageContent 消息内容
     * @return AI 生成的回复文本
     */
    suspend fun generateReply(sender: String, messageContent: String): String = withContext(Dispatchers.IO) {
        val userMessage = buildString {
            append("收到来自「$sender」的消息：")
            append("\n\n")
            append("「$messageContent」")
            append("\n\n")
            append("请根据以上消息生成合适的回复：")
        }
        doChatRequest(userMessage, sender)
    }

    /**
     * 生成默认回复（当 AI 未配置或出错时使用）
     */
    fun generateDefaultReply(sender: String, messageContent: String): String {
        return "「$sender」的消息：$messageContent"
    }

    /**
     * 带上下文的 AI 回复生成
     * @param sender 发送者名称
     * @param context 对话历史上下文
     * @return AI 生成的回复文本
     */
    suspend fun generateReplyWithContext(sender: String, context: String): String = withContext(Dispatchers.IO) {
        if (context.isBlank()) {
            return@withContext generateDefaultReply(sender, "")
        }
        val userMessage = buildString {
            append("对话历史：")
            append("\n")
            append(context)
            append("\n\n")
            append("请根据以上对话历史，生成合适的回复：")
        }
        doChatRequest(userMessage, sender)
    }

    /**
     * 核心请求方法
     * 检查配置、发送请求、解析响应
     */
    private suspend fun doChatRequest(userMessage: String, sender: String): String {
        // 检查 AI 是否已配置
        if (!AIConfigManager.isConfigured()) {
            return generateDefaultReply(sender, "")
        }

        val apiUrl = AIConfigManager.getEffectiveUrl()
        val model = AIConfigManager.getEffectiveModel()

        if (apiUrl.isBlank() || model.isBlank()) {
            Log.e(TAG, "API URL or Model is empty")
            return generateDefaultReply(sender, "")
        }

        try {
            // 构建请求体
            val requestBody = ChatRequest(
                model = model,
                messages = listOf(
                    Message("system", getSystemPrompt()),
                    Message("user", userMessage)
                )
            )

            val jsonBody = gson.toJson(requestBody)
            val mediaType = "application/json".toMediaType()

            Log.d(TAG, "=== AI Request ===")
            Log.d(TAG, "API URL: $apiUrl")
            Log.d(TAG, "Model: $model")
            Log.d(TAG, "API Key: ${AIConfigManager.apiKey.take(10)}...")
            Log.d(TAG, "Request Body: $jsonBody")
            Log.d(TAG, "=================")

            // 发送 HTTP 请求
            val request = Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer ${AIConfigManager.apiKey}")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toRequestBody(mediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            Log.d(TAG, "Response code: ${response.code}")
            Log.d(TAG, "Response body: $responseBody")

            // 检查响应状态
            if (!response.isSuccessful) {
                Log.e(TAG, "API call failed: ${response.code} ${response.message}")
                return generateDefaultReply(sender, "")
            }

            if (responseBody.isBlank()) {
                return generateDefaultReply(sender, "")
            }

            // 解析响应
            val chatResponse = gson.fromJson(responseBody, ChatResponse::class.java)

            // 检查 API 错误
            chatResponse.error?.let { error ->
                val errorMsg = error.get("message")?.asString ?: "Unknown error"
                Log.e(TAG, "API error: $errorMsg")
                return generateDefaultReply(sender, "")
            }

            // 提取回复内容
            val reply = chatResponse.choices?.firstOrNull()?.message?.content?.trim()

            if (reply.isNullOrBlank()) {
                return generateDefaultReply(sender, "")
            }

            Log.d(TAG, "AI generated reply: $reply")
            return reply
        } catch (e: Exception) {
            Log.e(TAG, "Error calling AI API", e)
            return generateDefaultReply(sender, "")
        }
    }
}
