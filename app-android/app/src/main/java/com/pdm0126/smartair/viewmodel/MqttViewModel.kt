package com.pdm0126.smartair.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pdm0126.smartair.data.api.ApiService
import com.pdm0126.smartair.data.local.SessionManager
import com.pdm0126.smartair.data.mqtt.MqttClient
import com.pdm0126.smartair.data.mqtt.MqttConfig
import com.pdm0126.smartair.data.mqtt.MqttRepository
import com.pdm0126.smartair.data.repository.ReportRepository
import com.pdm0126.smartair.model.PendingReport
import com.pdm0126.smartair.model.ReadingRequest
import com.pdm0126.smartair.model.ReportSummary
import com.pdm0126.smartair.utils.recommendationFor
import com.pdm0126.smartair.utils.riskOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class SensorReading(
    val mq2: Int = 0,
    val mq6: Int = 0,
    val mq135: Int = 0,
    val flame: Int = 0,
    val estado: String = "Sin datos",
    val hasData: Boolean = false,
    val fire: Boolean = false
)

enum class ReadingState { IDLE, READING, PAUSED, FINISHED }

enum class SaveState { NONE, SAVING, SAVED, ERROR }

data class ReportUiState(
    val saveState: SaveState = SaveState.NONE,
    val reportId: String? = null,
    val environment: String? = null,
    val fire: Boolean = false,
    val error: String? = null
)

private const val MIN_SAMPLES_FOR_STATE = 3
private const val PING_INTERVAL_MS = 2000L
private const val CAR_OFFLINE_MS = 8000L
private const val GRACE_AFTER_COMMAND_MS = 4000L

private class ReportTracker {
    var samples = 0
    var safe = 0
    var caution = 0
    var danger = 0
    var fire = false

    var peakMq2 = -1; var riskMq2 = "safe"
    var peakMq6 = -1; var riskMq6 = "safe"
    var peakMq135 = -1; var riskMq135 = "safe"
    var minFlame = Int.MAX_VALUE; var riskFlame = "safe"

    fun add(r: SensorReading) {
        val risk = riskOf(r.estado)
        samples++
        when (risk) {
            "danger" -> danger++
            "caution" -> caution++
            else -> safe++
        }
        if (r.mq2 > peakMq2) { peakMq2 = r.mq2; riskMq2 = risk }
        if (r.mq6 > peakMq6) { peakMq6 = r.mq6; riskMq6 = risk }
        if (r.mq135 > peakMq135) { peakMq135 = r.mq135; riskMq135 = risk }
        if (r.flame < minFlame) { minFlame = r.flame; riskFlame = risk }
        if (r.fire) fire = true
    }

    fun environment(): String = when {
        fire -> "danger"
        danger >= MIN_SAMPLES_FOR_STATE -> "danger"
        caution + danger >= MIN_SAMPLES_FOR_STATE -> "caution"
        else -> "safe"
    }

    fun build(startedAt: String, finishedAt: String, durationSeconds: Int): PendingReport {
        val env = environment()
        val summary = ReportSummary(
            environment = env,
            fire = fire,
            recommendation = recommendationFor(env, fire),
            safeCount = safe,
            cautionCount = caution,
            dangerCount = danger,
            samples = samples
        )
        val readings = listOf(
            ReadingRequest("mq2", peakMq2.toDouble(), "ADC", riskMq2),
            ReadingRequest("mq6", peakMq6.toDouble(), "ADC", riskMq6),
            ReadingRequest("mq135", peakMq135.toDouble(), "ADC", riskMq135),
            ReadingRequest("flame", minFlame.toDouble(), "ADC", if (fire) "danger" else riskFlame)
        )
        return PendingReport(
            startedAt = startedAt,
            finishedAt = finishedAt,
            durationSeconds = durationSeconds,
            riskLevel = env,
            summary = summary,
            readings = readings
        )
    }
}

class MqttViewModel(application: Application) : AndroidViewModel(application) {

    private val reportRepository = ReportRepository(ApiService(), SessionManager(application))

    private val lock = Any()
    private var tracker = ReportTracker()
    private var startedAtMs = 0L
    private var runStartMs = 0L
    private var accumulatedMs = 0L
    private var pending: PendingReport? = null
    private var pingJob: Job? = null

    @Volatile private var lastTelemetry = 0L
    @Volatile private var lastCommandAt = 0L

    private val _sensorReading = MutableStateFlow(SensorReading())
    val sensorReading: StateFlow<SensorReading> = _sensorReading

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _carOnline = MutableStateFlow(false)
    val carOnline: StateFlow<Boolean> = _carOnline

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError

    private val _readingState = MutableStateFlow(ReadingState.IDLE)
    val readingState: StateFlow<ReadingState> = _readingState

    private val _report = MutableStateFlow(ReportUiState())
    val report: StateFlow<ReportUiState> = _report

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice

    private val _fireAlarm = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val fireAlarm: SharedFlow<Unit> = _fireAlarm.asSharedFlow()

    private val mqttClient = MqttClient(
        clientId = "${MqttConfig.CLIENT_ID}_${UUID.randomUUID().toString().take(8)}",
        onMessageReceived = { topic, message ->
            if (topic == MqttConfig.TOPIC_TELEMETRY) processTelemetry(message)
        },
        onConnectionChanged = { connected, error ->
            _isConnected.value = connected
            _connectionError.value = error
            if (!connected) _carOnline.value = false
        }
    )

    private val mqttRepository = MqttRepository(mqttClient)

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                if (System.currentTimeMillis() - lastTelemetry > CAR_OFFLINE_MS) {
                    _carOnline.value = false
                }
            }
        }
    }


    fun connect() {
        mqttRepository.connect()
    }

    fun disconnect() {
        mqttRepository.disconnect()
    }

    fun refreshConnection() {
        if (!mqttRepository.isConnected()) {
            mqttRepository.disconnect()
            mqttRepository.connect()
        }
    }


    private fun send(command: String) {
        if (command != "AUTO_PING") lastCommandAt = System.currentTimeMillis()
        mqttRepository.sendCommand(command)
    }
    fun silenceAlarm() {
        viewModelScope.launch {
            var waited = 0
            while (!mqttRepository.isConnected() && waited < 5000) {
                delay(200)
                waited += 200
            }
            if (mqttRepository.isConnected()) mqttRepository.sendCommand("RESET")
        }
    }

    fun startReport() {
        if (!_isConnected.value || !_carOnline.value) {
            _notice.value = "Conecta el servidor y enciende el carrito para iniciar."
            return
        }
        synchronized(lock) { tracker = ReportTracker() }
        pending = null
        _report.value = ReportUiState()
        _notice.value = null
        _sensorReading.value = SensorReading()

        startedAtMs = System.currentTimeMillis()
        runStartMs = startedAtMs
        accumulatedMs = 0L

        send("AUTO_START")
        _readingState.value = ReadingState.READING
        startPing()
    }

    fun pauseReading() {
        if (_readingState.value != ReadingState.READING) return
        send("AUTO_PAUSE")
        pauseInternal()
    }

    private fun pauseInternal() {
        if (_readingState.value != ReadingState.READING) return
        accumulatedMs += System.currentTimeMillis() - runStartMs
        stopPing()
        _readingState.value = ReadingState.PAUSED
    }

    fun resumeReading() {
        if (_readingState.value != ReadingState.PAUSED) return
        _notice.value = null
        runStartMs = System.currentTimeMillis()
        send("AUTO_RESUME")
        _readingState.value = ReadingState.READING
        startPing()
    }

    fun finishReport() {
        val state = _readingState.value
        if (state != ReadingState.READING && state != ReadingState.PAUSED) return

        if (state == ReadingState.READING) {
            accumulatedMs += System.currentTimeMillis() - runStartMs
        }
        send("AUTO_STOP")

        val samples = synchronized(lock) { tracker.samples }
        if (samples == 0) {
            stopPing()
            _readingState.value = ReadingState.IDLE
            _notice.value = "Todavía no se recibieron lecturas, así que no hay reporte que guardar."
            return
        }
        finishInternal()
    }

    fun cancelReport() {
        val state = _readingState.value
        if (state == ReadingState.READING || state == ReadingState.PAUSED) {
            send("AUTO_STOP")
        }
        stopPing()
        _readingState.value = ReadingState.IDLE
        _notice.value = null
    }

    private fun finishInternal() {
        stopPing()
        _readingState.value = ReadingState.FINISHED

        val built = synchronized(lock) {
            tracker.build(
                startedAt = iso(startedAtMs),
                finishedAt = iso(System.currentTimeMillis()),
                durationSeconds = (accumulatedMs / 1000).toInt()
            )
        }
        pending = built
        _report.value = ReportUiState(
            saveState = SaveState.SAVING,
            environment = built.summary.environment,
            fire = built.summary.fire
        )
        upload()
    }

    private fun upload() {
        val p = pending ?: return
        _report.value = _report.value.copy(saveState = SaveState.SAVING, error = null)
        viewModelScope.launch {
            reportRepository.save(p)
                .onSuccess { id ->
                    _report.value = _report.value.copy(saveState = SaveState.SAVED, reportId = id)
                }
                .onFailure { e ->
                    _report.value = _report.value.copy(saveState = SaveState.ERROR, error = e.message)
                }
        }
    }

    fun retryUpload() {
        if (_report.value.saveState == SaveState.ERROR) upload()
    }

    private fun processTelemetry(message: String) {
        val json = try {
            JSONObject(message)
        } catch (e: Exception) {
            return
        }
        if (!json.has("mq2")) return

        lastTelemetry = System.currentTimeMillis()
        _carOnline.value = true

        val reading = SensorReading(
            mq2 = json.optInt("mq2"),
            mq6 = json.optInt("mq6"),
            mq135 = json.optInt("mq135"),
            flame = json.optInt("flame"),
            estado = json.optString("estado", "Sin datos"),
            hasData = true,
            fire = json.optInt("fire", 0) == 1
        )
        val autoMode = json.optInt("auto", -1)
        val state = _readingState.value

        if (state == ReadingState.PAUSED) {
            if (reading.fire) onFire(reading)
            return
        }

        _sensorReading.value = reading

        if (state == ReadingState.READING) {
            if (reading.fire) {
                onFire(reading)
                return
            }
            synchronized(lock) { tracker.add(reading) }

            val sinceCommand = System.currentTimeMillis() - lastCommandAt
            if (autoMode >= 0 && autoMode != 1 && sinceCommand > GRACE_AFTER_COMMAND_MS) {
                pauseInternal()
                _notice.value = "El carrito se detuvo (se perdió la señal). Presiona Reanudar para continuar."
            }
        }
    }

    private fun onFire(reading: SensorReading) {
        _sensorReading.value = reading
        synchronized(lock) { tracker.add(reading) }
        if (_readingState.value == ReadingState.READING) {
            accumulatedMs += System.currentTimeMillis() - runStartMs
        }
        send("AUTO_STOP")
        finishInternal()
        _fireAlarm.tryEmit(Unit)
    }

    private fun startPing() {
        pingJob?.cancel()
        pingJob = viewModelScope.launch {
            while (isActive) {
                delay(PING_INTERVAL_MS)
                send("AUTO_PING")
            }
        }
    }

    private fun stopPing() {
        pingJob?.cancel()
        pingJob = null
    }

    private fun iso(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(ms))

    override fun onCleared() {
        val state = _readingState.value
        if (state == ReadingState.READING || state == ReadingState.PAUSED) {
            mqttRepository.sendCommand("AUTO_STOP")
        }
        mqttRepository.disconnect()
        super.onCleared()
    }
}
