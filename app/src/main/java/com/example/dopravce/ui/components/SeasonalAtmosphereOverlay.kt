package com.example.dopravce.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import kotlinx.coroutines.isActive
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dopravce.model.Season
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ParticleShape {
    SNOW_CIRCLE,
    SNOW_CRYSTAL,
    AUTUMN_LEAF,
    BLOSSOM_PETAL,
    SUN_SPARKLE
}

private class Particle(
    var x: Float, // 0f..1f (normalized width)
    var y: Float, // 0f..1f (normalized height)
    val size: Float, // in pixels
    val speedY: Float, // vertical speed
    val swayFrequency: Float,
    val swayAmplitude: Float,
    val phase: Float,
    var rotation: Float,
    val rotationSpeed: Float,
    val drawColor: Color,
    val shape: ParticleShape
)

private const val FRAME_DRAW_INTERVAL_MS = 32L

/**
 * Hardwarově akcelerované částicové pozadí pro roční období:
 * - Podzim: Padající listí se snášením do stran a rotací
 * - Zima: Jemné sněžení s krystalky a bílými vločkami
 * - Jaro: Rozkvetlé kvítí a okvětní lístky
 * - Léto: Sluneční třpyt a poletující zlatavý pyl
 */
@Composable
fun SeasonalAtmosphereOverlay(
    season: Season,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!isEnabled) return

    val particles = remember(season) {
        createParticlesForSeason(season, count = 28)
    }
    val scratchPath = remember { Path() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var animTrigger by remember { mutableLongStateOf(0L) }

    LaunchedEffect(season, isEnabled, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastTimeMs = 0L
            var lastDrawMs = 0L
            while (isActive) {
                withInfiniteAnimationFrameMillis { frameTimeMs ->
                    if (lastTimeMs == 0L) {
                        lastTimeMs = frameTimeMs
                        lastDrawMs = frameTimeMs
                        animTrigger = frameTimeMs
                        return@withInfiniteAnimationFrameMillis
                    }
                    if (frameTimeMs - lastDrawMs < FRAME_DRAW_INTERVAL_MS) {
                        return@withInfiniteAnimationFrameMillis
                    }
                    val dt = ((frameTimeMs - lastTimeMs) / 1000f).coerceIn(0.001f, 0.08f)
                    lastTimeMs = frameTimeMs
                    lastDrawMs = frameTimeMs

                    // Aktualizace částic
                    particles.forEach { p ->
                        p.y += p.speedY * dt
                        p.rotation = (p.rotation + p.rotationSpeed * dt) % 360f

                        // Pokud částice opustí spodní okraj obrazovky, vrátí se nahoru
                        if (p.y > 1.05f) {
                            p.y = -0.05f
                            p.x = Random.nextFloat()
                        }
                    }
                    animTrigger = frameTimeMs
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("seasonal_atmosphere_overlay")
    ) {
        // Čtení animTrigger pouze v draw fázi zajišťuje překreslení bez rekompozic stromu
        val frameTime = animTrigger
        val width = size.width
        val height = size.height

        particles.forEach { p ->
            // Sinusové kolébání do stran
            val sway = sin(frameTime * 0.002f * p.swayFrequency + p.phase) * p.swayAmplitude
            val px = (p.x * width + sway).coerceIn(0f, width)
            val py = p.y * height

            rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                when (p.shape) {
                    ParticleShape.SNOW_CIRCLE -> {
                        drawCircle(
                            color = p.drawColor,
                            radius = p.size,
                            center = Offset(px, py)
                        )
                    }
                    ParticleShape.SNOW_CRYSTAL -> {
                        drawSnowCrystal(
                            center = Offset(px, py),
                            radius = p.size,
                            color = p.drawColor
                        )
                    }
                    ParticleShape.AUTUMN_LEAF -> {
                        drawAutumnLeaf(
                            center = Offset(px, py),
                            size = p.size,
                            color = p.drawColor,
                            path = scratchPath
                        )
                    }
                    ParticleShape.BLOSSOM_PETAL -> {
                        drawBlossomPetal(
                            center = Offset(px, py),
                            size = p.size,
                            color = p.drawColor,
                            path = scratchPath
                        )
                    }
                    ParticleShape.SUN_SPARKLE -> {
                        drawSunSparkle(
                            center = Offset(px, py),
                            size = p.size,
                            color = p.drawColor,
                            path = scratchPath
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSnowCrystal(center: Offset, radius: Float, color: Color) {
    val r = radius.coerceAtLeast(3f)
    val strokeWidth = (r * 0.25f).coerceIn(1.2f, 2.5f)
    // 6-ramenná vločka
    for (i in 0 until 3) {
        val angle = (i * 60f) * (Math.PI.toFloat() / 180f)
        val dx = cos(angle) * r
        val dy = sin(angle) * r
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = strokeWidth
        )
    }
    drawCircle(color = color, radius = strokeWidth * 0.9f, center = center)
}

private fun DrawScope.drawAutumnLeaf(center: Offset, size: Float, color: Color, path: Path) {
    val w = size * 0.7f
    val h = size * 1.3f
    path.reset()
    path.apply {
        moveTo(center.x, center.y - h / 2f)
        // Pravá strana listu
        cubicTo(
            center.x + w, center.y - h / 4f,
            center.x + w * 0.8f, center.y + h / 4f,
            center.x, center.y + h / 2f
        )
        // Levá strana listu
        cubicTo(
            center.x - w * 0.8f, center.y + h / 4f,
            center.x - w, center.y - h / 4f,
            center.x, center.y - h / 2f
        )
        close()
    }
    drawPath(path = path, color = color)
    // Hlavní žilka listu
    drawLine(
        color = Color.Black.copy(alpha = 0.2f),
        start = Offset(center.x, center.y - h * 0.45f),
        end = Offset(center.x, center.y + h * 0.45f),
        strokeWidth = 1.2f
    )
}

private fun DrawScope.drawBlossomPetal(center: Offset, size: Float, color: Color, path: Path) {
    val r = size
    path.reset()
    path.apply {
        moveTo(center.x, center.y - r)
        cubicTo(
            center.x + r * 0.9f, center.y - r * 0.5f,
            center.x + r * 0.7f, center.y + r * 0.8f,
            center.x, center.y + r
        )
        cubicTo(
            center.x - r * 0.7f, center.y + r * 0.8f,
            center.x - r * 0.9f, center.y - r * 0.5f,
            center.x, center.y - r
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawSunSparkle(center: Offset, size: Float, color: Color, path: Path) {
    val r = size
    val inner = r * 0.28f
    path.reset()
    path.apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + r, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + r)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - r, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

private fun createParticlesForSeason(season: Season, count: Int): List<Particle> {
    val random = Random(42 + season.ordinal)
    val particles = ArrayList<Particle>(count)

    for (i in 0 until count) {
        val x = random.nextFloat()
        val y = random.nextFloat()

        when (season) {
            Season.AUTUMN -> {
                // Teplá paleta podzimního listí: oranžová, červená, zlatavá hnědá
                val colors = listOf(
                    Color(0xFFE65100), // Sytě oranžová
                    Color(0xFFD84315), // Červeno-oranžová
                    Color(0xFFF57F17), // Zlatavý javor
                    Color(0xFFC62828), // Podzimní rudá
                    Color(0xFF8D6E63)  // Suchý dub
                )
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        size = random.nextFloat() * 10f + 10f,
                        speedY = random.nextFloat() * 0.08f + 0.04f,
                        swayFrequency = random.nextFloat() * 1.5f + 0.8f,
                        swayAmplitude = random.nextFloat() * 25f + 15f,
                        phase = random.nextFloat() * 6.28f,
                        rotation = random.nextFloat() * 360f,
                        rotationSpeed = (random.nextFloat() - 0.5f) * 60f,
                        drawColor = colors[random.nextInt(colors.size)].copy(alpha = random.nextFloat() * 0.35f + 0.45f),
                        shape = ParticleShape.AUTUMN_LEAF
                    )
                )
            }
            Season.WINTER -> {
                // Sněhové vločky a krystalky
                val colors = listOf(
                    Color.White,
                    Color(0xFFF1F5F9),
                    Color(0xFFE2E8F0),
                    Color(0xFFBAE6FD) // Jemně ledově namodralá
                )
                val isCrystal = random.nextFloat() < 0.35f
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        size = if (isCrystal) random.nextFloat() * 5f + 5f else random.nextFloat() * 3.5f + 2f,
                        speedY = random.nextFloat() * 0.06f + 0.03f,
                        swayFrequency = random.nextFloat() * 1.2f + 0.6f,
                        swayAmplitude = random.nextFloat() * 16f + 8f,
                        phase = random.nextFloat() * 6.28f,
                        rotation = random.nextFloat() * 360f,
                        rotationSpeed = (random.nextFloat() - 0.5f) * 30f,
                        drawColor = colors[random.nextInt(colors.size)].copy(alpha = random.nextFloat() * 0.4f + 0.45f),
                        shape = if (isCrystal) ParticleShape.SNOW_CRYSTAL else ParticleShape.SNOW_CIRCLE
                    )
                )
            }
            Season.SPRING -> {
                // Růžové a bílé okvětní lístky třešní/jabloní
                val colors = listOf(
                    Color(0xFFF8BBD0), // Jemná sakura růžová
                    Color(0xFFF48FB1), // Svěží růžová
                    Color(0xFFFFFFFF), // Bílá
                    Color(0xFFFF80AB)  // Květová magenta
                )
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        size = random.nextFloat() * 7f + 7f,
                        speedY = random.nextFloat() * 0.07f + 0.035f,
                        swayFrequency = random.nextFloat() * 1.8f + 1f,
                        swayAmplitude = random.nextFloat() * 22f + 12f,
                        phase = random.nextFloat() * 6.28f,
                        rotation = random.nextFloat() * 360f,
                        rotationSpeed = (random.nextFloat() - 0.5f) * 45f,
                        drawColor = colors[random.nextInt(colors.size)].copy(alpha = random.nextFloat() * 0.35f + 0.45f),
                        shape = ParticleShape.BLOSSOM_PETAL
                    )
                )
            }
            Season.SUMMER -> {
                // Zlatavé jiskřičky a sluneční pyl
                val colors = listOf(
                    Color(0xFFFDE047), // Zlatavá žlutá
                    Color(0xFFFBBF24), // Teplý jantar
                    Color(0xFFFEF08A), // Světlá sluneční
                    Color(0xFFF59E0B)  // Medový odlesk
                )
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        size = random.nextFloat() * 5f + 3f,
                        speedY = random.nextFloat() * 0.03f + 0.015f,
                        swayFrequency = random.nextFloat() * 0.8f + 0.4f,
                        swayAmplitude = random.nextFloat() * 14f + 6f,
                        phase = random.nextFloat() * 6.28f,
                        rotation = random.nextFloat() * 360f,
                        rotationSpeed = (random.nextFloat() - 0.5f) * 20f,
                        drawColor = colors[random.nextInt(colors.size)].copy(alpha = random.nextFloat() * 0.3f + 0.35f),
                        shape = ParticleShape.SUN_SPARKLE
                    )
                )
            }
        }
    }
    return particles
}
