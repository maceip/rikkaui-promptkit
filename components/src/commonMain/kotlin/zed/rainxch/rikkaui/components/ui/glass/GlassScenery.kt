package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import zed.rainxch.rikkaui.foundation.RikkaScenery
import zed.rainxch.rikkaui.foundation.RikkaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private const val DRIFT_PERIOD_MILLIS: Int = 42_000

/** Grain tile edge in cells. Large enough that the repeat is not perceptible. */
private const val GRAIN_TILE_CELLS: Int = 64

/**
 * Paints a backdrop worth refracting.
 *
 * Everything is drawn in the draw phase from a single `drawBehind`, and the
 * drift phase is read there too, so an animated scene costs no recomposition.
 *
 * @param modifier [Modifier] applied to the scene; normally `fillMaxSize`.
 * @param scenery The scene to paint; the theme's by default.
 * @param animated Whether the lobes drift. Off renders the scene at rest.
 */
@Composable
public fun GlassScenery(
    modifier: Modifier = Modifier,
    scenery: RikkaScenery = RikkaTheme.scenery,
    animated: Boolean = true,
) {
    val capability = LocalGlassCapability.current
    val drifting =
        animated &&
            capability == GlassCapability.Full &&
            scenery.driftFraction > 0f

    val phase =
        if (drifting) {
            val transition = rememberInfiniteTransition(label = "scenery")
            val animatedPhase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = DRIFT_PERIOD_MILLIS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "sceneryPhase",
            )
            animatedPhase
        } else {
            0f
        }

    val density = LocalDensity.current
    val grain =
        remember(scenery.grainAlpha, scenery.grainCell, density.density) {
            if (scenery.grainAlpha <= 0f) {
                null
            } else {
                val cellPx = max(1, (scenery.grainCell * density.density).toInt())
                grainBrush(cellPx)
            }
        }

    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawScenery(scenery, grain, phase) },
    )
}

/**
 * Draws [scenery] behind this node without needing a dedicated layout.
 */
public fun Modifier.glassScenery(
    scenery: RikkaScenery,
    grain: ShaderBrush? = null,
    phase: () -> Float = { 0f },
): Modifier = drawBehind { drawScenery(scenery, grain, phase()) }

// ─── Drawing ────────────────────────────────────────────────

private fun DrawScope.drawScenery(
    scenery: RikkaScenery,
    grain: ShaderBrush?,
    phase: Float,
) {
    drawRect(Brush.verticalGradient(listOf(scenery.top, scenery.bottom)))

    val reach = size.maxDimension
    val drift = scenery.driftFraction * size.minDimension

    scenery.lobes.forEachIndexed { index, lobe ->
        val angle = (phase * 2f * PI.toFloat()) + index * 1.31f
        val wobble = 1f + 0.35f * index
        val center =
            Offset(
                x = lobe.centerX * size.width + cos(angle) * drift * wobble,
                y = lobe.centerY * size.height + sin(angle * 0.73f) * drift * wobble,
            )
        val radius = lobe.radius * reach
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(lobe.color.copy(alpha = lobe.alpha), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
            radius = radius,
            center = center,
        )
    }

    if (grain != null && scenery.grainAlpha > 0f) {
        drawRect(brush = grain, alpha = scenery.grainAlpha)
    }

    if (scenery.vignetteAlpha > 0f) {
        drawRect(
            brush =
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = scenery.vignetteAlpha)),
                    center = center,
                    radius = reach * 0.75f,
                ),
        )
    }
}

/**
 * Builds a tiled luminance grain purely via Compose Multiplatform [ImageBitmap] + [Canvas].
 */
private fun grainBrush(cellPx: Int): ShaderBrush {
    val edge = GRAIN_TILE_CELLS * cellPx
    val random = Random(0x5EED)
    val bitmap = ImageBitmap(edge, edge, ImageBitmapConfig.Argb8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()

    for (cellY in 0 until GRAIN_TILE_CELLS) {
        val top = (cellY * cellPx).toFloat()
        val bottom = top + cellPx
        for (cellX in 0 until GRAIN_TILE_CELLS) {
            val value = 96 + random.nextInt(64)
            paint.color = Color(red = value, green = value, blue = value, alpha = 0xFF)
            val left = (cellX * cellPx).toFloat()
            canvas.drawRect(Rect(left, top, left + cellPx, bottom), paint)
        }
    }

    return ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
}
