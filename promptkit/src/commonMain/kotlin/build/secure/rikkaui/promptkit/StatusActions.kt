@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant
import zed.rainxch.rikkaui.components.ui.icon.RikkaIcons

public enum class SystemMessageVariant {
    Action,
    Error,
    Warning,
}

public data class SystemMessageAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val variant: ButtonVariant = ButtonVariant.Default,
    public val enabled: Boolean = true,
)

/** Banner with a real named action; status is conveyed by icon/description as well as color. */
@Composable
public fun SystemMessage(
    text: String,
    modifier: Modifier = Modifier,
    variant: SystemMessageVariant = SystemMessageVariant.Action,
    fill: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    isIconHidden: Boolean = false,
    cta: SystemMessageAction? = null,
    statusLabel: String = when (variant) {
        SystemMessageVariant.Action -> "Information"
        SystemMessageVariant.Error -> "Error"
        SystemMessageVariant.Warning -> "Warning"
    },
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val accent = when (variant) {
        SystemMessageVariant.Action -> colors.foreground
        SystemMessageVariant.Error -> colors.destructive
        SystemMessageVariant.Warning -> colors.warningAccent
    }
    val shape = RoundedCornerShape(tokens.radiusLg)
    FlowRow(
        modifier = modifier
            .border(
                tokens.borderWidth,
                if (variant == SystemMessageVariant.Action) colors.border else accent,
                shape,
            )
            .background(if (fill) accent.copy(alpha = 0.08f) else colors.background, shape)
            .padding(PromptSpacing.token12)
            .semantics {
                stateDescription = statusLabel
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
            verticalAlignment = Alignment.Top,
        ) {
            if (!isIconHidden) {
                if (icon != null) {
                    icon()
                } else {
                    PromptKitIcon(
                        icon = when (variant) {
                            SystemMessageVariant.Action -> RikkaIcons.Info
                            SystemMessageVariant.Error -> RikkaIcons.AlertCircle
                            SystemMessageVariant.Warning -> RikkaIcons.AlertTriangle
                        },
                        contentDescription = null,
                        modifier = Modifier.size(PromptSpacing.token16),
                        tint = accent,
                    )
                }
            }
            StatusText(text, Modifier.weight(1f))
        }
        cta?.let { action ->
            PromptKitButton(
                onClick = action.onClick,
                enabled = action.enabled,
                variant = action.variant,
                size = PromptButtonSize.Sm,
            ) {
                PromptKitButtonText(action.label)
            }
        }
    }
}

@Composable
public fun ThinkingBar(
    modifier: Modifier = Modifier,
    text: String = "Thinking",
    onStop: (() -> Unit)? = null,
    stopLabel: String = "Answer now",
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    animationsEnabled: Boolean = LocalPromptKitMotionEnabled.current,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
    ) {
        if (onClick != null) {
            PromptKitButton(
                onClick = onClick,
                enabled = enabled,
                variant = ButtonVariant.Ghost,
                size = PromptButtonSize.Sm,
            ) {
                TextShimmer(text, animationsEnabled = animationsEnabled)
                PromptKitButtonIcon(RikkaIcons.ChevronRight, null)
            }
        } else {
            TextShimmer(
                text = text,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                animationsEnabled = animationsEnabled,
            )
        }
        onStop?.let { stop ->
            PromptKitButton(
                onClick = stop,
                enabled = enabled,
                variant = ButtonVariant.Link,
                size = PromptButtonSize.Sm,
            ) {
                PromptKitButtonText(stopLabel)
            }
        }
    }
}

public enum class Feedback {
    None,
    Helpful,
    NotHelpful,
}

/** [selection] provides controlled selection; otherwise [defaultSelection] is remembered. */
@Composable
public fun FeedbackBar(
    modifier: Modifier = Modifier,
    title: String = "Was this response helpful?",
    icon: (@Composable () -> Unit)? = null,
    selection: Feedback? = null,
    defaultSelection: Feedback = Feedback.None,
    onSelectionChange: (Feedback) -> Unit = {},
    onHelpful: () -> Unit = {},
    onNotHelpful: () -> Unit = {},
    onClose: (() -> Unit)? = null,
    enabled: Boolean = true,
    helpfulLabel: String = "Helpful",
    notHelpfulLabel: String = "Not helpful",
    closeLabel: String = "Close feedback",
) {
    var localSelection by rememberSaveable { mutableStateOf(defaultSelection) }
    val current = selection ?: localSelection
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusLg)
    FlowRow(
        modifier = modifier
            .border(tokens.borderWidth, colors.border, shape)
            .background(colors.background, shape)
            .padding(PromptSpacing.token12),
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
    ) {
        Row(
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.invoke()
            StatusText(title, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token4)) {
            PromptKitButton(
                onClick = {
                    if (selection == null) localSelection = Feedback.Helpful
                    onSelectionChange(Feedback.Helpful)
                    onHelpful()
                },
                modifier = Modifier.semantics {
                    contentDescription = helpfulLabel
                    selected = current == Feedback.Helpful
                },
                enabled = enabled,
                variant = ButtonVariant.Ghost,
                size = PromptButtonSize.Xs,
            ) {
                PromptKitButtonIcon(RikkaIcons.ThumbUp, null)
            }
            PromptKitButton(
                onClick = {
                    if (selection == null) localSelection = Feedback.NotHelpful
                    onSelectionChange(Feedback.NotHelpful)
                    onNotHelpful()
                },
                modifier = Modifier.semantics {
                    contentDescription = notHelpfulLabel
                    selected = current == Feedback.NotHelpful
                },
                enabled = enabled,
                variant = ButtonVariant.Ghost,
                size = PromptButtonSize.Xs,
            ) {
                PromptKitButtonIcon(RikkaIcons.ThumbDown, null)
            }
            onClose?.let { close ->
                PromptKitButton(
                    onClick = close,
                    modifier = Modifier.semantics { contentDescription = closeLabel },
                    enabled = enabled,
                    variant = ButtonVariant.Ghost,
                    size = PromptButtonSize.Xs,
                ) {
                    PromptKitButtonIcon(RikkaIcons.X, null)
                }
            }
        }
    }
}

private class SourceContext(
    val href: String,
    val domain: String,
    val enabled: Boolean,
    val expanded: Boolean,
    val toggle: () -> Unit,
    val requestOpen: (Boolean) -> Unit,
    val openLink: () -> Unit,
)

private val LocalSourceContext = staticCompositionLocalOf<SourceContext?> { null }

@Composable
private fun sourceContext(): SourceContext =
    checkNotNull(LocalSourceContext.current) { "SourceTrigger/SourceContent require Source." }

private fun sourceHost(href: String): String? {
    val separator = href.indexOf("://")
    if (separator <= 0) return null
    val scheme = href.substring(0, separator)
    if (!scheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) return null
    val authority = href.substring(separator + 3)
        .substringBefore('/').substringBefore('?').substringBefore('#')
    val hostPort = authority.substringAfterLast('@')
    val host = when {
        hostPort.startsWith("[") -> {
            val close = hostPort.indexOf(']')
            if (close <= 1) return null
            hostPort.substring(1, close)
        }
        else -> hostPort.substringBefore(':')
    }
    if (host.isBlank()) return null
    if (host.any { it.isWhitespace() || it.isISOControl() }) return null
    return host
}

public fun sourceDomain(href: String): String {
    val host = sourceHost(href) ?: return href.substringAfterLast('/').ifBlank { href }
    return host.removePrefix("www.").ifBlank { href }
}

public fun isSafeSourceLink(href: String): Boolean {
    val hasWebScheme = href.startsWith("https://", ignoreCase = true) ||
        href.startsWith("http://", ignoreCase = true)
    return hasWebScheme && sourceHost(href) != null
}

/**
 * Citation with a focus/hover preview that can also be pinned open by touch or Enter.
 */
@Composable
public fun Source(
    href: String,
    modifier: Modifier = Modifier,
    open: Boolean? = null,
    onOpenChange: (Boolean) -> Unit = {},
    defaultOpen: Boolean = false,
    enabled: Boolean = true,
    onOpenLink: ((String) -> Unit)? = null,
    openDelayMillis: Long = 150,
    closeDelayMillis: Long = 100,
    anchor: @Composable () -> Unit = { SourceTrigger() },
    content: @Composable () -> Unit,
) {
    require(openDelayMillis >= 0 && closeDelayMillis >= 0)
    var internalOpen by rememberSaveable(href) { mutableStateOf(defaultOpen) }
    var pinned by remember(href) { mutableStateOf(defaultOpen) }
    var dismissedWhileActive by remember(href) { mutableStateOf(false) }
    var anchorFocused by remember { mutableStateOf(false) }
    var contentFocused by remember { mutableStateOf(false) }
    val anchorInteraction = remember { MutableInteractionSource() }
    val contentInteraction = remember { MutableInteractionSource() }
    val anchorHovered by anchorInteraction.collectIsHoveredAsState()
    val contentHovered by contentInteraction.collectIsHoveredAsState()
    val callback by rememberUpdatedState(onOpenChange)
    val expanded = enabled && (open ?: internalOpen)
    val change: (Boolean) -> Unit = { next ->
        if (next != (open ?: internalOpen)) {
            if (open == null) internalOpen = next
            callback(next)
        }
    }
    val currentChange by rememberUpdatedState(change)
    val active = anchorHovered || contentHovered || anchorFocused || contentFocused
    LaunchedEffect(active, enabled, pinned, dismissedWhileActive, openDelayMillis, closeDelayMillis) {
        if (!enabled) {
            pinned = false
            dismissedWhileActive = false
            currentChange(false)
        } else if (!active) {
            dismissedWhileActive = false
            if (!pinned) {
                delay(closeDelayMillis)
                currentChange(false)
            }
        } else if (!pinned && !dismissedWhileActive) {
            delay(openDelayMillis)
            currentChange(true)
        }
    }
    val uriHandler = LocalUriHandler.current
    val requestOpen: (Boolean) -> Unit = { next ->
        pinned = next
        dismissedWhileActive = !next && active
        change(next)
    }
    val context = SourceContext(
        href = href,
        domain = sourceDomain(href),
        enabled = enabled,
        expanded = expanded,
        toggle = { requestOpen(!pinned || !expanded) },
        requestOpen = requestOpen,
        openLink = {
            if (enabled && isSafeSourceLink(href)) {
                if (onOpenLink != null) onOpenLink(href) else uriHandler.openUri(href)
            }
        },
    )
    val gap = with(LocalDensity.current) { PromptSpacing.token4.roundToPx() }
    val position = remember(gap) { SourcePositionProvider(gap) }
    CompositionLocalProvider(LocalSourceContext provides context) {
        Box(modifier) {
            Box(
                Modifier
                    .hoverable(anchorInteraction)
                    .onFocusChanged { anchorFocused = it.hasFocus }
                    .onPreviewKeyEvent {
                        if (expanded && it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                            requestOpen(false)
                            true
                        } else {
                            false
                        }
                    }
                    .focusGroup(),
            ) {
                anchor()
            }
            if (expanded) {
                Popup(
                    popupPositionProvider = position,
                    onDismissRequest = { requestOpen(false) },
                    properties = PopupProperties(focusable = pinned || open == true),
                ) {
                    Box(
                        Modifier
                            .hoverable(contentInteraction)
                            .onFocusChanged { contentFocused = it.hasFocus }
                            .focusGroup(),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

public class SourcePositionProvider(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val proposedX = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.left
        } else {
            anchorBounds.right - popupContentSize.width
        }
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val proposedY = if (below + popupContentSize.height <= windowSize.height || above < 0) below else above
        return IntOffset(
            x = proposedX.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y = proposedY.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}

@Composable
public fun SourceTrigger(
    label: String? = null,
    modifier: Modifier = Modifier,
    favicon: (@Composable () -> Unit)? = null,
) {
    val source = sourceContext()
    val tokens = PromptKitTheme.tokens
    PromptKitButton(
        onClick = source.toggle,
        modifier = modifier.semantics {
            stateDescription = if (source.expanded) "Expanded" else "Collapsed"
            if (!source.expanded) {
                expand {
                    if (source.enabled) {
                        source.requestOpen(true)
                        true
                    } else {
                        false
                    }
                }
            } else {
                collapse {
                    if (source.enabled) {
                        source.requestOpen(false)
                        true
                    } else {
                        false
                    }
                }
            }
        },
        enabled = source.enabled,
        variant = ButtonVariant.Secondary,
        size = PromptButtonSize.Xs,
        shape = RoundedCornerShape(tokens.radiusFull),
    ) {
        favicon?.invoke()
        PromptKitButtonText(label ?: source.domain)
    }
}

@Composable
public fun SourceContent(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    favicon: (@Composable () -> Unit)? = null,
    openLabel: String = "Open source",
) {
    val source = sourceContext()
    PromptKitPopoverContent(modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            favicon?.invoke()
            StatusText(source.domain, muted = true)
        }
        StatusText(title)
        StatusText(description, muted = true)
        PromptKitButton(
            onClick = source.openLink,
            enabled = source.enabled && isSafeSourceLink(source.href),
            variant = ButtonVariant.Link,
            size = PromptButtonSize.Sm,
        ) {
            PromptKitButtonText(openLabel)
            PromptKitButtonIcon(RikkaIcons.ExternalLink, null)
        }
    }
}
