package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.LocalContentColor
import zed.rainxch.rikkaui.foundation.LocalTextStyle
import zed.rainxch.rikkaui.foundation.RikkaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val AtRest: () -> Float = { 0f }

private val DEGREES_TO_RADIANS: Float = (PI / 180.0).toFloat()

/** How far the dome's poles sit from the centre, as a fraction of the surface. */
private const val DOME_POLE_OFFSET: Float = 0.45f

/** Dome gradient reach, as a fraction of the surface's longest dimension. */
private const val DOME_RADIUS_SCALE: Float = 0.52f

/** Bevel lip reach from the lit/dark edge toward centre. */
private const val BEVEL_EDGE_OFFSET: Float = 0.55f

/** Bevel gradient radius as a fraction of the shorter surface side. */
private const val BEVEL_RADIUS_SCALE: Float = 0.55f

// ─── Modifier ───────────────────────────────────────────────

/**
 * Draws the liquid glass material behind this node across Android API 28+, Desktop JVM, and iOS.
 *
 * Uses Compose Multiplatform's [androidx.compose.ui.graphics.layer.GraphicsLayer] and hardware
 * [BlurEffect] for live backdrop sampling with zero external AAR dependencies.
 */
public fun Modifier.glassSurface(
    backdrop: GlassBackdrop,
    style: GlassStyle,
    shape: CornerBasedShape,
    pressFraction: () -> Float = AtRest,
    exportedBackdrop: GlassLayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
): Modifier =
    composed {
        val tokens = style.tokens

        if (style.capability == GlassCapability.None) {
            return@composed Modifier
                .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
                .then(
                    if (style.fallbackElevation > 0.dp) {
                        Modifier.shadow(style.fallbackElevation, shape, clip = false)
                    } else {
                        Modifier
                    },
                )
                .background(style.fallbackColor, shape)
                .border(GlassDefaults.FallbackBorderWidth, style.fallbackBorderColor, shape)
        }

        var surfaceRootPos by remember { mutableStateOf(Offset.Zero) }
        val blurScratchLayer = rememberGraphicsLayer()
        var lastBlurPx by remember { mutableStateOf(-1f) }

        val shadowElevation =
            if (tokens.shadowRadius > 0.dp) (tokens.shadowRadius * 0.4f).coerceAtMost(16.dp) else 0.dp

        Modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                surfaceRootPos = pos
                if (exportedBackdrop != null) {
                    exportedBackdrop.rootPosition = pos
                }
            }
            .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
            .then(
                if (shadowElevation > 0.dp && style.shadowColor.alpha >= 0.99f) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = style.shadowColor,
                        spotColor = style.shadowColor,
                    )
                } else {
                    Modifier
                },
            )
            .drawWithContent {
                val outline = shape.createOutline(size, layoutDirection, this)
                val clipPath = outlineToPath(outline)
                val recordDensity = Density(density, fontScale)
                val recordSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))

                val drawGlassAndContent: DrawScope.() -> Unit = {
                    val press = pressFraction().coerceIn(0f, 1f)
                    val blurPx = tokens.blurRadius.toPx()

                    // 1. Live blurred backdrop sampling clipped to the surface outline.
                    clipPath(clipPath) {
                        if (backdrop !is EmptyGlassBackdrop && size.width >= 1f && size.height >= 1f) {
                            val effectiveBlurPx = if (blurPx > 0.5f) blurPx else 0f
                            if (effectiveBlurPx != lastBlurPx) {
                                lastBlurPx = effectiveBlurPx
                                blurScratchLayer.renderEffect =
                                    if (effectiveBlurPx > 0f) {
                                        BlurEffect(effectiveBlurPx, effectiveBlurPx, TileMode.Clamp)
                                    } else {
                                        null
                                    }
                            }
                            blurScratchLayer.record(
                                density = recordDensity,
                                layoutDirection = layoutDirection,
                                size = recordSize,
                            ) {
                                backdrop.drawInto(
                                    scope = this,
                                    surfaceRootPosition = surfaceRootPos,
                                    blurRadiusPx = blurPx,
                                )
                            }
                            drawLayer(blurScratchLayer)
                        }

                        // 2. Material tint wash.
                        if (style.tint.isSpecified && tokens.tintAlpha > 0f) {
                            drawRect(style.tint.copy(alpha = tokens.tintAlpha))
                        }

                        val activeAngle = style.lightAngle + press * style.pressLightShift
                        val radians = activeAngle * DEGREES_TO_RADIANS
                        val dx = -cos(radians)
                        val dy = -sin(radians)

                        // 3. Edge bevel hills (lit lip + shaded lip).
                        if (tokens.bevelWidth > 0.dp &&
                            (tokens.bevelLightAlpha > 0f || tokens.bevelShadowAlpha > 0f)
                        ) {
                            val litEdge =
                                Offset(
                                    size.width * (0.5f + dx * BEVEL_EDGE_OFFSET),
                                    size.height * (0.5f + dy * BEVEL_EDGE_OFFSET),
                                )
                            val darkEdge =
                                Offset(
                                    size.width * (0.5f - dx * BEVEL_EDGE_OFFSET),
                                    size.height * (0.5f - dy * BEVEL_EDGE_OFFSET),
                                )
                            val bevelRadius = (size.minDimension * BEVEL_RADIUS_SCALE).coerceAtLeast(1f)
                            if (tokens.bevelLightAlpha > 0f) {
                                drawRect(
                                    Brush.radialGradient(
                                        0f to Color.White.copy(alpha = tokens.bevelLightAlpha),
                                        0.35f to Color.White.copy(alpha = tokens.bevelLightAlpha * 0.28f),
                                        0.6f to Color.Transparent,
                                        center = litEdge,
                                        radius = bevelRadius,
                                    ),
                                )
                            }
                            if (tokens.bevelShadowAlpha > 0f) {
                                drawRect(
                                    Brush.radialGradient(
                                        0f to Color.Black.copy(alpha = tokens.bevelShadowAlpha),
                                        0.45f to Color.Transparent,
                                        center = darkEdge,
                                        radius = bevelRadius,
                                    ),
                                )
                            }
                        }

                        // 4. Convex dome curvature gradient.
                        if (tokens.domeStrength > 0f) {
                            val litCenter =
                                Offset(
                                    size.width * (0.5f + dx * DOME_POLE_OFFSET),
                                    size.height * (0.5f + dy * DOME_POLE_OFFSET),
                                )
                            val darkCenter =
                                Offset(
                                    size.width * (0.5f - dx * DOME_POLE_OFFSET),
                                    size.height * (0.5f - dy * DOME_POLE_OFFSET),
                                )
                            val domeRadius = (size.maxDimension * DOME_RADIUS_SCALE).coerceAtLeast(1f)
                            drawRect(
                                Brush.radialGradient(
                                    0f to Color.White.copy(alpha = tokens.domeStrength),
                                    0.45f to Color.White.copy(alpha = tokens.domeStrength * 0.22f),
                                    0.85f to Color.Transparent,
                                    1f to Color.Transparent,
                                    center = litCenter,
                                    radius = domeRadius,
                                ),
                            )
                            drawRect(
                                Brush.radialGradient(
                                    0f to Color.Black.copy(alpha = tokens.domeStrength * 0.55f),
                                    0.7f to Color.Transparent,
                                    1f to Color.Transparent,
                                    center = darkCenter,
                                    radius = domeRadius,
                                ),
                            )
                        }

                        // 5. Bottom frosted floor band.
                        if (tokens.frostAlpha > 0f && tokens.frostFraction > 0f && style.tint.isSpecified) {
                            val bandHeight = size.height * tokens.frostFraction
                            val bandTop = size.height - bandHeight
                            drawRect(
                                brush =
                                    Brush.verticalGradient(
                                        0f to style.tint.copy(alpha = 0f),
                                        1f to style.tint.copy(alpha = tokens.frostAlpha),
                                        startY = bandTop,
                                        endY = size.height,
                                    ),
                                topLeft = Offset(0f, bandTop),
                                size = Size(size.width, bandHeight),
                            )
                        }

                        // 6. Subtle chromatic edge dispersion hint at Full capability.
                        if (style.capability == GlassCapability.Full && tokens.dispersion && tokens.refractionAmount > 0.dp) {
                            val dispAlpha = (0.10f + press * style.pressRefraction * 0.08f).coerceAtMost(0.22f)
                            drawOutline(
                                outline = outline,
                                brush =
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF60A5FA).copy(alpha = dispAlpha),
                                            Color.Transparent,
                                            Color(0xFFF472B6).copy(alpha = dispAlpha),
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(size.width, size.height),
                                    ),
                                style = Stroke(width = (tokens.highlightWidth * 2.2f).toPx().coerceAtLeast(1.5f)),
                            )
                        }

                        // 7. Inner thickness shadow rim.
                        if (tokens.innerShadowRadius > 0.dp && tokens.innerShadowAlpha > 0f) {
                            val thicken = 1f + press * style.pressInnerShadow
                            val innerAlpha = (tokens.innerShadowAlpha * 0.45f * thicken).coerceAtMost(0.45f)
                            drawOutline(
                                outline = outline,
                                brush =
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            style.innerShadowColor.copy(alpha = innerAlpha),
                                        ),
                                        start = Offset(size.width * (0.5f + dx * 0.5f), size.height * (0.5f + dy * 0.5f)),
                                        end = Offset(size.width * (0.5f - dx * 0.5f), size.height * (0.5f - dy * 0.5f)),
                                    ),
                                style = Stroke(width = (tokens.innerShadowRadius * 0.35f).toPx().coerceAtLeast(1f)),
                            )
                        }
                    }

                    // 8. Directional specular rim highlight.
                    val rimAlpha = (tokens.highlightAlpha + press * style.pressHighlight).coerceIn(0f, 1f)
                    if (rimAlpha > 0f && tokens.highlightWidth > 0.dp) {
                        val activeAngle = style.lightAngle + press * style.pressLightShift
                        val radians = activeAngle * DEGREES_TO_RADIANS
                        val dx = -cos(radians)
                        val dy = -sin(radians)
                        val litStart = Offset(size.width * (0.5f + dx * 0.6f), size.height * (0.5f + dy * 0.6f))
                        val litEnd = Offset(size.width * (0.5f - dx * 0.6f), size.height * (0.5f - dy * 0.6f))
                        drawOutline(
                            outline = outline,
                            brush =
                                Brush.linearGradient(
                                    0f to Color.White.copy(alpha = rimAlpha * (0.65f + 0.35f * style.lightIntensity)),
                                    0.45f to Color.White.copy(alpha = rimAlpha * 0.22f),
                                    1f to Color.White.copy(alpha = rimAlpha * 0.38f),
                                    start = litStart,
                                    end = litEnd,
                                ),
                            style = Stroke(width = tokens.highlightWidth.toPx().coerceAtLeast(1f)),
                        )
                    }

                    this@drawWithContent.drawContent()
                }

                if (exportedBackdrop != null && size.width >= 1f && size.height >= 1f) {
                    exportedBackdrop.layer.record(
                        density = recordDensity,
                        layoutDirection = layoutDirection,
                        size = recordSize,
                    ) {
                        drawGlassAndContent()
                    }
                    exportedBackdrop.hasContent = true
                    drawLayer(exportedBackdrop.layer)
                } else {
                    drawGlassAndContent()
                }
            }
    }

private fun outlineToPath(outline: Outline): Path =
    Path().apply {
        when (outline) {
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Generic -> addPath(outline.path)
        }
    }

/**
 * Memoised [glassSurface] for composable call sites.
 */
@Composable
public fun Modifier.rememberGlassSurface(
    backdrop: GlassBackdrop,
    style: GlassStyle,
    shape: CornerBasedShape,
    pressFraction: () -> Float = AtRest,
    exportedBackdrop: GlassLayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
): Modifier =
    this.then(
        remember(backdrop, style, shape, pressFraction, exportedBackdrop, layerBlock) {
            Modifier.glassSurface(
                backdrop = backdrop,
                style = style,
                shape = shape,
                pressFraction = pressFraction,
                exportedBackdrop = exportedBackdrop,
                layerBlock = layerBlock,
            )
        },
    )

// ─── Component ──────────────────────────────────────────────

/**
 * A container filled with the liquid glass material.
 */
@Composable
public fun GlassSurface(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.Regular,
    shape: CornerBasedShape = GlassDefaults.shape(),
    backdrop: GlassBackdrop = LocalGlassBackdrop.current,
    tint: Color = RikkaTheme.glass.tint,
    treatment: GlassTreatment = GlassTreatment.Clear,
    contentColor: Color = RikkaTheme.colors.onSurface,
    contentPadding: PaddingValues = GlassDefaults.contentPadding(),
    contentAlignment: Alignment = Alignment.TopStart,
    hostsGlass: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = rememberGlassStyle(level = level, tint = tint, treatment = treatment)
    val exported = if (hostsGlass) rememberGlassBackdrop() else null

    GlassContentScope(contentColor = contentColor, nestedBackdrop = exported ?: backdrop) {
        Box(
            modifier =
                modifier
                    .glassSurface(
                        backdrop = backdrop,
                        style = style,
                        shape = shape,
                        exportedBackdrop = exported,
                    )
                    .clip(shape)
                    .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

@Composable
internal fun GlassContentScope(
    contentColor: Color,
    nestedBackdrop: GlassBackdrop,
    textStyle: TextStyle = RikkaTheme.typography.p,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalTextStyle provides textStyle,
        LocalGlassDepth provides LocalGlassDepth.current + 1,
        LocalGlassBackdrop provides nestedBackdrop,
        content = content,
    )
}
