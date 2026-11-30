package com.pdm0126.smartair.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.pdm0126.smartair.data.mqtt.MqttClient
import com.pdm0126.smartair.data.mqtt.MqttConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID

enum class ConnectionStatus { IDLE, CONNECTING, CONNECTED, ERROR }

data class ConnectionUiState(
    val broker: String = "",
    val user: String = "",
    val password: String = "",
    val status: ConnectionStatus = ConnectionStatus.IDLE,
    val message: String = ""
)

class ConnectionViewModel(app: Application) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(ConnectionUiState())
    val uiState: StateFlow<ConnectionUiState> = _uiState.asStateFlow()

    private val statusClient = MqttClient(
        clientId = "status",
        onMessageReceived = { _, _ -> },
        onConnectionChanged = { connected, error ->
            _uiState.update {
                if (connected) {
                    it.copy(
                        status = ConnectionStatus.CONNECTED,
                        message = "Conectado con la configuración guardada."
                    )
                } else if (error == "Desconectado") {
                    it
                } else {
                    it.copy(status = ConnectionStatus.ERROR, message = error ?: "Sin conexión.")
                }
            }
        }
    )

    override fun onCleared() {
        statusClient.disconnect()
        super.onCleared()
    }
    init {
        MqttConfig.init(app)
        _uiState.value = ConnectionUiState(
            broker = MqttConfig.brokerText(),
            user = MqttConfig.username,
            password = MqttConfig.password
        )
    }

    fun onBrokerChange(value: String) = _uiState.update { it.copy(broker = value) }
    fun onUserChange(value: String) = _uiState.update { it.copy(user = value) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }

    private fun validate(): Boolean {
        val s = _uiState.value
        if (s.broker.isBlank() || s.user.isBlank()) {
            _uiState.update {
                it.copy(status = ConnectionStatus.ERROR, message = "Escribe el servidor y el usuario.")
            }
            return false
        }
        return true
    }

    fun testConnection() {
        if (_uiState.value.status == ConnectionStatus.CONNECTING) return
        if (!validate()) return

        val s = _uiState.value
        val (host, port) = MqttConfig.parseBroker(s.broker)

        _uiState.update { it.copy(status = ConnectionStatus.CONNECTING, message = "Conectando...") }

        try {
            val client = MqttAsyncClient(
                "ssl://$host:$port",
                "${MqttConfig.CLIENT_ID}_test_${UUID.randomUUID().toString().take(8)}",
                MemoryPersistence()
            )

            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 10
                userName = s.user.trim()
                password = s.password.toCharArray()
            }

            client.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    _uiState.update {
                        it.copy(status = ConnectionStatus.CONNECTED, message = "Conexión exitosa con el servidor.")
                    }
                    try {
                        client.disconnect()
                    } catch (_: Exception) {
                    }
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    _uiState.update {
                        it.copy(
                            status = ConnectionStatus.ERROR,
                            message = exception?.message ?: "No se pudo conectar."
                        )
                    }
                }
            })
        } catch (e: Exception) {
            _uiState.update {
                it.copy(status = ConnectionStatus.ERROR, message = e.message ?: "No se pudo conectar.")
            }
        }
    }
    fun refresh() {
        if (_uiState.value.broker.isBlank() && MqttConfig.isConfigured) {
            _uiState.update {
                it.copy(
                    broker = MqttConfig.brokerText(),
                    user = MqttConfig.username,
                    password = MqttConfig.password
                )
            }
        }
        if (!MqttConfig.isConfigured) {
            _uiState.update {
                it.copy(status = ConnectionStatus.ERROR, message = "Guarda la configuración primero.")
            }
            return
        }
        _uiState.update { it.copy(status = ConnectionStatus.CONNECTING, message = "Comprobando...") }
        statusClient.connect()
    }
    fun clear() {
        MqttConfig.clear(getApplication())
        _uiState.value = ConnectionUiState(message = "Configuración borrada.")
    }
    fun save() {
        if (!validate()) return
        val s = _uiState.value
        MqttConfig.save(getApplication(), s.broker, s.user, s.password)
        _uiState.update { it.copy(message = "Configuración guardada.") }
    }
}