package com.pdm0126.smartair.view.screens.History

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.smartair.model.ReportDto
import com.pdm0126.smartair.navigation.Routes
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.utils.formatReportDate
import com.pdm0126.smartair.utils.riskColor
import com.pdm0126.smartair.utils.riskLabel
import com.pdm0126.smartair.utils.summaryOrNull
import com.pdm0126.smartair.view.components.BottomNavBar
import com.pdm0126.smartair.view.components.InfoCard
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

@Composable
fun HistoryScreen(
    onTabClick: (Routes) -> Unit,
    navigateToReport: (String) -> Unit,
    viewModel: ReportsViewModel = viewModel()
) {
    val state by viewModel.history.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadReports() }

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
            onRefresh = { viewModel.refreshReports() }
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
                        onClick = { onTabClick(Routes.Home) },
                        modifier = Modifier.background(Cream, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar",
                            tint = AppColors.Ink
                        )
                    }

                    Text(
                        text = "Historial de inspecciones",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                Text(
                    text = "Reportes guardados",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.Ink
                )

                state.error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Danger
                    )
                }

                if (state.isLoading && state.reports.isEmpty()) {
                    Text(
                        text = "Cargando reportes... puede tardar un momento si el servidor estaba dormido.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Ink
                    )
                } else if (state.reports.isEmpty() && state.error == null) {
                    Text(
                        text = "Aún no tienes reportes. Cuando termines una inspección aparecerá aquí.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Ink
                    )
                }

                state.reports.forEachIndexed { index, report ->
                    HistoryReportCard(
                        reportNumber = state.reports.size - index,
                        report = report,
                        onClick = { navigateToReport(report.id) }
                    )
                }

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
private fun HistoryReportCard(
    reportNumber: Int,
    report: ReportDto,
    onClick: () -> Unit
) {
    val summary = remember(report) { report.summaryOrNull() }
    val fire = summary?.fire == true

    val statusText = when {
        fire -> "Fuego"
        report.status == "in_progress" -> "Sin terminar"
        else -> riskLabel(report.riskLevel)
    }
    val statusColor = when {
        fire -> AppColors.Danger
        report.status == "in_progress" -> AppColors.Sand
        else -> riskColor(report.riskLevel)
    }
    val statusTextColor = if (fire || (report.riskLevel == "danger" && report.status != "in_progress")) {
        Color.White
    } else {
        AppColors.Ink
    }

    InfoCard(
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                imageVector = Icons.Filled.Assessment,
                contentDescription = null,
                tint = AppColors.Purple
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Reporte #$reportNumber",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Ink
                )

                Text(
                    text = report.title.ifBlank { "Inspección automática" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Ink
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.Gray
                    )

                    Text(
                        text = formatReportDate(report.startedAt ?: report.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            StatusPill(
                text = statusText,
                containerColor = statusColor,
                contentColor = statusTextColor
            )
        }
    }
}
