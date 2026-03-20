package com.example.openfox.config

import android.content.Context
import android.content.SharedPreferences

/**
 * AI 配置管理器
 *
 * 职责：
 * 1. 管理 AI API 的 URL、Key、模型配置
 * 2. 提供预设配置（DeepSeek、Code Relay）
 * 3. 支持 TTS（语音合成）开关配置
 *
 * 存储：SharedPreferences
 */
object AIConfigManager {
    private const val PREFS_NAME = Constants.Preference.AI_CONFIG
    private const val KEY_API_URL = "api_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_ENABLED = "ai_enabled"
    private const val KEY_PRESET = "api_preset"
    private const val KEY_CUSTOM_MODEL = "custom_model"
    private const val KEY_TTS_ENABLED = "tts_enabled"
    private const val KEY_TTS_AUTO_PLAY = "tts_auto_play"

    /**
     * API 预设枚举
     * 提供常用的 AI 服务配置
     * 注意：API Key 需要用户自行填写
     */
    enum class Preset(
        val displayName: String,  // 显示名称
        val url: String,          // API 地址
        val model: String,        // 模型名称
    ) {
        // DeepSeek API
        DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1/chat/completions", "deepseek-chat"),
        // OpenAI API
        OPENAI("OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
        // 自定义配置
        CUSTOM("自定义", "", "")
    }

    private lateinit var prefs: SharedPreferences

    /**
     * 初始化
     */
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // ========== API 配置 ==========

    /** API 地址（自定义模式使用） */
    var apiUrl: String
        get() = prefs.getString(KEY_API_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_URL, value).apply()

    /** API 密钥 */
    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value).apply()

    /** AI 功能总开关 */
    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** 当前预设 */
    var preset: Preset
        get() {
            val name = prefs.getString(KEY_PRESET, Preset.DEEPSEEK.name) ?: Preset.DEEPSEEK.name
            return try {
                Preset.valueOf(name)
            } catch (e: Exception) {
                Preset.DEEPSEEK
            }
        }
        set(value) = prefs.edit().putString(KEY_PRESET, value.name).apply()

    /** 自定义模型名称（自定义模式使用） */
    var customModel: String
        get() = prefs.getString(KEY_CUSTOM_MODEL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_MODEL, value).apply()

    // ========== TTS 配置 ==========

    /** TTS 语音合成开关 */
    var isTtsEnabled: Boolean
        get() = prefs.getBoolean(KEY_TTS_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_TTS_ENABLED, value).apply()

    /** TTS 自动播放开关（AI 回复生成后自动播报） */
    var isTtsAutoPlay: Boolean
        get() = prefs.getBoolean(KEY_TTS_AUTO_PLAY, true)
        set(value) = prefs.edit().putBoolean(KEY_TTS_AUTO_PLAY, value).apply()

    // ========== 辅助方法 ==========

    /**
     * 检查 AI 是否已配置
     * 需要同时满足：URL、模型、API Key 都不为空
     */
    fun isConfigured(): Boolean {
        return getEffectiveUrl().isNotBlank() && getEffectiveModel().isNotBlank() && apiKey.isNotBlank()
    }

    /**
     * 获取实际使用的 API URL
     * 根据预设返回对应的 URL，或自定义 URL
     */
    fun getEffectiveUrl(): String {
        return when (preset) {
            Preset.DEEPSEEK -> Preset.DEEPSEEK.url
            Preset.OPENAI -> Preset.OPENAI.url
            Preset.CUSTOM -> apiUrl
        }
    }

    /**
     * 获取实际使用的模型名称
     * 根据预设返回对应的模型，或自定义模型
     */
    fun getEffectiveModel(): String {
        return when (preset) {
            Preset.DEEPSEEK -> Preset.DEEPSEEK.model
            Preset.OPENAI -> Preset.OPENAI.model
            Preset.CUSTOM -> customModel
        }
    }
}
