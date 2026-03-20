package com.example.openfox.model

/**
 * AI 人格配置数据类
 *
 * @param id 人格唯一标识符（如 "daji", "xiaoai"）
 * @param name 人格显示名称（如 "大吉", "小爱"）
 * @param description 人格特点描述
 * @param prompt 完整的 AI 提示词（包含示例对话等）
 * @param rawContent 原始模板内容
 */
data class Personality(
    val id: String,
    val name: String,
    val description: String,
    val prompt: String,
    val rawContent: String = ""
)
