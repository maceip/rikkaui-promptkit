package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant
import zed.rainxch.rikkaui.components.ui.icon.RikkaIcons

public enum class TerminalLineKind {
    Command,
    Stdout,
    Stderr,
    System,
}

@Immutable
public data class TerminalLine(
    public val text: String,
    public val kind: TerminalLineKind = TerminalLineKind.Stdout,
)

/**
 * Pure Compose Multiplatform terminal transcript surface for command output, build logs,
 * and tool-execution logs. Zero WebView or JCEF runtime required.
 */
@Composable
public fun PromptTerminal(
    lines: List<TerminalLine>,
    modifier: Modifier = Modifier,
    title: String = "Terminal",
    promptPrefix: String = "$ ",
    maxHeight: Dp = 280.dp,
    onClear: (() -> Unit)? = null,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusLg)
    val plainText = lines.joinToString("\n") { line ->
        if (line.kind == TerminalLineKind.Command) "$promptPrefix${line.text}" else line.text
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(tokens.borderWidth, colors.border, shape)
            .background(colors.surfaceRecessed, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = PromptSpacing.token12, vertical = PromptSpacing.token8),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PromptKitIcon(
                    icon = RikkaIcons.Terminal,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(PromptSpacing.token16),
                )
                BasicText(
                    text = title,
                    style = PromptTypography.textXsMedium.copy(color = colors.onSurface),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token4)) {
                if (lines.isNotEmpty()) {
                    CodeBlockCopyButton(code = plainText)
                }
                if (onClear != null && lines.isNotEmpty()) {
                    PromptKitButton(
                        onClick = onClear,
                        variant = ButtonVariant.Ghost,
                        size = PromptButtonSize.Xs,
                    ) {
                        PromptKitButtonText("Clear")
                    }
                }
            }
        }

        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(PromptSpacing.token12),
                verticalArrangement = Arrangement.spacedBy(PromptSpacing.token2),
            ) {
                lines.forEach { line ->
                    val lineColor: Color = when (line.kind) {
                        TerminalLineKind.Command -> colors.primary
                        TerminalLineKind.Stdout -> colors.onSurface
                        TerminalLineKind.Stderr -> colors.destructive
                        TerminalLineKind.System -> colors.mutedForeground
                    }
                    val rendered = if (line.kind == TerminalLineKind.Command) "$promptPrefix${line.text}" else line.text
                    BasicText(
                        text = rendered,
                        style = PromptTypography.textSmRegular.copy(
                            color = lineColor,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }
        }
    }
}
