package build.secure.rikkaui.promptkit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant
import zed.rainxch.rikkaui.components.ui.icon.RikkaIcons

private class PromptDisclosure(
    val open: Boolean,
    val setOpen: (Boolean) -> Unit,
    val animationsEnabled: Boolean,
)

private val LocalPromptDisclosure = staticCompositionLocalOf<PromptDisclosure?> { null }

@Composable
private fun disclosure(): PromptDisclosure = checkNotNull(LocalPromptDisclosure.current) {
    "Place the trigger/content inside Reasoning, Steps or ChainOfThoughtStep."
}

@Composable
private fun DisclosureRoot(
    open: Boolean?,
    defaultOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier,
    animationsEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    var internalOpen by rememberSaveable { mutableStateOf(defaultOpen) }
    val currentCallback by rememberUpdatedState(onOpenChange)
    val expanded = open ?: internalOpen
    val state = PromptDisclosure(
        open = expanded,
        setOpen = { next ->
            if (open == null) internalOpen = next
            currentCallback(next)
        },
        animationsEnabled = animationsEnabled,
    )
    CompositionLocalProvider(LocalPromptDisclosure provides state) {
        Column(modifier, content = content)
    }
}

/** Controlled [open] takes precedence. Uncontrolled streaming opens once and closes on completion. */
@Composable
public fun Reasoning(
    modifier: Modifier = Modifier,
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    defaultOpen: Boolean = false,
    isStreaming: Boolean = false,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    var internalOpen by rememberSaveable { mutableStateOf(defaultOpen) }
    var autoOpened by remember { mutableStateOf(false) }
    LaunchedEffect(isStreaming, open != null) {
        if (open == null) {
            if (isStreaming && !autoOpened) {
                internalOpen = true
                autoOpened = true
            } else if (!isStreaming && autoOpened) {
                internalOpen = false
                autoOpened = false
            }
        }
    }
    DisclosureRoot(
        open = open ?: internalOpen,
        defaultOpen = defaultOpen,
        onOpenChange = { next ->
            if (open == null) internalOpen = next
            onOpenChange(next)
        },
        modifier = modifier,
        animationsEnabled = animationsEnabled,
        content = content,
    )
}

@Composable
private fun DisclosureTrigger(
    text: String,
    modifier: Modifier,
    enabled: Boolean,
    leftIcon: (@Composable () -> Unit)?,
    swapIconOnHover: Boolean,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    val state = disclosure()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val angle by animateFloatAsState(
        targetValue = if (state.open) 180f else 0f,
        animationSpec = if (state.animationsEnabled) {
            promptTween(PromptKitTheme.tokens.quickDurationMs)
        } else {
            tween(0)
        },
        label = "status chevron",
    )
    val color = PromptKitTheme.colors.mutedForeground
    val chevron: @Composable () -> Unit = {
        PromptKitIcon(
            icon = RikkaIcons.ChevronDown,
            contentDescription = null,
            modifier = Modifier.size(PromptSpacing.token16).graphicsLayer { rotationZ = angle },
            tint = color,
        )
    }
    PromptKitButton(
        onClick = { state.setOpen(!state.open) },
        enabled = enabled,
        variant = ButtonVariant.Ghost,
        size = PromptButtonSize.Sm,
        modifier = modifier.hoverable(interaction).semantics {
            stateDescription = if (state.open) "Expanded" else "Collapsed"
            if (state.open) {
                collapse {
                    if (enabled) {
                        state.setOpen(false)
                        true
                    } else {
                        false
                    }
                }
            } else {
                expand {
                    if (enabled) {
                        state.setOpen(true)
                        true
                    } else {
                        false
                    }
                }
            }
        },
    ) {
        if (leftIcon != null) {
            if (hovered && swapIconOnHover) chevron() else leftIcon()
        }
        if (content != null) {
            content()
            Spacer(Modifier.weight(1f))
            chevron()
        } else {
            PromptKitButtonText(text, modifier = Modifier.weight(1f))
            chevron()
        }
    }
}

@Composable
public fun ReasoningTrigger(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
): Unit = DisclosureTrigger(text, modifier, enabled, null, false)

@Composable
public fun ReasoningContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
): Unit = DisclosureContent(modifier, content)

@Composable
public fun ReasoningContent(
    text: String,
    modifier: Modifier = Modifier,
    markdown: Boolean = false,
) {
    DisclosureContent(modifier) {
        if (markdown) Markdown(content = text) else StatusText(text, muted = true)
    }
}

@Composable
private fun DisclosureContent(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = disclosure()
    Box(if (state.animationsEnabled) modifier.promptAnimateContentSize() else modifier) {
        if (state.open) {
            Column(
                modifier = Modifier.padding(top = PromptSpacing.token8),
                verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
                content = content,
            )
        }
    }
}

@Composable
public fun Steps(
    modifier: Modifier = Modifier,
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    defaultOpen: Boolean = true,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
    content: @Composable ColumnScope.() -> Unit,
): Unit = DisclosureRoot(open, defaultOpen, onOpenChange, modifier, animationsEnabled, content)

@Composable
public fun StepsTrigger(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leftIcon: (@Composable () -> Unit)? = null,
    swapIconOnHover: Boolean = true,
): Unit = DisclosureTrigger(text, modifier, enabled, leftIcon, swapIconOnHover)

@Composable
public fun StepsContent(
    modifier: Modifier = Modifier,
    bar: @Composable () -> Unit = { StepsBar() },
    content: @Composable ColumnScope.() -> Unit,
) {
    DisclosureContent(modifier) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
        ) {
            bar()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
                content = content,
            )
        }
    }
}

@Composable
public fun StepsBar(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(PromptSpacing.token2)
            .fillMaxHeight()
            .background(PromptKitTheme.colors.muted)
            .clearAndSetSemantics {},
    )
}

@Composable
public fun StepsItem(text: String, modifier: Modifier = Modifier): Unit = StatusText(text, modifier, muted = true)

@Composable
public fun StepsItem(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier, content = content)
}

public interface ChainOfThoughtScope {
    /** Each key owns its expansion state across insertions/reordering. */
    public fun Step(
        key: Any,
        open: Boolean? = null,
        onOpenChange: (Boolean) -> Unit = {},
        defaultOpen: Boolean = false,
        content: @Composable ColumnScope.() -> Unit,
    )
}

private val LocalChainOfThoughtLast = staticCompositionLocalOf { false }

private class ChainEntry(
    val key: Any,
    val open: Boolean?,
    val onOpenChange: (Boolean) -> Unit,
    val defaultOpen: Boolean,
    val content: @Composable ColumnScope.() -> Unit,
)

private class ChainScope : ChainOfThoughtScope {
    val entries = mutableListOf<ChainEntry>()
    override fun Step(
        key: Any,
        open: Boolean?,
        onOpenChange: (Boolean) -> Unit,
        defaultOpen: Boolean,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        require(entries.none { it.key == key }) { "ChainOfThought step keys must be unique" }
        entries += ChainEntry(key, open, onOpenChange, defaultOpen, content)
    }
}

@Composable
public fun ChainOfThought(
    modifier: Modifier = Modifier,
    content: ChainOfThoughtScope.() -> Unit,
) {
    val scope = ChainScope().apply(content)
    Column(modifier) {
        scope.entries.forEachIndexed { index, entry ->
            key(entry.key) {
                ChainOfThoughtStep(
                    isLast = index == scope.entries.lastIndex,
                    open = entry.open,
                    onOpenChange = entry.onOpenChange,
                    defaultOpen = entry.defaultOpen,
                    content = entry.content,
                )
            }
        }
    }
}

@Composable
public fun ChainOfThoughtStep(
    modifier: Modifier = Modifier,
    isLast: Boolean = false,
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    defaultOpen: Boolean = false,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val primary = PromptKitTheme.colors.primary
    CompositionLocalProvider(LocalChainOfThoughtLast provides isLast) {
        DisclosureRoot(open, defaultOpen, onOpenChange, modifier, animationsEnabled) {
            content()
            if (!isLast) {
                Box(
                    Modifier
                        .padding(start = PromptSpacing.token8)
                        .width(PromptSpacing.token1)
                        .height(PromptSpacing.token16)
                        .background(primary.copy(alpha = 0.2f)),
                )
            }
        }
    }
}

@Composable
public fun ChainOfThoughtTrigger(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leftIcon: (@Composable () -> Unit)? = null,
    swapIconOnHover: Boolean = true,
): Unit = DisclosureTrigger(text, modifier, enabled, leftIcon, swapIconOnHover)

@Composable
public fun ChainOfThoughtContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val last = LocalChainOfThoughtLast.current
    val primary = PromptKitTheme.colors.primary
    StepsContent(
        modifier = modifier,
        bar = {
            Box(
                Modifier
                    .padding(start = PromptSpacing.token8)
                    .width(PromptSpacing.token1)
                    .fillMaxHeight()
                    .background(primary.copy(alpha = if (last) 0f else 0.2f))
                    .clearAndSetSemantics {},
            )
        },
        content = content,
    )
}

@Composable
public fun ChainOfThoughtItem(text: String, modifier: Modifier = Modifier): Unit =
    StatusText(text, modifier, muted = true)

@Composable
public fun ChainOfThoughtItem(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier, content = content)
}

public enum class ToolState {
    InputStreaming,
    InputAvailable,
    OutputAvailable,
    OutputError,
}

@Immutable
public data class ToolPart(
    public val type: String,
    public val state: ToolState,
    public val input: JsonElement? = null,
    public val output: JsonElement? = null,
    public val toolCallId: String? = null,
    public val errorText: String? = null,
)

@Immutable
public data class ToolLabels(
    public val processing: String = "Processing",
    public val ready: String = "Ready",
    public val completed: String = "Completed",
    public val error: String = "Error",
    public val input: String = "Input",
    public val output: String = "Output",
    public val callId: String = "Call ID",
)

private val statusJson = Json { prettyPrint = true }

public fun formatToolValue(value: JsonElement): String =
    if (value is JsonPrimitive && value.isString) value.content
    else statusJson.encodeToString(JsonElement.serializer(), value)

/** Pure presentation of a tool result. This component never executes tools or sends data. */
@Composable
public fun Tool(
    toolPart: ToolPart,
    modifier: Modifier = Modifier,
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    defaultOpen: Boolean = false,
    labels: ToolLabels = ToolLabels(),
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusLg)
    val status = when (toolPart.state) {
        ToolState.InputStreaming -> labels.processing
        ToolState.InputAvailable -> labels.ready
        ToolState.OutputAvailable -> labels.completed
        ToolState.OutputError -> labels.error
    }
    val accent = when (toolPart.state) {
        ToolState.InputStreaming -> colors.streamingAccent
        ToolState.InputAvailable -> colors.warningAccent
        ToolState.OutputAvailable -> colors.successAccent
        ToolState.OutputError -> colors.destructive
    }
    DisclosureRoot(
        open = open,
        defaultOpen = defaultOpen,
        onOpenChange = onOpenChange,
        modifier = modifier
            .fillMaxWidth()
            .border(tokens.borderWidth, colors.border, shape)
            .background(colors.background, shape)
            .padding(PromptSpacing.token12),
        animationsEnabled = animationsEnabled,
    ) {
        DisclosureTrigger(toolPart.type, Modifier.fillMaxWidth(), true, null, false) {
            when (toolPart.state) {
                ToolState.InputStreaming -> CircularLoader(size = LoaderSize.Sm, animationsEnabled = animationsEnabled)
                else -> PromptKitIcon(
                    icon = when (toolPart.state) {
                        ToolState.OutputAvailable -> RikkaIcons.CheckCircle
                        ToolState.OutputError -> RikkaIcons.CloseCircle
                        else -> RikkaIcons.Settings
                    },
                    contentDescription = null,
                    modifier = Modifier.size(PromptSpacing.token16),
                    tint = accent,
                )
            }
            PromptKitButtonText(toolPart.type)
            PromptKitBadge(
                text = status,
                color = accent.copy(alpha = 0.12f),
                contentColor = accent,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        DisclosureContent(Modifier.fillMaxWidth()) {
            toolPart.input?.let { input ->
                StatusText(labels.input, muted = true)
                CodeBlockCode(code = formatToolValue(input), language = "json")
            }
            toolPart.output?.let { output ->
                StatusText(labels.output, muted = true)
                Box(Modifier.heightIn(max = PromptSpacing.token240).verticalScroll(rememberScrollState())) {
                    CodeBlockCode(code = formatToolValue(output), language = "json")
                }
            }
            if (toolPart.state == ToolState.OutputError && toolPart.errorText != null) {
                SelectionContainer {
                    BasicText(
                        text = toolPart.errorText,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = PromptTypography.textSmRegular.copy(color = accent),
                    )
                }
            }
            if (toolPart.state == ToolState.InputStreaming) StatusText(labels.processing, muted = true)
            toolPart.toolCallId?.let { StatusText("${labels.callId}: $it", muted = true) }
        }
    }
}

@Composable
public fun StatusText(
    text: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    val colors = PromptKitTheme.colors
    BasicText(
        text = text,
        modifier = modifier,
        style = PromptTypography.textSmRegular.copy(
            color = if (muted) colors.mutedForeground else colors.foreground,
        ),
    )
}
