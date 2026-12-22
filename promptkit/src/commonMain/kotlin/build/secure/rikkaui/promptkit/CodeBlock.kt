@file:Suppress("DEPRECATION")

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant
import zed.rainxch.rikkaui.components.ui.icon.RikkaIcons

/** Native syntax palette driven by [PromptKitTheme] / [RikkaTheme] tokens. */
@Immutable
public data class CodeBlockTheme(
    public val code: Color,
    public val keyword: Color,
    public val string: Color,
    public val literal: Color,
    public val comment: Color,
    public val metadata: Color = keyword,
    public val punctuation: Color = code,
    public val background: Color? = null,
    public val boolean: Color = literal,
    public val commentsItalic: Boolean = false,
    public val keywordsBold: Boolean = false,
    public val bracket: Color = punctuation,
    public val documentation: Color = comment,
)

public object CodeBlockDefaults {
    @Composable
    public fun theme(): CodeBlockTheme {
        val c = PromptKitTheme.colors
        return CodeBlockTheme(
            code = c.onSurface,
            keyword = c.primary,
            string = c.successAccent,
            literal = c.warningAccent,
            comment = c.mutedForeground,
            metadata = c.streamingAccent,
            background = c.surfaceRecessed,
        )
    }
}

/** Bordered, clipped code surface. Compose headers/actions using [CodeBlockGroup]. */
@Composable
public fun CodeBlock(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusXl)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(tokens.borderWidth, colors.border, shape)
            .background(colors.surface, shape),
        content = content,
    )
}

@Composable
public fun CodeBlockGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PromptSpacing.token12, vertical = PromptSpacing.token8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Copy-to-clipboard button for a [CodeBlockGroup] header. */
@Composable
public fun CodeBlockCopyButton(
    code: String,
    modifier: Modifier = Modifier,
    copyLabel: String = "Copy",
    copiedLabel: String = "Copied",
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    PromptKitButton(
        onClick = {
            clipboard.setText(AnnotatedString(code))
            copied = true
        },
        modifier = modifier,
        variant = ButtonVariant.Ghost,
        size = PromptButtonSize.Xs,
    ) {
        PromptKitButtonIcon(
            icon = if (copied) RikkaIcons.Check else RikkaIcons.Copy,
            contentDescription = null,
        )
        PromptKitButtonText(if (copied) copiedLabel else copyLabel)
    }
}

/**
 * Selectable, syntax-highlighted monospace code view with zero third-party highlighter dependency.
 */
@Composable
public fun CodeBlockCode(
    code: String,
    language: String = "",
    modifier: Modifier = Modifier,
    theme: CodeBlockTheme = CodeBlockDefaults.theme(),
    style: TextStyle = PromptTypography.textSmRegular.copy(fontFamily = FontFamily.Monospace),
    selectable: Boolean = true,
    softWrap: Boolean = false,
) {
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusMd)
    val highlighted = remember(code, language, theme) { highlightCode(code, language, theme) }

    val codeContent: @Composable () -> Unit = {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(theme.background ?: colors.surfaceRecessed, shape)
                .border(tokens.borderWidth, colors.borderSubtle, shape)
                .padding(PromptSpacing.token12),
            verticalArrangement = Arrangement.spacedBy(PromptSpacing.token4),
        ) {
            if (language.isNotBlank()) {
                BasicText(
                    text = language,
                    style = PromptTypography.textXsRegular.copy(
                        color = colors.mutedForeground,
                        fontFamily = FontFamily.Monospace,
                    ),
                    maxLines = 1,
                )
            }
            BasicText(
                text = highlighted,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (softWrap) Modifier else Modifier.horizontalScroll(rememberScrollState())),
                style = style.copy(color = theme.code),
                softWrap = softWrap,
            )
        }
    }
    if (selectable) SelectionContainer { codeContent() } else codeContent()
}

// ---------------------------------------------------------------------------------------------
// Dependency-free lexical syntax highlighter
// ---------------------------------------------------------------------------------------------

public enum class CodeRegionKind {
    StringLiteral,
    Comment,
    Documentation,
}

public data class CodeRegion(
    public val start: Int,
    public val end: Int,
    public val kind: CodeRegionKind,
)

private val commonKeywords = setOf(
    "fun", "val", "var", "class", "interface", "object", "enum", "sealed", "data", "private",
    "public", "internal", "protected", "override", "open", "abstract", "companion", "suspend",
    "inline", "return", "if", "else", "when", "for", "while", "do", "try", "catch", "finally",
    "throw", "import", "package", "expect", "actual", "typealias", "as", "is", "in", "null",
    "function", "const", "let", "export", "default", "async", "await", "new", "switch", "case",
    "break", "continue", "def", "from", "with", "yield", "lambda", "pass", "raise", "except",
    "fn", "pub", "mut", "struct", "impl", "trait", "match", "use", "mod", "crate", "self",
    "func", "go", "defer", "chan", "select", "type", "map", "range", "void", "static", "final",
    "extends", "implements", "throws", "new", "this", "super", "sizeof", "typedef", "namespace",
    "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "JOIN",
    "GROUP", "ORDER", "BY", "LIMIT", "CREATE", "TABLE", "INDEX", "AND", "OR", "NOT",
)

private val booleanKeywords = setOf("true", "false", "True", "False", "None", "nil", "undefined")

private val knownLanguages = setOf(
    "kotlin", "kt", "kts", "java", "javascript", "js", "jsx", "typescript", "ts", "tsx",
    "python", "py", "rust", "rs", "swift", "go", "golang", "c", "cpp", "c++", "cc", "h", "hpp",
    "csharp", "c#", "cs", "shell", "sh", "bash", "zsh", "json", "yaml", "yml", "sql", "ruby",
    "rb", "php", "perl", "html", "xml", "css", "gradle",
)

public fun normalizeCodeLanguage(language: String): String =
    when (language.lowercase().trim()) {
        "kt", "kts" -> "kotlin"
        "js", "jsx" -> "javascript"
        "ts", "tsx" -> "typescript"
        "py" -> "python"
        "sh", "bash", "zsh" -> "shell"
        "c++", "cc", "hpp" -> "cpp"
        "c#", "cs" -> "csharp"
        "rs" -> "rust"
        "rb" -> "ruby"
        "golang" -> "go"
        "yml" -> "yaml"
        else -> language.lowercase().trim()
    }

/**
 * Lexes strings, comments, and doc comments without evaluating code or misclassifying URLs or
 * quoted numbers inside strings.
 */
public fun protectedCodeRegions(code: String, language: String): List<CodeRegion> {
    val norm = normalizeCodeLanguage(language)
    val hashComments = norm in setOf("python", "ruby", "perl", "shell", "php", "yaml")
    val slashComments = !hashComments || norm == "php"
    val nestedComments = norm in setOf("kotlin", "rust", "swift")
    val backtickStrings = norm in setOf("javascript", "typescript", "go", "shell")
    val regions = mutableListOf<CodeRegion>()
    var index = 0
    while (index < code.length) {
        val start = index
        val ch = code[index]
        when {
            (hashComments && ch == '#' && (index == 0 || code[index - 1] != '\\')) ||
                (index == 0 && code.startsWith("#!")) ||
                (slashComments && code.startsWith("//", index)) -> {
                index = code.indexOf('\n', index).let { if (it < 0) code.length else it }
                val kind = if (code.startsWith("///", start)) CodeRegionKind.Documentation else CodeRegionKind.Comment
                regions += CodeRegion(start, index, kind)
            }
            slashComments && code.startsWith("/*", index) -> {
                index += 2
                var depth = 1
                while (index < code.length && depth > 0) {
                    when {
                        nestedComments && code.startsWith("/*", index) -> {
                            depth++
                            index += 2
                        }
                        code.startsWith("*/", index) -> {
                            depth--
                            index += 2
                        }
                        else -> index++
                    }
                }
                val kind = if (code.startsWith("/**", start)) CodeRegionKind.Documentation else CodeRegionKind.Comment
                regions += CodeRegion(start, index, kind)
            }
            ch == '"' || ch == '\'' || (backtickStrings && ch == '`') -> {
                if (norm == "rust" && ch == '\'' &&
                    code.getOrNull(index + 1)?.let { it.isLetterOrDigit() || it == '_' } == true &&
                    code.getOrNull(index + 2) != '\''
                ) {
                    index++
                    continue
                }
                val triple = code.startsWith(ch.toString().repeat(3), index) &&
                    (norm == "python" || (ch == '"' && norm in setOf("kotlin", "java", "swift", "csharp")))
                val delimiter = ch.toString().repeat(if (triple) 3 else 1)
                val verbatim = norm == "csharp" && ch == '"' && code.getOrNull(index - 1) == '@'
                index += delimiter.length
                while (index < code.length) {
                    when {
                        verbatim && code.startsWith("\"\"", index) -> index += 2
                        code.startsWith(delimiter, index) -> {
                            index += delimiter.length
                            break
                        }
                        !verbatim && !(triple && norm == "kotlin") &&
                            !(ch == '`' && norm == "go") && code[index] == '\\' ->
                            index = (index + 2).coerceAtMost(code.length)
                        else -> index++
                    }
                }
                regions += CodeRegion(start, index, CodeRegionKind.StringLiteral)
            }
            else -> index++
        }
    }
    return regions
}

/** Highlights [code] for [language] using [theme]; unknown/blank languages stay plain. */
public fun highlightCode(
    code: String,
    language: String,
    theme: CodeBlockTheme,
): AnnotatedString {
    val norm = normalizeCodeLanguage(language)
    if (norm.isEmpty() || norm !in knownLanguages) return AnnotatedString(code)
    val regions = protectedCodeRegions(code, norm)
    val masked = BooleanArray(code.length)
    for (region in regions) {
        for (i in region.start until region.end) masked[i] = true
    }

    return buildAnnotatedString {
        append(code)
        var i = 0
        while (i < code.length) {
            if (masked[i]) {
                i++
                continue
            }
            val ch = code[i]
            when {
                ch == '@' && i + 1 < code.length && (code[i + 1].isLetter() || code[i + 1] == '_') -> {
                    val start = i++
                    while (i < code.length && !masked[i] && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    addStyle(SpanStyle(color = theme.metadata), start, i)
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i++
                    while (i < code.length && !masked[i] && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    val word = code.substring(start, i)
                    when {
                        word in booleanKeywords -> addStyle(SpanStyle(color = theme.boolean), start, i)
                        word in commonKeywords -> addStyle(
                            SpanStyle(
                                color = theme.keyword,
                                fontWeight = if (theme.keywordsBold) FontWeight.Bold else null,
                            ),
                            start,
                            i,
                        )
                    }
                }
                ch.isDigit() -> {
                    val start = i++
                    while (i < code.length && !masked[i] &&
                        (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '.')
                    ) i++
                    addStyle(SpanStyle(color = theme.literal), start, i)
                }
                ch in "()[]{}" -> {
                    addStyle(SpanStyle(color = theme.bracket), i, i + 1)
                    i++
                }
                else -> i++
            }
        }

        regions.forEach { region ->
            val color = when (region.kind) {
                CodeRegionKind.StringLiteral -> theme.string
                CodeRegionKind.Comment -> theme.comment
                CodeRegionKind.Documentation -> theme.documentation
            }
            addStyle(
                SpanStyle(
                    color = color,
                    fontStyle = if (region.kind != CodeRegionKind.StringLiteral && theme.commentsItalic) FontStyle.Italic else null,
                ),
                region.start,
                region.end,
            )
        }
    }
}
