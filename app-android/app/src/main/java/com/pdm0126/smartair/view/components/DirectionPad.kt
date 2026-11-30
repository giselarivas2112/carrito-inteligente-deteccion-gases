package com.pdm0126.smartair.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pdm0126.smartair.model.Direction
import com.pdm0126.smartair.ui.AppColors

private val PadCoral = Color(0xFFF26B4F)
private val PadCoralLight = Color(0xFFFF8A6B)
private val PadDisabled = Color(0xFFE0D6CA)

@Composable
fun DirectionPad(
  enabled: Boolean,
  onPress: (Direction) -> Unit,
  onRelease: (Direction) -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {

    HoldButton(
      icon = Icons.Filled.KeyboardArrowUp,
      description = "Adelante",
      enabled = enabled,
      onPress = { onPress(Direction.FORWARD) },
      onRelease = { onRelease(Direction.FORWARD) }
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      HoldButton(
        icon = Icons.Filled.KeyboardArrowLeft,
        description = "Izquierda",
        enabled = enabled,
        onPress = { onPress(Direction.LEFT) },
        onRelease = { onRelease(Direction.LEFT) }
      )

      StopButton(
        enabled = enabled,
        onClick = onStop
      )

      HoldButton(
        icon = Icons.Filled.KeyboardArrowRight,
        description = "Derecha",
        enabled = enabled,
        onPress = { onPress(Direction.RIGHT) },
        onRelease = { onRelease(Direction.RIGHT) }
      )
    }

    HoldButton(
      icon = Icons.Filled.KeyboardArrowDown,
      description = "Atrás",
      enabled = enabled,
      onPress = { onPress(Direction.BACK) },
      onRelease = { onRelease(Direction.BACK) }
    )
  }
}

@Composable
private fun HoldButton(
  icon: ImageVector,
  description: String,
  enabled: Boolean,
  onPress: () -> Unit,
  onRelease: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  var wasPressed by remember { mutableStateOf(false) }

  LaunchedEffect(pressed) {
    if (pressed) {
      wasPressed = true
      onPress()
    } else if (wasPressed) {
      wasPressed = false
      onRelease()
    }
  }

  val color = when {
    !enabled -> PadDisabled
    pressed -> PadCoral
    else -> PadCoralLight
  }

  Box(
    modifier = Modifier
      .size(72.dp)
      .clip(CircleShape)
      .background(color)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClick = {}
      ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = description,
      tint = Color.White,
      modifier = Modifier.size(44.dp)
    )
  }
}

@Composable
private fun StopButton(
  enabled: Boolean,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .size(72.dp)
      .clip(CircleShape)
      .background(if (enabled) AppColors.Danger else PadDisabled)
      .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = "STOP",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White
    )
  }
}