package com.example.dopravce.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DispatchTeal

/**
 * Živá železniční animace jedoucího vlaku po trati.
 * Zobrazuje trať, pražce, telegrafní sloupy, elektrickou trakci a jedoucí soupravu.
 */
@Composable
fun AnimatedTrainRunner(
    modifier: Modifier = Modifier,
    isAccelerated: Boolean = false,
    trainLabel: String = "Expres"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "train_motion")

    val durationMs = if (isAccelerated) 1800 else 6000

    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "train_position"
    )

    val wheelRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAccelerated) 250 else 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel_spin"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        DispatchNavy,
                        Color(0xFF1E293B)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            val groundY = height * 0.78f
            val railY = groundY - 4f
            val catenaryY = height * 0.18f

            // 1. Vzdálené kopce na horizontu
            val hillColor = Color(0xFF152238)
            val hillPath = Path().apply {
                moveTo(0f, groundY)
                cubicTo(width * 0.25f, groundY - 18f, width * 0.5f, groundY - 8f, width * 0.75f, groundY - 22f)
                lineTo(width, groundY - 12f)
                lineTo(width, groundY)
                close()
            }
            drawPath(hillPath, hillColor)

            // 2. Trakční vedení (catenary wire)
            drawLine(
                color = Color.LightGray.copy(alpha = 0.25f),
                start = Offset(0f, catenaryY),
                end = Offset(width, catenaryY),
                strokeWidth = 1.5f
            )

            // Sloupy trakčního vedení posouvající se
            val poleSpacing = 160f
            val poleOffset = (progress * width * 1.5f) % poleSpacing
            var poleX = -poleOffset
            while (poleX < width + 50f) {
                if (poleX >= -20f) {
                    // Sloup
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.4f),
                        start = Offset(poleX, groundY),
                        end = Offset(poleX, catenaryY - 6f),
                        strokeWidth = 2.5f
                    )
                    // Výložník
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.4f),
                        start = Offset(poleX - 8f, catenaryY),
                        end = Offset(poleX + 14f, catenaryY),
                        strokeWidth = 2f
                    )
                }
                poleX += poleSpacing
            }

            // 3. Kolejový svršek a štěrk
            drawRect(
                color = Color(0xFF243447),
                topLeft = Offset(0f, railY),
                size = Size(width, height - railY)
            )

            // Pražce
            val tieSpacing = 22f
            val tieOffset = (progress * width * 2.5f) % tieSpacing
            var tieX = -tieOffset
            while (tieX < width + 20f) {
                drawLine(
                    color = Color(0xFF475569),
                    start = Offset(tieX, railY + 2f),
                    end = Offset(tieX, railY + 10f),
                    strokeWidth = 4f
                )
                tieX += tieSpacing
            }

            // Samotná kolejnice
            drawLine(
                color = Color(0xFF94A3B8),
                start = Offset(0f, railY),
                end = Offset(width, railY),
                strokeWidth = 3f
            )

            // 4. Vlak (Lokomotiva a 2 vagóny) jedoucí zleva doprava
            val trainTotalWidth = 240f
            val startX = -trainTotalWidth + (progress * (width + trainTotalWidth + 80f))

            // Kužel světla reflektoru
            val lightConePath = Path().apply {
                moveTo(startX + trainTotalWidth, railY - 14f)
                lineTo(startX + trainTotalWidth + 90f, railY - 24f)
                lineTo(startX + trainTotalWidth + 90f, railY)
                close()
            }
            drawPath(
                lightConePath,
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFEF08A).copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    startX = startX + trainTotalWidth,
                    endX = startX + trainTotalWidth + 90f
                )
            )

            // Zadní vůz 2
            val car2X = startX
            val carWidth = 65f
            val carHeight = 24f
            val carY = railY - carHeight - 5f

            drawRoundRect(
                color = Color(0xFF1E3A8A),
                topLeft = Offset(car2X, carY),
                size = Size(carWidth, carHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Okna vozu 2
            for (w in 0..3) {
                drawRect(
                    color = Color(0xFFFDE047).copy(alpha = 0.85f),
                    topLeft = Offset(car2X + 8f + (w * 13f), carY + 4f),
                    size = Size(9f, 8f)
                )
            }
            // Kola vozu 2
            drawCircle(Color(0xFF475569), radius = 4f, center = Offset(car2X + 12f, railY - 3f))
            drawCircle(Color(0xFF475569), radius = 4f, center = Offset(car2X + carWidth - 12f, railY - 3f))

            // Spojka 1
            drawLine(Color.DarkGray, Offset(car2X + carWidth, carY + 14f), Offset(car2X + carWidth + 8f, carY + 14f), strokeWidth = 3f)

            // Vůz 1
            val car1X = car2X + carWidth + 8f
            drawRoundRect(
                color = Color(0xFF0369A1),
                topLeft = Offset(car1X, carY),
                size = Size(carWidth, carHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
            for (w in 0..3) {
                drawRect(
                    color = Color(0xFFFDE047).copy(alpha = 0.85f),
                    topLeft = Offset(car1X + 8f + (w * 13f), carY + 4f),
                    size = Size(9f, 8f)
                )
            }
            drawCircle(Color(0xFF475569), radius = 4f, center = Offset(car1X + 12f, railY - 3f))
            drawCircle(Color(0xFF475569), radius = 4f, center = Offset(car1X + carWidth - 12f, railY - 3f))

            // Spojka 2
            drawLine(Color.DarkGray, Offset(car1X + carWidth, carY + 14f), Offset(car1X + carWidth + 8f, carY + 14f), strokeWidth = 3f)

            // Lokomotiva v čele
            val locoX = car1X + carWidth + 8f
            val locoWidth = 80f
            val locoHeight = 26f
            val locoY = railY - locoHeight - 5f

            // Tělo lokomotivy
            drawRoundRect(
                color = DispatchTeal,
                topLeft = Offset(locoX, locoY),
                size = Size(locoWidth, locoHeight),
                cornerRadius = CornerRadius(4f, 6f)
            )

            // Čelní sklo strojvedoucího
            drawRoundRect(
                color = Color(0xFF38BDF8),
                topLeft = Offset(locoX + locoWidth - 16f, locoY + 4f),
                size = Size(12f, 9f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Boční okno
            drawRect(
                color = Color(0xFFFDE047).copy(alpha = 0.75f),
                topLeft = Offset(locoX + locoWidth - 36f, locoY + 4f),
                size = Size(14f, 8f)
            )

            // Pantograf na střeše
            val pantoX = locoX + 28f
            val pantoPath = Path().apply {
                moveTo(pantoX - 8f, locoY)
                lineTo(pantoX, catenaryY)
                lineTo(pantoX + 8f, locoY)
                moveTo(pantoX - 12f, catenaryY)
                lineTo(pantoX + 12f, catenaryY)
            }
            drawPath(pantoPath, Color(0xFFE2E8F0), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f))

            // Kola lokomotivy
            drawCircle(Color(0xFF334155), radius = 5f, center = Offset(locoX + 14f, railY - 3f))
            drawCircle(Color(0xFF334155), radius = 5f, center = Offset(locoX + 32f, railY - 3f))
            drawCircle(Color(0xFF334155), radius = 5f, center = Offset(locoX + locoWidth - 32f, railY - 3f))
            drawCircle(Color(0xFF334155), radius = 5f, center = Offset(locoX + locoWidth - 14f, railY - 3f))

            // Čelní reflektor (LED)
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 3.5f,
                center = Offset(locoX + locoWidth - 1f, railY - 14f)
            )

            // Návěstidlo vpravo
            val signalX = width - 28f
            drawLine(Color.Gray, Offset(signalX, groundY), Offset(signalX, groundY - 38f), strokeWidth = 3f)
            drawRoundRect(Color.Black, Offset(signalX - 6f, groundY - 42f), Size(12f, 24f), CornerRadius(3f, 3f))
            // Zelené volno
            drawCircle(DispatchGreen, radius = 4f, center = Offset(signalX, groundY - 34f))
            // Svatozář zeleného světla
            drawCircle(DispatchGreen.copy(alpha = 0.35f), radius = 8f, center = Offset(signalX, groundY - 34f))
        }
    }
}
