package zed.rainxch.rikkaui.components.ui.togglegroup

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.components.ui.text.Text
import zed.rainxch.rikkaui.components.ui.text.TextVariant
import zed.rainxch.rikkaui.foundation.LocalContentColor
import zed.rainxch.rikkaui.foundation.RikkaTheme
import zed.rainxch.rikkaui.foundation.modifier.minTouchTarget

// ─── Variant ───────────────────────────────────────────────

/** Muted bg when selected; Outline adds a 1dp border. */
public enum class ToggleGroupVariant {
    /** Muted background when selected, transparent otherwise. */
    Default,

    /** 1dp border always visible; muted background when selected. */
    Outline,
}

// ─── Animation ────────────────────────────────────────────

/** Animation strategy for selection color transitions. */
public enum class ToggleGroupAnimation {
    /** Spring-based color transition (default). */
    Spring,

    /** Smooth eased tween transition. */
    Tween,

    /** Instant change, no animation. */
    None,
}

// ─── ToggleGroup ───────────────────────────────────────────

/**
 * A horizontal group container for [ToggleGroupItem] buttons with selectable-group semantics.
 *
 * Applies `selectableGroup()` semantics so screen readers treat child items
 * as a mutually exclusive selection set. Items are spaced using [RikkaTheme.spacing.xs].
 *
 * ```
 * var selected by remember { mutableStateOf("left") }
 * ToggleGroup {
 *     ToggleGroupItem(text = "Left", selected = selected == "left", onClick = { selected = "left" })
 *     ToggleGroupItem(text = "Center", selected = selected == "center", onClick = { selected = "center" })
 *     ToggleGroupItem(text = "Right", selected = selected == "right", onClick = { selected = "right" })
 * }
 * ```
 *
 * @param modifier Modifier applied to the outer Row container.
 * @param content Composable slot for [ToggleGroupItem] children.
 */
@Composable
public fun ToggleGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ─── ToggleGroupItem ───────────────────────────────────────

/**
 * An individual selectable item inside a [ToggleGroup].
 *
 * Renders a box with animated background and foreground color transitions
 * that reflect the current selection state. The resolved foreground color
 * is provided to children via [LocalContentColor], so Text and Icon composables
 * inside the [content] lambda automatically inherit the correct color.
 *
 * ```
 * ToggleGroupItem(
 *     selected = isSelected,
 *     onClick = { onSelect() },
 *     label = "Bold",
 * ) {
 *     Icon(RikkaIcons.Edit, contentDescription = null)
 * }
 * ```
 *
 * @param selected Whether this item is currently selected.
 * @param onClick Called when the user taps this item.
 * @param modifier Modifier applied to the item Box container.
 * @param variant Visual style -- [ToggleGroupVariant.Default] or [ToggleGroupVariant.Outline].
 *   Defaults to [ToggleGroupVariant.Default].
 * @param animation Color transition style -- [ToggleGroupAnimation.Spring], Tween, None.
 *   Defaults to [ToggleGroupAnimation.Spring].
 * @param label Accessibility content description for screen readers. Defaults to empty.
 * @param selectedColor Override foreground color when selected. [Color.Unspecified] uses theme default.
 * @param unselectedColor Override foreground color when unselected. [Color.Unspecified] uses theme default.
 * @param content Composable content displayed inside the item.
 */
@Composable
public fun ToggleGroupItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ToggleGroupVariant = ToggleGroupVariant.Default,
    animation: ToggleGroupAnimation = ToggleGroupAnimation.Spring,
    label: String = "",
    selectedColor: Color = Color.Unspecified,
    unselectedColor: Color = Color.Unspecified,
    enabled: Boolean = true,
    selectedContainerColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    selectedBorderColor: Color = Color.Unspecified,
    unselectedBorderColor: Color = Color.Unspecified,
    shape: Shape? = null,
    minHeight: Dp = Dp.Unspecified,
    contentPadding: PaddingValues? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val motion = RikkaTheme.motion
    val resolvedShape = shape ?: RikkaTheme.shapes.md

    val resolved =
        resolveColors(
            variant = variant,
            selected = selected,
            selectedColorOverride = selectedColor,
            unselectedColorOverride = unselectedColor,
            selectedContainerOverride = selectedContainerColor,
            unselectedContainerOverride = unselectedContainerColor,
            selectedBorderOverride = selectedBorderColor,
            unselectedBorderOverride = unselectedBorderColor,
        )

    // ─── Resolve animation spec ───────────────────────────
    val colorAnimSpec: AnimationSpec<Color> = resolveAnimSpec(animation, motion)

    // ─── Animated colors (from theme motion tokens) ───────
    // Avoid animating from/to Color.Transparent (#00000000), which interpolates
    // through premultiplied black on Android HWUI; use alpha=0 of the active color.
    val safeTargetBackground =
        if (resolved.background == Color.Transparent) {
            val base =
                if (selectedContainerColor != Color.Unspecified && selectedContainerColor != Color.Transparent) {
                    selectedContainerColor
                } else {
                    RikkaTheme.colors.muted
                }
            base.copy(alpha = 0f)
        } else {
            resolved.background
        }

    val animatedBackground by animateColorAsState(
        targetValue = safeTargetBackground,
        animationSpec = colorAnimSpec,
    )

    val animatedForeground by animateColorAsState(
        targetValue = resolved.foreground,
        animationSpec = colorAnimSpec,
    )

    val backgroundModifier = Modifier.background(animatedBackground, resolvedShape)

    val borderModifier =
        if (resolved.border != Color.Transparent) {
            Modifier.border(1.dp, resolved.border, resolvedShape)
        } else {
            Modifier
        }

    val sizeModifier =
        if (minHeight != Dp.Unspecified) {
            Modifier.defaultMinSize(minHeight = minHeight)
        } else {
            Modifier.minTouchTarget()
        }
    val resolvedPadding =
        contentPadding ?: PaddingValues(
            horizontal = RikkaTheme.spacing.md,
            vertical = RikkaTheme.spacing.sm,
        )

    Box(
        modifier =
            modifier
                .then(sizeModifier)
                .clip(resolvedShape)
                .then(backgroundModifier)
                .then(borderModifier)
                .graphicsLayer {
                    alpha = when {
                        !enabled -> 0.5f
                        isHovered && !selected -> motion.hoverAlpha
                        else -> 1f
                    }
                }.selectable(
                    selected = selected,
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).padding(resolvedPadding)
                .semantics {
                    this.selected = selected
                    if (label.isNotEmpty()) {
                        contentDescription = label
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides animatedForeground) {
            content()
        }
    }
}

/**
 * Convenience overload of [ToggleGroupItem] that renders a text label.
 */
@Composable
public fun ToggleGroupItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ToggleGroupVariant = ToggleGroupVariant.Default,
    animation: ToggleGroupAnimation = ToggleGroupAnimation.Spring,
    selectedColor: Color = Color.Unspecified,
    unselectedColor: Color = Color.Unspecified,
    enabled: Boolean = true,
    selectedContainerColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    selectedBorderColor: Color = Color.Unspecified,
    unselectedBorderColor: Color = Color.Unspecified,
    shape: Shape? = null,
    minHeight: Dp = Dp.Unspecified,
    contentPadding: PaddingValues? = null,
    textStyle: TextStyle? = null,
    maxLines: Int = 1,
) {
    ToggleGroupItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        variant = variant,
        animation = animation,
        label = text,
        selectedColor = selectedColor,
        unselectedColor = unselectedColor,
        enabled = enabled,
        selectedContainerColor = selectedContainerColor,
        unselectedContainerColor = unselectedContainerColor,
        selectedBorderColor = selectedBorderColor,
        unselectedBorderColor = unselectedBorderColor,
        shape = shape,
        minHeight = minHeight,
        contentPadding = contentPadding,
    ) {
        Text(
            text = text,
            variant = TextVariant.Small,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = textStyle ?: RikkaTheme.typography.small,
        )
    }
}

// ─── Internal: Color Resolution ─────────────────────────────

private data class ToggleGroupColors(
    val background: Color,
    val foreground: Color,
    val border: Color,
)

@Composable
private fun resolveColors(
    variant: ToggleGroupVariant,
    selected: Boolean,
    selectedColorOverride: Color = Color.Unspecified,
    unselectedColorOverride: Color = Color.Unspecified,
    selectedContainerOverride: Color = Color.Unspecified,
    unselectedContainerOverride: Color = Color.Unspecified,
    selectedBorderOverride: Color = Color.Unspecified,
    unselectedBorderOverride: Color = Color.Unspecified,
): ToggleGroupColors {
    val colors = RikkaTheme.colors

    val baseForeground =
        when {
            selected && selectedColorOverride != Color.Unspecified -> {
                selectedColorOverride
            }

            !selected && unselectedColorOverride != Color.Unspecified -> {
                unselectedColorOverride
            }

            selected -> {
                colors.onBackground
            }

            else -> {
                colors.onMuted
            }
        }

    val baseBackground =
        when {
            selected && selectedContainerOverride != Color.Unspecified -> selectedContainerOverride
            !selected && unselectedContainerOverride != Color.Unspecified -> unselectedContainerOverride
            selected -> colors.muted
            else -> Color.Transparent
        }

    val baseBorder =
        when {
            selected && selectedBorderOverride != Color.Unspecified -> selectedBorderOverride
            !selected && unselectedBorderOverride != Color.Unspecified -> unselectedBorderOverride
            variant == ToggleGroupVariant.Outline -> colors.border
            else -> Color.Transparent
        }

    return ToggleGroupColors(
        background = baseBackground,
        foreground = baseForeground,
        border = baseBorder,
    )
}

// ─── Internal: Animation Spec Resolution ──────────────────

@Composable
private fun <T> resolveAnimSpec(
    animation: ToggleGroupAnimation,
    motion: zed.rainxch.rikkaui.foundation.RikkaMotion,
): AnimationSpec<T> =
    when (animation) {
        ToggleGroupAnimation.Spring -> motion.spatialDefault()
        ToggleGroupAnimation.Tween -> motion.effectsDefault()
        ToggleGroupAnimation.None -> snap()
    }
