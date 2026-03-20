package com.example.openfox.config

object Constants {
    object Notification {
        const val SERVICE_CHANNEL_ID = "openfox_service_channel"
        const val KEEPALIVE_CHANNEL_ID = "openfox_keepalive_channel"
        const val SERVICE_NOTIFICATION_ID = 1001
        const val KEEPALIVE_NOTIFICATION_ID = 1002
    }

    object Preference {
        const val AI_CONFIG = "ai_config"
        const val CHAT_APPS_PREFS = "chat_apps_prefs"
        const val MESSAGE_STORAGE = "message_storage"
        const val DEBOUNCE_PREFS = "debounce_prefs"
        const val TTS_CONFIG = "tts_config"
    }
}
