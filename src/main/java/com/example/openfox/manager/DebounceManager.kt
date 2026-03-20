package com.example.openfox.manager

import android.content.Context
import android.content.SharedPreferences
import com.example.openfox.config.Constants

/**
 * 防抖管理器
 *
 * 核心功能：防止短时间内收到同一发送者的多条消息时重复触发 AI 处理
 *
 * 工作原理：
 * 1. 收到消息时记录时间戳
 * 2. 等待指定延迟（debounceDelay）
 * 3. 延迟结束后，只处理在延迟期间最后收到的那条消息
 *
 * 例如：1.5秒内收到同一人的3条消息，只处理最后一条
 */
object DebounceManager {
    private const val PREFS_NAME = Constants.Preference.DEBOUNCE_PREFS
    private const val KEY_DEBOUNCE_DELAY = "debounce_delay"
    private const val KEY_DEBOUNCE_ENABLED = "debounce_enabled"

    // 防抖延迟时间（毫秒）
    private const val DEFAULT_DELAY = 1500L
    private const val MIN_DELAY = 500L
    private const val MAX_DELAY = 5000L

    // 运行时配置
    private var debounceDelay: Long = DEFAULT_DELAY
    private var debounceEnabled: Boolean = true

    // 待处理任务队列：key = "包名_发送者"
    private val pendingJobs = mutableMapOf<String, JobInfo>()
    // Handler 用于定时执行
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * 待处理任务信息
     */
    data class JobInfo(
        val packageName: String,
        val sender: String,
        var timestamp: Long  // 最后一次收到消息的时间
    )

    /**
     * 初始化：从 SharedPreferences 加载配置
     */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        debounceDelay = prefs.getLong(KEY_DEBOUNCE_DELAY, DEFAULT_DELAY)
        debounceEnabled = prefs.getBoolean(KEY_DEBOUNCE_ENABLED, true)
        android.util.Log.d("DebounceManager", "Initialized with delay: ${debounceDelay}ms, enabled: $debounceEnabled")
    }

    /**
     * 保存配置到 SharedPreferences
     */
    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_DEBOUNCE_DELAY, debounceDelay)
            .putBoolean(KEY_DEBOUNCE_ENABLED, debounceEnabled)
            .apply()
    }

    /**
     * 防抖开关
     */
    fun isEnabled(): Boolean = debounceEnabled

    /**
     * 获取当前防抖延迟
     */
    fun getDelay(): Long = debounceDelay

    /**
     * 设置防抖延迟
     * @param delay 延迟时间（会在 MIN_DELAY 和 MAX_DELAY 之间限制）
     */
    fun setDelay(delay: Long, context: Context) {
        debounceDelay = delay.coerceIn(MIN_DELAY, MAX_DELAY)
        save(context)
    }

    /**
     * 设置防抖开关
     */
    fun setEnabled(enabled: Boolean, context: Context) {
        debounceEnabled = enabled
        save(context)
    }

    /**
     * 收到消息时调用
     * 更新该发送者的最新时间戳，启动/重置防抖计时器
     *
     * @param packageName 应用包名
     * @param sender 发送者名称
     */
    fun onMessageReceived(packageName: String, sender: String) {
        val key = generateKey(packageName, sender)
        val now = System.currentTimeMillis()

        if (pendingJobs.containsKey(key)) {
            // 已存在，更新时间戳
            pendingJobs[key] = pendingJobs[key]!!.copy(timestamp = now)
            android.util.Log.d("DebounceManager", "Message received for $key, resetting timer")
        } else {
            // 新任务
            pendingJobs[key] = JobInfo(packageName, sender, now)
            android.util.Log.d("DebounceManager", "New message for $key, starting debounce")
        }
    }

    /**
     * 设置延迟处理回调
     * 防抖逻辑：
     * 1. 禁用时立即处理所有消息
     * 2. 启用时等待 delay 时间，只处理超时任务
     */
    fun processAfterDelay(onProcess: (packageName: String, sender: String) -> Unit) {
        if (!debounceEnabled) {
            // 禁用防抖，立即处理所有
            android.util.Log.d("DebounceManager", "Debounce disabled, processing immediately")
            pendingJobs.values.forEach { job ->
                onProcess(job.packageName, job.sender)
            }
            pendingJobs.clear()
            return
        }

        // 清除之前的定时任务
        handler.removeCallbacksAndMessages(null)

        val checkRunnable = object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                // 找出超过延迟时间的任务（即最终确定要处理的消息）
                val expiredJobs = pendingJobs.filter { now - it.value.timestamp >= debounceDelay }

                if (expiredJobs.isNotEmpty()) {
                    android.util.Log.d("DebounceManager", "Processing ${expiredJobs.size} expired jobs")
                    expiredJobs.values.forEach { job ->
                        onProcess(job.packageName, job.sender)
                    }
                    expiredJobs.keys.forEach { pendingJobs.remove(it) }
                }

                // 如果还有未处理的任务，继续等待
                if (pendingJobs.isNotEmpty()) {
                    handler.postDelayed(this, 100)
                }
            }
        }

        // 启动定时检查
        handler.postDelayed(checkRunnable, debounceDelay)
    }

    /**
     * 生成任务唯一键
     */
    private fun generateKey(packageName: String, sender: String): String {
        return "${packageName}_$sender"
    }
}
