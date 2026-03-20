package com.example.openfox.tts

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import android.util.Log
import com.example.openfox.config.TTSConfigManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/**
 * 讯飞语音合成（TTS）服务
 *
 * 功能：
 * 1. 调用讯飞 WebSocket TTS API 将文本转换为语音
 * 2. 支持多种语音风格（正常、高兴、悲伤、愤怒等）
 * 3. 支持语速、音调、音量调节
 * 4. 使用 AudioTrack 直接播放 PCM 音频
 *
 * 配置要求：
 * - 讯飞开放平台 AppID
 * - API Key
 * - API Secret
 *
 * 技术实现：
 * - WebSocket 实时通信
 * - HMAC-SHA256 签名认证
 * - Base64 音频数据解码
 * - PCM 16bit 16kHz 音频播放
 */
object XunFeiTTS {

    private const val TAG = "XunFeiTTS"

    private const val HOST = "tts-api.xfyun.cn"
    private const val PATH = "/v2/tts"
    private const val WS_URL = "wss://$HOST$PATH"

    private var audioTrack: AudioTrack? = null
    private var isPlaying = false
    private var currentWebSocket: WebSocket? = null

    /**
     * 语音类型枚举
     * - XIAO_LU: 讯飞许久（默认女声）
     */
    enum class Voice(val value: String, val desc: String) {
        XIAO_LU("aisjinger", "讯飞许久"),
    }

    /**
     * 语音风格枚举
     * 控制合成语音的情感表达
     */
    enum class Style(val value: String, val desc: String) {
        NORMAL("0", "正常"),
        HAPPY("1", "高兴"),
        SAD("2", "悲伤"),
        ANGRY("3", "愤怒"),
        FEAR("4", "恐惧"),
        DISGUST("5", "厌恶"),
        SURPRISE("6", "惊讶")
    }

    /**
     * TTS 配置数据类
     *
     * @param voice 语音类型
     * @param style 语音风格
     * @param speed 语速 (0-100，默认50)
     * @param pitch 音调 (0-100，默认50)
     * @param volume 音量 (0-100，默认50)
     */
    data class Config(
        val voice: Voice = Voice.XIAO_LU,
        val style: Style = Style.NORMAL,
        val speed: Int = 50,
        val pitch: Int = 50,
        val volume: Int = 50
    )

    /**
     * 语音合成并播放
     *
     * @param text 要合成语音的文本
     * @param config TTS 配置（语音、风格、语速等）
     */
    fun speak(text: String, config: Config = Config()) {
        if (text.isBlank()) return
        Log.d(TAG, "speak: 开始合成语音, text=$text")
        stop()
        thread {
            try {
                Log.d(TAG, "speak: 开始调用讯飞TTS API")
                val audioData = synthesize(text, config)
                Log.d(TAG, "speak: 合成完成, audioData.size=${audioData.size}")
                if (audioData.isNotEmpty()) {
                    playAudio(audioData)
                } else {
                    Log.w(TAG, "speak: 合成返回空数据")
                }
            } catch (e: Exception) {
                Log.e(TAG, "speak: 合成失败", e)
                e.printStackTrace()
            }
        }
    }

    /**
     * 核心合成方法
     * 通过 WebSocket 与讯飞 TTS 服务通信，接收音频数据
     *
     * 流程：
     * 1. 构建鉴权 URL（HMAC-SHA256 签名）
     * 2. 建立 WebSocket 连接
     * 3. 发送合成参数（文本、语音配置）
     * 4. 接收 Base64 编码的音频数据
     * 5. 拼接完整音频并返回
     *
     * @return PCM 音频数据字节数组
     */
    private fun synthesize(text: String, config: Config): ByteArray {
        Log.d(TAG, "synthesize: 开始合成, voice=${config.voice.value}, style=${config.style.value}")

        // 从配置获取讯飞 TTS 凭证
        val appId = TTSConfigManager.xunfeiAppId
        val apiKey = TTSConfigManager.xunfeiApiKey
        val apiSecret = TTSConfigManager.xunfeiApiSecret

        Log.d(TAG, "synthesize: 读取配置 appId=${appId}, apiKey=${apiKey}, apiSecret=${apiSecret}")

        // 检查是否已配置
        if (appId.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            Log.e(TAG, "synthesize: 讯飞 TTS 未配置，请先在设置中配置 AppID、API Key 和 API Secret")
            return byteArrayOf()
        }

        val client = OkHttpClient.Builder()
            .pingInterval(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()

        val authUrl = getAuthUrl(WS_URL, apiKey, apiSecret)
        Log.d(TAG, "synthesize: authUrl=$authUrl")

        val outputStream = ByteArrayOutputStream()

        val latch = java.util.concurrent.CountDownLatch(1)
        var synthesisError: Exception? = null

        val request = Request.Builder()
            .url(authUrl)
            .build()

        currentWebSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "synthesize: WebSocket连接成功")
                val params = buildTTSParams(text, config, appId)
                webSocket.send(params)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    Log.d(TAG, "synthesize: 收到消息: $text")
                    val json = Gson().fromJson(text, JsonObject::class.java)

                    if (json.has("code")) {
                        val code = json.get("code").asInt
                        val message = json.get("message")?.asString ?: "Error"
                        Log.d(TAG, "synthesize: code=$code, message=$message")
                        
                        if (code != 0) {
                            synthesisError = Exception("TTS Error $code: $message")
                            Log.e(TAG, "synthesize: TTS错误: $message")
                            webSocket.close(1000, "Error")
                            latch.countDown()
                            return
                        }
                    }

                    if (json.has("data")) {
                        val data = json.getAsJsonObject("data")

                        if (data.has("audio")) {
                            val audioBase64 = data.get("audio").asString
                            val audioBytes = Base64.decode(audioBase64, Base64.NO_WRAP)
                            outputStream.write(audioBytes)
                        }

                        if (data.has("status") && data.get("status").asInt == 2) {
                            webSocket.close(1000, "Complete")
                            latch.countDown()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                synthesisError = Exception(t.message, t)
                latch.countDown()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                latch.countDown()
            }
        })

        latch.await(30, java.util.concurrent.TimeUnit.SECONDS)
        currentWebSocket = null

        synthesisError?.let { throw it }

        return outputStream.toByteArray()
    }

    /**
     * 构建 TTS 请求参数
     *
     * 讯飞 TTS API 请求格式：
     * - common: 公共参数（AppID）
     * - business: 业务参数（语音、语速、音调等）
     * - data: 数据参数（文本内容，需 Base64 编码）
     */
    private fun buildTTSParams(text: String, config: Config, appId: String): String {
        val json = JsonObject()

        val common = JsonObject()
        common.addProperty("app_id", appId)
        json.add("common", common)

        val business = JsonObject()
        business.addProperty("aue", "raw")
        business.addProperty("auf", "audio/L16;rate=16000")
        business.addProperty("vcn", config.voice.value)
        business.addProperty("speed", config.speed)
        business.addProperty("pitch", config.pitch)
        business.addProperty("volume", config.volume)
        business.addProperty("tte", "UTF8")
        json.add("business", business)

        val data = JsonObject()
        data.addProperty("status", 2)
        data.addProperty("text", Base64.encodeToString(text.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP))
        json.add("data", data)

        Log.d(TAG, "buildTTSParams: $json")
        
        return Gson().toJson(json)
    }

    /**
     * 构建讯飞 API 鉴权 URL
     *
     * 使用 HMAC-SHA256 算法对请求进行签名：
     * 1. 构建签名字符串（host + date + request-line）
     * 2. 使用 API Secret 对签名字符串进行 HMAC-SHA256 加密
     * 3. 将签名结果 Base64 编码
     * 4. 构建 Authorization 头并 Base64 编码
     * 5. 拼接完整的 WebSocket URL（含认证参数）
     */
    private fun getAuthUrl(url: String, apiKey: String, apiSecret: String): String {
        val date = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }.format(Date())

        val signatureOrigin = "host: $HOST\ndate: $date\nGET $PATH HTTP/1.1"
        val signatureSha = hmacSHA256(signatureOrigin, apiSecret)
        val signatureShaBase64 = Base64.encodeToString(signatureSha, Base64.NO_WRAP)

        val authorizationOrigin = "api_key=\"$apiKey\", algorithm=\"hmac-sha256\", headers=\"host date request-line\", signature=\"$signatureShaBase64\""
        val authorization = Base64.encodeToString(authorizationOrigin.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

        return "$url?authorization=$authorization&date=${URLEncoder.encode(date, "UTF-8")}&host=$HOST"
    }

    /**
     * HMAC-SHA256 加密
     * 用于生成讯飞 API 鉴权签名
     */
    private fun hmacSHA256(data: String, key: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        val secretKey = SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(secretKey)
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    /**
     * 使用 AudioTrack 播放 PCM 音频
     *
     * 音频参数：
     * - 采样率：16000 Hz
     * - 声道：单声道
     * - 位深：16bit
     * - 传输模式：STATIC（一次性加载全部音频数据）
     */
    private fun playAudio(audioData: ByteArray) {
        if (audioData.isEmpty()) return

        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_OUT_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT

        val bufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat)

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfig)
                    .setEncoding(audioFormat)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(bufferSize * 2, audioData.size))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack?.write(audioData, 0, audioData.size)
        audioTrack?.play()
        isPlaying = true

        thread {
            val durationMs = (audioData.size.toLong() * 1000) / (sampleRate * 2)
            Thread.sleep(durationMs)
            isPlaying = false
        }
    }

    fun stop() {
        isPlaying = false
        currentWebSocket?.close(1000, "Stopped")
        currentWebSocket = null

        audioTrack?.let {
            try {
                if (it.state == AudioTrack.STATE_INITIALIZED) {
                    it.stop()
                }
                it.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        audioTrack = null
    }

    fun isSpeaking(): Boolean = isPlaying

    fun release() {
        stop()
    }
}
