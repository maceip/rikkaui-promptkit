package build.secure.rikkaui.promptkit

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

public fun promptHighlightRange(content: String, highlight: String?): IntRange? {
    val needle = highlight?.trim().orEmpty()
    if (needle.isEmpty()) return null
    val start = content.indexOf(needle, ignoreCase = true)
    return if (start < 0) null else start until start + needle.length
}

@Composable
public fun PromptSuggestion(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    enabled: Boolean = true,
    variant: ButtonVariant = if (highlight.isNullOrBlank()) ButtonVariant.Outline else ButtonVariant.Ghost,
    size: PromptButtonSize = if (highlight.isNullOrBlank()) PromptButtonSize.Lg else PromptButtonSize.Sm,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val highlightMode = !highlight.isNullOrBlank()
    val range = remember(text, highlight) { promptHighlightRange(text, highlight) }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val buttonColors = resolvePromptButtonColors(variant, hovered && enabled, pressed && enabled)
    val background by animateColorAsState(buttonColors.container, promptTween(150), label = "suggestion background")
    val foreground by animateColorAsState(buttonColors.content, promptTween(150), label = "suggestion foreground")
    val spec = size.spec()
    val shape = if (highlightMode) RoundedCornerShape(tokens.radiusXl) else CircleShape
    val border = if (focused && buttonColors.border != null) colors.ring else buttonColors.border
    Box(
        modifier = modifier
            .then(if (highlightMode) Modifier.fillMaxWidth() else Modifier)
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minWidth = spec.height, minHeight = spec.height)
            .then(
                if (buttonColors.showShadow) Modifier.shadow(tokens.shadowXsRadius, shape, clip = false) else Modifier,
            )
            .clip(shape)
            .then(if (border != null) Modifier.border(tokens.borderWidth, border, shape) else Modifier)
            .background(background, shape)
            .promptFocusRing(
                interactionSource = interactions,
                width = tokens.focusRingSpread,
                color = resolvePromptButtonFocusRingColor(variant),
                shape = shape,
            )
            .hoverable(interactions)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = if (highlightMode) Alignment.CenterStart else Alignment.Center,
    ) {
        BasicText(
            text = buildAnnotatedString {
                append(text)
                if (range != null) {
                    addStyle(
                        SpanStyle(color = colors.primary, fontWeight = FontWeight.Medium),
                        range.first,
                        range.last + 1,
                    )
                }
            },
            modifier = Modifier.padding(horizontal = spec.horizontalPadding, vertical = PromptSpacing.token8),
            style = PromptTypography.textSmRegular.copy(
                color = if (highlightMode) colors.mutedForeground else foreground,
                textDecoration = if (variant == ButtonVariant.Link && hovered && enabled) {
                    TextDecoration.Underline
                } else {
                    TextDecoration.None
                },
            ),
        )
    }
}
