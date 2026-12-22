package build.secure.rikkaui.promptkit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PromptKitMarkdownTest {

    private val accent = Color(0xFF2DD4BF)
    private val code = Color(0xFF9AA3B2)

    private fun inline(text: String) = markdownInline(text, accent, code)

    @Test
    fun parsesAtxHeadingsAtEachLevel() {
        val blocks = parseMarkdownBlocks("# One\n## Two\n###### Six")
        assertEquals(3, blocks.size)
        assertEquals(MarkdownBlock.Heading(1, "One"), blocks[0])
        assertEquals(MarkdownBlock.Heading(2, "Two"), blocks[1])
        assertEquals(MarkdownBlock.Heading(6, "Six"), blocks[2])
    }

    @Test
    fun hashWithoutSpaceIsNotAHeading() {
        assertEquals(listOf(MarkdownBlock.Paragraph("#NoSpace")), parseMarkdownBlocks("#NoSpace"))
    }

    @Test
    fun preservesLiteralHashesPathsAndIdentifiers() {
        assertEquals(listOf(MarkdownBlock.Heading(2, "C#")), parseMarkdownBlocks("## C# ##"))
        val text = """C:\studio\takes\first_take_final.wav"""
        assertEquals(text, inline(text).text)
    }

    @Test
    fun shorterOrDifferentFenceDoesNotDropCode() {
        assertEquals(
            listOf(MarkdownBlock.Code("```\n~~~\n  keep this", "md")),
            parseMarkdownBlocks("````md\n```\n~~~\n  keep this\n````"),
        )
    }

    @Test
    fun leavesNonWebLinksLiteral() {
        for (source in listOf("[file](file:///example)", "[open](custom://example)", "[empty]()")) {
            val result = inline(source)
            assertEquals(source, result.text)
            assertTrue(result.getLinkAnnotations(0, result.length).isEmpty())
        }
    }

    @Test
    fun sevenHashesIsNotAHeading() {
        assertEquals(listOf(MarkdownBlock.Paragraph("####### Seven")), parseMarkdownBlocks("####### Seven"))
    }

    @Test
    fun paragraphPreservesAuthoredLineBreaks() {
        assertEquals(
            listOf(MarkdownBlock.Paragraph("first line\nsecond line")),
            parseMarkdownBlocks("first line\nsecond line"),
        )
    }

    @Test
    fun blankLineSeparatesParagraphs() {
        assertEquals(
            listOf(MarkdownBlock.Paragraph("one"), MarkdownBlock.Paragraph("two")),
            parseMarkdownBlocks("one\n\ntwo"),
        )
    }

    @Test
    fun parsesFencedCodeWithLanguageAndKeepsInnerBlankLines() {
        val fence = "\u0060\u0060\u0060"
        assertEquals(
            listOf(MarkdownBlock.Code("val a = 1\n\nval b = 2", "kotlin")),
            parseMarkdownBlocks(fence + "kotlin\nval a = 1\n\nval b = 2\n" + fence),
        )
    }

    @Test
    fun unterminatedFenceStillYieldsACodeBlock() {
        val fence = "\u0060\u0060\u0060"
        assertEquals(
            listOf(MarkdownBlock.Code("never closed", "")),
            parseMarkdownBlocks(fence + "\nnever closed"),
        )
    }

    @Test
    fun parsesUnorderedAndOrderedListItems() {
        assertEquals(
            listOf(
                MarkdownBlock.ListItem("alpha", null),
                MarkdownBlock.ListItem("beta", null),
                MarkdownBlock.ListItem("one", 1),
                MarkdownBlock.ListItem("two", 2),
            ),
            parseMarkdownBlocks("- alpha\n* beta\n1. one\n2) two"),
        )
    }

    @Test
    fun parsesBlockquoteAndThematicBreak() {
        assertEquals(
            listOf(MarkdownBlock.Quote("quoted"), MarkdownBlock.Rule),
            parseMarkdownBlocks("> quoted\n\n---"),
        )
    }

    @Test
    fun thematicBreakNeedsThreeMatchingMarks() {
        assertEquals(listOf(MarkdownBlock.Paragraph("--")), parseMarkdownBlocks("--"))
        assertEquals(listOf(MarkdownBlock.Rule), parseMarkdownBlocks("- - -"))
    }

    @Test
    fun emptyInputYieldsNoBlocks() {
        assertTrue(parseMarkdownBlocks("").isEmpty())
        assertTrue(parseMarkdownBlocks("\n\n  \n").isEmpty())
    }

    @Test
    fun crlfInputParsesIdenticallyToLf() {
        assertEquals(parseMarkdownBlocks("a\n\nb"), parseMarkdownBlocks("a\r\n\r\nb"))
    }

    @Test
    fun boldAndItalicMarkersAreConsumed() {
        assertEquals("bold", inline("**bold**").text)
        assertEquals("bold", inline("__bold__").text)
        assertEquals("italic", inline("*italic*").text)
        assertEquals("italic", inline("_italic_").text)
    }

    @Test
    fun boldSpanCarriesBoldWeightAndItalicCarriesItalicStyle() {
        assertEquals(FontWeight.Bold, inline("**x**").spanStyles.single().item.fontWeight)
        assertEquals(FontStyle.Italic, inline("*x*").spanStyles.single().item.fontStyle)
    }

    @Test
    fun inlineCodeSpanStripsTicksAndUsesMonospace() {
        val result = inline("call \u0060foo()\u0060 now")
        assertEquals("call foo() now", result.text)
        assertTrue(result.spanStyles.any { it.item.fontFamily == FontFamily.Monospace })
    }

    @Test
    fun linkKeepsLabelAndDropsUrlFromVisibleText() {
        val result = inline("see [docs](https://example.com) here")
        assertEquals("see docs here", result.text)
        assertTrue(result.getLinkAnnotations(0, result.length).isNotEmpty())
    }

    @Test
    fun unclosedMarkersRenderLiterally() {
        assertEquals("**unclosed", inline("**unclosed").text)
        assertEquals("[label](unclosed", inline("[label](unclosed").text)
        assertEquals("\u0060unclosed", inline("\u0060unclosed").text)
    }

    @Test
    fun backslashEscapesInlineDelimiters() {
        assertEquals("*not italic*", inline("\\*not italic\\*").text)
    }

    @Test
    fun plainTextRoundTripsUnchanged() {
        assertEquals("just words", inline("just words").text)
    }
}
