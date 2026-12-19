package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.random.Random

@Composable
fun IntroScreen(modifier: Modifier = Modifier, onContinue: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "btuth_intro")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "intro_pulse",
    )
    val shakeX by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 900
                0f at 0
                -9f at 45
                8f at 90
                -5f at 135
                7f at 180
                0f at 230
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "intro_shake",
    )
    val sweep by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "intro_sweep",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(role = Role.Button, onClick = onContinue)
            .background(Color(0xFF08070A)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glow = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF8B0A25).copy(alpha = 0.32f),
                    Color(0xFF24020A).copy(alpha = 0.12f),
                    Color.Transparent,
                ),
                center = center,
                radius = size.maxDimension * 0.72f,
            )
            drawRect(glow)
            val lineCount = 18
            repeat(lineCount) { index ->
                val y = (index + 1) * size.height / (lineCount + 1)
                val offset = if (index % 2 == 0) 18f else -14f
                drawLine(
                    color = Color(0xFFB6163A).copy(alpha = 0.035f),
                    start = Offset(0f, y),
                    end = Offset(size.width + offset, y),
                    strokeWidth = 1f,
                )
            }
            val bandY = size.height * (0.5f + sweep * 0.38f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFF1F55).copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                ),
                topLeft = Offset(0f, bandY - 28f),
                size = androidx.compose.ui.geometry.Size(size.width, 56f),
            )
            val random = Random(42)
            repeat(9) { index ->
                val x = random.nextFloat() * size.width
                val y = random.nextFloat() * size.height
                drawCircle(
                    color = Color(0xFFFF2D66).copy(alpha = 0.10f + (index % 3) * 0.04f),
                    radius = 2f + (index % 4) * 1.5f,
                    center = Offset(x, y),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .graphicsLayer {
                    translationX = shakeX
                },
        ) {
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF2A0913),
                                Color(0xFF10070C),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.img_btuth_icon_fg_1797684565475),
                    contentDescription = null,
                    modifier = Modifier
                        .size(92.dp)
                        .rotate(shakeX * 0.35f)
                        .graphicsLayer {
                            shadowElevation = 24f
                        },
                )
            }

            Text(
                text = "BTUTH",
                color = Color(0xFFFF3B70),
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 7.sp,
            )
            Text(
                text = "CONNECT",
                color = Color(0xFFECCDD7),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 5.sp,
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .scale(pulse)
                    .background(Color(0xFFFF174C)),
            )
        }
    }
}
