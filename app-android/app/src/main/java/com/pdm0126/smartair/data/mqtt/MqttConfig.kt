package com.pdm0126.smartair.data.mqtt

object MqttConfig {

    // Dirección del servidor MQTT
    const val SERVER_URI = "ssl://s88841d9.ala.us-east-1.emqxsl.com:8883"

    // Identificador único de esta aplicación
    const val CLIENT_ID = "smartair_android"

    // Credenciales del servidor
    const val USERNAME = "artefactosuca"
    const val PASSWORD = "123456"

    // Topics MQTT
    const val TOPIC_TELEMETRY = "smartair/telemetry"
    const val TOPIC_STATUS = "smartair/status"
    const val TOPIC_COMMAND = "smartair/command"
}
