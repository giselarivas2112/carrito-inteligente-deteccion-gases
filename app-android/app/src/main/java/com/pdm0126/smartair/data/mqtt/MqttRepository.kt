package com.pdm0126.smartair.data.mqtt

class MqttRepository(
    private val mqttClient: MqttClient
) {

    fun connect() {
        mqttClient.connect()
    }

    fun disconnect() {
        mqttClient.disconnect()
    }

    fun sendCommand(command: String) {
        mqttClient.publishCommand(command)
    }

    fun isConnected(): Boolean {
        return mqttClient.isConnected()
    }
}
