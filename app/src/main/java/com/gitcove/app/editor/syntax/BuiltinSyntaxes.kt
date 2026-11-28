package com.gitcove.app.editor.syntax

/**
 * 内置语法（参考 MT 管理器语法文件的内置风格思路）：
 * 关键字表 + 注释 + 字符串 + 少量正则规则；配色见 [TokenStyle]，
 * 导入文件可用 styles 字段覆写任意风格。
 */
object BuiltinSyntaxes {

    private fun def(
        name: String,
        extensions: List<String>,
        keywords: List<String> = emptyList(),
        types: List<String> = emptyList(),
        constants: List<String> = emptyList(),
        lineComment: String? = null,
        blockCommentStart: String? = null,
        blockCommentEnd: String? = null,
        stringChars: List<String> = listOf("\"", "'"),
        rules: List<SyntaxRule> = emptyList(),
        ignoreCase: Boolean = false,
        styles: Map<String, String> = emptyMap()
    ) = SyntaxDef(
        name = name, extensions = extensions, ignoreCase = ignoreCase,
        lineComment = lineComment,
        blockCommentStart = blockCommentStart, blockCommentEnd = blockCommentEnd,
        stringChars = stringChars,
        keywords = keywords, types = types, constants = constants,
        rules = rules, styles = styles
    )

    private fun rule(regex: String, style: String) = SyntaxRule(regex, style)

    val all: List<SyntaxDef> by lazy {
        listOf(
            def(
                name = "Kotlin", extensions = listOf("kt", "kts"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "as", "break", "by", "catch", "class", "continue", "do", "else", "false", "for", "fun",
                    "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this",
                    "throw", "true", "try", "typealias", "val", "var", "when", "while",
                    "abstract", "actual", "annotation", "companion", "const", "constructor", "crossinline",
                    "data", "enum", "expect", "external", "final", "finally", "get", "import", "init",
                    "infix", "inline", "inner", "internal", "lateinit", "noinline", "open", "operator",
                    "out", "override", "private", "protected", "public", "reified", "sealed", "set",
                    "suspend", "tailrec", "vararg", "where"
                ),
                types = listOf(
                    "Int", "Long", "Short", "Byte", "Float", "Double", "Boolean", "Char", "String",
                    "Any", "Unit", "Nothing", "List", "MutableList", "Map", "MutableMap", "Set",
                    "MutableSet", "Array", "Pair", "Triple", "Sequence", "Iterable", "Number", "Comparable"
                ),
                rules = listOf(rule("@[A-Za-z_][A-Za-z0-9_]*", "annotation"))
            ),
            def(
                name = "Java", extensions = listOf("java"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "abstract", "assert", "break", "case", "catch", "class", "const", "continue",
                    "default", "do", "else", "enum", "extends", "final", "finally", "for", "goto", "if",
                    "implements", "import", "instanceof", "interface", "native", "new", "package",
                    "private", "protected", "public", "return", "static", "strictfp", "super", "switch",
                    "synchronized", "this", "throw", "throws", "transient", "try", "volatile", "while",
                    "var", "record", "sealed", "yield", "permits", "true", "false", "null"
                ),
                types = listOf(
                    "boolean", "byte", "char", "double", "float", "int", "long", "short", "void",
                    "Boolean", "Byte", "Character", "Class", "Double", "Float", "Integer", "Long",
                    "Object", "Short", "String", "Void", "List", "Map", "Set"
                ),
                rules = listOf(rule("@[A-Za-z_][A-Za-z0-9_]*", "annotation"))
            ),
            def(
                name = "C", extensions = listOf("c", "h"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "auto", "break", "case", "const", "continue", "default", "do", "else", "enum",
                    "extern", "for", "goto", "if", "inline", "register", "restrict", "return", "sizeof",
                    "static", "struct", "switch", "typedef", "union", "volatile", "while"
                ),
                types = listOf("char", "double", "float", "int", "long", "short", "signed", "unsigned", "void", "bool"),
                constants = listOf("NULL", "true", "false"),
                rules = listOf(rule("#[ \t]*[a-zA-Z_]+", "annotation"))
            ),
            def(
                name = "C++", extensions = listOf("cpp", "cc", "cxx", "hpp", "hh"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "alignas", "alignof", "and", "auto", "break", "case", "catch", "class", "const",
                    "const_cast", "constexpr", "constinit", "continue", "decltype", "default", "delete",
                    "do", "dynamic_cast", "else", "enum", "explicit", "export", "extern", "false", "for",
                    "friend", "goto", "if", "inline", "mutable", "namespace", "new", "noexcept", "not",
                    "nullptr", "operator", "or", "override", "private", "protected", "public", "reinterpret_cast",
                    "return", "sizeof", "static", "static_assert", "static_cast", "struct", "switch",
                    "template", "this", "throw", "true", "try", "typedef", "typeid", "typename", "union",
                    "using", "virtual", "volatile", "while"
                ),
                types = listOf(
                    "bool", "char", "char8_t", "char16_t", "char32_t", "double", "float", "int", "long",
                    "short", "signed", "unsigned", "void", "wchar_t", "size_t", "string", "vector", "map",
                    "set", "cout", "cin", "endl"
                )
            ),
            def(
                name = "C#", extensions = listOf("cs"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "abstract", "as", "async", "await", "base", "break", "case", "catch", "checked",
                    "class", "const", "continue", "default", "delegate", "do", "else", "enum", "event",
                    "explicit", "extern", "false", "finally", "fixed", "for", "foreach", "get", "goto",
                    "if", "implicit", "in", "interface", "internal", "is", "lock", "namespace", "new",
                    "null", "operator", "out", "override", "params", "private", "protected", "public",
                    "readonly", "ref", "return", "sealed", "set", "sizeof", "stackalloc", "static",
                    "struct", "switch", "this", "throw", "true", "try", "typeof", "unchecked", "unsafe",
                    "using", "value", "virtual", "volatile", "while", "record"
                ),
                types = listOf(
                    "bool", "byte", "char", "decimal", "double", "dynamic", "float", "int", "long",
                    "object", "sbyte", "short", "string", "uint", "ulong", "ushort", "var", "void",
                    "List", "Dictionary", "Task", "String", "Int32", "Int64"
                ),
                rules = listOf(rule("\\[[A-Za-z_][A-Za-z0-9_]*(\\([^)]*\\))?]", "annotation"))
            ),
            def(
                name = "JavaScript", extensions = listOf("js", "jsx", "mjs", "cjs"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "async", "await", "break", "case", "catch", "class", "const", "continue", "debugger",
                    "default", "delete", "do", "else", "export", "extends", "finally", "for", "function",
                    "get", "if", "import", "in", "instanceof", "let", "new", "of", "return", "set",
                    "static", "super", "switch", "this", "throw", "try", "typeof", "var", "void", "while",
                    "with", "yield", "true", "false", "null", "undefined"
                ),
                types = listOf(
                    "String", "Number", "Boolean", "Object", "Array", "Promise", "Map", "Set", "Symbol",
                    "BigInt", "Error", "JSON", "Math", "console", "window", "document"
                ),
                rules = listOf(rule("`[^`]*`", "string"))
            ),
            def(
                name = "TypeScript", extensions = listOf("ts", "tsx"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "abstract", "as", "async", "await", "break", "case", "catch", "class", "const",
                    "continue", "declare", "default", "delete", "do", "else", "enum", "export", "extends",
                    "finally", "for", "from", "function", "get", "if", "implements", "import", "in",
                    "infer", "instanceof", "interface", "is", "keyof", "let", "namespace", "new", "of",
                    "private", "protected", "public", "readonly", "return", "satisfies", "set", "static",
                    "super", "switch", "this", "throw", "try", "type", "typeof", "var", "void", "while",
                    "yield", "true", "false", "null", "undefined"
                ),
                types = listOf("any", "unknown", "never", "string", "number", "boolean", "object", "symbol", "bigint", "Promise", "Record", "Partial")
            ),
            def(
                name = "Python", extensions = listOf("py", "pyw"),
                lineComment = "#",
                keywords = listOf(
                    "and", "as", "assert", "async", "await", "break", "class", "continue", "def", "del",
                    "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in",
                    "is", "lambda", "nonlocal", "not", "or", "pass", "raise", "return", "try", "while",
                    "with", "yield", "self", "cls", "match", "case"
                ),
                types = listOf("int", "str", "float", "bool", "list", "dict", "set", "tuple", "bytes", "object", "type", "range"),
                constants = listOf("True", "False", "None"),
                stringChars = listOf("\"", "'")
            ),
            def(
                name = "Go", extensions = listOf("go"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "break", "case", "chan", "const", "continue", "default", "defer", "else",
                    "fallthrough", "for", "func", "go", "goto", "if", "import", "interface", "map",
                    "package", "range", "return", "select", "struct", "switch", "type", "var",
                    "nil", "true", "false", "iota"
                ),
                types = listOf(
                    "int", "int8", "int16", "int32", "int64", "uint", "uint8", "uint16", "uint32",
                    "uint64", "uintptr", "float32", "float64", "complex64", "complex128", "byte", "rune",
                    "string", "bool", "error", "any", "append", "len", "cap", "make", "new", "panic", "recover"
                )
            ),
            def(
                name = "Rust", extensions = listOf("rs"),
                lineComment = "//", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum",
                    "extern", "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod",
                    "move", "mut", "pub", "ref", "return", "self", "static", "struct", "super", "trait",
                    "true", "type", "unsafe", "use", "where", "while"
                ),
                types = listOf(
                    "i8", "i16", "i32", "i64", "i128", "isize", "u8", "u16", "u32", "u64", "u128",
                    "usize", "f32", "f64", "bool", "char", "str", "String", "Vec", "Option", "Result",
                    "Box", "Rc", "Arc", "Self"
                ),
                rules = listOf(rule("#!?\\[[a-z_\\(\\)]*\\]", "annotation"))
            ),
            def(
                name = "Shell", extensions = listOf("sh", "bash", "zsh"),
                lineComment = "#",
                keywords = listOf(
                    "if", "then", "else", "elif", "fi", "for", "while", "until", "do", "done", "case",
                    "esac", "in", "function", "select", "break", "continue", "return", "exit", "export",
                    "local", "readonly", "shift", "eval", "exec", "source", "set", "unset", "trap",
                    "true", "false", "echo", "cd", "read", "printf"
                ),
                rules = listOf(rule("\\$\\{?[A-Za-z_][A-Za-z0-9_]*\\}?", "constant"))
            ),
            def(
                name = "XML", extensions = listOf("xml", "svg", "plist", "xhtml"),
                blockCommentStart = "<!--", blockCommentEnd = "-->",
                stringChars = listOf("\"", "'"),
                rules = listOf(
                    rule("</?[A-Za-z_][\\w:.-]*", "keyword"),
                    rule("[A-Za-z_][\\w:.-]*(?=\\s*=)", "annotation"),
                    rule("/?>", "operator"),
                    rule("<\\?xml|\\?>", "keyword2")
                )
            ),
            def(
                name = "HTML", extensions = listOf("html", "htm"),
                blockCommentStart = "<!--", blockCommentEnd = "-->",
                stringChars = listOf("\"", "'"),
                rules = listOf(
                    rule("</?[A-Za-z_][\\w-]*", "keyword"),
                    rule("[A-Za-z_-]+(?=\\s*=)", "annotation"),
                    rule("/?>", "operator")
                )
            ),
            def(
                name = "CSS", extensions = listOf("css", "scss", "less"),
                blockCommentStart = "/*", blockCommentEnd = "*/",
                stringChars = listOf("\"", "'"),
                rules = listOf(
                    rule("@media|@import|@keyframes|@supports|@font-face|@charset", "annotation"),
                    rule("\\.[-\\w]+|#[-\\w]+(?![0-9a-fA-F]{3}\\b)", "keyword2"),
                    rule("[-\\w]+(?=\\s*:)", "keyword"),
                    rule("#[0-9a-fA-F]{3,8}\\b", "number")
                )
            ),
            def(
                name = "JSON", extensions = listOf("json"),
                stringChars = listOf("\""),
                constants = listOf("true", "false", "null"),
                rules = listOf(rule("\"[^\"\\\\]*(\\\\.[^\"\\\\]*)*\"(?=\\s*:)", "annotation"))
            ),
            def(
                name = "YAML", extensions = listOf("yml", "yaml"),
                lineComment = "#",
                stringChars = listOf("\"", "'"),
                rules = listOf(
                    rule("^[ \t]*[-\\w.$\"']+(?=:)", "keyword"),
                    rule("^[ \t]*-(?=\\s)", "operator"),
                    rule("&[\\w-]+|\\*[\\w-]+", "annotation")
                )
            ),
            def(
                name = "SQL", extensions = listOf("sql"),
                ignoreCase = true,
                lineComment = "--", blockCommentStart = "/*", blockCommentEnd = "*/",
                keywords = listOf(
                    "select", "from", "where", "insert", "into", "values", "update", "set", "delete",
                    "create", "table", "drop", "alter", "add", "index", "view", "join", "left", "right",
                    "inner", "outer", "full", "on", "group", "by", "order", "having", "limit", "offset",
                    "as", "and", "or", "not", "is", "like", "in", "between", "union", "all", "distinct",
                    "case", "when", "then", "else", "end", "primary", "key", "foreign", "references",
                    "default", "unique", "check", "constraint", "exists", "begin", "commit", "rollback",
                    "transaction", "if", "while", "declare", "cursor", "open", "close", "fetch",
                    "trigger", "procedure", "function", "returns", "return", "grant", "revoke", "asc", "desc"
                ),
                types = listOf(
                    "int", "integer", "smallint", "bigint", "decimal", "numeric", "float", "real",
                    "double", "char", "varchar", "text", "date", "time", "timestamp", "boolean", "blob",
                    "serial", "uuid", "json"
                ),
                constants = listOf("null", "true", "false")
            ),
            def(
                name = "Markdown", extensions = listOf("md", "markdown"),
                stringChars = emptyList(),
                rules = listOf(
                    rule("^#{1,6}[ \t].*$", "keyword"),
                    rule("^```.*$", "operator"),
                    rule("\\*\\*[^*\n]+\\*\\*|__[^_\n]+__", "keyword2"),
                    rule("(`[^`\n]+`)", "constant"),
                    rule("^>[ \t]?.*$", "comment"),
                    rule("^[ \t]*[-*+][ \t]|^[ \t]*\\d+\\.[ \t]", "operator"),
                    rule("\\[[^\\]\n]*\\]\\([^)\n]*\\)", "annotation")
                )
            )
        )
    }

    /** 按扩展名找内置语法 */
    fun forExtension(ext: String): SyntaxDef? {
        if (ext.isBlank()) return null
        val e = ext.lowercase()
        return all.firstOrNull { e in it.extensions.map { x -> x.lowercase() } }
    }
}
