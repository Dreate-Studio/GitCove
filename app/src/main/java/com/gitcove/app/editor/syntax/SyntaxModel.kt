package com.gitcove.app.editor.syntax

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 语法高亮定义模型（JSON 文件格式，可从设置页导入）。
 *
 * 设计参照 MT 管理器的语法文件思路——「规则 + 风格」驱动着色——但收敛为
 * 数据驱动的 JSON 子集，便于校验、序列化与跨版本兼容：
 * - 内置区块：关键字表 / 类型表 / 常量表、行注释、块注释、字符串界定符；
 * - 扩展区块：[rules] 正则规则（命中即着 [SyntaxRule.style] 色）；
 * - 配色：[styles] 可覆写任意风格（"#RRGGBB" 日夜同色，"#日色/#夜色" 分开）。
 *
 * 为后续**代码自动补全**预留：[keywords]/[types]/[constants] 是补全词表的
 * 第一数据源（见 [KeywordCompletionEngine]），导入文件同样生效。
 */
@Serializable
data class SyntaxDef(
    /** 语法名（如 Kotlin），导入去重以它为准 */
    val name: String,
    /** 触发扩展名（不含点，如 ["kt", "kts"]） */
    val extensions: List<String> = emptyList(),
    /** 关键字匹配是否忽略大小写 */
    val ignoreCase: Boolean = false,
    /** 行注释前缀（如 // 或 #） */
    val lineComment: String? = null,
    /** 块注释开始（如 /'） */
    val blockCommentStart: String? = null,
    /** 块注释结束（如 '/） */
    val blockCommentEnd: String? = null,
    /** 字符串界定符（如 ["\"", "'"]） */
    val stringChars: List<String> = listOf("\"", "'"),
    /** 关键字（if / while / return …），也是补全词表 */
    val keywords: List<String> = emptyList(),
    /** 类型名（Int / String …），第二关键字，也是补全词表 */
    val types: List<String> = emptyList(),
    /** 常量字面量（true / false / null …），也是补全词表 */
    val constants: List<String> = emptyList(),
    /** 扩展正则规则：命中区间着 style 色（未被注释/字符串占据的区间） */
    val rules: List<SyntaxRule> = emptyList(),
    /** 风格覆写：style 名 → "#RRGGBB"（日夜同色）或 "#日色/#夜色" */
    val styles: Map<String, String> = emptyMap()
) {
    /** 校验是否可用的语法文件（name 非空即可用，其余字段都有默认值） */
    val isValid: Boolean get() = name.isNotBlank()
}

/** 扩展正则规则：命中区间着 [style] 色 */
@Serializable
data class SyntaxRule(
    /** 正则表达式（java.util.regex 语法） */
    val regex: String,
    /** 风格名：keyword / keyword2 / string / number / comment / constant / operator / annotation */
    val style: String
)

/** 语法 JSON 解析器（导入文件与内置演示共用） */
object SyntaxParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** 解析语法文件文本；无效返回 null */
    fun parse(text: String): SyntaxDef? = runCatching {
        val def = json.decodeFromString<SyntaxDef>(text)
        if (def.isValid) def else null
    }.getOrNull()

    /** 导出为 JSON（后续可在设置页做「导出模板」） */
    fun encode(def: SyntaxDef): String = json.encodeToString(SyntaxDef.serializer(), def)
}
