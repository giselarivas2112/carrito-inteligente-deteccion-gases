package com.pdm0126.smartair.view.screens.Alert

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.view.components.AppButton
import com.pdm0126.smartair.view.components.InfoCard
import com.pdm0126.smartair.view.components.StatusPill
import com.pdm0126.smartair.viewmodel.MqttViewModel

@Composable
fun AlertScreen(
  navigateToHistory: () -> Unit,
  navigateBack: () -> Unit,
  mqttViewModel: MqttViewModel = viewModel()
) {

  LaunchedEffect(Unit) {
    mqttViewModel.connect()
  }

  var silenced by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(AppColors.Danger)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .systemBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = navigateBack) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Regresar",
            tint = Color.White
          )
        }

        Text(
          text = "Alerta de seguridad",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
      }

      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        StatusPill(
          text = "ALERTA ACTIVA",
          containerColor = AppColors.Cream,
          contentColor = AppColors.Danger
        )
      }

      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Warning,
          contentDescription = "Advertencia de fuego",
          tint = AppColors.Cream,
          modifier = Modifier.size(90.dp)
        )
      }

      Text(
        text = "¡Fuego detectado!",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
      )

      Text(
        text = "El sensor de llama detectó fuego durante la inspección. El carrito se detuvo y el reporte se terminó.",
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
      )

      InfoCard(containerColor = Color.White) {
        Text(
          text = "Información de la alerta",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = AppColors.Ink
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = "Causa detectada",
          style = MaterialTheme.typography.labelMedium,
          color = Color.Gray
        )

        Text(
          text = "Presencia de llama",
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Bold,
          color = AppColors.Danger
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "Nivel de riesgo",
          style = MaterialTheme.typography.labelMedium,
          color = Color.Gray
        )

        StatusPill(
          text = "PELIGRO",
          containerColor = AppColors.Danger,
          contentColor = Color.White
        )
      }

      InfoCard(containerColor = Color.White.copy(alpha = 0.16f)) {
        Text(
          text = "Recomendación de seguridad",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "No ingreses a la zona. Aléjate, llama a emergencias (911) y espera a personal capacitado. Tu reporte con el aviso de fuego se guardó en el historial.",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White
        )
      }

      Text(
        text = "¿Qué deseas hacer?",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White
      )

      AppButton(
        text = if (silenced) "Alarma silenciada" else "Silenciar alarma",
        onClick = {
          if (!silenced) {
            silenced = true
            mqttViewModel.silenceAlarm()
          }
        },
        modifier = Modifier.fillMaxWidth(),
        containerColor = AppColors.Cream,
        contentColor = AppColors.Ink
      )

      AppButton(
        text = "Ver historial",
        onClick = navigateToHistory,
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.White,
        contentColor = AppColors.Danger
      )

      AppButton(
        text = "Volver",
        onClick = navigateBack,
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.White.copy(alpha = 0.16f),
        contentColor = Color.White
      )

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
