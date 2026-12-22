package build.secure.rikkaui.promptkit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

@Composable
public fun Message(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val motion = LocalPromptKitMotionEnabled.current
    val alpha by animateFloatAsState(
        targetValue = if (appeared || !motion) 1f else 0f,
        animationSpec = promptTween(PromptKitTheme.tokens.quickDurationMs),
        label = "message appearance",
    )
    Row(
        modifier = modifier.fillMaxWidth().alpha(alpha),
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
        content = content,
    )
}

@Composable
public fun MessageAvatar(
    src: String?,
    alt: String,
    modifier: Modifier = Modifier,
    fallback: String = "",
    delayMs: Long = 0,
) {
    require(delayMs >= 0)
    var showFallback by remember(src, delayMs) { mutableStateOf(delayMs == 0L) }
    LaunchedEffect(src, delayMs) {
        if (delayMs > 0) delay(delayMs)
        showFallback = true
    }
    PromptKitAvatar(
        model = src,
        contentDescription = alt,
        modifier = modifier,
        size = PromptKitAvatarSize.Default,
        fallbackText = if (showFallback) fallback else null,
    )
}

@Composable
public fun MessageContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    Column(
        modifier = modifier
            .background(colors.muted, RoundedCornerShape(tokens.radiusLg))
            .padding(PromptSpacing.token8),
        content = content,
    )
}

@Composable
public fun MessageContent(
    content: String,
    modifier: Modifier = Modifier,
    markdown: Boolean = false,
) {
    val colors = PromptKitTheme.colors
    MessageContent(modifier) {
        if (markdown) {
            Markdown(content = content)
        } else {
            SelectionContainer {
                BasicText(
                    text = content,
                    style = PromptTypography.textSmRegular.copy(color = colors.foreground),
                )
            }
        }
    }
}

@Composable
public fun MessageActions(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        content = content,
    )
}

@Composable
public fun MessageAction(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    PromptKitTooltip(
        tooltip = { PromptKitTooltipText(tooltip) },
        enabled = enabled,
        anchor = {
            PromptKitButton(
                onClick = onClick,
                modifier = modifier.semantics { contentDescription = tooltip },
                enabled = enabled,
                variant = ButtonVariant.Ghost,
                size = PromptButtonSize.Sm,
                content = content,
            )
        },
    )
}
