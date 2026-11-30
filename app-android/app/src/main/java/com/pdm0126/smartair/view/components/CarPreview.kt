package com.pdm0126.smartair.view.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pdm0126.smartair.model.Direction

private val CarCoral = Color(0xFFF26B4F)
private val CarCoralLight = Color(0xFFFF8A6B)
private val CarCoralDark = Color(0xFFD9573C)
private val CarCream = Color(0xFFFFF4E6)
private val CarWheel = Color(0xFF3A2E2A)
private val CarGround = Color(0xFFFFE9D2)
private val CarHeadlight = Color(0xFFFFE08A)

@Composable
fun CarPreview(
    direction: Direction?,
    modifier: Modifier = Modifier
) {
    val offsetY by animateDpAsState(
        targetValue = when (direction) {
            Direction.FORWARD -> (-14).dp
            Direction.BACK -> 14.dp
            else -> 0.dp
        },
        animationSpec = tween(250),
        label = "carOffsetY"
    )

    val rotation by animateFloatAsState(
        targetValue = when (direction) {
            Direction.LEFT -> -18f
            Direction.RIGHT -> 18f
            else -> 0f
        },
        animationSpec = tween(250),
        label = "carRotation"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CarGround),
        contentAlignment = Alignment.Center
    ) {

        Box(
            modifier = Modifier
                .offset(y = offsetY)
                .rotate(rotation)
                .size(width = 96.dp, height = 130.dp)
        ) {

            // Cuatro llantas
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(y = 14.dp)
                    .size(width = 14.dp, height = 32.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(CarWheel)
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 14.dp)
                    .size(width = 14.dp, height = 32.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(CarWheel)
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(y = (-14).dp)
                    .size(width = 14.dp, height = 32.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(CarWheel)
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(y = (-14).dp)
                    .size(width = 14.dp, height = 32.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(CarWheel)
            )

            // Cuerpo
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 72.dp, height = 118.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 28.dp,
                            topEnd = 28.dp,
                            bottomStart = 18.dp,
                            bottomEnd = 18.dp
                        )
                    )
                    .background(Brush.verticalGradient(listOf(CarCoralLight, CarCoral)))
            ) {

                // Luces delanteras
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(30.dp)
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(CarHeadlight))
                    Box(Modifier.size(10.dp).clip(CircleShape).background(CarHeadlight))
                }

                // Parabrisas con ojitos
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 30.dp)
                        .size(width = 46.dp, height = 28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CarCream),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(CarWheel))
                        Box(Modifier.size(7.dp).clip(CircleShape).background(CarWheel))
                    }
                }

                // Parte trasera
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .size(width = 40.dp, height = 10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(CarCoralDark)
                )
            }
        }
    }
}