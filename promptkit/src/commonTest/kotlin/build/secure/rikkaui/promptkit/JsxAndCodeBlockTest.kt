package build.secure.rikkaui.promptkit

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class JsxAndCodeBlockTest {

    @Test
    fun completionPreservesTrailingTextAndClosesInReverseOrder() {
        assertEquals("<div><b>Hello world</b></div>", completeJsxTag("<div><b>Hello world"))
        assertEquals("before<div>inside</div>after", completeJsxTag("before<div>inside</div>after"))
        assertEquals("plain text", completeJsxTag("plain text"))
    }

    @Test
    fun streamingTruncatedTagsAndExpressionsRemainVisible() {
        val parent = assertIs<JsxNode.Element>(parseJsx("<div>hello <span title=\"par", true).single())
        assertEquals(JsxNode.Text("<span title=\"par"), parent.children.last())
        val partial = assertIs<JsxNode.Element>(parseJsx("<div>hello {person.", true).single())
        assertEquals(JsxNode.Text("{person."), partial.children.last())
    }

    @Test
    fun mismatchedTagsFailEvenWhenStreaming() {
        assertFailsWith<JsxParseException> { parseJsx("<div><b>bad</div></b>", true) }
        assertFailsWith<JsxParseException> { parseJsx("<div>unfinished") }
    }

    @Test
    fun fragmentsCommentsEntitiesAndBindingsPreserveContent() {
        val parsed = parseJsx("<>A &amp; B{/* ignored */}<span>{user.name}</span>&#x1f600;</>")
        val resolved = prepareJsx(parsed, mapOf("user" to mapOf("name" to "Mina")), emptySet())
        val fragment = assertIs<PreparedJsxNode.Element>(resolved.single())
        assertEquals(PreparedJsxNode.Text("A & B"), fragment.nodes[0])
        assertEquals(PreparedJsxNode.Text("\uD83D\uDE00"), fragment.nodes.last())
        assertEquals(
            listOf(PreparedJsxNode.Text("Mina")),
            assertIs<PreparedJsxNode.Element>(fragment.nodes[1]).nodes,
        )
    }

    @Test
    fun unregisteredElementsAndExecutableUrisFail() {
        assertFailsWith<IllegalArgumentException> {
            prepareJsx(parseJsx("<script>alert</script>"), emptyMap(), emptySet())
        }
        assertFailsWith<IllegalArgumentException> {
            prepareJsx(parseJsx("<a href=\"javascript:alert(1)\">bad</a>"), emptyMap(), emptySet())
        }
        assertFailsWith<IllegalArgumentException> {
            resolveJsxValue(JsxValue.Binding("value.constructor"), mapOf("value" to "text"))
        }
    }

    @Test
    fun codeHighlightsChangeWithThemeAndNeverMutateSource() {
        val code = "fun answer() = 42\n// hello"
        val first = CodeBlockTheme(Color.Black, Color.Red, Color.Green, Color.Blue, Color.Gray)
        val second = first.copy(keyword = Color.Magenta)
        val original = highlightCode(code, "kotlin", first)
        assertEquals(code, original.text)
        assertTrue(original.spanStyles.isNotEmpty())
        assertNotEquals(original.spanStyles, highlightCode(code, "kotlin", second).spanStyles)
        assertEquals(emptyList(), highlightCode(code, "unknown-language", first).spanStyles)
    }

    @Test
    fun syntaxKeepsUrlsAndEscapedQuotesInsideStrings() {
        val code = "val url = \"https://example.com/42\"; val quoted = \"say \\\"42\\\"\" // real comment"
        val regions = protectedCodeRegions(code, "kotlin")
        val strings = regions.filter { it.kind == CodeRegionKind.StringLiteral }
        assertEquals(2, strings.size)
        assertEquals("// real comment", code.substring(regions.last().start))
    }

    @Test
    fun syntaxKeepsNestedKotlinCommentsAndRustLifetimes() {
        val kotlin = "/* outer /* inner */ tail */ val end = true"
        val regions = protectedCodeRegions(kotlin, "kotlin")
        assertEquals(1, regions.size)
        assertEquals("/* outer /* inner */ tail */", kotlin.substring(regions.single().start, regions.single().end))
        val rust = "fn borrow<'a>(value: &'a str) { let c = 'x'; }"
        val literals = protectedCodeRegions(rust, "rust")
        assertEquals(listOf("'x'"), literals.map { rust.substring(it.start, it.end) })
    }

    @Test
    fun fileUploadPolicyAndMimeInferenceWork() {
        assertEquals("image/png", promptKitInferMimeType("shot.PNG"))
        assertEquals("application/pdf", promptKitInferMimeType("spec.pdf"))
        val policy = FileUploadPolicy(accept = "image/*,.pdf", maxFileSize = 1024)
        assertTrue(policy.accepts("a.png", "image/png", 512))
        assertTrue(policy.accepts("doc.pdf", "application/octet-stream", 100))
        assertFalse(policy.accepts("huge.png", "image/png", 2048))
        assertFalse(policy.accepts("video.mp4", "video/mp4", 100))
    }
}
