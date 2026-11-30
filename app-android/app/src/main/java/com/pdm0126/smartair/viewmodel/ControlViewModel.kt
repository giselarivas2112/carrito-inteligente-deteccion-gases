package com.pdm0126.smartair.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdm0126.smartair.data.mqtt.MqttClient
import com.pdm0126.smartair.data.mqtt.MqttConfig
import com.pdm0126.smartair.data.mqtt.MqttRepository
import com.pdm0126.smartair.model.Direction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class ControlUiState(
    val isConnected: Boolean = false,
    val error: String? = null,
    val speed: Int = DEFAULT_SPEED,
    val activeDirection: Direction? = null
)

const val MIN_SPEED = 35
const val MAX_SPEED = 100
const val DEFAULT_SPEED = 50

class ControlViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ControlUiState())
    val uiState: StateFlow<ControlUiState> = _uiState.asStateFlow()

    private var sendJob: Job? = null

    private val repository = MqttRepository(
        MqttClient(
            clientId = "${MqttConfig.CLIENT_ID}_control_${UUID.randomUUID().toString().take(8)}",
            onMessageReceived = { _, _ -> },
            onConnectionChanged = { connected, message ->
                if (!connected) {
                    sendJob?.cancel()
                    sendJob = null
                }
                _uiState.update {
                    it.copy(
                        isConnected = connected,
                        error = if (connected) null else message,
                        activeDirection = if (connected) it.activeDirection else null
                    )
                }
            }
        )
    )

    fun connect() {
        repository.connect()
    }

    fun reconnect() {
        sendJob?.cancel()
        sendJob = null
        repository.disconnect()
        repository.connect()
    }

    fun onSpeedChange(speed: Int) {
        _uiState.update { it.copy(speed = speed.coerceIn(MIN_SPEED, MAX_SPEED)) }
    }

    fun onPress(direction: Direction) {
        if (!_uiState.value.isConnected) return

        sendJob?.cancel()
        _uiState.update { it.copy(activeDirection = direction) }

        sendJob = viewModelScope.launch {
            while (isActive) {
                repository.sendCommand("${direction.command}:${_uiState.value.speed}")
                delay(SEND_INTERVAL_MS)
            }
        }
    }

    fun onRelease(direction: Direction) {
        if (_uiState.value.activeDirection == direction) {
            stop()
        }
    }

    fun stop() {
        sendJob?.cancel()
        sendJob = null
        _uiState.update { it.copy(activeDirection = null) }
        if (repository.isConnected()) {
            repository.sendCommand("STOP")
        }
    }

    override fun onCleared() {
        stop()
        repository.disconnect()
        super.onCleared()
    }

    private companion object {
        const val SEND_INTERVAL_MS = 200L
    }
}