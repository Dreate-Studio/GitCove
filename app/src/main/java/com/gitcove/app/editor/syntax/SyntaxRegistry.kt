package com.gitcove.app.editor.syntax

import android.content.Context
import java.io.File

/**
 * 语法注册表：内置语法 + 用户导入语法（filesDir/syntax 目录下的 .json 文件）的统一入口。
 *
 * - [find] 按扩展名选语法（内置优先级低于导入，用户可覆盖同名扩展）；
 * - [compileFor] 带编译实例 LRU 缓存（同一语法明暗两份），
 *   编辑器 / 差异 / 冲突视图共用，避免每次重组重复编译；
 * - 导入 / 删除后调 [refresh] 生效。
 */
object SyntaxRegistry {

    private const val DIR = "syntax"
    private const val IMPORT_CACHE_MAX = 64

    private var imported: List<SyntaxDef> = emptyList()
    private var importedLoaded = false
    private var dir: File? = null

    private val compiledCache = object : LinkedHashMap<Pair<String, Boolean>, CompiledSyntax>(
        16, 0.75f, true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<String, Boolean>, CompiledSyntax>): Boolean =
            size > IMPORT_CACHE_MAX
    }

    private fun syntaxDir(context: Context): File =
        dir ?: File(context.filesDir, DIR).apply { mkdirs() }.also { dir = it }

    /** 用户导入目录（设置页展示来源用） */
    fun importDir(context: Context): File = syntaxDir(context)

    /** 从磁盘重新加载导入语法（导入 / 删除后调用；首次访问自动加载） */
    fun refresh(context: Context) {
        imported = syntaxDir(context).listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.mapNotNull { f -> runCatching { SyntaxParser.parse(f.readText()) }.getOrNull() }
            .orEmpty()
        importedLoaded = true
    }

    private fun ensureLoaded(context: Context) {
        if (!importedLoaded) refresh(context)
    }

    /** 全部可用语法：导入在前（可覆盖内置的扩展名匹配），内置在后 */
    fun all(context: Context): List<SyntaxDef> {
        ensureLoaded(context)
        return imported + BuiltinSyntaxes.all
    }

    /** 是否用户导入的语法 */
    fun isImported(context: Context, def: SyntaxDef): Boolean {
        ensureLoaded(context)
        return imported.any { it.name == def.name }
    }

    /** 按扩展名查找语法（导入优先）；找不到返回 null → 不高亮 */
    fun find(context: Context, fileName: String): SyntaxDef? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isBlank()) return null
        ensureLoaded(context)
        return imported.firstOrNull { ext in it.extensions.map { x -> x.lowercase() } }
            ?: BuiltinSyntaxes.forExtension(ext)
    }

    /** 查找 + 编译（带缓存） */
    fun compileFor(context: Context, fileName: String, dark: Boolean): CompiledSyntax? {
        val def = find(context, fileName) ?: return null
        return compile(def, dark)
    }

    /** 编译一个语法（实例缓存：编辑器 / 差异 / 冲突共享） */
    fun compile(def: SyntaxDef, dark: Boolean): CompiledSyntax =
        synchronized(compiledCache) {
            compiledCache.getOrPut(def.name to dark) { CompiledSyntax.compile(def, dark) }
        }

    /**
     * 导入语法文件：校验 JSON 后落盘 filesDir/syntax/<name>.json。
     * 同名语法覆盖旧导入（更新），失败返回 null。
     */
    fun import(context: Context, text: String): SyntaxDef? {
        val def = SyntaxParser.parse(text) ?: return null
        return runCatching {
            val safe = def.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { return null }
            syntaxDir(context).let { d ->
                File(d, "$safe.json").writeText(SyntaxParser.encode(def))
            }
            refresh(context)
            def
        }.getOrNull()
    }

    /** 删除导入的语法；内置语法不可删（返回 false） */
    fun delete(context: Context, name: String): Boolean {
        val f = File(syntaxDir(context), "$name.json")
        val ok = runCatching { f.exists() && f.delete() }.getOrDefault(false)
        if (ok) refresh(context)
        return ok
    }
}
