package com.example.openfox.config

import android.content.Context
import android.content.res.Resources
import com.example.openfox.R
import com.example.openfox.model.Personality

/**
 * 人格配置管理
 *
 * 职责：
 * 1. 加载人格模板文件
 * 2. 管理人格选择状态
 * 3. 提供人格配置持久化
 */
object PersonalityConfig {
    private const val PREFS_NAME = Constants.Preference.AI_CONFIG
    private const val KEY_SELECTED_PERSONALITY = "selected_personality_id"
    private const val KEY_CUSTOM_PERSONALITY_PROMPT = "custom_personality_prompt"
    private const val DEFAULT_PERSONALITY_ID = "daji"
    const val CUSTOM_PERSONALITY_ID = "custom"

    private var appResources: Resources? = null

    private val personalityFiles = listOf(
        R.raw.personality_daji,
        R.raw.personality_xiaoai,
        R.raw.personality_bala,
        R.raw.personality_xiao_xi,
        R.raw.personality_tianyi,
        R.raw.personality_xiaoge,
        R.raw.personality_xiaojing,
        R.raw.personality_yun
    )

    private var personalities: List<Personality> = emptyList()
    private var selectedPersonalityId: String = DEFAULT_PERSONALITY_ID
    private var customPrompt: String = ""
    private var isInitialized = false

    /**
     * 初始化人格配置
     */
    fun init(context: Context, resources: Resources) {
        if (isInitialized) return

        appResources = resources
        loadPersonalities(resources)
        loadSelectedPersonality(context)
        isInitialized = true
    }

    /**
     * 从 raw 资源文件加载人格模板
     * 每个 raw 文件对应一个人格（daji, xiaoai, bala 等）
     * 文件格式：Markdown，包含角色名称、特点、表达风格、示例
     */
    private fun loadPersonalities(resources: Resources) {
        personalities = personalityFiles.mapNotNull { resId ->
            try {
                val inputStream = resources.openRawResource(resId)
                val content = inputStream.bufferedReader().use { it.readText() }
                inputStream.close()
                parsePersonality(resId, content)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    /**
     * 解析人格模板内容
     *
     * 模板格式（Markdown）：
     * ## 👤 角色名称
     * xxx
     * ## 角色特点
     * - 特点1
     * ## 表达风格
     * - 风格1
     * ### 示例
     * 输入：xxx
     * 输出：xxx
     *
     * @return Personality 对象，包含 id、name、description、prompt
     */
    private fun parsePersonality(resId: Int, content: String): Personality? {
        val lines = content.trim().split("\n")
        if (lines.size < 2) return null

        // 第一行是 ## 👤 角色名称，第二行是具体名称
        val firstLine = lines.getOrNull(0)?.trim() ?: return null
        val secondLine = lines.getOrNull(1)?.trim() ?: ""

        if (!firstLine.contains("角色名称")) return null

        val id = when (resId) {
            R.raw.personality_daji -> "daji"
            R.raw.personality_xiaoai -> "xiaoai"
            R.raw.personality_bala -> "bala"
            R.raw.personality_xiao_xi -> "xiao_xi"
            R.raw.personality_tianyi -> "tianyi"
            R.raw.personality_xiaoge -> "xiaoge"
            R.raw.personality_xiaojing -> "xiaojing"
            R.raw.personality_yun -> "yun"
            else -> secondLine
        }

        // 完整名称就是第二行
        val name = secondLine

        val description = StringBuilder()
        val prompt = StringBuilder()
        var currentSection = ""
        var lastWasPromptLabel = false

        for (i in 1 until lines.size) {
            val line = lines[i]

            when {
                line.contains("## 角色特点") -> currentSection = "特点"
                line.contains("## 表达风格") -> currentSection = "风格"
                line.startsWith("### 示例") -> {
                    currentSection = "示例"
                }
                line.startsWith("##") -> currentSection = ""
                currentSection == "特点" && !line.startsWith("-") && !line.startsWith("##") -> {
                    if (description.isNotEmpty()) description.append(" ")
                    description.append(line.trim())
                }
                currentSection == "特点" && line.startsWith("-") -> {
                    if (description.isNotEmpty()) description.append(" ")
                    description.append(line.trim().removePrefix("-").trim())
                }
                currentSection == "风格" && line.startsWith("-") -> {
                    if (description.isNotEmpty()) description.append(" ")
                    description.append(line.trim().removePrefix("-").trim())
                }
                currentSection == "示例" && (line.startsWith("输入：") || line.startsWith("输出：")) -> {
                    prompt.append(line).append("\n")
                    lastWasPromptLabel = true
                }
                currentSection == "示例" && lastWasPromptLabel -> {
                    // 紧跟在输入/输出后面的内容也属于提示词
                    prompt.append(line).append("\n")
                    lastWasPromptLabel = false
                }
            }
        }

        return Personality(
            id = id,
            name = name,
            description = description.toString().trim(),
            prompt = prompt.toString().trim(),
            rawContent = content
        )
    }

    /**
     * 加载选择的人格
     */
    private fun loadSelectedPersonality(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        selectedPersonalityId = prefs.getString(KEY_SELECTED_PERSONALITY, DEFAULT_PERSONALITY_ID)
            ?: DEFAULT_PERSONALITY_ID
        customPrompt = prefs.getString(KEY_CUSTOM_PERSONALITY_PROMPT, "") ?: ""
    }

    /**
     * 保存选择的人格
     */
    fun saveSelectedPersonality(context: Context, personalityId: String) {
        selectedPersonalityId = personalityId
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SELECTED_PERSONALITY, personalityId).apply()
    }

    /**
     * 保存自定义人格内容
     */
    fun saveCustomPrompt(context: Context, prompt: String) {
        customPrompt = prompt
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_PERSONALITY_PROMPT, prompt).apply()
    }

    /**
     * 获取自定义人格内容
     */
    fun getCustomPrompt(): String = customPrompt

    /**
     * 获取所有人格列表
     */
    fun getAllPersonalities(): List<Personality> = personalities

    /**
     * 获取当前选择的人格
     */
    fun getSelectedPersonality(): Personality? {
        if (selectedPersonalityId == CUSTOM_PERSONALITY_ID) {
            return Personality(
                id = CUSTOM_PERSONALITY_ID,
                name = "自定义",
                description = "自定义人格配置",
                prompt = customPrompt,
                rawContent = customPrompt
            )
        }
        return personalities.find { it.id == selectedPersonalityId }
    }

    /**
     * 获取当前人格的提示词内容
     */
    fun getCurrentPrompt(): String? {
        return getSelectedPersonality()?.prompt
    }

    /**
     * 获取当前人格 ID
     */
    fun getSelectedPersonalityId(): String = selectedPersonalityId

    /**
     * 检查是否已选择某个特定人格
     */
    fun isSelected(personalityId: String): Boolean {
        return selectedPersonalityId == personalityId
    }

    /**
     * 检查是否选择了自定义人格
     */
    fun isCustomSelected(): Boolean {
        return selectedPersonalityId == CUSTOM_PERSONALITY_ID
    }

    /**
     * 获取默认的妲己人格原始内容
     */
    fun getDefaultDajiPrompt(): String {
        return getRawFileContent(R.raw.personality_daji)
    }

    /**
     * 获取原始文件内容
     */
    private fun getRawFileContent(resId: Int): String {
        val resources = appResources ?: return ""
        return try {
            val inputStream = resources.openRawResource(resId)
            val content = inputStream.bufferedReader().use { it.readText() }
            inputStream.close()
            content
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }
}
