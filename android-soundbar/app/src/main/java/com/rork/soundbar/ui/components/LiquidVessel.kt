package com.rork.soundbar.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** One ingredient in the vessel; [id] lets its band grow and drain smoothly. */
data class VesselLayer(val id: String, val color: Color, val parts: Int)

/**
 * The live 3D vessel: a crystal tumbler at the bar, a glass mixing bowl in the
 * kitchen. The base sits at the bottom and each addition pours in on top.
 * Drag sideways to spin it, tap to ripple it, tilt the phone to slosh it.
 */
@Composable
fun LiquidVessel(
    layers: List<VesselLayer>,
    modifier: Modifier = Modifier,
    bowl: Boolean = false,
    isShaking: Boolean = false,
    accent: Color,
    glass: Color,
    description: String
) {
    val sim = remember(bowl) { FluidSim(bowl) }
    val frame = remember { FrameClock() }
    val shaking by rememberUpdatedState(isShaking)
    SideEffect { sim.setLayers(layers) }

    LaunchedEffect(sim) {
        var last = 0L
        var pending = 0f
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) pending += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                while (pending >= STEP) {
                    sim.step(shaking)
                    pending -= STEP
                }
                frame.tick = now
            }
        }
    }

    // The accelerometer only listens while the screen is in front.
    val context = LocalContext.current
    LifecycleResumeEffect(sim) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                sim.tiltTarget = (-event.values[0] / 9.8f * 0.45f).coerceIn(-0.28f, 0.28f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { manager?.unregisterListener(listener) }
    }

    val renderer = remember(sim) { VesselRenderer(sim) }
    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .pointerInput(sim) {
                detectHorizontalDragGestures { change, amount ->
                    change.consume()
                    sim.spin(amount / size.width)
                }
            }
            .pointerInput(sim) { detectTapGestures { sim.splashRandom(0.07f) } }
    ) {
        frame.tick // redraw every frame
        renderer.run { draw(accent, glass) }
    }
}

private class FrameClock {
    var tick by mutableLongStateOf(0L)
}

private const val STEP = 1f / 60f
private const val GRID = 26
private const val TAU = (2 * PI).toFloat()

private class Band(val id: String, var color: Color, var amount: Float, var target: Float)

private class Bubble(var angle: Float, var radius: Float, var height: Float, val size: Float, val speed: Float)

/**
 * The physics: a damped-spring slosh for the whole surface, a wave-equation
 * height field for ripples, and spring-driven fill and band volumes.
 */
private class FluidSim(val bowl: Boolean) {
    val bands = mutableListOf<Band>()
    var fill = 0f
    private var fillSpeed = 0f
    private var fillTarget = 0f

    var yaw = 0f
    private var yawSpeed = 0f
    var tiltTarget = 0f
    var slopeX = 0f
    var slopeZ = 0f
    private var slopeXSpeed = 0f
    private var slopeZSpeed = 0f

    private var wave = FloatArray(GRID * GRID)
    private val waveSpeed = FloatArray(GRID * GRID)

    var time = 0f
    var pourLeft = 0f
    var pourColor = Color.White

    val bubbles = List(26) { newBubble(Random.nextFloat()) }

    private fun newBubble(height: Float) = Bubble(
        angle = Random.nextFloat() * TAU,
        radius = sqrt(Random.nextFloat()) * 0.82f,
        height = height,
        size = 0.006f + Random.nextFloat() * 0.011f,
        speed = 0.10f + Random.nextFloat() * 0.18f
    )

    fun setLayers(layers: List<VesselLayer>) {
        val first = bands.isEmpty()
        var poured: Color? = null
        layers.forEach { layer ->
            val band = bands.firstOrNull { it.id == layer.id }
            if (band == null) {
                bands.add(Band(layer.id, layer.color, if (first) layer.parts.toFloat() else 0f, layer.parts.toFloat()))
                poured = layer.color
            } else {
                if (layer.parts > band.target) poured = layer.color
                band.target = layer.parts.toFloat()
                band.color = layer.color
            }
        }
        bands.filter { band -> layers.none { it.id == band.id } }.forEach { it.target = 0f }
        val total = layers.sumOf { it.parts }
        fillTarget = (0.36f + 0.045f * total).coerceIn(0.36f, 0.84f)
        if (first) {
            // The opening pour: the glass fills as the screen arrives.
            fill = 0.08f
            poured = layers.lastOrNull()?.color
        }
        poured?.let {
            pourColor = it
            pourLeft = 0.9f
        }
    }

    fun spin(fraction: Float) {
        yawSpeed = (yawSpeed + fraction * 9f).coerceIn(-7f, 7f)
        slopeXSpeed += fraction * 2.4f
    }

    fun splash(x: Float, z: Float, strength: Float) {
        val cx = ((x + 1f) / 2f * (GRID - 1)).toInt()
        val cz = ((z + 1f) / 2f * (GRID - 1)).toInt()
        for (i in -2..2) for (j in -2..2) {
            val gx = cx + i
            val gz = cz + j
            if (gx in 0 until GRID && gz in 0 until GRID) {
                wave[gz * GRID + gx] -= strength * exp(-(i * i + j * j) / 2f)
            }
        }
    }

    fun splashRandom(strength: Float) {
        splash(Random.nextFloat() - 0.5f, Random.nextFloat() - 0.5f, strength)
        slopeZSpeed += strength * 3f
    }

    /** Ripple height at a point of the unit disc. */
    fun ripple(x: Float, z: Float): Float {
        val gx = ((x + 1f) / 2f * (GRID - 1)).coerceIn(0f, GRID - 1.001f)
        val gz = ((z + 1f) / 2f * (GRID - 1)).coerceIn(0f, GRID - 1.001f)
        val ix = gx.toInt()
        val iz = gz.toInt()
        val fx = gx - ix
        val fz = gz - iz
        val a = wave[iz * GRID + ix] * (1 - fx) + wave[iz * GRID + ix + 1] * fx
        val b = wave[(iz + 1) * GRID + ix] * (1 - fx) + wave[(iz + 1) * GRID + ix + 1] * fx
        return a * (1 - fz) + b * fz
    }

    fun step(shaking: Boolean) {
        time += STEP

        // Spin with friction, settling into a slow showroom turn.
        yaw = (yaw + yawSpeed * STEP) % TAU
        yawSpeed += (0.22f - yawSpeed) * 0.025f

        slopeXSpeed += ((tiltTarget - slopeX) * 70f - slopeXSpeed * 2.2f) * STEP
        slopeZSpeed += (-slopeZ * 62f - slopeZSpeed * 2.0f) * STEP
        if (shaking) {
            slopeXSpeed += sin(time * 26f) * 0.55f
            slopeZSpeed += cos(time * 21f) * 0.35f
            if (Random.nextFloat() < 0.25f) splashRandom(0.035f)
        }
        slopeX = (slopeX + slopeXSpeed * STEP).coerceIn(-0.36f, 0.36f)
        slopeZ = (slopeZ + slopeZSpeed * STEP).coerceIn(-0.30f, 0.30f)

        fillSpeed += ((fillTarget - fill) * 55f - fillSpeed * 9f) * STEP
        fill += fillSpeed * STEP
        bands.forEach { it.amount += (it.target - it.amount) * 0.07f }
        bands.removeAll { it.target == 0f && it.amount < 0.02f }

        if (pourLeft > 0f) {
            pourLeft -= STEP
            if (Random.nextFloat() < 0.5f) {
                splash((Random.nextFloat() - 0.5f) * 0.2f, (Random.nextFloat() - 0.5f) * 0.2f, 0.022f)
            }
        } else if (Random.nextFloat() < 0.04f) {
            splash(Random.nextFloat() * 1.4f - 0.7f, Random.nextFloat() * 1.4f - 0.7f, 0.008f)
        }

        // Discrete wave equation; edges reflect.
        for (z in 0 until GRID) for (x in 0 until GRID) {
            val i = z * GRID + x
            val here = wave[i]
            val left = if (x > 0) wave[i - 1] else here
            val right = if (x < GRID - 1) wave[i + 1] else here
            val back = if (z > 0) wave[i - GRID] else here
            val front = if (z < GRID - 1) wave[i + GRID] else here
            waveSpeed[i] = (waveSpeed[i] + ((left + right + back + front) / 4f - here) * 0.9f) * 0.975f
        }
        for (i in wave.indices) wave[i] = (wave[i] + waveSpeed[i]) * 0.996f

        bubbles.forEach {
            it.height += it.speed * STEP * if (shaking) 3f else 1f
            it.angle += STEP * (0.2f + yawSpeed * 0.15f)
            if (it.height > 1f) {
                it.height = 0f
                it.radius = sqrt(Random.nextFloat()) * 0.82f
            }
        }
    }
}

/** A projected point: screen position plus depth (larger is nearer). */
private data class P(val x: Float, val y: Float, val depth: Float)

private class VesselRenderer(private val sim: FluidSim) {
    private val bowl = sim.bowl
    private val tall = if (bowl) 0.80f else 1.0f
    private val topRadius = if (bowl) 0.66f else 0.46f
    private val bottomRadius = if (bowl) 0.30f else 0.35f
    private val pitchSin = sin(0.42f)
    private val pitchCos = cos(0.42f)

    private var unit = 1f
    private var originX = 0f
    private var originY = 0f

    private fun radiusAt(y: Float): Float {
        val t = (y / tall).coerceIn(0f, 1f)
        return if (bowl) {
            bottomRadius + (topRadius - bottomRadius) * sin(t * PI.toFloat() / 2f).pow(0.68f)
        } else {
            val heel = 1f - (1f - (t / 0.12f).coerceAtMost(1f)).pow(2) * 0.10f
            (bottomRadius + (topRadius - bottomRadius) * t) * heel
        }
    }

    /** x runs right, y up, z toward the viewer. */
    private fun project(x: Float, y: Float, z: Float): P {
        val depth = z * pitchCos + y * pitchSin
        val perspective = 4.6f / (4.6f - (depth - tall * pitchSin / 2f))
        val up = y * pitchCos - z * pitchSin - tall * pitchCos / 2f
        return P(originX + x * unit * perspective, originY - up * unit * perspective, depth)
    }

    private fun ring(angle: Float, y: Float, scale: Float = 1f): P {
        val r = radiusAt(y) * scale
        return project(r * sin(angle), y, r * cos(angle))
    }

    /** Height of a liquid surface at screen angle [angle], [reach] of the way to the wall. */
    private fun surface(level: Float, angle: Float, reach: Float, motion: Float): Float {
        val sx = sin(angle) * reach
        val sz = cos(angle) * reach
        val world = angle - sim.yaw
        val r = radiusAt(level)
        val slosh = (sim.slopeX * sx + sim.slopeZ * sz) * r
        val swell = sin(world * 2f + sim.time * 2.3f + reach * 3f) * 0.008f * reach
        val ripple = sim.ripple(sin(world) * reach, cos(world) * reach)
        return (level + (slosh + swell + ripple) * motion).coerceIn(0.015f, tall * 0.985f)
    }

    fun DrawScope.draw(accent: Color, glass: Color) {
        val spanY = tall * pitchCos + 2f * topRadius * pitchSin + if (bowl) 0.34f else 0.22f
        unit = min(size.height / spanY, size.width / (topRadius * 2.45f))
        originX = size.width / 2f
        originY = size.height / 2f + if (bowl) unit * 0.08f else unit * 0.04f

        floorLight(accent)
        backGlass(glass)
        val total = sim.bands.sumOf { it.amount.toDouble() }.toFloat()
        if (total > 0f) {
            val level = (sim.fill * tall).coerceIn(0.05f, tall * 0.95f)
            liquid(level, total)
            floaters(level)
        }
        if (sim.pourLeft > 0f) pour()
        frontGlass(accent, glass)
        if (bowl) steam(glass)
    }

    private fun DrawScope.floorLight(accent: Color) {
        val c = project(0f, -0.08f, 0f)
        val w = unit * topRadius * 2.6f
        val h = w * 0.32f
        drawOval(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(c.x, c.y), radius = w / 2f
            ),
            topLeft = Offset(c.x - w / 2f, c.y - h / 2f),
            size = Size(w, h)
        )
        val shadow = unit * bottomRadius * 2.3f
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(c.x - shadow / 2f, c.y - shadow * 0.17f),
            size = Size(shadow, shadow * 0.36f)
        )
    }

    private fun loop(y: Float, scale: Float = 1f): Path = Path().apply {
        for (i in 0..48) {
            val p = ring(i / 48f * TAU, y, scale)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }

    /** Outline of the wall between two heights, front edge of each ring. */
    private fun wall(from: (Float) -> Float, to: (Float) -> Float, scale: Float): Path = Path().apply {
        val n = 28
        fun angle(i: Int) = -PI.toFloat() / 2f + PI.toFloat() * i / n
        for (i in 0..n) {
            val p = ring(angle(i), from(angle(i)), scale)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        val right = PI.toFloat() / 2f
        for (s in 1..10) {
            val p = ring(right, from(right) + (to(right) - from(right)) * s / 10f, scale)
            lineTo(p.x, p.y)
        }
        for (i in n downTo 0) {
            val p = ring(angle(i), to(angle(i)), scale)
            lineTo(p.x, p.y)
        }
        for (s in 9 downTo 1) {
            val p = ring(-right, from(-right) + (to(-right) - from(-right)) * s / 10f, scale)
            lineTo(p.x, p.y)
        }
        close()
    }

    private fun DrawScope.backGlass(glass: Color) {
        val body = wall({ 0f }, { tall }, 1f)
        drawPath(loop(tall), glass.copy(alpha = 0.04f))
        drawPath(
            body,
            Brush.horizontalGradient(
                listOf(glass.copy(alpha = 0.14f), glass.copy(alpha = 0.03f), glass.copy(alpha = 0.10f)),
                startX = originX - unit * topRadius, endX = originX + unit * topRadius
            )
        )
        drawPath(loop(tall), glass.copy(alpha = 0.22f), style = Stroke(1.5.dp.toPx()))
    }

    private fun DrawScope.liquid(level: Float, total: Float) {
        val inner = 0.94f
        val left = originX - unit * radiusAt(level) * inner
        val right = originX + unit * radiusAt(level) * inner
        var filled = 0f
        var lower = 0.055f
        sim.bands.forEachIndexed { index, band ->
            filled += band.amount
            val upper = 0.055f + (level - 0.055f) * filled / total
            val low = lower
            val top = index == sim.bands.lastIndex
            // Inner boundaries move less than the open surface.
            val motion = if (top) 1f else 0.45f
            val under = if (index == 0) 0f else 0.45f
            val path = wall(
                from = { a -> if (under == 0f) low else surface(low, a, 1f, under) },
                to = { a -> surface(upper, a, 1f, motion) },
                scale = inner
            )
            drawPath(path, band.color.copy(alpha = 0.95f))
            // Round the column: shaded edges, one bright reflection.
            drawPath(
                path,
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.48f),
                    0.24f to Color.White.copy(alpha = 0.16f),
                    0.42f to Color.Transparent,
                    0.78f to Color.Black.copy(alpha = 0.16f),
                    1f to Color.Black.copy(alpha = 0.45f),
                    startX = left, endX = right
                )
            )
            if (!top) {
                val seam = Path()
                for (i in 0..28) {
                    val a = -PI.toFloat() / 2f + PI.toFloat() * i / 28
                    val p = ring(a, surface(upper, a, 1f, motion), inner)
                    if (i == 0) seam.moveTo(p.x, p.y) else seam.lineTo(p.x, p.y)
                }
                drawPath(seam, lerp(band.color, Color.White, 0.45f).copy(alpha = 0.55f), style = Stroke(1.5.dp.toPx()))
            }
            lower = upper
        }
        bubbles(level)
        topSurface(level, sim.bands.last().color)
    }

    private fun DrawScope.bubbles(level: Float) {
        sim.bubbles.forEach { b ->
            val y = 0.07f + b.height * (level - 0.10f)
            val angle = b.angle + sim.yaw
            val r = radiusAt(y) * b.radius
            val p = project(r * sin(angle), y, r * cos(angle))
            val near = 0.5f + 0.5f * cos(angle)
            val radius = b.size * unit * (0.7f + near * 0.5f)
            drawCircle(Color.White.copy(alpha = 0.08f + near * 0.16f), radius, Offset(p.x, p.y))
            drawCircle(Color.White.copy(alpha = 0.25f + near * 0.40f), radius * 0.3f, Offset(p.x - radius * 0.35f, p.y - radius * 0.35f))
        }
    }

    /** The open surface as a lit mesh, so every wave catches the light. */
    private fun DrawScope.topSurface(level: Float, color: Color) {
        val rings = 7
        val sectors = 36
        val xs = Array(rings + 1) { FloatArray(sectors) }
        val ys = Array(rings + 1) { FloatArray(sectors) }
        val hs = Array(rings + 1) { FloatArray(sectors) }
        for (i in 0..rings) for (j in 0 until sectors) {
            val reach = i / rings.toFloat()
            val angle = j * TAU / sectors
            val h = surface(level, angle, reach, 1f)
            val r = radiusAt(if (i == rings) h else level) * 0.94f * reach
            val p = project(r * sin(angle), h, r * cos(angle))
            xs[i][j] = p.x
            ys[i][j] = p.y
            hs[i][j] = h
        }
        val glint = lerp(color, Color.White, 0.75f)
        val shade = lerp(color, Color.Black, 0.35f)
        val light = lerp(color, Color.White, 0.22f)
        val quad = Path()
        val seam = Stroke(1f)
        // Back to front.
        val order = (0 until sectors).sortedBy { cos((it + 0.5f) * TAU / sectors) }
        for (j in order) {
            val k = (j + 1) % sectors
            val angle = (j + 0.5f) * TAU / sectors
            for (i in 0 until rings) {
                val radial = hs[i + 1][j] - hs[i][j]
                val around = hs[i + 1][k] - hs[i + 1][j]
                val slope = -(radial * (sin(angle) * -0.7f + cos(angle) * -0.4f) * 15f + around * cos(angle) * 10f)
                val sheen = exp(-((sin(angle) * i / rings + 0.45f).pow(2) + (cos(angle) * i / rings + 0.35f).pow(2)) * 5f)
                val value = (slope + sheen * 0.55f).coerceIn(-1f, 1f)
                var tone = if (value >= 0f) lerp(light, glint, value) else lerp(light, shade, -value)
                tone = lerp(tone, color, i / rings.toFloat() * 0.3f)
                quad.rewind()
                quad.moveTo(xs[i][j], ys[i][j])
                quad.lineTo(xs[i + 1][j], ys[i + 1][j])
                quad.lineTo(xs[i + 1][k], ys[i + 1][k])
                quad.lineTo(xs[i][k], ys[i][k])
                quad.close()
                drawPath(quad, tone)
                drawPath(quad, tone, style = seam)
            }
        }
        // Meniscus where the liquid meets the glass.
        val edge = Path()
        for (j in 0..sectors) {
            val x = xs[rings][j % sectors]
            val y = ys[rings][j % sectors]
            if (j == 0) edge.moveTo(x, y) else edge.lineTo(x, y)
        }
        drawPath(edge, glint.copy(alpha = 0.75f), style = Stroke(1.6.dp.toPx()))
    }

    /** Ice cubes at the bar, chopped produce in the kitchen, riding the surface. */
    private fun DrawScope.floaters(level: Float) {
        val count = if (bowl) 7 else 3
        val items = (0 until count).map { n ->
            val angle = n * TAU / count + sim.yaw + sin(sim.time * 0.4f + n) * 0.25f
            val reach = if (bowl) 0.18f + (n % 3) * 0.19f else 0.46f
            angle to reach
        }.sortedBy { cos(it.first) * it.second }
        items.forEach { (angle, reach) ->
            val n = ((angle - sim.yaw) / TAU * count).toInt().coerceIn(0, count - 1)
            val r = radiusAt(level) * reach
            val y = surface(level, angle, reach, 1f) + if (bowl) 0.004f else 0.012f
            val half = if (bowl) 0.042f + (n % 2) * 0.014f else 0.095f
            val tint = when {
                !bowl -> Color(0xFFE8F6FF)
                n % 3 == 0 -> Color(0xFF6E9B45)
                n % 3 == 1 -> Color(0xFFE5892F)
                else -> Color(0xFFF1D9A0)
            }
            cube(
                cx = r * sin(angle), cy = y, cz = r * cos(angle), half = half,
                turn = angle + n * 1.3f,
                rollX = sim.slopeX * 1.4f + sin(sim.time * 1.7f + n * 2f) * 0.18f,
                tint = tint, alpha = if (bowl) 0.96f else 0.46f,
                squash = if (bowl) 0.34f else 0.8f
            )
        }
    }

    private fun DrawScope.cube(
        cx: Float, cy: Float, cz: Float, half: Float,
        turn: Float, rollX: Float, tint: Color, alpha: Float, squash: Float
    ) {
        val corners = Array(8) { i ->
            val x = if (i and 1 == 0) -half else half
            val y = if (i and 2 == 0) -half * squash else half * squash
            val z = if (i and 4 == 0) -half else half
            val rx = x * cos(rollX) - y * sin(rollX)
            val ry = x * sin(rollX) + y * cos(rollX)
            project(cx + rx * cos(turn) + z * sin(turn), cy + ry, cz - rx * sin(turn) + z * cos(turn))
        }
        val faces = listOf(
            intArrayOf(2, 3, 7, 6) to 0.35f,
            intArrayOf(0, 1, 5, 4) to -0.35f,
            intArrayOf(4, 5, 7, 6) to 0f,
            intArrayOf(0, 1, 3, 2) to -0.2f,
            intArrayOf(1, 5, 7, 3) to -0.15f,
            intArrayOf(0, 4, 6, 2) to 0.12f
        ).sortedBy { (face, _) -> face.sumOf { corners[it].depth.toDouble() } }
        // Only the three nearest faces show.
        faces.takeLast(3).forEach { (face, lit) ->
            val path = Path().apply {
                face.forEachIndexed { i, c ->
                    if (i == 0) moveTo(corners[c].x, corners[c].y) else lineTo(corners[c].x, corners[c].y)
                }
                close()
            }
            val tone = if (lit >= 0f) lerp(tint, Color.White, lit) else lerp(tint, Color.Black, -lit)
            drawPath(path, tone.copy(alpha = alpha))
            drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(1.dp.toPx()))
        }
    }

    private fun DrawScope.pour() {
        val end = project(0f, sim.fill * tall, 0f)
        val top = 0f
        val strength = (sim.pourLeft / 0.25f).coerceAtMost(1f)
        val stream = Path().apply {
            moveTo(end.x, top)
            for (i in 1..16) {
                val t = i / 16f
                val sway = sin(t * 9f - sim.time * 22f) * 2.5.dp.toPx() * t
                lineTo(end.x + sway, top + (end.y - top) * t)
            }
        }
        drawPath(stream, sim.pourColor, style = Stroke(11.dp.toPx() * strength, cap = StrokeCap.Round))
        drawPath(stream, Color.White.copy(alpha = 0.35f), style = Stroke(2.5.dp.toPx() * strength, cap = StrokeCap.Round))
        for (i in 0 until 9) {
            val t = (sim.time * 2.4f + i * 0.31f) % 1f
            val spread = (i - 4) * 0.035f * unit * t
            val lift = (t - t * t) * 0.34f * unit
            drawCircle(
                lerp(sim.pourColor, Color.White, 0.25f).copy(alpha = (1f - t) * strength),
                (2f + i % 3).dp.toPx(),
                Offset(end.x + spread, end.y - lift)
            )
        }
    }

    private fun DrawScope.frontGlass(accent: Color, glass: Color) {
        // Cut facets (bar) or thrown ridges (kitchen) turn with the vessel.
        val count = if (bowl) 14 else 18
        for (k in 0 until count) {
            val angle = k * TAU / count + sim.yaw
            val facing = cos(angle)
            if (facing <= 0.05f) continue
            val path = Path()
            val upTo = tall * if (bowl) 0.38f else 0.34f
            for (s in 0..8) {
                val p = ring(angle, 0.025f + (upTo - 0.025f) * s / 8f)
                if (s == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, glass.copy(alpha = 0.08f + 0.22f * facing), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
        }

        // Thick glass base.
        val base = wall({ -0.075f }, { 0.01f }, 1f)
        drawPath(base, glass.copy(alpha = 0.16f))
        drawPath(base, glass.copy(alpha = 0.45f), style = Stroke(1.2.dp.toPx()))

        // Silhouette and long reflections, fixed to the room light.
        listOf(-PI.toFloat() / 2f to 0.55f, PI.toFloat() / 2f to 0.40f, -0.95f to 0.30f, 1.20f to 0.16f)
            .forEachIndexed { index, (angle, alpha) ->
                val path = Path()
                val from = if (index < 2) 0f else tall * 0.14f
                val to = if (index < 2) tall else tall * 0.90f
                for (s in 0..16) {
                    val p = ring(angle, from + (to - from) * s / 16f)
                    if (s == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                val width = if (index == 2) 6.dp.toPx() else 1.6.dp.toPx()
                drawPath(
                    path,
                    glass.copy(alpha = if (index == 2) 0.16f else alpha),
                    style = Stroke(width, cap = StrokeCap.Round)
                )
            }

        // Rim: a lip with thickness, its near edge brightest.
        drawPath(loop(tall), glass.copy(alpha = 0.42f), style = Stroke(2.2.dp.toPx()))
        drawPath(loop(tall, 0.95f), glass.copy(alpha = 0.18f), style = Stroke(1.dp.toPx()))
        val lip = Path()
        for (i in 0..20) {
            val p = ring(-1.1f + 2.2f * i / 20f, tall)
            if (i == 0) lip.moveTo(p.x, p.y) else lip.lineTo(p.x, p.y)
        }
        drawPath(lip, accent.copy(alpha = 0.85f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
    }

    private fun DrawScope.steam(glass: Color) {
        for (n in 0..2) {
            val path = Path()
            val rise = (sim.time * 0.16f + n / 3f) % 1f
            for (s in 0..14) {
                val t = s / 14f
                val x = (n - 1) * 0.24f + sin(t * 5f + sim.time * 1.6f + n * 2f) * 0.07f * t
                val p = project(x, tall * 0.86f + rise * 0.28f + t * 0.28f, 0f)
                if (s == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(
                path,
                glass.copy(alpha = 0.16f * sin(rise * PI.toFloat())),
                style = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
