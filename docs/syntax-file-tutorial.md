# 语法文件教程

GitCove 的语法高亮由「规则 + 风格」驱动：一份 JSON 语法文件描述一门语言的关键字、注释、字符串与自定义着色规则，编辑器、差异视图与冲突管理器三处共用。内置了 18 种常用语言；当内置语言不满足需求（比如私有 DSL、新语言、或想改配色）时，按本教程写一份 JSON 文件，在「设置 → 语法高亮」中导入即可生效。

## 1. 基本结构

一个最小可用的语法文件只需要 `name` 字段，其余都有默认值：

```json
{
  "name": "MyLang"
}
```

完整结构如下（所有字段均为可选，除 `name` 外）：

```json
{
  "name": "Kotlin",
  "extensions": ["kt", "kts"],
  "ignoreCase": false,
  "lineComment": "//",
  "blockCommentStart": "/*",
  "blockCommentEnd": "*/",
  "stringChars": ["\"", "'"],
  "keywords": ["if", "else", "while", "return"],
  "types": ["Int", "String", "Boolean"],
  "constants": ["true", "false", "null"],
  "rules": [
    { "regex": "@[A-Za-z_][A-Za-z0-9_]*", "style": "annotation" }
  ],
  "styles": {
    "keyword": "#0033B3/#CC7832",
    "string": "#067D17"
  }
}
```

## 2. 字段说明

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `name` | 字符串 | 必填 | 语法名。导入去重与同名覆盖以此为准，文件保存为 `filesDir/syntax/<name>.json` |
| `extensions` | 字符串数组 | `[]` | 触发扩展名，不含点，如 `["kt", "kts"]`。匹配时忽略扩展名大小写 |
| `ignoreCase` | 布尔 | `false` | 关键字 / 类型 / 常量匹配是否忽略大小写（适合 SQL、HTML 这类语言） |
| `lineComment` | 字符串 | `null` | 行注释前缀，如 `//` 或 `#`。命中后到行尾整体按注释色着色 |
| `blockCommentStart` | 字符串 | `null` | 块注释开始，如 `/*` |
| `blockCommentEnd` | 字符串 | `null` | 块注释结束，如 `*/`。块注释可以跨行，编辑器会携带跨行状态 |
| `stringChars` | 字符串数组 | `["\"", "'"]` | 字符串界定符，每个取首字符生效（如 `"` 和 `'`），支持转义 `\"` |
| `keywords` | 字符串数组 | `[]` | 关键字（着 `KEYWORD` 色），同时是自动补全的词表 |
| `types` | 字符串数组 | `[]` | 类型名（着 `KEYWORD2` 色，即第二关键字），同样是补全词表 |
| `constants` | 字符串数组 | `[]` | 常量字面量（着 `CONSTANT` 色），同样是补全词表 |
| `rules` | 对象数组 | `[]` | 扩展正则规则，见第 4 节 |
| `styles` | 字符串映射 | `{}` | 风格覆写，见第 3 节 |

几点说明：

- JSON 解析宽容未知字段（`ignoreUnknownKeys`），为跨版本兼容预留了演进空间；多余字段不会导致导入失败。
- `name` 为空或全空白时文件无效，导入会被拒绝。
- 词表匹配基于「单词」边界：由字母、数字、下划线、`$` 组成的连续片段才会与 `keywords` / `types` / `constants` 查表，因此关键字 `in` 不会误命中单词 `print` 里的片段。

## 3. 风格与配色

### 3.1 内置风格

着色最终落到 9 个命名风格上，每个风格在日间 / 夜间主题下各有一套默认色（参考 IntelliJ 日间与 Darcula 夜间配色）：

| 风格名 | 用途 | 日间默认 | 夜间默认 |
| --- | --- | --- | --- |
| `keyword` | 关键字 | `#0033B3` | `#CC7832` |
| `keyword2` | 类型名（第二关键字） | `#871094` | `#9876AA` |
| `string` | 字符串 | `#067D17` | `#6A8759` |
| `number` | 数字字面量 | `#1750EB` | `#6897BB` |
| `comment` | 注释 | `#8C8C8C` | `#808080` |
| `constant` | 常量字面量 | `#007C7C` | `#6897BB` |
| `operator` | 运算符（加、减、赋值、比较、逻辑等符号） | `#101010` | `#A9B7C6` |
| `annotation` | 注解 / 预处理指令 | `#9E8809` | `#BBB529` |
| `default` | 兜底正文色 | `#000000` | `#A9B7C6` |

> 表中的竖线 `|` 是 operator 字符集合的一部分；风格名书写大小写均可，导入时按忽略大小写匹配（如 `KEYWORD`、`keyword`、`Keyword` 等价）。

### 3.2 用 `styles` 覆写配色

`styles` 映射的键是风格名，值支持两种形式：

- `"#RRGGBB"`：日夜间同色；
- `"#日色/#夜色"`：斜杠分隔的两种颜色，按主题取用。

未覆写的风格沿用内置默认色，因此通常只需要覆写少数几项。

## 4. 正则规则 `rules`

`rules` 用于关键字表覆盖不了的语法元素，比如注解、预处理指令、函数调用、特定前缀的标识符：

```json
"rules": [
  { "regex": "@[A-Za-z_][A-Za-z0-9_]*", "style": "annotation" },
  { "regex": "#[ \t]*[a-zA-Z_]+", "style": "annotation" },
  { "regex": "\\bfunc\\b", "style": "keyword" }
]
```

- `regex` 使用 `java.util.regex` 语法；正则非法时该条规则被跳过，不影响其余规则与导入。
- `style` 取第 3.1 节中的风格名（忽略大小写）。
- 规则只在**未被更高优先级着色的区间**上生效，着色优先级从高到低为：

  1. 注释与字符串保护区（`lineComment` / `blockComment*` / `stringChars`）；
  2. 关键字 / 类型 / 常量词表；
  3. 数字、`@` 开头的注解、运算符（引擎自动识别）；
  4. 自定义正则规则（只补空隙，不与以上区间重叠）。

  例如把 `if` 写进某条正则规则不会生效——它已被词表着色；而 `@Annotation` 即使不写规则也会被自动识别为注解。
- 超长行（超过 4000 字符）会跳过正则规则以保证流畅，其余着色（注释 / 字符串 / 词表）仍然生效；超过 120000 字符的文本不做任何高亮。

## 5. 导入与管理

入口在「设置 → 语法高亮」：

1. 点「导入语法文件」，从系统文件选择器选择 `.json` 文件（也接受被系统标为二进制或纯文本的 JSON）。
2. 导入前会做完整校验：JSON 合法且 `name` 非空才落盘，失败会提示而不是静默生效。
3. 导入后立即生效。按扩展名匹配时**导入的语法优先于内置**——同名扩展名即覆盖，例如导入一份 `extensions` 含 `py` 的文件即可替换内置 Python 高亮。
4. 同名语法再次导入即更新；列表里可删除已导入的语法（内置语法不可删）。
5. 已经打开的编辑页不会热刷新，重新进入该文件即应用新配色。

导入的文件保存在应用私有目录 `filesDir/syntax/` 下，随「设置 → 备份与恢复」一并备份。

## 6. 完整示例：SQL 语法文件

下面是一份可直接导入的 SQL 语法文件，演示 `ignoreCase`、预处理规则与配色覆写的组合用法：

```json
{
  "name": "MySQL",
  "extensions": ["sql"],
  "ignoreCase": true,
  "lineComment": "--",
  "blockCommentStart": "/*",
  "blockCommentEnd": "*/",
  "stringChars": ["'"],
  "keywords": [
    "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES",
    "UPDATE", "SET", "DELETE", "JOIN", "LEFT", "RIGHT", "INNER",
    "OUTER", "ON", "GROUP", "BY", "ORDER", "HAVING", "LIMIT",
    "CREATE", "TABLE", "DROP", "ALTER", "INDEX", "VIEW", "AS"
  ],
  "types": [
    "INT", "BIGINT", "VARCHAR", "CHAR", "TEXT", "DATE", "DATETIME",
    "TIMESTAMP", "DECIMAL", "FLOAT", "DOUBLE", "BOOLEAN", "BLOB"
  ],
  "constants": ["NULL", "TRUE", "FALSE", "DEFAULT"],
  "rules": [
    { "regex": "'[^']*'", "style": "string" },
    { "regex": "\\b\\d+(\\.\\d+)?\\b", "style": "number" }
  ],
  "styles": {
    "keyword": "#0033B3/#CC7832",
    "keyword2": "#871094/#9876AA",
    "comment": "#8C8C8C/#808080"
  }
}
```

说明：`ignoreCase: true` 后关键字按不区分大小写匹配，写 `select` 与 `SELECT` 同色；示例中的字符串与数字规则实际上与引擎的自动识别重叠，仅作演示——真正需要 `rules` 的是引擎识别不了的元素，如方言特有的 `@变量`、`#宏` 或特定命名约定。

## 7. 常见问题

**导入后没有生效？** 检查三点：文件是否为合法 JSON（可用任意 JSON 校验器确认）；`name` 是否非空；编辑页是否重新进入过（打开中的编辑页不热刷新）。

**某条规则没有着色？** 风格名拼错时该规则会被静默跳过——风格名必须是第 3.1 节的九个之一（忽略大小写）；正则非法同样会跳过。规则命中的区间若已被注释 / 字符串 / 词表占据，也不会重复着色，这是设计行为。

**可以隐藏某种着色吗？** 可以：把对应风格覆写成正文色即可，例如夜间不想要注解高亮，就写 `"annotation": "#A9B7C6"`（夜间色）。

**想新增一门语言但不想覆盖内置？** `extensions` 避开内置占用的扩展名即可；内置清单见[文档首页](README.md#语法高亮速览)。
