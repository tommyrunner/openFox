# OpenFox

一个智能聊天消息辅助应用，通过监听手机通知，结合 AI 自动分析消息给与情绪价值。支持多种聊天应用，提供情绪价值陪伴，具备人格定制和对话记忆功能。

## 核心能力

### � 消息监听与分析

- 实时捕获微信、QQ、企业微信、钉钉等聊天应用的消息通知
- 智能提取消息发送者和内容，过滤通知前缀
- 支持按应用、白名单、黑名单精细化筛选

### 🤖 AI 智能分析

- 基于大语言模型对消息进行理解和分析
- 支持对话上下文记忆，保持连贯的交流体验
- 多种人格角色可选，满足不同情感陪伴需求
- 自动生成消息总结和回复建议

### 🔊 语音播报（TTS）

- 讯飞 TTS 语音合成，支持多种情感风格
- AI 回复自动播报，提供即时的语音反馈
- 可调节语速、音调、音量

### 💭 人格定制系统

- 内置多种预设人格（大吉、小爱、巴拉等）
- 支持自定义人格提示词，打造专属 AI 助手
- 不同人格有不同的表达风格和回复特点

### 🎭 情绪价值陪伴

- 智能识别消息情绪，提供温暖的回应
- 支持悲伤、高兴、愤怒等多种情感表达
- 24小时在线，随时陪伴

## 功能特性

| 功能         | 说明                       |
| ---------- | ------------------------ |
| 🔴 息屏监听    | 前台服务保活，锁屏状态下依然实时捕获消息     |
| 🧠 上下文记忆   | 每个联系人独立对话历史，AI 回复更连贯精准   |
| 💬 AI 对话总结 | 智能分析消息内容，提供情感分析与温暖回应     |
| 🎭 自定义人格   | 预设多种性格角色，支持深度定制 AI 表达风格  |
| 🔊 TTS     | 讯飞情感语音合成。                |
| ⏰ 实时提醒     | 新消息即时推送，不错过任何重要对话        |


## 项目结构

```
com.example.openfox/
├── config/                      # 配置层
│   ├── Constants.kt            # 统一常量定义
│   ├── AIConfigManager.kt      # AI 配置管理（API Key、模型选择）
│   ├── ChatAppConfig.kt        # 聊天应用配置管理
│   ├── PersonalityConfig.kt     # 人格配置管理
│   └── TTSConfigManager.kt     # TTS 配置管理
│
├── model/                      # 数据模型层
│   ├── MessageModels.kt        # 消息数据结构
│   └── Personality.kt          # 人格数据模型
│
├── manager/                    # 业务管理层
│   ├── AIService.kt            # AI 服务（API 调用、回复生成）
│   ├── AppState.kt             # 全局状态管理
│   ├── DebounceManager.kt      # 防抖管理（消息去重）
│   ├── FloatingWindowManager.kt # 悬浮窗管理
│   ├── MessageState.kt         # 消息状态管理
│   └── MessageStorage.kt       # 消息持久化存储（记忆功能）
│
├── service/                    # 系统服务层
│   ├── NotificationService.kt  # 通知监听服务（核心）
│   └── KeepAliveService.kt    # 保活服务（后台运行）
│
├── tts/                        # TTS 模块
│   └── XunFeiTTS.kt           # 讯飞语音合成实现
│
├── util/                       # 工具类
│   └── BatteryOptimization.kt # 电池优化管理
│
├── ui/                         # UI 层
│   ├── screens/
│   │   ├── MainScreen.kt       # 主界面
│   │   ├── SettingsScreen.kt  # 设置界面
│   │   ├── AppSelectionActivity.kt  # 应用选择
│   │   ├── HistoryScreen.kt   # 历史记录
│   │   └── CustomPersonalityScreen.kt # 自定义人格
│   └── theme/                  # 主题配置
│
└── MainActivity.kt             # 应用入口
```

## 架构设计

### 分层架构

```
┌─────────────────────────────────────┐
│           UI Layer (screens)        │  界面展示
├─────────────────────────────────────┤
│         Manager Layer               │  业务逻辑
│   (AIService, AppState, etc.)      │
├──────────┬──────────┬───────────────┤
│  Config  │  Service │     TTS       │  功能模块
│          │          │               │
├──────────┴──────────┴───────────────┤
│          Model Layer                │  数据模型
└─────────────────────────────────────┘
```

### 核心流程

1. **消息监听**
   - `NotificationService` 监听系统通知
   - 识别聊天应用（微信、企业微信等）
   - 提取消息内容和发送者
   - `MessageCleaner` 清理通知格式（去除 `[2条]` 等前缀）
2. **消息处理**
   - `DebounceManager` 消息防抖（1.5秒内同一发送者只处理一次）
   - `MessageStorage` 存储消息历史（支持对话上下文）
   - `MessageState` 更新 UI 状态
3. **AI 分析**
   - `AIService` 调用 AI API 生成分析结果
   - 拼接系统提示词 + 人格配置 + 对话历史
   - `MessageStorage.getChatContext()` 构建上下文
4. **结果输出**
   - `FloatingWindowManager` 展示悬浮窗
   - `XunFeiTTS` 语音播报分析结果
   - `MessageState` 更新 UI 显示

## 快速接入指南

### AI 模型配置

#### 获取 API Key

1. 访问 AI 服务提供商平台（如 [DeepSeek](https://platform.deepseek.com/)、[OpenAI](https://platform.openai.com/) 等）
2. 注册账号并创建 API Key

#### 应用内配置

1. 进入「设置」→「AI 配置」
2. 选择预设模型（DeepSeek / OpenAI）或选择「自定义」
3. 填写 API Key
4. 保存配置

#### 启用功能

配置完成后，自动启用以下功能：

- AI 消息分析
- 自动生成回复建议
- 对话总结

#### 自定义模型

如需接入其他 AI 模型，可修改 [AIConfigManager.kt]添加新的预设：

```kotlin
enum class Preset(
    val displayName: String,
    val url: String,
    val model: String,
) {
    // 现有预设...
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1/chat/completions", "deepseek-chat"),
    OPENAI("OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),

    // 添加新模型
    QWEN("通义千问", "https://dashscope.aliyuncs.com/v1/chat/completions", "qwen-plus"),
}
```

---

### TTS 语音配置

#### 获取 API Key

1. 访问 [讯飞开放平台](https://www.xfyun.cn/)
2. 注册账号并创建应用
3. 在控制台获取 AppID、API Key、API Secret

#### 应用内配置

1. 进入「设置」→「语音配置」
2. 填写 AppID、API Key、API Secret
3. 选择语音风格（高兴、悲伤、愤怒等）
4. 调节语速、音调、音量
5. 保存配置

#### 自定义 TTS

如需接入其他 TTS 服务，可参考 [XunFeiTTS.kt]创建新的 TTS 实现，并修改 [TTSConfigManager.kt] 添加预设：

```kotlin
// TTSConfigManager.kt - 添加预设
enum class Preset(val displayName: String) {
    XUNFEI("讯飞语音"),
    ALI("阿里云语音"),  // 新增
}

// XunFeiTTS.kt - 参考实现创建新 TTS 类
object AliTTS {
    fun speak(text: String, config: Config = Config()) {
        // 调用阿里云 TTS API
    }
}
```

## 权限说明

应用需要以下权限才能正常工作：

| 权限   | 用途      |
| ---- | ------- |
| 通知监听 | 读取聊天消息  |
| 悬浮窗  | 显示悬浮窗控制 |
| 后台运行 | 持续监听消息  |
| 电池优化 | 锁屏后正常运行 |

## 构建运行

```bash
# 同步项目
./gradlew sync

# 调试构建
./gradlew assembleDebug

# 安装运行
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 注意事项

1. **通知权限**：Android 13+ 需要单独授权通知监听权限
2. **悬浮窗权限**：需要在设置中手动开启
3. **电池优化**：部分厂商 ROM 需要关闭电池优化才能后台运行
4. **API Key**：AI 和 TTS 功能需要有效的 API Key

## 开源协议

MIT License

## 免责声明

本应用仅供学习和技术研究使用，请勿用于任何商业用途。使用第三方 API 服务产生的费用由用户自行承担。
