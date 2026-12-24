package zed.rainxch.rikkaui.components.ui.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import zed.rainxch.rikkaui.components.ui.icon.Icon
import zed.rainxch.rikkaui.components.ui.icon.IconSize
import zed.rainxch.rikkaui.components.ui.icon.RikkaIcons
import zed.rainxch.rikkaui.foundation.RikkaTheme
import zed.rainxch.rikkaui.foundation.modifier.minTouchTarget

// ─── Animation ──────────────────────────────────────────────

/**
 * Focus animation style for [Input].
 *
 * @property Glow Animated focus ring that glows outward from the border.
 * @property Color Simple border color transition on focus.
 * @property None No animation — border color changes instantly.
 */
public enum class InputAnimation {
    /** Animated focus ring that glows outward from the border. */
    Glow,

    /** Simple border color transition on focus. */
    Color,

    /** No animation — border color changes instantly. */
    None,
}

// ─── Defaults ───────────────────────────────────────────────

/** Default values for [Input] configuration. */
public object InputDefaults {
    /** Creates [InputColorValues] resolved from the current [RikkaTheme]. */
    @Composable
    public fun colors(): InputColorValues {
        val c = RikkaTheme.colors
        return InputColorValues(
            background = c.background,
            border = c.border,
            focusedBorder = c.ring,
            disabledBorder = c.border.copy(alpha = 0.5f),
            disabledBackground = c.muted.copy(alpha = 0.3f),
            text = c.onBackground,
            placeholder = c.onMuted,
            ring = c.ring,
        )
    }
}

/**
 * Resolved color tokens for [Input].
 *
 * @param background Input field background color.
 * @param border Border color in the default (unfocused) state.
 * @param focusedBorder Border color when the input is focused.
 * @param disabledBorder Border color when the input is disabled.
 * @param disabledBackground Background color when the input is disabled.
 * @param text Text content color.
 * @param placeholder Placeholder text color.
 * @param ring Focus glow ring color (used in [InputAnimation.Glow] mode).
 */
@Immutable
public data class InputColorValues(
    public val background: Color,
    public val border: Color,
    public val focusedBorder: Color,
    public val disabledBorder: Color,
    public val disabledBackground: Color,
    public val text: Color,
    public val placeholder: Color,
    public val ring: Color,
) {
    public fun borderColor(
        focused: Boolean,
        enabled: Boolean,
        isError: Boolean = false,
        errorBorder: Color = Color.Unspecified,
    ): Color =
        when {
            !enabled -> disabledBorder
            isError -> errorBorder
            focused -> focusedBorder
            else -> border
        }
}

// ─── Component ──────────────────────────────────────────────

/**
 * A single-line text input field with animated focus ring, placeholder, and validation.
 *
 * Wraps [BasicTextField] with RikkaUI theming, optional leading/trailing icons,
 * a clear button, character count, and three focus [animation] styles.
 *
 * ```
 * var name by remember { mutableStateOf("") }
 * Input(
 *     value = name,
 *     onValueChange = { name = it },
 *     placeholder = "Enter your name",
 *     label = "Name",
 * )
 * ```
 *
 * @param value Current text value.
 * @param onValueChange Called when the text changes.
 * @param modifier Modifier applied to the outer text field.
 * @param placeholder Hint text shown when [value] is empty.
 * @param enabled Whether the input accepts user input.
 * @param readOnly When true, the field is focusable but not editable.
 * @param singleLine Whether the input constrains to a single line.
 * @param keyboardOptions Software keyboard configuration (e.g., input type, IME action).
 * @param keyboardActions Callbacks for IME actions (e.g., Done, Next).
 * @param visualTransformation Visual filter applied to the text (e.g., password masking).
 * @param label Accessibility content description for screen readers.
 * @param isError When true, the border color changes to destructive.
 * @param errorMessage Error text announced to assistive technologies when [isError] is true.
 * @param style Additional [TextStyle] merged with the theme typography.
 * @param animation Focus animation style — [InputAnimation.Glow], Color, None.
 * @param leadingIcon Optional [ImageVector] rendered before the text.
 * @param trailingIcon Optional [ImageVector] rendered after the text.
 * @param clearable When true, shows a clear button when the field is non-empty.
 * @param onClear Optional callback invoked when the clear button is tapped; defaults to clearing [value].
 * @param maxLength Maximum number of characters allowed; null for unlimited.
 * @param showCharCount When true and [maxLength] is set, displays a character counter.
 * @param colors Override resolved colors. Defaults to [InputDefaults.colors].
 * @param shape Outline of the field; theme `md` by default. Pass a larger radius
 *   when the input sits on glass and needs to match neighbouring lozenges.
 */
@Composable
public fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    label: String = "",
    isError: Boolean = false,
    errorMessage: String = "",
    style: TextStyle = TextStyle.Default,
    animation: InputAnimation = InputAnimation.Glow,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    clearable: Boolean = false,
    onClear: (() -> Unit)? = null,
    maxLength: Int? = null,
    showCharCount: Boolean = false,
    colors: InputColorValues = InputDefaults.colors(),
    shape: Shape = RikkaTheme.shapes.md,
    cursorColor: Color = Color.Unspecified,
    minHeight: Dp = 40.dp,
    contentPadding: PaddingValues? = null,
    showClearWhenEmpty: Boolean = false,
    clearButtonModifier: Modifier = Modifier,
    clearContentDescription: String = "Clear input",
    showLabel: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val themeColors = RikkaTheme.colors
    val motion = RikkaTheme.motion
    val spacing = RikkaTheme.spacing

    // ─── Resolve border color & animation ─────────────────
    val errorBorderColor = themeColors.destructive
    val targetBorderColor =
        colors.borderColor(
            focused = isFocused,
            enabled = enabled,
            isError = isError,
            errorBorder = errorBorderColor,
        )

    val borderColor =
        when (animation) {
            InputAnimation.None -> {
                targetBorderColor
            }

            InputAnimation.Color -> {
                val animated by animateColorAsState(
                    targetValue = targetBorderColor,
                    animationSpec = tween(motion.durationDefault),
                )
                animated
            }

            InputAnimation.Glow -> {
                val animated by animateColorAsState(
                    targetValue = targetBorderColor,
                    animationSpec = tween(motion.durationDefault),
                )
                animated
            }
        }

    // ─── Glow spread + opacity (only for Glow mode) ───────
    val glowSpread by animateDpAsState(
        targetValue =
            if (
                animation == InputAnimation.Glow &&
                isFocused &&
                enabled
            ) {
                3.dp
            } else {
                0.dp
            },
        animationSpec =
            spring(
                dampingRatio = motion.spatialDampingDefault,
                stiffness = motion.spatialStiffnessDefault,
            ),
    )
    val glowAlpha by animateFloatAsState(
        targetValue =
            if (
                animation == InputAnimation.Glow &&
                isFocused &&
                enabled
            ) {
                0.35f
            } else {
                0f
            },
        animationSpec = tween(motion.durationDefault),
    )

    // ─── Enforce maxLength ────────────────────────────────
    val effectiveOnValueChange: (String) -> Unit =
        if (maxLength != null) {
            { newValue -> onValueChange(newValue.take(maxLength)) }
        } else {
            onValueChange
        }

    val textStyle =
        RikkaTheme.typography.p
            .merge(
                TextStyle(color = colors.text),
            ).merge(style)

    val placeholderStyle =
        RikkaTheme.typography.p
            .merge(TextStyle(color = colors.placeholder))
            .merge(
                TextStyle(
                    fontSize = textStyle.fontSize,
                    lineHeight = textStyle.lineHeight,
                    fontFamily = textStyle.fontFamily,
                ),
            )

    val countStyle =
        RikkaTheme.typography.small.merge(
            TextStyle(color = colors.placeholder),
        )

    // ─── Accessibility ─────────────────────────────────
    val accessibilityLabel = label.ifEmpty { placeholder }
    val semanticsModifier =
        Modifier.semantics {
            if (accessibilityLabel.isNotEmpty()) {
                contentDescription = accessibilityLabel
            }
            if (!enabled) {
                disabled()
            }
            if (isError && errorMessage.isNotEmpty()) {
                error(errorMessage)
            }
        }

    val labelStyle =
        RikkaTheme.typography.small.merge(
            TextStyle(color = colors.placeholder),
        )

    val ringColor = colors.ring
    val inputBgColor = colors.background
    val resolvedCursorColor = if (cursorColor != Color.Unspecified) cursorColor else colors.text
    val resolvedPadding = contentPadding ?: PaddingValues(horizontal = spacing.md, vertical = spacing.sm)
    val density = LocalDensity.current

    BasicTextField(
        value = value,
        onValueChange = effectiveOnValueChange,
        modifier =
            modifier
                .fillMaxWidth()
                .then(semanticsModifier),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(resolvedCursorColor),
        decorationBox = { innerTextField ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (showLabel && label.isNotEmpty()) {
                    BasicText(
                        text = label,
                        style = labelStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = minHeight)
                            .then(
                            if (glowSpread > 0.dp) {
                                Modifier.drawBehind {
                                    val spreadPx = glowSpread.toPx()
                                    val outline =
                                        shape.createOutline(
                                            size,
                                            LayoutDirection.Ltr,
                                            density,
                                        )
                                    val cr =
                                        when (outline) {
                                            is androidx.compose.ui
                                                .graphics.Outline.Rounded,
                                            -> {
                                                outline.roundRect
                                                    .topLeftCornerRadius.x +
                                                    spreadPx
                                            }

                                            else -> {
                                                spreadPx
                                            }
                                        }
                                    drawRoundRect(
                                        color =
                                            ringColor.copy(
                                                alpha = glowAlpha,
                                            ),
                                        topLeft =
                                            Offset(
                                                -spreadPx,
                                                -spreadPx,
                                            ),
                                        size =
                                            Size(
                                                size.width + spreadPx * 2,
                                                size.height + spreadPx * 2,
                                            ),
                                        cornerRadius =
                                            CornerRadius(
                                                cr,
                                                cr,
                                            ),
                                        style =
                                            Stroke(
                                                width = spreadPx,
                                            ),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ).border(1.dp, borderColor, shape)
                        .background(inputBgColor, shape)
                        .clip(shape)
                        .padding(resolvedPadding)
                        .then(
                            if (!enabled) {
                                Modifier.background(
                                    colors.disabledBackground,
                                    shape,
                                )
                            } else {
                                Modifier
                            },
                        ),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // ─── Leading icon ─────────────────
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            size = IconSize.Sm,
                            tint = colors.placeholder,
                        )
                        Spacer(Modifier.width(spacing.sm))
                    }

                    // ─── Text field + placeholder ─────
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (
                            value.isEmpty() &&
                            placeholder.isNotEmpty()
                        ) {
                            BasicText(
                                text = placeholder,
                                style = placeholderStyle,
                                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }

                    // ─── Character count ──────────────
                    if (showCharCount && maxLength != null) {
                        Spacer(Modifier.width(spacing.sm))
                        BasicText(
                            text = "${value.length}/$maxLength",
                            style = countStyle,
                        )
                    }

                    // ─── Trailing icon / clear button ─
                    val showClear =
                        clearable &&
                            (value.isNotEmpty() || showClearWhenEmpty) &&
                            enabled &&
                            !readOnly
                    if (showClear) {
                        Spacer(Modifier.width(spacing.sm))
                        Box(
                            modifier =
                                clearButtonModifier
                                    .size(20.dp)
                                    .clickable(
                                        interactionSource =
                                            remember {
                                                MutableInteractionSource()
                                            },
                                        indication = null,
                                        role = Role.Button,
                                    ) {
                                        if (onClear != null) {
                                            onClear()
                                        } else {
                                            onValueChange("")
                                        }
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            ClearIcon(
                                tint = colors.placeholder,
                                contentDescription = clearContentDescription,
                            )
                        }
                    } else if (trailingIcon != null) {
                        Spacer(Modifier.width(spacing.sm))
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            size = IconSize.Sm,
                            tint = colors.placeholder,
                        )
                    }
                }
            }
            }
        },
    )
}

@Composable
private fun ClearIcon(
    tint: Color,
    contentDescription: String = "Clear input",
) {
    Icon(
        imageVector = RikkaIcons.X,
        contentDescription = contentDescription,
        size = IconSize.Sm,
        tint = tint,
    )
}
