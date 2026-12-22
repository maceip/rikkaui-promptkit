package build.secure.rikkaui.promptkit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant
import zed.rainxch.rikkaui.components.ui.icon.Icon
import zed.rainxch.rikkaui.foundation.RikkaTheme

// ---------------------------------------------------------------------------------------------
// Theme & Tokens
// ---------------------------------------------------------------------------------------------

/**
 * Resolved colour bundle for PromptKit components.
 *
 * Defaults automatically from [RikkaTheme.colors] when no explicit override is provided via
 * [PromptKitTheme].
 */
@Immutable
public data class PromptKitColors(
    public val background: Color,
    public val foreground: Color,
    public val surface: Color,
    public val onSurface: Color,
    public val surfaceElevated: Color,
    public val surfaceRecessed: Color,
    public val muted: Color,
    public val mutedForeground: Color,
    public val border: Color,
    public val borderSubtle: Color,
    public val primary: Color,
    public val onPrimary: Color,
    public val secondary: Color,
    public val onSecondary: Color,
    public val ring: Color,
    public val scrim: Color,
    public val destructive: Color,
    public val onDestructive: Color,
    public val streamingAccent: Color,
    public val successAccent: Color,
    public val warningAccent: Color,
)

/**
 * Shape & spacing token bundle for PromptKit components.
 */
@Immutable
public data class PromptKitTokens(
    public val colors: PromptKitColors,
    public val borderWidth: Dp = 1.dp,
    public val radiusSm: Dp = 6.dp,
    public val radiusMd: Dp = 8.dp,
    public val radiusLg: Dp = 12.dp,
    public val radiusXl: Dp = 16.dp,
    public val radiusFull: Dp = 999.dp,
    public val focusRingSpread: Dp = 2.dp,
    public val shadowXsRadius: Dp = 2.dp,
    public val quickDurationMs: Int = 150,
)

/**
 * Optional override for [PromptKitTokens]. When `null` (the default), PromptKit derives all
 * colors, typography, and motion directly from the surrounding [RikkaTheme].
 */
public val LocalPromptKitTokens: ProvidableCompositionLocal<PromptKitTokens?> =
    staticCompositionLocalOf { null }

/**
 * Decorative-motion switch for PromptKit composables (shimmers, loaders, scroll animations,
 * disclosure transitions). Defaults to `true`.
 */
public val LocalPromptKitMotionEnabled: ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf { true }

/**
 * Builds default [PromptKitColors] directly from the active [RikkaTheme.colors].
 */
@Composable
@ReadOnlyComposable
public fun rikkaPromptKitColors(): PromptKitColors {
    val c = RikkaTheme.colors
    return PromptKitColors(
        background = c.background,
        foreground = c.onBackground,
        surface = c.surface,
        onSurface = c.onSurface,
        surfaceElevated = c.surface,
        surfaceRecessed = c.muted,
        muted = c.muted,
        mutedForeground = c.onMuted,
        border = c.border,
        borderSubtle = c.borderSubtle,
        primary = c.primary,
        onPrimary = c.onPrimary,
        secondary = c.secondary,
        onSecondary = c.onSecondary,
        ring = c.ring,
        scrim = c.scrim,
        destructive = c.destructive,
        onDestructive = c.onDestructive,
        streamingAccent = c.primary,
        successAccent = c.success,
        warningAccent = c.warning,
    )
}

/**
 * Builds default [PromptKitTokens] directly from the active [RikkaTheme].
 */
@Composable
@ReadOnlyComposable
public fun rikkaPromptKitTokens(): PromptKitTokens =
    PromptKitTokens(
        colors = rikkaPromptKitColors(),
        quickDurationMs = RikkaTheme.motion.durationFast,
    )

/**
 * Convenience accessor for the active PromptKit theme tokens.
 */
public object PromptKitTheme {
    public val tokens: PromptKitTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalPromptKitTokens.current ?: rikkaPromptKitTokens()

    public val colors: PromptKitColors
        @Composable
        @ReadOnlyComposable
        get() = tokens.colors
}

/**
 * Overrides PromptKit tokens and/or motion preference for a subtree.
 *
 * When omitted, every PromptKit composable inherits [RikkaTheme] automatically.
 */
@Composable
public fun PromptKitTheme(
    tokens: PromptKitTokens = PromptKitTheme.tokens,
    motionEnabled: Boolean = LocalPromptKitMotionEnabled.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalPromptKitTokens provides tokens,
        LocalPromptKitMotionEnabled provides motionEnabled,
        content = content,
    )
}

@Composable
@ReadOnlyComposable
public fun resolvePromptKitColors(): PromptKitColors = PromptKitTheme.colors

// ---------------------------------------------------------------------------------------------
// Spacing & Typography helpers bound to RikkaTheme
// ---------------------------------------------------------------------------------------------

internal object PromptSpacing {
    val token1: Dp = 1.dp
    val token2: Dp = 2.dp
    val token4: Dp = 4.dp
    val token8: Dp = 8.dp
    val token12: Dp = 12.dp
    val token16: Dp = 16.dp
    val token20: Dp = 20.dp
    val token24: Dp = 24.dp
    val token240: Dp = 240.dp
}

internal object PromptTypography {
    val textXsRegular: TextStyle
        @Composable @ReadOnlyComposable get() = RikkaTheme.typography.muted

    val textXsMedium: TextStyle
        @Composable @ReadOnlyComposable get() =
            RikkaTheme.typography.muted.copy(fontWeight = FontWeight.Medium)

    val textSmRegular: TextStyle
        @Composable @ReadOnlyComposable get() = RikkaTheme.typography.small

    val textSmMedium: TextStyle
        @Composable @ReadOnlyComposable get() =
            RikkaTheme.typography.small.copy(fontWeight = FontWeight.Medium)

    val textBaseRegular: TextStyle
        @Composable @ReadOnlyComposable get() = RikkaTheme.typography.p
}

// ---------------------------------------------------------------------------------------------
// Motion helpers bound to RikkaTheme.motion
// ---------------------------------------------------------------------------------------------

internal fun <T> promptTween(durationMillis: Int = 150): TweenSpec<T> = tween(durationMillis)

internal fun Modifier.promptAnimateContentSize(): Modifier =
    animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))

@Composable
internal fun PromptVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val duration = if (LocalPromptKitMotionEnabled.current) PromptKitTheme.tokens.quickDurationMs else 0
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(duration)),
        exit = fadeOut(tween(duration)),
    ) {
        content()
    }
}

// ---------------------------------------------------------------------------------------------
// PromptKit Button primitives (backed by RikkaTheme tokens + ButtonVariant)
// ---------------------------------------------------------------------------------------------

public enum class PromptButtonSize {
    Xs,
    Sm,
    Default,
    Lg,
}

@Immutable
public class PromptButtonSizeSpec(
    public val height: Dp,
    public val horizontalPadding: Dp,
)

public fun PromptButtonSize.spec(): PromptButtonSizeSpec =
    when (this) {
        PromptButtonSize.Xs -> PromptButtonSizeSpec(28.dp, 8.dp)
        PromptButtonSize.Sm -> PromptButtonSizeSpec(34.dp, 12.dp)
        PromptButtonSize.Default -> PromptButtonSizeSpec(40.dp, 16.dp)
        PromptButtonSize.Lg -> PromptButtonSizeSpec(46.dp, 20.dp)
    }

@Immutable
public class ResolvedPromptButtonColors(
    public val container: Color,
    public val content: Color,
    public val border: Color?,
    public val showShadow: Boolean,
)

@Composable
public fun resolvePromptButtonColors(
    variant: ButtonVariant,
    hovered: Boolean,
    pressed: Boolean,
): ResolvedPromptButtonColors {
    val c = RikkaTheme.colors
    val pk = PromptKitTheme.colors
    val motion = RikkaTheme.motion

    fun modulate(base: Color, hoverOverride: Color, pressOverride: Color): Color =
        when {
            pressed -> if (pressOverride.isSpecified) pressOverride else lerp(base, c.onBackground, 1f - motion.pressAlpha)
            hovered -> if (hoverOverride.isSpecified) hoverOverride else lerp(base, c.onBackground, 1f - motion.hoverAlpha)
            else -> base
        }

    return when (variant) {
        ButtonVariant.Default -> ResolvedPromptButtonColors(
            container = modulate(pk.primary, c.primaryHover, c.primaryPressed),
            content = pk.onPrimary,
            border = null,
            showShadow = true,
        )

        ButtonVariant.Secondary -> ResolvedPromptButtonColors(
            container = modulate(pk.secondary, c.secondaryHover, c.secondaryPressed),
            content = pk.onSecondary,
            border = null,
            showShadow = true,
        )

        ButtonVariant.Outline -> ResolvedPromptButtonColors(
            container = if (hovered || pressed) pk.surfaceElevated else pk.background,
            content = pk.foreground,
            border = pk.border,
            showShadow = false,
        )

        ButtonVariant.Ghost -> ResolvedPromptButtonColors(
            container = when {
                pressed -> if (c.secondaryPressed.isSpecified) c.secondaryPressed else pk.secondary
                hovered -> if (c.secondaryHover.isSpecified) c.secondaryHover else pk.muted
                else -> Color.Transparent
            },
            content = pk.foreground,
            border = null,
            showShadow = false,
        )

        ButtonVariant.Link -> ResolvedPromptButtonColors(
            container = Color.Transparent,
            content = pk.primary,
            border = null,
            showShadow = false,
        )

        ButtonVariant.Destructive -> ResolvedPromptButtonColors(
            container = modulate(pk.destructive, c.destructiveHover, c.destructivePressed),
            content = pk.onDestructive,
            border = null,
            showShadow = true,
        )
    }
}

@Composable
public fun resolvePromptButtonFocusRingColor(variant: ButtonVariant): Color =
    when (variant) {
        ButtonVariant.Destructive -> PromptKitTheme.colors.destructive
        else -> PromptKitTheme.colors.ring
    }

public val LocalPromptButtonContentColor: ProvidableCompositionLocal<Color> =
    compositionLocalOf { Color.Unspecified }

/**
 * Compact button primitive shared by PromptKit controls, styled via [RikkaTheme] & [PromptKitTheme].
 */
@Composable
public fun PromptKitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: ButtonVariant = ButtonVariant.Default,
    size: PromptButtonSize = PromptButtonSize.Default,
    shape: Shape = RoundedCornerShape(PromptKitTheme.tokens.radiusMd),
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val resolved = resolvePromptButtonColors(variant, hovered && enabled, pressed && enabled)
    val spec = size.spec()
    val tokens = PromptKitTheme.tokens
    val border = if (hovered || pressed) resolvePromptButtonFocusRingColor(variant) else resolved.border
    val motionEnabled = LocalPromptKitMotionEnabled.current
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && pressed && motionEnabled) RikkaTheme.motion.pressScaleSubtle else 1f,
        animationSpec = RikkaTheme.motion.springSnap,
        label = "promptButtonScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minWidth = spec.height, minHeight = spec.height)
            .clip(shape)
            .then(
                if (border != null) Modifier.border(tokens.borderWidth, border, shape) else Modifier,
            )
            .background(resolved.container, shape)
            .hoverable(interactions)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalPromptButtonContentColor provides resolved.content) {
            Row(
                modifier = Modifier.padding(horizontal = spec.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
public fun PromptKitButtonText(
    text: String,
    modifier: Modifier = Modifier,
) {
    val fallback = PromptKitTheme.colors.foreground
    val tint = LocalPromptButtonContentColor.current.takeIf { it != Color.Unspecified } ?: fallback
    BasicText(
        text = text,
        modifier = modifier,
        style = PromptTypography.textSmMedium.copy(color = tint),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
public fun PromptKitButtonIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val fallback = PromptKitTheme.colors.foreground
    val tint = LocalPromptButtonContentColor.current.takeIf { it != Color.Unspecified } ?: fallback
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(PromptSpacing.token16),
    )
}

/** Focus ring drawn as an outline that only appears while the node holds focus. */
public fun Modifier.promptFocusRing(
    interactionSource: MutableInteractionSource,
    width: Dp = 2.dp,
    color: Color,
    shape: Shape,
): Modifier =
    composed {
        val focused by interactionSource.collectIsFocusedAsState()
        if (focused) this.border(width, color, shape) else this
    }

// ---------------------------------------------------------------------------------------------
// Icon / Avatar / Tooltip / Dialog / Popover / Badge helpers (zero Material3)
// ---------------------------------------------------------------------------------------------

@Composable
public fun PromptKitIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = PromptKitTheme.colors.foreground,
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier,
    )
}

public enum class PromptKitAvatarSize {
    Sm,
    Default,
    Lg,
}

/**
 * Compact initials avatar for chat messages.
 *
 * [model] is retained for API parity; when no custom image loader is supplied, [fallbackText]
 * initials are rendered using [PromptKitTheme.colors].
 */
@Composable
public fun PromptKitAvatar(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: PromptKitAvatarSize = PromptKitAvatarSize.Default,
    fallbackText: String? = null,
) {
    val dimension =
        when (size) {
            PromptKitAvatarSize.Sm -> 24.dp
            PromptKitAvatarSize.Default -> 32.dp
            PromptKitAvatarSize.Lg -> 40.dp
        }
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RikkaTheme.shapes.full
    Box(
        modifier = modifier
            .size(dimension)
            .clip(shape)
            .background(colors.secondary, shape)
            .border(tokens.borderWidth, colors.border, shape)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (!fallbackText.isNullOrBlank()) {
            BasicText(
                text = fallbackText,
                style = PromptTypography.textXsMedium.copy(color = colors.onSecondary),
                maxLines = 1,
            )
        }
    }
}

@Composable
public fun PromptKitTooltip(
    tooltip: @Composable () -> Unit,
    enabled: Boolean = true,
    anchor: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    Box {
        Box(Modifier.hoverable(interactions)) { anchor() }
        if (enabled && hovered) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -8),
                properties = PopupProperties(focusable = false),
            ) {
                val shape = RoundedCornerShape(tokens.radiusMd)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(colors.surfaceElevated, shape)
                        .border(tokens.borderWidth, colors.border, shape)
                        .padding(horizontal = PromptSpacing.token8, vertical = PromptSpacing.token4),
                ) {
                    tooltip()
                }
            }
        }
    }
}

@Composable
public fun PromptKitTooltipText(text: String) {
    BasicText(
        text = text,
        style = PromptTypography.textXsRegular.copy(color = PromptKitTheme.colors.onSurface),
        maxLines = 2,
    )
}

@Composable
public fun PromptKitDialog(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!open) return
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = { onOpenChange(false) },
        properties = PopupProperties(focusable = true),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim),
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(tokens.radiusLg)
            Column(
                modifier = Modifier
                    .padding(PromptSpacing.token16)
                    .clip(shape)
                    .background(colors.surfaceElevated, shape)
                    .border(tokens.borderWidth, colors.border, shape)
                    .padding(PromptSpacing.token16),
                verticalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
                content = content,
            )
        }
    }
}

@Composable
public fun PromptKitDialogTitle(text: String) {
    BasicText(
        text = text,
        style = RikkaTheme.typography.h4.copy(color = PromptKitTheme.colors.onSurface),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
public fun PromptKitPopoverContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusLg)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceElevated, shape)
            .border(tokens.borderWidth, colors.border, shape)
            .padding(PromptSpacing.token12),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        content = content,
    )
}

@Composable
public fun PromptKitBadge(
    text: String,
    color: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = PromptKitTheme.tokens
    val shape = RikkaTheme.shapes.full
    Box(
        modifier = modifier
            .clip(shape)
            .background(color, shape)
            .border(tokens.borderWidth, contentColor.copy(alpha = 0.22f), shape)
            .padding(horizontal = PromptSpacing.token8, vertical = PromptSpacing.token4),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = PromptTypography.textXsMedium.copy(color = contentColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
