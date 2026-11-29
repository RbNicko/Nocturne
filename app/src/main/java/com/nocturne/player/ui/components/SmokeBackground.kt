package com.nocturne.player.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.nocturne.player.ui.theme.Accent
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Humo animado con los colores de la portada.
 *
 * - En Android 13 o superior se genera con un shader (ruido que se
 *   deforma lentamente), que da un aspecto de humo real.
 * - En versiones anteriores, o si el shader no se pudiera crear, se usan
 *   manchas de color suaves que se desplazan.
 *
 * Al pausar la música el movimiento se vuelve casi imperceptible.
 */
@Composable
fun SmokeBackground(
    colors: List<Color>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    // Se necesitan 4 colores: se repiten si la portada tiene menos.
    val source = if (colors.isEmpty()) listOf(Accent) else colors

    fun pick(index: Int): Color = brighten(source[index % source.size])

    val colorSpec = tween<Color>(durationMillis = 900)

    val colorA by animateColorAsState(pick(0), colorSpec, label = "smokeA")
    val colorB by animateColorAsState(pick(1), colorSpec, label = "smokeB")
    val colorC by animateColorAsState(pick(2), colorSpec, label = "smokeC")
    val colorD by animateColorAsState(pick(3), colorSpec, label = "smokeD")

    // El "reloj" del humo avanza más despacio cuando la música está en pausa.
    val speed by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.12f,
        animationSpec = tween(durationMillis = 800),
        label = "smokeSpeed"
    )

    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }

        while (true) {
            val now = withFrameNanos { it }
            time += (now - last) / 1_000_000_000f * speed
            last = now
        }
    }

    // El shader se crea una sola vez; si falla, se usa el respaldo.
    val shader: Any? = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSmokeShader()
        } else {
            null
        }
    }

    Canvas(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()

                // El humo aparece poco a poco desde arriba.
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.40f to Color.Black,
                        1.00f to Color.Black
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            drawSmokeShader(
                shader = shader,
                time = time,
                a = colorA,
                b = colorB,
                c = colorC,
                d = colorD
            )

        } else {

            drawBlobs(
                colors = listOf(colorA, colorB, colorC, colorD),
                time = time
            )
        }
    }
}

// Los colores muy oscuros (por ejemplo los tonos "dark" de la paleta)
// no se verían como humo, así que se aclaran un poco.
private fun brighten(color: Color): Color =
    if (color.luminance() < 0.2f) {
        lerp(color, Color.White, 0.3f)
    } else {
        color
    }

// ----------------------------------------------------------------------
// RESPALDO: manchas de color que se desplazan
// ----------------------------------------------------------------------

private fun DrawScope.drawBlobs(colors: List<Color>, time: Float) {
    val radius = max(size.width, size.height) * 0.55f

    colors.forEachIndexed { index, color ->

        val phase = time * (0.18f + index * 0.05f) + index * 1.7f

        val center = Offset(
            x = size.width * (0.5f + 0.45f * sin(phase)),
            y = size.height * (0.55f + 0.35f * cos(phase * 0.8f + index))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.5f), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

// ----------------------------------------------------------------------
// SHADER (Android 13 o superior)
// ----------------------------------------------------------------------

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createSmokeShader(): RuntimeShader? = runCatching {
    RuntimeShader(SMOKE_SHADER).apply {
        // Se prueban todos los parámetros: si algo no coincide, falla aquí
        // (y se usa el respaldo) en vez de fallar al dibujar.
        setFloatUniform("resolution", 100f, 100f)
        setFloatUniform("time", 0f)
        setColorUniform("colorA", android.graphics.Color.RED)
        setColorUniform("colorB", android.graphics.Color.GREEN)
        setColorUniform("colorC", android.graphics.Color.BLUE)
        setColorUniform("colorD", android.graphics.Color.WHITE)
    }
}.getOrNull()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawSmokeShader(
    shader: Any,
    time: Float,
    a: Color,
    b: Color,
    c: Color,
    d: Color
) {
    val runtimeShader = shader as RuntimeShader

    runtimeShader.setFloatUniform("resolution", size.width, size.height)
    runtimeShader.setFloatUniform("time", time)
    runtimeShader.setColorUniform("colorA", a.toArgb())
    runtimeShader.setColorUniform("colorB", b.toArgb())
    runtimeShader.setColorUniform("colorC", c.toArgb())
    runtimeShader.setColorUniform("colorD", d.toArgb())

    drawRect(brush = ShaderBrush(runtimeShader))
}

// Ruido "fbm" deformado sobre sí mismo (domain warping): da movimiento de humo.
private const val SMOKE_SHADER = """
uniform float2 resolution;
uniform float time;
layout(color) uniform half4 colorA;
layout(color) uniform half4 colorB;
layout(color) uniform half4 colorC;
layout(color) uniform half4 colorD;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float fbm(float2 p) {
    float v = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 3; i++) {
        v += amp * noise(p);
        p = p * 2.0 + 17.0;
        amp *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float2 p = float2(uv.x * (resolution.x / resolution.y), uv.y) * 2.5;
    float t = time * 0.15;

    float2 q = float2(fbm(p + float2(0.0, t)), fbm(p + float2(5.2, 1.3) - t));
    float2 r = float2(fbm(p + 3.0 * q + float2(1.7, 9.2) + t),
                      fbm(p + 3.0 * q + float2(8.3, 2.8) - t));
    float f = fbm(p + 3.0 * r);

    float3 col = mix(float3(colorA.rgb), float3(colorB.rgb), clamp(f * 2.0, 0.0, 1.0));
    col = mix(col, float3(colorC.rgb), clamp(length(q), 0.0, 1.0));
    col = mix(col, float3(colorD.rgb), clamp(r.x * r.x * 1.5, 0.0, 1.0));

    float a = 0.8 * clamp(f * 1.6 + 0.25, 0.0, 1.0);
    return half4(half3(col * a), half(a));
}
"""