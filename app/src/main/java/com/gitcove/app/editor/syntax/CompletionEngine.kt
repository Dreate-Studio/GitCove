package com.gitcove.app.editor.syntax

/**
 * 代码自动补全（为后续版本预留的接口层）。
 *
 * 现在已接通数据源：[KeywordCompletionEngine] 基于语法的关键字 / 类型 / 常量
 * 表返回候选（内置语法与导入语法都生效）；编辑器 [com.gitcove.app.ui.file.CodeEditorPane]
 * 已保留 completionEngine 参数位。后续版本在此基础上接弹窗 UI 与语义级候选
 * （局部变量 / 函数签名 / 文件路径），接口不变。
 */
enum class CompletionKind { KEYWORD, TYPE, CONSTANT }

/** 一条补全候选 */
data class CompletionItem(
    val label: String,
    val kind: CompletionKind,
    /** 实际插入文本（默认与 label 相同，后续可扩展为带括号片段） */
    val insertText: String = label
)

/** 补全上下文：全文 + 光标位置 + 当前文件语法 */
data class CompletionContext(
    val text: String,
    val cursor: Int,
    val syntax: SyntaxDef?
)

/** 补全引擎接口：候选按匹配度排序（精确 → 前缀 → 包含），调用方决定展示数量 */
interface CompletionEngine {
    fun completions(context: CompletionContext): List<CompletionItem>
}

/** 关键字补全引擎：取光标前的标识符前缀，从语法词表检索候选 */
class KeywordCompletionEngine : CompletionEngine {

    override fun completions(context: CompletionContext): List<CompletionItem> {
        val def = context.syntax ?: return emptyList()
        val prefix = prefixAt(context.text, context.cursor)
        if (prefix.length < PREFIX_MIN) return emptyList()

        val ci = def.ignoreCase
        val lower = prefix.lowercase()
        fun match(word: String): Int = when {
            word == prefix || (ci && word.lowercase() == lower) -> 3
            word.startsWith(prefix) || (ci && word.lowercase().startsWith(lower)) -> 2
            word.contains(prefix, ignoreCase = ci) -> 1
            else -> 0
        }

        data class Cand(val item: CompletionItem, val rank: Int)

        val candidates = buildList {
            def.keywords.forEach { add(Cand(CompletionItem(it, CompletionKind.KEYWORD), match(it))) }
            def.types.forEach { add(Cand(CompletionItem(it, CompletionKind.TYPE), match(it))) }
            def.constants.forEach { add(Cand(CompletionItem(it, CompletionKind.CONSTANT), match(it))) }
        }.filter { it.rank > 0 }
            .sortedWith(compareByDescending<Cand> { it.rank }.thenBy { it.item.label })
            .distinctBy { it.item.label }
            .take(MAX_ITEMS)
            .map { it.item }
        return candidates
    }

    /** 光标前的标识符前缀（字母 / 数字 / 下划线 / $） */
    private fun prefixAt(text: String, cursor: Int): String {
        if (cursor <= 0 || cursor > text.length) return ""
        var start = cursor
        while (start > 0) {
            val ch = text[start - 1]
            if (ch.isLetterOrDigit() || ch == '_' || ch == '$') start-- else break
        }
        return text.substring(start, cursor)
    }

    companion object {
        private const val PREFIX_MIN = 2
        private const val MAX_ITEMS = 20
    }
}
