package com.pdm0126.smartair.view.screens.AutoRoute

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import com.pdm0126.smartair.navigation.Routes
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.view.components.AppButton
import com.pdm0126.smartair.view.components.InfoCard
import com.pdm0126.smartair.view.components.LevelBar
import com.pdm0126.smartair.view.components.RefreshableScroll
import com.pdm0126.smartair.view.components.StatusPill
import com.pdm0126.smartair.viewmodel.MqttViewModel
import com.pdm0126.smartair.viewmodel.ReadingState
import com.pdm0126.smartair.viewmodel.SaveState

private val Coral = Color(0xFFF26B4F)
private val CoralLight = Color(0xFFFF8A6B)
private val Cream = Color(0xFFFFF4E6)
private val DisabledGray = Color(0xFFD6D6D6)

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
fun AutoRouteScreen(
  onTabClick: (Routes) -> Unit,
  navigateToAlert: () -> Unit,
  navigateToReport: (String) -> Unit,
  mqttViewModel: MqttViewModel = composeViewModel()
) {
  LaunchedEffect(Unit) {
    mqttViewModel.connect()
  }

  LaunchedEffect(Unit) {
    mqttViewModel.fireAlarm.collect { navigateToAlert() }
  }

  val isConnected by mqttViewModel.isConnected.collectAsState()
  val carOnline by mqttViewModel.carOnline.collectAsState()
  val sensorReading by mqttViewModel.sensorReading.collectAsState()
  val readingState by mqttViewModel.readingState.collectAsState()
  val report by mqttViewModel.report.collectAsState()
  val notice by mqttViewModel.notice.collectAsState()

  var showStartDialog by remember { mutableStateOf(false) }
  var showExitDialog by remember { mutableStateOf(false) }

  val hasData = sensorReading.hasData
  val reading = readingState == ReadingState.READING
  val paused = readingState == ReadingState.PAUSED
  val finished = readingState == ReadingState.FINISHED
  val active = reading || paused
  val canStart = isConnected && carOnline
  BackHandler(enabled = active) { showExitDialog = true }

  val goBack: () -> Unit = {
    if (active) showExitDialog = true else onTabClick(Routes.Home)
  }

  if (showStartDialog) {
    AlertDialog(
      onDismissRequest = { showStartDialog = false },
      containerColor = Cream,
      title = {
        Text(
          text = "Antes de iniciar",
          fontWeight = FontWeight.ExtraBold,
          color = AppColors.Ink
        )
      },
      text = {
        Text(
          text = "Recuerda que los sensores deben haberse calentado durante 40 minutos antes de tomar los valores del reporte; así las lecturas son congruentes.\n\nAl confirmar, el carrito empezará a moverse solo.",
          color = AppColors.Ink
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showStartDialog = false
          mqttViewModel.startReport()
        }) {
          Text("Confirmar recorrido", fontWeight = FontWeight.Bold, color = Coral)
        }
      },
      dismissButton = {
        TextButton(onClick = { showStartDialog = false }) {
          Text("Cancelar", color = AppColors.Ink)
        }
      }
    )
  }

  // ---------- Confirmar salida con recorrido en curso ----------
  if (showExitDialog) {
    AlertDialog(
      onDismissRequest = { showExitDialog = false },
      containerColor = Cream,
      title = {
        Text(
          text = "¿Salir del recorrido?",
          fontWeight = FontWeight.ExtraBold,
          color = AppColors.Ink
        )
      },
      text = {
        Text(
          text = "Si sales ahora, el carrito se detendrá y este reporte no se guardará.",
          color = AppColors.Ink
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showExitDialog = false
          mqttViewModel.cancelReport()
          onTabClick(Routes.Home)
        }) {
          Text("Salir y detener", fontWeight = FontWeight.Bold, color = Coral)
        }
      },
      dismissButton = {
        TextButton(onClick = { showExitDialog = false }) {
          Text("Seguir aquí", color = AppColors.Ink)
        }
      }
    )
  }

  Scaffold(
    containerColor = AppColors.Cream,
    contentWindowInsets = WindowInsets(0, 0, 0, 0)
  ) { padding ->

    RefreshableScroll(
      modifier = Modifier.padding(padding),
      onRefresh = { mqttViewModel.refreshConnection() }
    ) {

      // Cabecera coral a todo el ancho
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(WaveShape)
          .background(Brush.verticalGradient(listOf(CoralLight, Coral)))
      ) {

        Bubble(
          Modifier
            .align(Alignment.TopEnd)
            .offset(x = (-70).dp, y = 105.dp),
          22.dp
        )

        Bubble(
          Modifier
            .align(Alignment.TopEnd)
            .offset(x = (-20).dp, y = 110.dp),
          12.dp
        )

        Bubble(
          Modifier
            .align(Alignment.BottomStart)
            .offset(x = 28.dp, y = (-26).dp),
          14.dp
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 22.dp, top = 16.dp, bottom = 44.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

          IconButton(
            onClick = goBack,
            modifier = Modifier.background(Cream, CircleShape)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = AppColors.Ink
            )
          }

          // Título en dos líneas
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
          ) {
            Text(
              text = "Inspeccionar",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1
            )

            Text(
              text = "área",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1
            )
          }

          // Estado de conexión del carrito
          StatusPill(
            text = when {
              carOnline -> "Conectado"
              isConnected -> "Sin carro"
              else -> "Sin conexión"
            },
            containerColor = when {
              carOnline -> AppColors.Mint
              isConnected -> AppColors.Yellow
              else -> AppColors.Sand
            }
          )
        }
      }

      // Contenido
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {

        // Conexión: servidor y carrito
        InfoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Servidor",
              style = MaterialTheme.typography.bodyMedium,
              color = AppColors.Ink
            )
            StatusPill(
              text = if (isConnected) "Conectado" else "Sin conexión",
              containerColor = if (isConnected) AppColors.Mint else AppColors.Sand
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Carrito",
              style = MaterialTheme.typography.bodyMedium,
              color = AppColors.Ink
            )
            StatusPill(
              text = if (carOnline) "En línea" else "Sin señal",
              containerColor = if (carOnline) AppColors.Mint else AppColors.Sand
            )
          }
        }

        // Qué está pasando con los valores: vista previa o reporte
        InfoCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = when {
            reading -> AppColors.Mint
            paused -> AppColors.Yellow
            else -> Color.White
          }
        ) {
          Text(
            text = when {
              reading -> "Iniciando reporte"
              paused -> "Reporte en pausa"
              finished -> "Vista previa de sensores"
              else -> "Vista previa de sensores"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = AppColors.Ink
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = when {
              reading -> "El carrito está recorriendo el área y estos valores se están analizando para tu reporte."
              paused -> "El carrito está detenido y los valores quedaron congelados. Reanuda para seguir con el reporte."
              else -> "Estos valores son solo para revisar que tus sensores estén calibrados. No se guardan en ningún reporte hasta que inicies el recorrido."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Ink
          )
        }

        // Botón iniciar / reanudar
        val startEnabled = !reading && (paused || canStart)

        AppButton(
          text = if (paused) "Reanudar recorrido" else "Iniciar recorrido",
          onClick = {
            if (paused) {
              mqttViewModel.resumeReading()
            } else if (canStart) {
              showStartDialog = true
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
          containerColor = if (startEnabled) Color(0xFFBBA0E5) else DisabledGray,
          contentColor = AppColors.Ink
        )

        if (!active && !canStart) {
          Text(
            text = "Conecta el servidor y enciende el carrito para poder iniciar.",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Ink
          )
        }

        notice?.let {
          Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = AppColors.Danger
          )
        }

        // Botones pausar y terminar reporte
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

          AppButton(
            text = "Pausar",
            onClick = { if (reading) mqttViewModel.pauseReading() },
            modifier = Modifier
              .weight(1f)
              .height(80.dp),
            containerColor = if (reading) Color(0xFFAECBF2) else DisabledGray,
            contentColor = AppColors.Ink
          )

          AppButton(
            text = "Terminar reporte",
            onClick = { if (active) mqttViewModel.finishReport() },
            modifier = Modifier
              .weight(1f)
              .height(80.dp),
            containerColor = if (active) Color(0xFFEBA79E) else DisabledGray,
            contentColor = AppColors.Ink
          )
        }

        // Fuego detectado fuera de un reporte (vista previa)
        if (sensorReading.fire && !active) {
          InfoCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AppColors.Danger
          ) {
            Text(
              text = "¡Llama detectada!",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White
            )
            Text(
              text = "El sensor de llama detectó fuego. El carrito no se moverá mientras siga activo.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White
            )
          }
        }

        // Estado del reporte al terminar
        if (finished) {
          ReportStatusCard(
            saveState = report.saveState,
            fire = report.fire,
            error = report.error,
            onView = { report.reportId?.let(navigateToReport) },
            onRetry = mqttViewModel::retryUpload
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Lecturas de sensores
        Text(
          text = "Lecturas en vivo",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = AppColors.Ink
        )

        SensorPreview(
          name = "MQ-6",
          description = "Gas LPG",
          cardColor = Color(0xFFB0DDC7),
          value = sensorReading.mq6,
          hasData = hasData
        )

        SensorPreview(
          name = "MQ-2",
          description = "Humo y gas combustible",
          cardColor = Color(0xFFF7D68A),
          value = sensorReading.mq2,
          hasData = hasData
        )

        SensorPreview(
          name = "MQ-135",
          description = "Calidad del aire",
          cardColor = Color(0xFFAECBF2),
          value = sensorReading.mq135,
          hasData = hasData
        )

        SensorPreview(
          name = "Sensor de llama",
          description = "Detección de fuego",
          cardColor = Color(0xFFCBADE8),
          value = sensorReading.flame,
          hasData = hasData
        )

        val estadoNormalizado = sensorReading.estado.trim().lowercase()
        val estadoColor = when (estadoNormalizado) {
          "seguro" -> AppColors.Mint
          "precaucion", "precaución" -> AppColors.Yellow
          "peligro" -> AppColors.Danger
          else -> AppColors.Sand
        }

        // Evaluación del ambiente (respuesta del modelo)
        InfoCard {
          Text(
            text = "Evaluación del ambiente",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = AppColors.Ink
          )

          Spacer(modifier = Modifier.height(8.dp))

          StatusPill(
            text = if (hasData) sensorReading.estado else "Sin evaluación",
            containerColor = if (hasData) estadoColor else AppColors.Sand,
            contentColor = if (hasData && estadoNormalizado == "peligro") Color.White else AppColors.Ink
          )

          Text(
            text = if (hasData) {
              "Clasificación recibida: ${sensorReading.estado}"
            } else {
              "El nivel de seguridad se mostrará cuando se reciban las lecturas de los sensores."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.Ink
          )
        }

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun ReportStatusCard(
  saveState: SaveState,
  fire: Boolean,
  error: String?,
  onView: () -> Unit,
  onRetry: () -> Unit
) {
  InfoCard(
    modifier = Modifier.fillMaxWidth(),
    containerColor = when {
      saveState == SaveState.ERROR -> Color(0xFFF7D68A)
      fire -> Color(0xFFEBA79E)
      else -> Color(0xFFB0DDC7)
    }
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = null,
        modifier = Modifier.size(36.dp),
        tint = AppColors.Ink
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        Text(
          text = when (saveState) {
            SaveState.SAVED -> "Inspección terminada"
            SaveState.ERROR -> "No se pudo guardar"
            else -> "Guardando reporte..."
          },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = AppColors.Ink
        )

        Text(
          text = when (saveState) {
            SaveState.SAVED -> if (fire) "Tu reporte ya está listo e incluye el aviso de fuego." else "Tu reporte ya está listo."
            SaveState.ERROR -> error ?: "Revisa tu conexión a internet e inténtalo de nuevo."
            else -> "Un momento, puede tardar si el servidor estaba dormido."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = AppColors.Ink
        )
      }
    }

    if (saveState == SaveState.SAVED) {
      Spacer(modifier = Modifier.height(12.dp))
      AppButton(
        text = "Ver reporte",
        onClick = onView,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        containerColor = Color(0xFFBBA0E5),
        contentColor = AppColors.Ink
      )
    }

    if (saveState == SaveState.ERROR) {
      Spacer(modifier = Modifier.height(12.dp))
      AppButton(
        text = "Reintentar",
        onClick = onRetry,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        containerColor = Color(0xFFAECBF2),
        contentColor = AppColors.Ink
      )
    }
  }
}

@Composable
private fun Bubble(
  modifier: Modifier,
  size: Dp
) {
  Box(
    modifier = modifier
      .size(size)
      .border(
        3.dp,
        Cream.copy(alpha = 0.8f),
        CircleShape
      )
  )
}

// Tarjeta individual de cada sensor
@Composable
private fun SensorPreview(
  name: String,
  description: String,
  cardColor: Color,
  value: Int,
  hasData: Boolean
) {
  InfoCard(
    modifier = Modifier.fillMaxWidth(),
    containerColor = cardColor
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Text(
        text = name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = AppColors.Ink
      )

      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = AppColors.Ink
      )

      Text(
        text = if (hasData) value.toString() else "—",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = AppColors.Ink
      )

      StatusPill(
        text = if (hasData) "Lectura recibida" else "Sin datos",
        containerColor = if (hasData) {
          AppColors.Mint
        } else {
          AppColors.Sand
        }
      )

      LevelBar(
        fraction = if (hasData) {
          (value / 4095f).coerceIn(0f, 1f)
        } else {
          0f
        },
        color = AppColors.Ink
      )
    }
  }
}
