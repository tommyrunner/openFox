package com.example.openfox.manager

import com.example.openfox.config.AIConfigManager
import com.example.openfox.model.MessageSource
import com.example.openfox.model.WeChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 消息状态管理器
 *
 * 核心功能：
 * 1. 管理当前正在处理的消息（_currentMessage）
 * 2. 管理消息历史记录（_messageHistory，最多保存100条）
 * 3. 使用 StateFlow 实现响应式状态更新，供 Compose UI 观察
 *
 * 工作流程：
 * 1. 收到新消息 -> setMessage() -> 更新 currentMessage 和 messageHistory
 * 2. AI 生成回复 -> updateAiReply() -> 更新 currentMessage 和 history 中的对应消息
 */
object MessageState {
    /** 当前正在处理的消息 */
    private val _currentMessage = MutableStateFlow<WeChatMessage?>(null)
    val currentMessage: StateFlow<WeChatMessage?> = _currentMessage.asStateFlow()

    /** 消息历史记录（最新消息在前，最多100条） */
    private val _messageHistory = MutableStateFlow<List<WeChatMessage>>(emptyList())
    val messageHistory: StateFlow<List<WeChatMessage>> = _messageHistory.asStateFlow()

    /**
     * 设置当前消息
     * 当收到新消息时调用，同时更新历史记录
     */
    fun setMessage(sender: String, content: String, packageName: String, source: MessageSource) {
        val isAiEnabled = AIConfigManager.isEnabled && AIConfigManager.isConfigured()
        val message = WeChatMessage(
            sender = sender,
            content = content,
            isProcessing = isAiEnabled,
            packageName = packageName,
            source = source
        )
        _currentMessage.value = message
        _messageHistory.value = listOf(message) + _messageHistory.value.take(99)
    }

    /**
     * 更新 AI 回复
     * AI 生成回复后调用，更新当前消息和历史记录中的对应消息
     */
    fun updateAiReply(reply: String) {
        val current = _currentMessage.value ?: return
        _currentMessage.value = current.copy(aiReply = reply, isProcessing = false)

        val history = _messageHistory.value.toMutableList()
        if (history.isNotEmpty()) {
            history[0] = history[0].copy(aiReply = reply, isProcessing = false)
            _messageHistory.value = history
        }
    }

    fun clear() {
        _currentMessage.value = null
    }
}
