@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

/** Draft/selection/IME state. Submission never clears the draft; the caller clears after accepting it. */
@Stable
public class PromptInputState(initialValue: String = "") {
    public var fieldValue: TextFieldValue by mutableStateOf(TextFieldValue(initialValue, TextRange(initialValue.length)))
        internal set

    public var value: String
        get() = fieldValue.text
        set(value) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }

    public val isComposing: Boolean
        get() = fieldValue.composition != null

    public fun clear() {
        value = ""
    }

    public fun submit(
        enabled: Boolean = true,
        isLoading: Boolean = false,
        onSubmit: (String) -> Unit,
    ): Boolean {
        if (!enabled || isLoading || isComposing || value.isBlank()) return false
        onSubmit(value)
        return true
    }

    public companion object {
        public val Saver: Saver<PromptInputState, String> =
            Saver(save = { it.value }, restore = { PromptInputState(it) })
    }
}

@Composable
public fun rememberPromptInputState(initialValue: String = ""): PromptInputState =
    rememberSaveable(saver = PromptInputState.Saver) { PromptInputState(initialValue) }

private data class PromptInputContext(
    val state: PromptInputState,
    val enabled: Boolean,
    val isLoading: Boolean,
    val maxHeight: Dp,
    val focusRequester: FocusRequester,
    val registeredEditors: MutableIntState,
    val onValueChange: (String) -> Unit,
    val onSubmit: (String) -> Unit,
)

private val LocalPromptInput = staticCompositionLocalOf<PromptInputContext?> { null }

@Composable
private fun promptInputContext(): PromptInputContext =
    checkNotNull(LocalPromptInput.current) { "Place this component inside PromptInput." }

/** Compound prompt composer. Enter submits; Shift+Enter inserts a line; IME composition never submits. */
@Composable
public fun PromptInput(
    state: PromptInputState,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    disabled: Boolean = false,
    maxHeight: Dp = 240.dp,
    onValueChange: (String) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    require(maxHeight > 0.dp) { "maxHeight must be positive" }
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val focus = remember { FocusRequester() }
    val registeredEditors = remember { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(tokens.radiusXl)
    CompositionLocalProvider(
        LocalPromptInput provides PromptInputContext(
            state = state,
            enabled = !disabled,
            isLoading = isLoading,
            maxHeight = maxHeight,
            focusRequester = focus,
            registeredEditors = registeredEditors,
            onValueChange = onValueChange,
            onSubmit = onSubmit,
        ),
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .promptAnimateContentSize()
                .alpha(if (disabled) 0.6f else 1f)
                .pointerInput(disabled) {
                    detectTapGestures {
                        if (!disabled && registeredEditors.intValue > 0) focus.requestFocus()
                    }
                }
                .background(colors.background, shape)
                .border(tokens.borderWidth, colors.border, shape)
                .padding(PromptSpacing.token8),
            content = content,
        )
    }
}

/** Controlled-value overload; the state overload additionally exposes selection and composition. */
@Composable
public fun PromptInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    disabled: Boolean = false,
    maxHeight: Dp = 240.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberPromptInputState(value)
    SideEffect { if (state.value != value) state.value = value }
    PromptInput(state, onSubmit, modifier, isLoading, disabled, maxHeight, onValueChange, content)
}

@Composable
public fun PromptInputTextarea(
    modifier: Modifier = Modifier,
    placeholder: String = "Ask anything\u2026",
    label: String = "Message",
    disableAutosize: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 8,
) {
    require(minLines > 0 && maxLines >= minLines)
    val ctx = promptInputContext()
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val interactions = remember { MutableInteractionSource() }
    DisposableEffect(ctx.focusRequester) {
        ctx.registeredEditors.intValue++
        onDispose { ctx.registeredEditors.intValue-- }
    }
    fun submit() = ctx.state.submit(ctx.enabled, ctx.isLoading, ctx.onSubmit)
    BasicTextField(
        value = ctx.state.fieldValue,
        onValueChange = {
            ctx.state.fieldValue = it
            ctx.onValueChange(it.text)
        },
        enabled = ctx.enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = ctx.maxHeight)
            .focusRequester(ctx.focusRequester)
            .promptFocusRing(
                interactionSource = interactions,
                width = tokens.focusRingSpread,
                color = colors.primary,
                shape = RoundedCornerShape(tokens.radiusMd),
            )
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Enter && event.type == KeyEventType.KeyDown && !event.isShiftPressed &&
                    !ctx.state.isComposing
                ) {
                    submit()
                    true
                } else {
                    false
                }
            }
            .semantics { contentDescription = label }
            .padding(PromptSpacing.token8),
        textStyle = PromptTypography.textSmRegular.copy(color = colors.foreground),
        cursorBrush = SolidColor(colors.foreground),
        interactionSource = interactions,
        minLines = minLines,
        maxLines = if (disableAutosize) minLines else maxLines,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { submit() }),
        decorationBox = { input ->
            Box {
                if (ctx.state.value.isEmpty()) {
                    BasicText(
                        text = placeholder,
                        style = PromptTypography.textSmRegular.copy(color = colors.mutedForeground),
                    )
                }
                input()
            }
        },
    )
}

@Composable
public fun PromptInputActions(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
    ) {
        content()
    }
}

@Composable
public fun PromptInputAction(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val ctx = promptInputContext()
    PromptKitTooltip(
        tooltip = { PromptKitTooltipText(tooltip) },
        enabled = ctx.enabled && enabled,
        anchor = {
            PromptKitButton(
                onClick = onClick,
                modifier = modifier.semantics { contentDescription = tooltip },
                enabled = ctx.enabled && enabled,
                variant = ButtonVariant.Ghost,
                size = PromptButtonSize.Sm,
                content = content,
            )
        },
    )
}

/** Convenient send/stop control; stop stays available while the composer is loading. */
@Composable
public fun PromptInputSubmit(
    modifier: Modifier = Modifier,
    onStop: (() -> Unit)? = null,
    sendLabel: String = "Send",
    stopLabel: String = "Stop",
) {
    val ctx = promptInputContext()
    PromptKitButton(
        onClick = {
            if (ctx.isLoading) onStop?.invoke()
            else ctx.state.submit(ctx.enabled, false, ctx.onSubmit)
        },
        modifier = modifier,
        enabled = ctx.enabled && if (ctx.isLoading) onStop != null else ctx.state.value.isNotBlank(),
        size = PromptButtonSize.Sm,
    ) {
        PromptKitButtonText(if (ctx.isLoading) stopLabel else sendLabel)
    }
}
