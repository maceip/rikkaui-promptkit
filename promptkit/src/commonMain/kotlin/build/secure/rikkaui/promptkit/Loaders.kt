package build.secure.rikkaui.promptkit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

public enum class LoaderVariant {
    Circular,
    Classic,
    Pulse,
    PulseDot,
    Dots,
    Typing,
    Wave,
    Bars,
    Terminal,
    TextBlink,
    TextShimmer,
    LoadingDots,
}

public enum class LoaderSize {
    Sm,
    Md,
    Lg,
}

@Composable
private fun animationPhase(enabled: Boolean, durationMillis: Int): Float {
    if (!enabled) return 0.35f
    val transition = rememberInfiniteTransition(label = "prompt status")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing)),
        label = "phase",
    ).value
}

/** The complete prompt-kit loader family. Reduced motion renders a static recognizable glyph. */
@Composable
public fun Loader(
    modifier: Modifier = Modifier,
    variant: LoaderVariant = LoaderVariant.Circular,
    size: LoaderSize = LoaderSize.Md,
    text: String = "Thinking",
    loadingLabel: String = "Loading",
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
) {
    val dimension = when (size) {
        LoaderSize.Sm -> PromptSpacing.token16
        LoaderSize.Md -> PromptSpacing.token20
        LoaderSize.Lg -> PromptSpacing.token24
    }
    val textStyle = when (size) {
        LoaderSize.Sm -> PromptTypography.textXsRegular
        LoaderSize.Md -> PromptTypography.textSmRegular
        LoaderSize.Lg -> PromptTypography.textBaseRegular
    }
    val colors = PromptKitTheme.colors
    val color = colors.primary
    val muted = colors.mutedForeground
    val isText = variant == LoaderVariant.TextBlink || variant == LoaderVariant.TextShimmer ||
        variant == LoaderVariant.LoadingDots
    val status = modifier.clearAndSetSemantics {
        contentDescription = if (isText) text else loadingLabel
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        liveRegion = LiveRegionMode.Polite
    }
    if (variant == LoaderVariant.TextShimmer) {
        TextShimmer(text, status, style = textStyle, animationsEnabled = animationsEnabled)
        return
    }
    val phase = animationPhase(
        animationsEnabled,
        when (variant) {
            LoaderVariant.Typing, LoaderVariant.Wave, LoaderVariant.Terminal -> 1000
            LoaderVariant.TextBlink -> 2000
            LoaderVariant.Pulse -> 1500
            LoaderVariant.Dots, LoaderVariant.LoadingDots -> 1400
            else -> 1200
        },
    )
    if (variant == LoaderVariant.TextBlink) {
        BasicText(
            text = text,
            modifier = status,
            style = textStyle.copy(
                color = lerp(
                    muted,
                    color,
                    if (animationsEnabled) ((cos(phase * 2 * PI) + 1) / 2).toFloat() else 1f,
                ),
            ),
        )
        return
    }
    if (variant == LoaderVariant.LoadingDots) {
        Row(status, verticalAlignment = Alignment.CenterVertically) {
            BasicText(text, style = textStyle.copy(color = color))
            repeat(3) { index ->
                val alpha = if (!animationsEnabled || (phase - index * 0.14f + 1) % 1f < 0.55f) 1f else 0f
                BasicText(".", style = textStyle.copy(color = color.copy(alpha = alpha)))
            }
        }
        return
    }
    Row(
        modifier = status,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token4),
    ) {
        if (variant == LoaderVariant.Terminal) {
            BasicText(">", style = textStyle.copy(color = color, fontFamily = FontFamily.Monospace))
        }
        Canvas(
            Modifier.size(
                width = if (variant == LoaderVariant.Wave) dimension * 1.5f else dimension,
                height = dimension,
            ),
        ) {
            val w = this.size.width
            val h = this.size.height
            val stroke = PromptSpacing.token2.toPx()
            fun pulse(offset: Float): Float = ((sin((phase - offset) * 2 * PI) + 1) / 2).toFloat()
            when (variant) {
                LoaderVariant.Circular -> drawArc(
                    color = color,
                    startAngle = phase * 360f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(w - stroke, h - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                LoaderVariant.Classic -> repeat(12) { index ->
                    rotate(index * 30f) {
                        drawLine(
                            color = color.copy(alpha = 0.15f + 0.85f * ((phase - index / 12f + 1) % 1f)),
                            start = Offset(w / 2, stroke),
                            end = Offset(w / 2, h * 0.28f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                LoaderVariant.Pulse -> drawCircle(
                    color = color.copy(alpha = 0.4f + 0.4f * pulse(0f)),
                    radius = (w / 2 - stroke) * (0.85f + 0.15f * pulse(0f)),
                    style = Stroke(stroke),
                )
                LoaderVariant.PulseDot -> drawCircle(
                    color = color.copy(alpha = 0.8f),
                    radius = w * (0.15f + 0.1f * pulse(0f)),
                )
                LoaderVariant.Dots, LoaderVariant.Typing -> repeat(3) { index ->
                    val amount = if (animationsEnabled) pulse(index * 0.16f) else 0.5f
                    val radius = w / 10 * if (variant == LoaderVariant.Dots) (0.8f + amount * 0.4f) else 1f
                    drawCircle(
                        color = color.copy(alpha = 0.5f + amount * 0.5f),
                        radius = radius,
                        center = Offset(
                            w * (index + 0.5f) / 3,
                            h / 2 - if (variant == LoaderVariant.Typing) amount * stroke else 0f,
                        ),
                    )
                }
                LoaderVariant.Wave, LoaderVariant.Bars -> {
                    val count = if (variant == LoaderVariant.Wave) 5 else 3
                    repeat(count) { index ->
                        val baseline = if (count == 5) (1f - abs(index - 2) * 0.2f) else 1f
                        val barHeight = h * baseline * (0.5f + 0.5f * pulse(index * 0.12f))
                        val barWidth = w / (count * 2)
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(index * w / count + barWidth / 2, (h - barHeight) / 2),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(if (count == 5) barWidth else 0f),
                        )
                    }
                }
                LoaderVariant.Terminal -> drawRect(
                    color = color.copy(alpha = if (!animationsEnabled || phase < 0.5f) 1f else 0f),
                    topLeft = Offset(w / 4, h / 8),
                    size = Size(w / 2, h * 0.75f),
                )
                else -> Unit
            }
        }
    }
}

/** Gradient stays within the text glyphs; semantic text is independent of animation. */
@Composable
public fun TextShimmer(
    text: String,
    modifier: Modifier = Modifier,
    durationMillis: Int = 4000,
    spread: Float = 20f,
    style: TextStyle = PromptTypography.textSmMedium,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
) {
    require(durationMillis > 0)
    require(spread.isFinite())
    val fraction = spread.coerceIn(5f, 45f) / 100f
    val colors = PromptKitTheme.colors
    val muted = colors.mutedForeground
    val foreground = colors.foreground
    val phase = animationPhase(animationsEnabled, durationMillis)
    var width by remember { mutableFloatStateOf(1f) }
    val center = if (animationsEnabled) width * (2f - 3f * phase) else width / 2
    val brush = Brush.linearGradient(
        0f to muted,
        (0.5f - fraction) to muted,
        0.5f to foreground,
        (0.5f + fraction) to muted,
        1f to muted,
        start = Offset(center - width, 0f),
        end = Offset(center + width, 0f),
    )
    BasicText(
        text = text,
        modifier = modifier.onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) },
        style = style.copy(brush = brush),
    )
}

@Composable
public fun CircularLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Circular, size, animationsEnabled = animationsEnabled)

@Composable
public fun ClassicLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Classic, size, animationsEnabled = animationsEnabled)

@Composable
public fun PulseLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Pulse, size, animationsEnabled = animationsEnabled)

@Composable
public fun PulseDotLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.PulseDot, size, animationsEnabled = animationsEnabled)

@Composable
public fun DotsLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Dots, size, animationsEnabled = animationsEnabled)

@Composable
public fun TypingLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Typing, size, animationsEnabled = animationsEnabled)

@Composable
public fun WaveLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Wave, size, animationsEnabled = animationsEnabled)

@Composable
public fun BarsLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Bars, size, animationsEnabled = animationsEnabled)

@Composable
public fun TerminalLoader(
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.Terminal, size, animationsEnabled = animationsEnabled)

@Composable
public fun TextBlinkLoader(
    text: String = "Thinking",
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.TextBlink, size, text, animationsEnabled = animationsEnabled)

@Composable
public fun TextShimmerLoader(
    text: String = "Thinking",
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.TextShimmer, size, text, animationsEnabled = animationsEnabled)

@Composable
public fun TextDotsLoader(
    text: String = "Thinking",
    modifier: Modifier = Modifier,
    size: LoaderSize = LoaderSize.Md,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
): Unit = Loader(modifier, LoaderVariant.LoadingDots, size, text, animationsEnabled = animationsEnabled)
