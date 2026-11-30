package com.pdm0126.smartair.view.screens.Control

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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdm0126.smartair.navigation.Routes
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.view.components.AppButton
import com.pdm0126.smartair.view.components.CarPreview
import com.pdm0126.smartair.view.components.DirectionPad
import com.pdm0126.smartair.view.components.InfoCard
import com.pdm0126.smartair.view.components.RefreshableScroll
import com.pdm0126.smartair.view.components.StatusPill
import com.pdm0126.smartair.viewmodel.ControlViewModel
import com.pdm0126.smartair.viewmodel.MAX_SPEED
import com.pdm0126.smartair.viewmodel.MIN_SPEED
import kotlin.math.roundToInt

private val Coral = Color(0xFFF26B4F)
private val CoralLight = Color(0xFFFF8A6B)
private val Cream = Color(0xFFFFF4E6)
private val Connected = Color(0xFFBFE8C0)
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
fun ControlScreen(
  onTabClick: (Routes) -> Unit,
  viewModel: ControlViewModel = viewModel()
) {

  val state by viewModel.uiState.collectAsState()

  LaunchedEffect(Unit) {
    viewModel.connect()
  }

  DisposableEffect(Unit) {
    onDispose { viewModel.stop() }
  }

  Scaffold(
    containerColor = AppColors.Cream,
    contentWindowInsets = WindowInsets(0, 0, 0, 0)
  ) { padding ->

    RefreshableScroll(
      modifier = Modifier.padding(padding),
      onRefresh = { if (!state.isConnected) viewModel.reconnect() }
    )  {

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
            onClick = {
              viewModel.stop()
              onTabClick(Routes.Home)
            },
            modifier = Modifier.background(Cream, CircleShape)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = AppColors.Ink
            )
          }

          Column(
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = "Control manual",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White
            )

            Text(
              text = "Conduce tu carrito",
              style = MaterialTheme.typography.bodyMedium,
              color = AppColors.Ink
            )
          }

          StatusPill(
            text = if (state.isConnected) "Conectado" else "Sin conexión",
            containerColor = if (state.isConnected) Connected else AppColors.Sand
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {

        InfoCard {
          Text(
            text = "Recomendación de seguridad",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = "Mantén el carrito bajo supervisión. Si se pierde la conexión, se detendrá solo.",
            style = MaterialTheme.typography.bodySmall
          )
        }

        InfoCard {
          Text(
            text = "Tu carrito",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )

          Spacer(modifier = Modifier.height(10.dp))

          CarPreview(direction = state.activeDirection)

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = state.activeDirection?.label
              ?: if (state.isConnected) "Detenido" else "Sin conexión con el carrito",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )

          if (!state.isConnected && state.error != null) {
            Text(
              text = state.error ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = AppColors.Danger,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth()
            )
          }

          if (!state.isConnected) {
            Spacer(modifier = Modifier.height(10.dp))

            AppButton(
              text = "Reconectar",
              onClick = viewModel::reconnect,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
              containerColor = Color(0xFFAECBF2),
              contentColor = AppColors.Ink
            )
          }
        }

        InfoCard {
          Text(
            text = "Velocidad: ${state.speed} %",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )

          Text(
            text = "Empieza despacio para que no se caigan los componentes.",
            style = MaterialTheme.typography.bodySmall
          )

          Slider(
            value = state.speed.toFloat(),
            onValueChange = { viewModel.onSpeedChange(it.roundToInt()) },
            valueRange = MIN_SPEED.toFloat()..MAX_SPEED.toFloat(),
            steps = 12,
            colors = SliderDefaults.colors(
              thumbColor = Coral,
              activeTrackColor = Coral
            )
          )
        }

        InfoCard {
          Text(
            text = "Dirección del movimiento",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )

          Text(
            text = "Mantén presionada una flecha para conducir el carrito.",
            style = MaterialTheme.typography.bodySmall
          )

          Spacer(modifier = Modifier.height(24.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
          ) {
            DirectionPad(
              enabled = state.isConnected,
              onPress = viewModel::onPress,
              onRelease = viewModel::onRelease,
              onStop = viewModel::stop
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          Text(
            text = "Al soltar la flecha el carrito se detiene. También puedes usar el botón STOP del centro.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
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