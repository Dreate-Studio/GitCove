package com.gitcove.app.editor.syntax

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText

/**
 * 已编译的语法高亮器：SyntaxDef → 预编译查表 + 逐行着色。
 *
 * - 高亮单元是「一行」，块注释跨行状态由调用方携带（编辑器全文本一次算完，
 *   差异 / 冲突视图逐行推进 [highlightLine] 返回的结束状态）；
 * - 着色优先级：注释/字符串保护区 > 关键字/类型/常量查表 > 数字/运算符/注解 >
 *   自定义正则规则（只补空隙，不与内置区间重叠）；
 * - 逐行结果带 LRU 缓存（编辑器逐键只变更一行，命中率极高）；
 * - 超长行（> [MAX_HIGHLIGHT_LINE] 字符）跳过正则规则，保证大文件不卡顿。
 */
class CompiledSyntax private constructor(
    private val def: SyntaxDef,
    private val dark: Boolean
) {
    /** 风格 → 颜色（导入文件的 styles 覆写已并入） */
    private val colors: Map<TokenStyle, Color> =
        TokenStyle.entries.associateWith { styleColor(def, it, dark) }

    private val keywords: Set<String> = def.keywords.map { norm(it) }.toSet()
    private val types: Set<String> = def.types.map { norm(it) }.toSet()
    private val constants: Set<String> = def.constants.map { norm(it) }.toSet()
    private val customRules: List<Pair<Regex, TokenStyle>> = def.rules.mapNotNull { r ->
        // 风格名忽略大小写匹配（内置语法与文档都用小写，如 "annotation"；
        // 曾经的严格相等会把这类规则静默丢弃，C 预处理指令因此不再着色）
        val style = TokenStyle.entries.firstOrNull { it.name.equals(r.style.trim(), ignoreCase = true) }
            ?: return@mapNotNull null
        runCatching { Regex(r.regex) }.getOrNull()?.let { it to style }
    }
    private val stringChars: CharArray = def.stringChars.mapNotNull { it.firstOrNull() }.toCharArray()
    private val lineComment: String? = def.lineComment?.takeIf { it.isNotBlank() }
    private val blockStart: String? = def.blockCommentStart?.takeIf { it.isNotBlank() }
    private val blockEnd: String? = def.blockCommentEnd?.takeIf { it.isNotBlank() }

    private fun norm(s: String): String = if (def.ignoreCase) s.lowercase() else s

    /** 一行的高亮结果：span 区间（着色端点不含 end）+ 跨行状态 */
    data class LineResult(val spans: List<Span>, val endInBlockComment: Boolean)

    data class Span(val start: Int, val end: Int, val style: TokenStyle)

    // ── 逐行 LRU 缓存（编辑器 / 差异视图共用） ──────────────────────────────
    private val cache = object : LinkedHashMap<String, LineResult>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LineResult>): Boolean =
            size > CACHE_MAX
    }

    /** 取一行的高亮（带缓存）；[inBlockComment] 为上一行结束时是否处于块注释内 */
    fun lineResult(line: String, inBlockComment: Boolean = false): LineResult {
        if (line.length <= CACHE_MAX_LINE) {
            val key = "$inBlockComment\u0000$line"
            cache[key]?.let { return it }
            val r = computeLine(line, inBlockComment)
            cache[key] = r
            return r
        }
        return computeLine(line, inBlockComment)
    }

    /** 一行 → 着色 AnnotatedString（供 Text 直接渲染） */
    fun highlightLine(line: String, inBlockComment: Boolean = false): AnnotatedString {
        val r = lineResult(line, inBlockComment)
        return buildAnnotatedString {
            append(line)
            r.spans.forEach { s ->
                addStyle(SpanStyle(color = colors.getValue(s.style)), s.start, s.end)
            }
        }
    }

    /**
     * 全文本着色（BasicTextField 的 VisualTransformation 用，参数为字段原始文本）。
     * 超过 [MAX_TRANSFORM_CHARS] 退回原文，避免超大文件逐键重算。
     */
    fun transform(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.length > MAX_TRANSFORM_CHARS) return TransformedText(text, OffsetMapping.Identity)
        val sb = AnnotatedString.Builder()
        var state = false
        var start = 0
        raw.forEachIndexed { idx, ch ->
            if (ch == '\n') {
                val line = raw.substring(start, idx)
                val r = lineResult(line, state)
                sb.append(line)
                r.spans.forEach { s -> sb.addStyle(SpanStyle(color = colors.getValue(s.style)), start + s.start, start + s.end) }
                sb.append('\n')
                state = r.endInBlockComment
                start = idx + 1
            }
        }
        if (start < raw.length) {
            val line = raw.substring(start)
            val r = lineResult(line, state)
            sb.append(line)
            r.spans.forEach { s -> sb.addStyle(SpanStyle(color = colors.getValue(s.style)), start + s.start, start + s.end) }
        }
        return TransformedText(sb.toAnnotatedString(), OffsetMapping.Identity)
    }

    // ── 核心算法 ────────────────────────────────────────────────────────────

    private fun computeLine(line: String, inBlock: Boolean): LineResult {
        val n = line.length
        val covered = BooleanArray(n)
        val spans = mutableListOf<Span>()
        var state = inBlock
        var i = 0

        fun mark(start: Int, end: Int, style: TokenStyle) {
            val s = start.coerceAtLeast(0)
            val e = end.coerceAtMost(n)
            for (k in s until e) covered[k] = true
            spans.add(Span(s, e, style))
        }

        // 第一遍：注释与字符串（保护区）
        while (i < n) {
            if (state) {
                val end = blockEnd?.let { line.indexOf(it, i) } ?: -1
                if (end >= 0 && blockEnd != null) {
                    mark(i, end + blockEnd.length, TokenStyle.COMMENT)
                    i = end + blockEnd.length
                    state = false
                } else {
                    mark(i, n, TokenStyle.COMMENT)
                    i = n
                }
                continue
            }
            val ch = line[i]
            if (lineComment != null && line.startsWith(lineComment, i)) {
                mark(i, n, TokenStyle.COMMENT)
                i = n
                continue
            }
            if (blockStart != null && line.startsWith(blockStart!!, i)) {
                val end = blockEnd?.let { line.indexOf(it, i + blockStart!!.length) } ?: -1
                if (end >= 0 && blockEnd != null) {
                    mark(i, end + blockEnd.length, TokenStyle.COMMENT)
                    i = end + blockEnd.length
                } else {
                    mark(i, n, TokenStyle.COMMENT)
                    i = n
                    state = true
                }
                continue
            }
            if (ch in stringChars) {
                var j = i + 1
                while (j < n) {
                    if (line[j] == '\\' && j + 1 < n) { j += 2; continue }
                    if (line[j] == ch) { j++; break }
                    j++
                }
                mark(i, j, TokenStyle.STRING)
                i = j
                continue
            }
            i++
        }

        // 第二遍：未保护区间的关键字 / 数字 / 注解 / 运算符
        i = 0
        while (i < n) {
            if (covered[i]) { i++; continue }
            val ch = line[i]
            when {
                ch.isLetter() || ch == '_' || ch == '$' -> {
                    var j = i + 1
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_' || line[j] == '$')) j++
                    if ((i..j - 1).all { !covered[it] }) {
                        val raw = line.substring(i, j)
                        val key = norm(raw)
                        val style = when {
                            key in keywords -> TokenStyle.KEYWORD
                            key in types -> TokenStyle.KEYWORD2
                            key in constants -> TokenStyle.CONSTANT
                            else -> null
                        }
                        style?.let { mark(i, j, it) }
                    }
                    i = j
                }
                ch.isDigit() -> {
                    val j = numberEnd(line, i)
                    if ((i..j - 1).all { !covered[it] }) mark(i, j, TokenStyle.NUMBER)
                    i = j
                }
                ch == '@' && i + 1 < n && (line[i + 1].isLetter() || line[i + 1] == '_') -> {
                    var j = i + 1
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_' || line[j] == '.')) j++
                    if ((i..j - 1).all { !covered[it] }) mark(i, j, TokenStyle.ANNOTATION)
                    i = j
                }
                ch in OPERATOR_CHARS -> {
                    var j = i
                    while (j < n && line[j] in OPERATOR_CHARS && !covered[j]) j++
                    mark(i, j, TokenStyle.OPERATOR)
                    i = j
                }
                else -> i++
            }
        }

        // 第三遍：自定义正则规则（只着色仍空白的区间）
        if (n <= MAX_HIGHLIGHT_LINE) {
            customRules.forEach { (regex, style) ->
                runCatching {
                    regex.findAll(line).forEach { m ->
                        val r = m.range
                        if (r.first >= 0 && (r.first..r.last).none { covered[it] }) {
                            mark(r.first, r.last + 1, style)
                        }
                    }
                }
            }
        }

        spans.sortBy { it.start }
        return LineResult(spans, state)
    }

    /** 数字字面量结束位置（含 0x 十六进制 / 小数 / 指数 / fFlLdD 后缀） */
    private fun numberEnd(line: String, start: Int): Int {
        val n = line.length
        var j = start
        if (line[j] == '0' && j + 1 < n && (line[j + 1] == 'x' || line[j + 1] == 'X')) {
            j += 2
            while (j < n && (line[j].isDigit() || line[j] in "abcdefABCDEF_" || line[j] == '\'')) j++
            return j
        }
        while (j < n && (line[j].isDigit() || line[j] == '_' || line[j] == '\'')) j++
        if (j < n && line[j] == '.' && j + 1 < n && line[j + 1].isDigit()) {
            j++
            while (j < n && (line[j].isDigit() || line[j] == '_' || line[j] == '\'')) j++
        }
        if (j < n && (line[j] == 'e' || line[j] == 'E')) {
            var k = j + 1
            if (k < n && (line[k] == '+' || line[k] == '-')) k++
            if (k < n && line[k].isDigit()) {
                while (k < n && line[k].isDigit()) k++
                j = k
            }
        }
        if (j < n && line[j] in "fFlLdD") j++
        return j
    }

    companion object {
        private val OPERATOR_CHARS = "+-*/%=<>!&|^~?:".toSet()
        private const val CACHE_MAX = 1024
        private const val CACHE_MAX_LINE = 600
        private const val MAX_HIGHLIGHT_LINE = 4000
        private const val MAX_TRANSFORM_CHARS = 120_000

        /** 编译一个语法（本对象不持上下文，注册表负责缓存实例） */
        fun compile(def: SyntaxDef, dark: Boolean): CompiledSyntax = CompiledSyntax(def, dark)
    }
}
