package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/**
 * Dependency-free CommonMark subset renderer for PromptKit messages and reasoning blocks.
 *
 * Supported: ATX headings (`#..######`), bold, italic, inline code spans, fenced code blocks,
 * unordered and ordered lists, blockquotes, web links (`http://`/`https://`), thematic breaks,
 * and paragraphs. Backslash escapes inline delimiters.
 */
public sealed interface MarkdownBlock {
    public data class Heading(public val level: Int, public val text: String) : MarkdownBlock
    public data class Paragraph(public val text: String) : MarkdownBlock
    public data class ListItem(public val text: String, public val ordinal: Int?) : MarkdownBlock
    public data class Quote(public val text: String) : MarkdownBlock
    public data class Code(public val code: String, public val language: String) : MarkdownBlock
    public data object Rule : MarkdownBlock
}

private const val TICK: Char = '\u0060'
private const val TILDE: Char = '~'

/** True when [trimmed] is a thematic break: three or more of one of `-`, `*`, `_` ignoring spaces. */
private fun isThematicBreak(trimmed: String): Boolean {
    val marks = trimmed.filterNot { it == ' ' }
    if (marks.length < 3) return false
    val first = marks[0]
    if (first != '-' && first != '*' && first != '_') return false
    return marks.all { it == first }
}

/** Returns the heading level when [trimmed] is an ATX heading, otherwise 0. */
private fun headingLevel(trimmed: String): Int {
    var level = 0
    while (level < trimmed.length && trimmed[level] == '#') level++
    if (level == 0 || level > 6) return 0
    if (level < trimmed.length && trimmed[level] != ' ') return 0
    return level
}

private fun headingText(trimmed: String, level: Int): String {
    val body = trimmed.substring(level).trim()
    val prefix = body.trimEnd('#')
    return if (prefix.endsWith(' ')) prefix.trimEnd() else body
}

/** Returns the list marker and body, or null when [trimmed] is not a list item. */
private fun listItem(trimmed: String): Pair<Int?, String>? {
    if (trimmed.length >= 2 && trimmed[0] in "-*+" && trimmed[1] == ' ') {
        return null to trimmed.substring(2).trim()
    }
    var digits = 0
    while (digits < trimmed.length && trimmed[digits].isDigit()) digits++
    if (digits == 0 || digits + 1 >= trimmed.length) return null
    val delimiter = trimmed[digits]
    if (delimiter != '.' && delimiter != ')') return null
    if (trimmed[digits + 1] != ' ') return null
    val ordinal = trimmed.substring(0, digits).toIntOrNull() ?: return null
    return ordinal to trimmed.substring(digits + 2).trim()
}

/** Splits [source] into block-level elements. Line breaks inside a paragraph are preserved. */
public fun parseMarkdownBlocks(source: String): List<MarkdownBlock> {
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = mutableListOf<String>()
    var index = 0

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
    }

    while (index < lines.size) {
        val raw = lines[index]
        val trimmed = raw.trim()
        val mark = trimmed.firstOrNull()
        if ((mark == TICK || mark == TILDE) && trimmed.length >= 3 && trimmed[1] == mark && trimmed[2] == mark) {
            flushParagraph()
            val fence = trimmed.takeWhile { it == mark }
            val body = mutableListOf<String>()
            index++
            while (index < lines.size) {
                val candidate = lines[index].trim()
                if (candidate.length >= fence.length && candidate.all { it == mark }) break
                body += lines[index]
                index++
            }
            if (index < lines.size) index++
            blocks += MarkdownBlock.Code(body.joinToString("\n"), trimmed.drop(fence.length).trim())
            continue
        }
        val level = headingLevel(trimmed)
        val item = listItem(trimmed)
        when {
            trimmed.isEmpty() -> flushParagraph()
            isThematicBreak(trimmed) -> {
                flushParagraph()
                blocks += MarkdownBlock.Rule
            }
            level > 0 -> {
                flushParagraph()
                blocks += MarkdownBlock.Heading(level, headingText(trimmed, level))
            }
            trimmed.startsWith(">") -> {
                flushParagraph()
                blocks += MarkdownBlock.Quote(trimmed.removePrefix(">").trim())
            }
            item != null -> {
                flushParagraph()
                blocks += MarkdownBlock.ListItem(item.second, item.first)
            }
            else -> paragraph += raw
        }
        index++
    }
    flushParagraph()
    return blocks
}

/**
 * Renders inline formatting to an [AnnotatedString].
 *
 * [accent] colours link text, [codeColor] tints inline code spans. Link text carries a
 * [LinkAnnotation.Url] for safe `http://` and `https://` links only.
 */
public fun markdownInline(text: String, accent: Color, codeColor: Color): AnnotatedString =
    buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                char == '\\' && index + 1 < text.length && text[index + 1] in "\\`*_[]()#~" -> {
                    append(text[index + 1])
                    index += 2
                }

                char == TICK -> {
                    val end = text.indexOf(TICK, index + 1)
                    if (end < 0) {
                        append(char)
                        index++
                    } else {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = codeColor)) {
                            append(text.substring(index + 1, end))
                        }
                        index = end + 1
                    }
                }

                char == '_' && text.getOrNull(index - 1)?.isLetterOrDigit() == true &&
                    text.getOrNull(index + 1)?.isLetterOrDigit() == true -> {
                    append(char)
                    index++
                }

                char == '*' || char == '_' -> {
                    val doubled = index + 1 < text.length && text[index + 1] == char
                    val marker = if (doubled) char.toString().repeat(2) else char.toString()
                    val end = text.indexOf(marker, index + marker.length)
                    if (end < 0) {
                        append(char)
                        index++
                    } else {
                        val inner = text.substring(index + marker.length, end)
                        if (doubled) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(inner) }
                        } else {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(inner) }
                        }
                        index = end + marker.length
                    }
                }

                char == '[' -> {
                    val close = text.indexOf(']', index + 1)
                    val open = if (close > 0 && close + 1 < text.length && text[close + 1] == '(') {
                        text.indexOf(')', close + 2)
                    } else {
                        -1
                    }
                    if (open < 0) {
                        append(char)
                        index++
                    } else {
                        val label = text.substring(index + 1, close)
                        val url = text.substring(close + 2, open).trim()
                        if (label.isNotBlank() && url.isWebLink()) {
                            withLink(LinkAnnotation.Url(url)) {
                                withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                                    append(label)
                                }
                            }
                        } else {
                            append(text.substring(index, open + 1))
                        }
                        index = open + 1
                    }
                }

                else -> {
                    append(char)
                    index++
                }
            }
        }
    }

private fun String.isWebLink(): Boolean =
    (startsWith("https://", ignoreCase = true) || startsWith("http://", ignoreCase = true)) &&
        substringAfter("://").substringBefore('/').isNotEmpty() &&
        none { it.isWhitespace() || it.isISOControl() }

@Composable
private fun MarkdownBlockView(block: MarkdownBlock) {
    val colors = PromptKitTheme.colors
    when (block) {
        is MarkdownBlock.Heading -> {
            val style = when (block.level) {
                1 -> RikkaTheme.typography.h1
                2 -> RikkaTheme.typography.h2
                3 -> RikkaTheme.typography.h3
                else -> RikkaTheme.typography.h4
            }
            BasicText(
                text = markdownInline(block.text, colors.primary, colors.mutedForeground),
                style = style.copy(color = colors.foreground, fontWeight = FontWeight.SemiBold),
            )
        }

        is MarkdownBlock.Paragraph -> BasicText(
            text = markdownInline(block.text, colors.primary, colors.mutedForeground),
            style = PromptTypography.textSmRegular.copy(color = colors.foreground),
        )

        is MarkdownBlock.ListItem -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        ) {
            BasicText(
                text = block.ordinal?.let { "$it." } ?: "\u2022",
                style = PromptTypography.textSmRegular.copy(color = colors.mutedForeground),
            )
            BasicText(
                text = markdownInline(block.text, colors.primary, colors.mutedForeground),
                modifier = Modifier.weight(1f),
                style = PromptTypography.textSmRegular.copy(color = colors.foreground),
            )
        }

        is MarkdownBlock.Quote -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(18.dp)
                    .background(colors.border),
            )
            BasicText(
                text = markdownInline(block.text, colors.primary, colors.mutedForeground),
                modifier = Modifier.weight(1f),
                style = PromptTypography.textSmRegular.copy(color = colors.mutedForeground),
            )
        }

        is MarkdownBlock.Code -> CodeBlockCode(code = block.code, language = block.language)

        MarkdownBlock.Rule -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.borderSubtle),
        )
    }
}

/** Renders [content] as CommonMark markdown styled with [PromptKitTheme] / [RikkaTheme]. */
@Composable
public fun Markdown(
    content: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(content) { parseMarkdownBlocks(content) }
    SelectionContainer {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        ) {
            blocks.forEach { block -> MarkdownBlockView(block) }
        }
    }
}
