package com.example.openfox.config

import android.content.Context
import android.content.SharedPreferences

/**
 * TTS 配置管理器
 *
 * 职责：
 * 1. 管理 TTS 预设选择（讯飞）
 * 2. 管理 TTS API 的 AppID、Key、Secret 配置
 * 3. 提供 TTS 开关和自动播放配置
 *
 * 存储：SharedPreferences
 */
object TTSConfigManager {
    private const val PREFS_NAME = Constants.Preference.TTS_CONFIG
    private const val KEY_TTS_PRESET = "tts_preset"
    private const val KEY_XUNFEI_APP_ID = "xunfei_app_id"
    private const val KEY_XUNFEI_API_KEY = "xunfei_api_key"
    private const val KEY_XUNFEI_API_SECRET = "xunfei_api_secret"
    private const val KEY_TTS_ENABLED = "tts_enabled"
    private const val KEY_TTS_AUTO_PLAY = "tts_auto_play"

    /**
     * TTS 预设枚举
     */
    enum class Preset(
        val displayName: String  // 显示名称
    ) {
        XUNFEI("讯飞语音")
    }

    private lateinit var prefs: SharedPreferences

    /**
     * 初始化
     */
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // ========== 预设配置 ==========

    /** 当前 TTS 预设 */
    var ttsPreset: Preset
        get() {
            val name = prefs.getString(KEY_TTS_PRESET, Preset.XUNFEI.name) ?: Preset.XUNFEI.name
            return try {
                Preset.valueOf(name)
            } catch (e: Exception) {
                Preset.XUNFEI
            }
        }
        set(value) = prefs.edit().putString(KEY_TTS_PRESET, value.name).apply()

    // ========== 讯飞配置 ==========

    /** 讯飞 AppID */
    var xunfeiAppId: String
        get() = prefs.getString(KEY_XUNFEI_APP_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_XUNFEI_APP_ID, value).apply()

    /** 讯飞 API Key */
    var xunfeiApiKey: String
        get() = prefs.getString(KEY_XUNFEI_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_XUNFEI_API_KEY, value).apply()

    /** 讯飞 API Secret */
    var xunfeiApiSecret: String
        get() = prefs.getString(KEY_XUNFEI_API_SECRET, "") ?: ""
        set(value) = prefs.edit().putString(KEY_XUNFEI_API_SECRET, value).apply()

    // ========== TTS 功能开关 ==========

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
     * 检查讯飞 TTS 是否已配置
     */
    fun isConfigured(): Boolean {
        return xunfeiAppId.isNotBlank() && xunfeiApiKey.isNotBlank() && xunfeiApiSecret.isNotBlank()
    }
}