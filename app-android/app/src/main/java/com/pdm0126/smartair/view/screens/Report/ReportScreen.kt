package com.pdm0126.smartair.view.screens.Report

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.smartair.model.ReadingDto
import com.pdm0126.smartair.navigation.Routes
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.utils.formatDuration
import com.pdm0126.smartair.utils.formatReportDate
import com.pdm0126.smartair.utils.recommendationFor
import com.pdm0126.smartair.utils.riskColor
import com.pdm0126.smartair.utils.riskLabel
import com.pdm0126.smartair.utils.summaryOrNull
import com.pdm0126.smartair.view.components.AppButton
import com.pdm0126.smartair.view.components.BottomNavBar
import com.pdm0126.smartair.view.components.InfoCard
import com.pdm0126.smartair.view.components.LevelBar
import com.pdm0126.smartair.view.components.RefreshableScroll
import com.pdm0126.smartair.view.components.StatusPill
import com.pdm0126.smartair.viewmodel.ReportsViewModel

private val Coral = Color(0xFFF26B4F)
private val CoralLight = Color(0xFFFF8A6B)
private val Cream = Color(0xFFFFF4E6)

private val WaveShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, 0f)
    lineTo(w, 0f)
    lineTo(w, h * 0.81f)
    cubicTo(w, h * 0.945f, w * 0.88f, h * 0.976f, w * 0.76f, h * 0.93f)
    cubicTo(w * 0.58f, h * 0.87f, w * 0.43f, h * 1.01f, w * 0.22f, h * 0.95f)
    cubicTo(w * 0.08f, h * 0.92f, 0f, h * 0.90f, 0f, h * 0.81f)
    close()
}
private data class SensorInfo(
    val type: String,
    val name: String,
    val description: String,
    val caption: String,
    val color: Color
)

private val SENSORS = listOf(
    SensorInfo("mq6", "MQ-6", "Gas LPG", "valor más alto", Color(0xFFB0DDC7)),
    SensorInfo("mq2", "MQ-2", "Humo y gas combustible", "valor más alto", Color(0xFFF7D68A)),
    SensorInfo("mq135", "MQ-135", "Calidad del aire", "valor más alto", Color(0xFFAECBF2)),
    SensorInfo("flame", "Sensor de llama", "Detección de fuego", "valor más bajo", Color(0xFFCBADE8))
)

@Composable
fun ReportScreen(
    reportId: String,
    onTabClick: (Routes) -> Unit,
    viewModel: ReportsViewModel = viewModel()
) {
    val state by viewModel.detail.collectAsState()

    LaunchedEffect(reportId) { viewModel.loadReport(reportId) }

    val report = state.report
    val summary = report?.summaryOrNull()
    val risk = report?.riskLevel ?: "safe"
    val fire = summary?.fire == true
    val readingsByType = state.readings.associateBy { it.sensorType }

    val overallTextColor = if (risk == "danger") Color.White else AppColors.Ink

    val overallTitle = when {
        fire -> "Se detectó fuego"
        risk == "danger" -> "Ambiente peligroso"
        risk == "caution" -> "Ambiente con precaución"
        else -> "Ambiente seguro"
    }

    val recommendation = summary?.recommendation?.takeIf { it.isNotBlank() }
        ?: recommendationFor(risk, fire)

    Scaffold(
        containerColor = AppColors.Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            BottomNavBar(
                selected = Routes.History,
                onTabClick = onTabClick
            )
        }
    ) { padding ->

        RefreshableScroll(
            modifier = Modifier.padding(padding),
            onRefresh = { viewModel.refreshReport(reportId) }
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(WaveShape)
                    .background(Brush.verticalGradient(listOf(CoralLight, Coral)))
            ) {
                Bubble(Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = 80.dp), 22.dp)
                Bubble(Modifier.align(Alignment.TopEnd).offset(x = (-20).dp, y = 110.dp), 12.dp)
                Bubble(Modifier.align(Alignment.BottomStart).offset(x = 28.dp, y = (-26).dp), 14.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 22.dp, top = 16.dp, bottom = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onTabClick(Routes.History) },
                        modifier = Modifier.background(Cream, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar",
                            tint = AppColors.Ink
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Reporte",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )

                        Text(
                            text = if (report == null) "Inspección automática" else formatReportDate(report.startedAt ?: report.createdAt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                if (report == null) {
                    Text(
                        text = state.error ?: "Cargando reporte...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) AppColors.Danger else AppColors.Ink
                    )
                } else {

                    if (fire) {
                        InfoCard(containerColor = AppColors.Danger) {
                            Text(
                                text = "¡Hubo fuego durante la inspección!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "El carrito se detuvo y el reporte se terminó automáticamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }

                    InfoCard(containerColor = riskColor(risk)) {
                        Text(
                            text = "Estado del ambiente",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = overallTextColor
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = overallTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = overallTextColor
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        StatusPill(
                            text = riskLabel(risk),
                            containerColor = Color.White,
                            contentColor = AppColors.Ink
                        )
                    }

                    InfoCard {
                        Text(
                            text = "Recomendación",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Ink
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = recommendation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Ink
                        )
                    }

                    Text(
                        text = "Resumen del recorrido",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.Ink
                    )

                    InfoCard {
                        ReportDetail("Fecha", formatReportDate(report.startedAt ?: report.createdAt))
                        ReportDetail("Tipo de recorrido", "Automático")
                        ReportDetail("Duración", formatDuration(report.durationSeconds))

                        if (summary != null) {
                            ReportDetail("Lecturas analizadas", summary.samples.toString())

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "Seguro: ${summary.safeCount}",
                                    containerColor = AppColors.Mint
                                )

                                StatusPill(
                                    text = "Precaución: ${summary.cautionCount}",
                                    containerColor = AppColors.Yellow
                                )

                                StatusPill(
                                    text = "Peligro: ${summary.dangerCount}",
                                    containerColor = AppColors.Danger,
                                    contentColor = Color.White
                                )
                            }
                        }
                    }

                    Text(
                        text = "Valores de los sensores",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.Ink
                    )

                    SENSORS.forEach { sensor ->
                        SensorReportCard(sensor, readingsByType[sensor.type])
                    }
                }

                AppButton(
                    text = "Volver al historial",
                    onClick = { onTabClick(Routes.History) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    containerColor = Color(0xFFBBA0E5),
                    contentColor = AppColors.Ink
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun Bubble(modifier: Modifier, size: Dp) {
    Box(
        modifier = modifier
            .size(size)
            .border(3.dp, Cream.copy(alpha = 0.8f), CircleShape)
    )
}

@Composable
private fun SensorReportCard(sensor: SensorInfo, reading: ReadingDto?) {
    val value = reading?.value?.toDoubleOrNull()?.toInt()

    InfoCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = sensor.color
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = sensor.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Ink
                )

                Text(
                    text = sensor.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Ink
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = value?.toString() ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.Ink
                )

                Text(
                    text = sensor.caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.Ink
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val fraction = if (value == null) 0f else {
            val f = (value / 4095f).coerceIn(0f, 1f)
            if (sensor.type == "flame") 1f - f else f
        }

        LevelBar(
            fraction = fraction,
            color = AppColors.Ink
        )

        Spacer(modifier = Modifier.height(8.dp))

        StatusPill(
            text = if (reading == null) "Sin datos" else riskLabel(reading.riskLevel),
            containerColor = if (reading == null) AppColors.Sand else riskColor(reading.riskLevel),
            contentColor = if (reading?.riskLevel == "danger") Color.White else AppColors.Ink
        )
    }
}

@Composable
private fun ReportDetail(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Ink
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = AppColors.Ink
        )
    }
}
