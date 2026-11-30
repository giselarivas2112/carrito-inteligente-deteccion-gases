package com.pdm0126.smartair.data.mqtt

import android.content.Context

object MqttConfig {
    const val CLIENT_ID = "smartair_android"
    const val TOPIC_TELEMETRY = "smartair/telemetry"
    const val TOPIC_COMMAND = "smartair/command"

    private const val PREFS = "mqtt_settings"
    private const val DEFAULT_PORT = 8883
    var host: String = ""
        private set
    var port: Int = DEFAULT_PORT
        private set
    var username: String = ""
        private set
    var password: String = ""
        private set

    val serverUri: String get() = "ssl://$host:$port"
    val isConfigured: Boolean get() = host.isNotBlank()
    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        host = prefs.getString("host", "") ?: ""
        port = prefs.getInt("port", DEFAULT_PORT)
        username = prefs.getString("user", "") ?: ""
        password = prefs.getString("pass", "") ?: ""
    }

    fun save(context: Context, broker: String, user: String, pass: String) {
        val (h, p) = parseBroker(broker)
        host = h
        port = p
        username = user.trim()
        password = pass
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("host", host)
            .putInt("port", port)
            .putString("user", username)
            .putString("pass", password)
            .apply()

        MqttHub.restart()
    }

    fun parseBroker(input: String): Pair<String, Int> {
        val s = input.trim()
            .removePrefix("ssl://")
            .removePrefix("mqtts://")
            .removePrefix("tcp://")
        val idx = s.lastIndexOf(':')
        if (idx > 0) {
            val p = s.substring(idx + 1).toIntOrNull()
            if (p != null) return s.substring(0, idx) to p
        }
        return s to DEFAULT_PORT
    }
    fun clear(context: Context) {
        host = ""
        port = DEFAULT_PORT
        username = ""
        password = ""
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()

        MqttHub.restart()
    }
    fun brokerText(): String =
        if (host.isBlank()) "" else if (port == DEFAULT_PORT) host else "$host:$port"
}