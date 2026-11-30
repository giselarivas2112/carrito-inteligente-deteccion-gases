package com.pdm0126.smartair.data.mqtt

import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

internal object MqttHub {

    class Listener(
        val onMessage: (String, String) -> Unit,
        val onConnection: (Boolean, String?) -> Unit
    )

    private val listeners = CopyOnWriteArrayList<Listener>()

    @Volatile
    private var client: MqttAsyncClient? = null

    private val hubId = "${MqttConfig.CLIENT_ID}_${UUID.randomUUID().toString().take(8)}"

    val isConnected: Boolean get() = client?.isConnected == true

    @Synchronized
    fun add(listener: Listener) {
        if (!listeners.contains(listener)) listeners.add(listener)
        when {
            client == null -> start()
            isConnected -> listener.onConnection(true, null)
        }
    }

    @Synchronized
    fun remove(listener: Listener) {
        listeners.remove(listener)
        if (listeners.isEmpty()) stop()
    }
    @Synchronized
    fun restart() {
        if (listeners.isEmpty()) return
        stop()
        start()
    }

    private fun notifyConnection(connected: Boolean, error: String?) {
        listeners.forEach { it.onConnection(connected, error) }
    }

    private fun start() {
        if (!MqttConfig.isConfigured) {
            notifyConnection(false, "Configura el servidor en Ajustes de conexión")
            return
        }

        try {
            val mqtt = MqttAsyncClient(MqttConfig.serverUri, hubId, MemoryPersistence())
            client = mqtt

            mqtt.setCallback(object : MqttCallbackExtended {

                override fun connectComplete(reconnect: Boolean, serverURI: String) {
                    try {
                        mqtt.subscribe(MqttConfig.TOPIC_TELEMETRY, 1)
                    } catch (e: MqttException) {
                        notifyConnection(false, e.message)
                        return
                    }
                    notifyConnection(true, null)
                }

                override fun connectionLost(cause: Throwable?) {
                    notifyConnection(false, cause?.message ?: "Conexión perdida")
                }

                override fun messageArrived(topic: String, message: MqttMessage) {
                    val text = message.toString()
                    listeners.forEach { it.onMessage(topic, text) }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            val options = MqttConnectOptions().apply {
                isAutomaticReconnect = true
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
                userName = MqttConfig.username
                password = MqttConfig.password.toCharArray()
            }

            mqtt.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    discard(mqtt)
                    notifyConnection(false, exception?.message ?: "Error de conexión")
                }
            })
        } catch (e: MqttException) {
            client = null
            notifyConnection(false, e.message)
        }
    }

    private fun discard(mqtt: MqttAsyncClient) {
        if (client === mqtt) client = null
        try {
            mqtt.setCallback(null)
            mqtt.close()
        } catch (_: Exception) {
        }
    }

    private fun stop() {
        val mqtt = client ?: return
        client = null
        try {
            mqtt.setCallback(null)
            mqtt.disconnect()
        } catch (e: Exception) {
            try {
                mqtt.disconnectForcibly(0, 0)
            } catch (_: Exception) {
            }
        }
    }

    fun publish(topic: String, content: String, level: Int): Boolean {
        val mqtt = client ?: return false
        if (!mqtt.isConnected) return false
        return try {
            val message = MqttMessage(content.toByteArray()).apply { qos = level }
            mqtt.publish(topic, message)
            true
        } catch (e: MqttException) {
            false
        }
    }
}

class MqttClient(
    @Suppress("unused") private val clientId: String,
    private val onMessageReceived: (String, String) -> Unit,
    private val onConnectionChanged: (Boolean, String?) -> Unit
) {

    private val listener = MqttHub.Listener(onMessageReceived, onConnectionChanged)
    private var active = false

    fun connect() {
        active = true
        MqttHub.add(listener)
    }

    fun publishCommand(command: String) {
        val frequent = command.startsWith("FORWARD") ||
                command.startsWith("BACK") ||
                command.startsWith("LEFT") ||
                command.startsWith("RIGHT") ||
                command == "AUTO_PING"
        MqttHub.publish(MqttConfig.TOPIC_COMMAND, command, if (frequent) 0 else 1)
    }

    fun disconnect() {
        active = false
        MqttHub.remove(listener)
        onConnectionChanged(false, "Desconectado")
    }

    fun isConnected(): Boolean = active && MqttHub.isConnected
}