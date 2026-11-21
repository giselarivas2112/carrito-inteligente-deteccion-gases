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

class MqttClient(
    private val serverUri: String,
    private val clientId: String,
    private val username: String,
    private val password: String,
    private val onMessageReceived: (String, String) -> Unit,
    private val onConnectionChanged: (Boolean, String?) -> Unit
) {

    private var client: MqttAsyncClient? = null

    fun connect() {
        // Si ya está conectado, no creamos otra conexión
        if (client?.isConnected == true) return

        try {
            val mqtt = MqttAsyncClient(
                serverUri,
                clientId,
                MemoryPersistence()
            )

            client = mqtt

            mqtt.setCallback(object : MqttCallbackExtended {

                override fun connectComplete(
                    reconnect: Boolean,
                    serverURI: String
                ) {
                    onConnectionChanged(true, null)

                    // Con cleanSession = true hay que volver a suscribirse
                    // cada vez que se conecta (o se reconecta)
                    subscribe(MqttConfig.TOPIC_TELEMETRY)
                    subscribe(MqttConfig.TOPIC_STATUS)
                }

                override fun connectionLost(cause: Throwable?) {
                    onConnectionChanged(
                        false,
                        cause?.message ?: "Conexión perdida"
                    )
                }

                override fun messageArrived(
                    topic: String,
                    message: MqttMessage
                ) {
                    onMessageReceived(topic, message.toString())
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {
                }
            })

            val options = MqttConnectOptions().apply {
                isAutomaticReconnect = true
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
                userName = username
                password = this@MqttClient.password.toCharArray()
            }

            mqtt.connect(
                options,
                null,
                object : IMqttActionListener {
                    override fun onSuccess(asyncActionToken: IMqttToken?) {
                        onConnectionChanged(true, null)
                    }

                    override fun onFailure(
                        asyncActionToken: IMqttToken?,
                        exception: Throwable?
                    ) {
                        onConnectionChanged(
                            false,
                            exception?.message ?: "Error de conexión"
                        )
                    }
                }
            )

        } catch (e: MqttException) {
            onConnectionChanged(false, e.message)
        }
    }

    private fun subscribe(topic: String) {
        try {
            client?.subscribe(topic, 1)
        } catch (e: MqttException) {
            onConnectionChanged(false, e.message)
        }
    }

    fun publishCommand(command: String) {
        publish(MqttConfig.TOPIC_COMMAND, command)
    }

    private fun publish(topic: String, content: String) {
        try {
            val message = MqttMessage(content.toByteArray()).apply {
                qos = 1
            }
            client?.publish(topic, message)
        } catch (e: MqttException) {
            onConnectionChanged(false, e.message)
        }
    }

    fun disconnect() {
        try {
            client?.disconnect()
            client = null
            onConnectionChanged(false, "Desconectado")
        } catch (e: MqttException) {
            onConnectionChanged(false, e.message)
        }
    }

    fun isConnected(): Boolean {
        return client?.isConnected == true
    }
}
