# GitCove 文档

码湾 GitCove 是一款运行在 Android 上的本地 Git 客户端：仓库克隆 / 新建 / 导入、文件浏览与编辑、暂存与提交、分支与历史、冲突解决，以及基于语法文件的代码高亮。本目录收录面向用户与贡献者的说明文档。

## 文档列表

| 文档 | 内容 |
| --- | --- |
| [语法文件教程](syntax-file-tutorial.md) | 语法高亮 JSON 文件的完整格式说明：字段、配色、正则规则、导入步骤与常见问题，附可直接使用的完整示例 |
| [编辑器使用指南](editor-guide.md) | 文本编辑器的功能与行为说明：行号与行数状态栏、语法高亮、长行处理、保存与未保存拦截、冲突文件编辑、差异视图配色约定 |

## 语法高亮速览

编辑器、差异、冲突管理器共用同一套语法引擎。内置 18 种语言（Kotlin、Java、C/C++、C#、JavaScript、TypeScript、Python、Go、Rust、Shell、XML、HTML、CSS、JSON、YAML、SQL、Markdown），按文件扩展名自动匹配；也可以在「设置 → 语法高亮」导入自定义 JSON 语法文件，覆盖或扩展内置规则。格式的权威说明见[语法文件教程](syntax-file-tutorial.md)。

## 目录结构

应用主要模块与文档的对应关系，供贡献者快速定位：

| 模块（`app/src/main/java/com/gitcove/app/`） | 职责 | 相关文档 |
| --- | --- | --- |
| `editor/syntax/` | 语法定义模型、解析、注册表、编译与配色 | 语法文件教程 |
| `ui/file/`、`ui/editor/` | 代码编辑器面板与独立编辑页 | 编辑器使用指南 |
| `ui/clone/` | 克隆 / 新建 / 导入仓库，GitHub 仓库选择 | — |
| `ui/repo/`、`ui/resolve/` | 仓库主界面、差异与冲突管理器 | 编辑器使用指南 |
| `i18n/Strings.kt` | 全部界面文案（中文为基类，英文为覆盖类） | — |
