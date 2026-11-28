package com.gitcove.app

import com.gitcove.app.editor.syntax.BuiltinSyntaxes
import com.gitcove.app.editor.syntax.CompiledSyntax
import com.gitcove.app.editor.syntax.SyntaxParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 语法高亮内核回归测试：解析器 + 编译器 + 跨行块注释状态机。
 * 全部走纯 JVM 路径（SyntaxDef / lineResult），不依赖 Android 运行时。
 */
class SyntaxHighlighterTest {

    private val kotlin = BuiltinSyntaxes.all.first { it.name == "Kotlin" }
    private val dark = CompiledSyntax.compile(kotlin, dark = true)

    private fun spansOf(line: String, inBlock: Boolean = false) = dark.lineResult(line, inBlock)

    @Test
    fun `keyword and identifier are distinguished`() {
        val r = spansOf("fun main() {}")
        val kw = r.spans.filter { it.style.name == "KEYWORD" }
        assertTrue("fun 应命中关键字", kw.any { it.start == 0 && it.end == 3 })
        val main = r.spans.filter { it.start == 4 && it.end == 8 }
        assertTrue("main 不应着关键字色", main.isEmpty() || main.first().style.name != "KEYWORD")
    }

    @Test
    fun `string contents are protected from comment matching`() {
        val r = spansOf("""val url = "http://x" // 后注""")
        // 字符串内的 // 不得当注释；真正的行注释从 " // 后注" 开始
        val comments = r.spans.filter { it.style.name == "COMMENT" }
        assertEquals(1, comments.size)
        assertTrue("注释应从行注释符开始", r.endInBlockComment == false && lineSubstring("val url = \"http://x\" // 后注", comments.first()) == "// 后注")
    }

    private fun lineSubstring(line: String, span: CompiledSyntax.Span) = line.substring(span.start, span.end)

    @Test
    fun `line comment consumes rest of line`() {
        val r = spansOf("x = 1 // tail")
        val comment = r.spans.last { it.style.name == "COMMENT" }
        assertEquals(6, comment.start)
        assertEquals(13, comment.end)
    }

    @Test
    fun `block comment state carries across lines`() {
        val r1 = spansOf("/* start")
        assertTrue("未闭合块注释应置位状态", r1.endInBlockComment)
        val r2 = spansOf("still inside */ val ok", inBlock = true)
        assertFalse("闭合后应复位状态", r2.endInBlockComment)
        // 闭合点之后的内容照常着色：val 是关键字
        val kw = r2.spans.filter { it.style.name == "KEYWORD" }
        assertTrue(kw.isNotEmpty())
    }

    @Test
    fun `numbers with hex decimal and suffix`() {
        val r = spansOf("val a = 0xFF + 1_000 + 2.5e3f")
        val nums = r.spans.filter { it.style.name == "NUMBER" }
        assertEquals(3, nums.size)
    }

    @Test
    fun `parser accepts valid json and rejects garbage`() {
        val def = SyntaxParser.parse(
            """{"name":"Demo","extensions":["dm"],"keywords":["alpha"],"styles":{"keyword":"#112233/#445566"}}"""
        )
        assertNotNull(def)
        assertEquals("Demo", def!!.name)
        assertEquals(listOf("dm"), def.extensions)
        assertNull(SyntaxParser.parse("not json at all"))
        assertNull(SyntaxParser.parse("""{"extensions":["x"]}"""))  // 缺 name → 无效
    }

    @Test
    fun `extension lookup finds builtin`() {
        assertNotNull(BuiltinSyntaxes.forExtension("kt"))
        assertNotNull(BuiltinSyntaxes.forExtension("PY"))
        assertNull(BuiltinSyntaxes.forExtension("definitely_unknown_ext"))
    }
}
