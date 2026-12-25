package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize

/**
 * A recorded backdrop that glass surfaces sample from across Android, Desktop JVM, and iOS.
 *
 * Implemented directly on Compose Multiplatform's [GraphicsLayer] with zero platform-specific
 * AAR dependencies.
 */
@Stable
public sealed interface GlassBackdrop {
    /** Draws the recorded backdrop shifted into the caller's local coordinate space. */
    public fun drawInto(
        scope: DrawScope,
        surfaceRootPosition: Offset,
        blurRadiusPx: Float,
    )
}

/** No-op backdrop used when a glass surface is placed outside any [GlassContainer]. */
public data object EmptyGlassBackdrop : GlassBackdrop {
    override fun drawInto(
        scope: DrawScope,
        surfaceRootPosition: Offset,
        blurRadiusPx: Float,
    ): Unit = Unit
}

/**
 * Live layer recording backed by Compose Multiplatform's [GraphicsLayer].
 */
@Stable
public class GlassLayerBackdrop internal constructor(
    internal val layer: GraphicsLayer,
) : GlassBackdrop {
    internal var rootPosition: Offset by mutableStateOf(Offset.Zero)
    internal var hasContent: Boolean by mutableStateOf(false)

    override fun drawInto(
        scope: DrawScope,
        surfaceRootPosition: Offset,
        blurRadiusPx: Float,
    ) {
        if (!hasContent) return
        val dx = rootPosition.x - surfaceRootPosition.x
        val dy = rootPosition.y - surfaceRootPosition.y
        scope.withTransform({ translate(left = dx, top = dy) }) {
            drawLayer(layer)
        }
    }
}

@Stable
private class CombinedGlassBackdrop(
    private val backdrops: List<GlassBackdrop>,
) : GlassBackdrop {
    override fun drawInto(
        scope: DrawScope,
        surfaceRootPosition: Offset,
        blurRadiusPx: Float,
    ) {
        backdrops.forEach { it.drawInto(scope, surfaceRootPosition, blurRadiusPx) }
    }
}

/** Returns an empty [GlassBackdrop] that renders glass with tint, dome, bevel, and rim only. */
public fun emptyGlassBackdrop(): GlassBackdrop = EmptyGlassBackdrop

/**
 * The backdrop that glass surfaces sample from.
 *
 * Defaults to [EmptyGlassBackdrop] so components placed outside a [GlassContainer] still draw
 * cleanly without throwing.
 */
public val LocalGlassBackdrop: ProvidableCompositionLocal<GlassBackdrop> =
    staticCompositionLocalOf { EmptyGlassBackdrop }

/**
 * Creates a live [GlassLayerBackdrop] recording that glass surfaces can sample from.
 */
@Composable
public fun rememberGlassBackdrop(): GlassLayerBackdrop {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer) { GlassLayerBackdrop(graphicsLayer) }
}

/**
 * Combines several recordings into one backdrop, drawn in the order given.
 */
@Composable
public fun rememberGlassBackdrops(vararg backdrops: GlassBackdrop): GlassBackdrop {
    val list = backdrops.toList()
    return remember(list) { CombinedGlassBackdrop(list) }
}

/**
 * Marks this content as the source that glass surfaces sample and blur.
 *
 * Glass surfaces must be siblings drawn *after* this node, never children of it.
 */
public fun Modifier.glassBackdropSource(backdrop: GlassLayerBackdrop): Modifier =
    this
        .onGloballyPositioned { coords ->
            backdrop.rootPosition = coords.positionInRoot()
        }
        .drawWithContent {
            if (size.width >= 1f && size.height >= 1f) {
                val recordDensity = Density(density, fontScale)
                val recordSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                backdrop.layer.record(
                    density = recordDensity,
                    layoutDirection = layoutDirection,
                    size = recordSize,
                ) {
                    this@drawWithContent.drawContent()
                }
                backdrop.hasContent = true
            }
            drawContent()
        }

/**
 * Stacks a glass foreground over a recorded [background] layer.
 */
@Composable
public fun GlassContainer(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = { GlassScenery() },
    backdrop: GlassLayerBackdrop = rememberGlassBackdrop(),
    capability: GlassCapability = rememberGlassCapability(),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        Box(
            modifier = Modifier.matchParentSize().glassBackdropSource(backdrop),
            content = background,
        )
        CompositionLocalProvider(
            LocalGlassBackdrop provides backdrop,
            LocalGlassCapability provides capability,
            LocalGlassDepth provides 0,
        ) {
            content()
        }
    }
}
