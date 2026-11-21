package com.pdm0126.smartair.viewmodel

import androidx.lifecycle.ViewModel
import com.pdm0126.smartair.data.mqtt.MqttClient
import com.pdm0126.smartair.data.mqtt.MqttConfig
import com.pdm0126.smartair.data.mqtt.MqttRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.util.UUID

data class SensorReading(
    val mq2: Int = 0,
    val mq6: Int = 0,
    val mq135: Int = 0,
    val flame: Int = 0,
    val estado: String = "Sin datos",
    val hasData: Boolean = false
)

class MqttViewModel : ViewModel() {

    private val _sensorReading = MutableStateFlow(SensorReading())
    val sensorReading: StateFlow<SensorReading> = _sensorReading

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError

    private val mqttClient = MqttClient(
        serverUri = MqttConfig.SERVER_URI,
        // Sufijo aleatorio: si dos pantallas crean su propio ViewModel,
        // el broker no las expulsa una a la otra por tener el mismo ID
        clientId = "${MqttConfig.CLIENT_ID}_${UUID.randomUUID().toString().take(8)}",
        username = MqttConfig.USERNAME,
        password = MqttConfig.PASSWORD,
        onMessageReceived = { topic, message ->
            when (topic) {
                MqttConfig.TOPIC_TELEMETRY -> processTelemetry(message)
                MqttConfig.TOPIC_STATUS -> {
                    // Aquí procesaremos el estado del carrito.
                }
            }
        },
        onConnectionChanged = { connected, error ->
            _isConnected.value = connected
            _connectionError.value = error
        }
    )

    private val repository = MqttRepository(mqttClient)

    fun connect() {
        repository.connect()
    }

    fun disconnect() {
        repository.disconnect()
    }

    fun sendCommand(command: String) {
        repository.sendCommand(command)
    }

    private fun processTelemetry(message: String) {
        try {
            val json = JSONObject(message)

            _sensorReading.value = SensorReading(
                mq2 = json.optInt("mq2"),
                mq6 = json.optInt("mq6"),
                mq135 = json.optInt("mq135"),
                flame = json.optInt("flame"),
                estado = json.optString("estado", "Sin datos"),
                hasData = true
            )
        } catch (e: Exception) {
            _connectionError.value = "Error al leer los datos: ${e.message}"
        }
    }

    override fun onCleared() {
        repository.disconnect()
        super.onCleared()
    }
}
