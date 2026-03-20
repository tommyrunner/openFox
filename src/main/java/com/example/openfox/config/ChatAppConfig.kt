package com.example.openfox.config

import android.content.Context
import android.content.SharedPreferences
import com.example.openfox.model.ChatApp

/**
 * 聊天应用配置管理
 *
 * 职责：
 * 1. 管理已选择的聊天应用列表
 * 2. 管理黑名单/白名单（过滤特定发送者）
 * 3. 管理发送者昵称映射
 * 4. 判断应用类型（已知聊天应用 vs 系统消息）
 *
 * 存储：SharedPreferences
 */
object ChatAppConfig {
    private const val PREFS_NAME = Constants.Preference.CHAT_APPS_PREFS
    private const val KEY_SELECTED_APPS = "selected_apps"
    private const val KEY_SYSTEM_ENABLED = "system_message_enabled"
    private const val KEY_BLACKLIST = "blacklist"
    private const val KEY_WHITELIST_SENDER = "whitelist_sender"
    private const val KEY_SENDER_NICKNAMES = "sender_nicknames"

    // ========== 支持的聊天应用列表 ==========
    // 包名 + 显示名称
    val defaultApps = listOf(
        ChatApp("com.tencent.mm", "微信"),
        ChatApp("com.tencent.mobileqq", "QQ"),
        ChatApp("com.sina.weibo", "微博"),
        ChatApp("com.aliwangta", "钉钉"),
        ChatApp("com.tencent.wework", "企业微信"),
        ChatApp("com.ss.android.lark", "飞书"),
        ChatApp("com.slack", "Slack"),
        ChatApp("com.discord", "Discord"),
        ChatApp("com.whatsapp", "WhatsApp"),
        ChatApp("org.telegram.messenger", "Telegram"),
        ChatApp("com.facebook.orca", "Messenger"),
        ChatApp("jp.naver.line.android", "LINE")
    )

    // ========== 运行时状态 ==========
    private var selectedApps: MutableSet<String> = mutableSetOf("com.tencent.mm")
    private var systemMessageEnabled: Boolean = true
    private var blacklist: MutableSet<String> = mutableSetOf()
    private var whitelistSender: String? = null
    private var senderNicknames: MutableMap<String, String> = mutableMapOf()

    /**
     * 初始化配置
     * 从 SharedPreferences 加载已保存的配置
     */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 加载已选择的应用
        val saved = prefs.getStringSet(KEY_SELECTED_APPS, null)
        if (saved != null) {
            selectedApps = saved.toMutableSet()
        } else {
            // 默认选择微信
            selectedApps = mutableSetOf("com.tencent.mm")
        }

        // 加载系统消息开关
        systemMessageEnabled = prefs.getBoolean(KEY_SYSTEM_ENABLED, true)

        // 加载黑名单
        val savedBlacklist = prefs.getStringSet(KEY_BLACKLIST, null)
        if (savedBlacklist != null) {
            blacklist = savedBlacklist.toMutableSet()
        }

        // 加载白名单发送者
        whitelistSender = prefs.getString(KEY_WHITELIST_SENDER, null)

        // 加载昵称映射
        val savedNicknames = prefs.getString(KEY_SENDER_NICKNAMES, null)
        if (savedNicknames != null) {
            val nicknamesSet = org.json.JSONObject(savedNicknames)
            nicknamesSet.keys().forEach { key ->
                senderNicknames[key] = nicknamesSet.getString(key)
            }
        }

        save(context)
    }

    /**
     * 保存配置到 SharedPreferences
     */
    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nicknamesJson = org.json.JSONObject()
        senderNicknames.forEach { (key, value) ->
            nicknamesJson.put(key, value)
        }
        prefs.edit()
            .putStringSet(KEY_SELECTED_APPS, selectedApps)
            .putBoolean(KEY_SYSTEM_ENABLED, systemMessageEnabled)
            .putStringSet(KEY_BLACKLIST, blacklist)
            .putString(KEY_WHITELIST_SENDER, whitelistSender)
            .putString(KEY_SENDER_NICKNAMES, nicknamesJson.toString())
            .apply()
    }

    // ========== 应用选择 ==========

    /** 获取已选择的应用包名列表 */
    fun getSelectedPackages(): Set<String> = selectedApps.toSet()

    /** 检查应用是否已选择 */
    fun isAppSelected(packageName: String): Boolean = selectedApps.contains(packageName)

    /** 设置应用选择状态 */
    fun setAppSelected(packageName: String, selected: Boolean, context: Context) {
        if (selected) {
            selectedApps.add(packageName)
        } else {
            selectedApps.remove(packageName)
        }
        save(context)
    }

    // ========== 系统消息 ==========

    /** 系统消息开关 */
    fun isSystemMessageEnabled(): Boolean = systemMessageEnabled
    fun setSystemMessageEnabled(enabled: Boolean, context: Context) {
        systemMessageEnabled = enabled
        save(context)
    }

    // ========== 应用查询 ==========

    /** 获取所有应用及其选择状态 */
    fun getAllAppsWithStatus(): List<ChatApp> {
        return defaultApps.map { app ->
            app.copy(isSelected = selectedApps.contains(app.packageName))
        }
    }

    /** 获取已知应用列表 */
    fun getKnownApps(): List<ChatApp> = defaultApps

    /** 获取应用显示名称 */
    fun getAppName(packageName: String): String {
        return defaultApps.find { it.packageName == packageName }?.name ?: "未知应用"
    }

    /** 检查是否为已知聊天应用 */
    fun isKnownChatApp(packageName: String): Boolean {
        return defaultApps.any { it.packageName == packageName }
    }

    // ========== 黑名单 ==========

    fun getBlacklist(): Set<String> = blacklist.toSet()
    fun isInBlacklist(sender: String): Boolean = blacklist.contains(sender)
    fun addToBlacklist(sender: String, context: Context) {
        blacklist.add(sender)
        save(context)
    }
    fun removeFromBlacklist(sender: String, context: Context) {
        blacklist.remove(sender)
        save(context)
    }
    fun clearBlacklist(context: Context) {
        blacklist.clear()
        save(context)
    }

    // ========== 白名单 ==========

    fun getWhitelistSender(): String? = whitelistSender
    fun setWhitelistSender(sender: String?, context: Context) {
        whitelistSender = sender
        save(context)
    }
    fun isWhitelistEnabled(): Boolean = whitelistSender != null && whitelistSender!!.isNotBlank()

    // ========== 昵称 ==========

    /** 获取发送者昵称（未设置返回 null） */
    fun getSenderNickname(sender: String): String? = senderNicknames[sender]

    /** 设置发送者昵称 */
    fun setSenderNickname(sender: String, nickname: String?, context: Context) {
        if (nickname.isNullOrBlank()) {
            senderNicknames.remove(sender)
        } else {
            senderNicknames[sender] = nickname
        }
        save(context)
    }
}
