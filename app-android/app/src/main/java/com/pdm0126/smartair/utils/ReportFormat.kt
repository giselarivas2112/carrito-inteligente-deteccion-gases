package com.pdm0126.smartair.utils

import androidx.compose.ui.graphics.Color
import com.pdm0126.smartair.model.ReportDto
import com.pdm0126.smartair.model.ReportSummary
import com.pdm0126.smartair.ui.AppColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val summaryJson = Json { ignoreUnknownKeys = true; isLenient = true }

fun formatReportDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "Sin fecha"
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso.take(19)) ?: return iso
        SimpleDateFormat("dd/MM/yyyy · hh:mm a", Locale("es", "SV")).format(date)
    } catch (e: Exception) {
        iso
    }
}

fun formatDuration(seconds: Int?): String {
    if (seconds == null) return "—"
    val m = seconds / 60
    val s = seconds % 60
    return if (m > 0) "${m} min ${s} s" else "${s} s"
}

fun riskLabel(risk: String): String = when (risk) {
    "danger" -> "Peligro"
    "caution" -> "Precaución"
    else -> "Seguro"
}

fun riskColor(risk: String): Color = when (risk) {
    "danger" -> AppColors.Danger
    "caution" -> AppColors.Yellow
    else -> AppColors.Mint
}

fun riskOf(estado: String): String = when (estado.trim().lowercase()) {
    "peligro" -> "danger"
    "precaucion", "precaución" -> "caution"
    else -> "safe"
}

fun recommendationFor(environment: String, fire: Boolean): String = when {
    fire ->
        "Se detectó fuego. Aléjate del área y no ingreses. Llama a emergencias (911) y espera a personal capacitado."
    environment == "danger" ->
        "Ambiente peligroso. No permanezcas en el área, ventila abriendo puertas y ventanas desde afuera y cierra la fuente de gas solo si es seguro. No uses fuego ni interruptores eléctricos. Pide revisión de personal capacitado."
    environment == "caution" ->
        "Se detectaron lecturas elevadas. Ventila el área, revisa posibles fugas (mangueras y conexiones del tanque) y repite la inspección para confirmar que los niveles bajan."
    else ->
        "No se detectaron riesgos. Mantén la ventilación habitual y repite la inspección periódicamente."
}

fun ReportDto.summaryOrNull(): ReportSummary? {
    val element = routeSegments ?: return null
    return try {
        summaryJson.decodeFromJsonElement<ReportSummary>(element)
    } catch (e: Exception) {
        null
    }
}
