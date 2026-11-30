package com.pdm0126.smartair.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdm0126.smartair.data.mqtt.MqttClient
import com.pdm0126.smartair.data.mqtt.MqttConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class HomeViewModel : ViewModel() {

    private val _brokerConnected = MutableStateFlow(false)
    val brokerConnected: StateFlow<Boolean> = _brokerConnected.asStateFlow()

    private val _carOnline = MutableStateFlow(false)
    val carOnline: StateFlow<Boolean> = _carOnline.asStateFlow()

    private val _estado = MutableStateFlow("")
    val estado: StateFlow<String> = _estado.asStateFlow()

    @Volatile
    private var lastTelemetry = 0L

    private val client = MqttClient(
        clientId = "${MqttConfig.CLIENT_ID}_home_${UUID.randomUUID().toString().take(8)}",
        onMessageReceived = { topic, message ->
            if (topic == MqttConfig.TOPIC_TELEMETRY) {
                try {
                    _estado.value = JSONObject(message).optString("estado", "")
                    lastTelemetry = System.currentTimeMillis()
                    _carOnline.value = true
                } catch (e: Exception) {
                }
            }
        },
        onConnectionChanged = { connected, _ ->
            _brokerConnected.value = connected
            if (!connected) _carOnline.value = false
        }
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                if (System.currentTimeMillis() - lastTelemetry > 5000) {
                    _carOnline.value = false
                }
            }
        }
    }

    fun connect() {
        client.connect()
    }
    fun refresh() {
        if (!_brokerConnected.value) { client.disconnect(); client.connect() }
    }
    override fun onCleared() {
        client.disconnect()
        super.onCleared()
    }
}