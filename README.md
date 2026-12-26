# SwingLocale · Burp Suite 简体中文汉化

[![Release v1.0.1](https://img.shields.io/badge/release-v1.0.1-2563eb)](https://github.com/dicclong/burp-suite-zh-cn/releases/tag/v1.0.1)
[![Burp Suite Professional 2026.12.4](https://img.shields.io/badge/Burp%20Suite%20Pro-2026.12.4-f0642b)](docs/COMPATIBILITY.md)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-087e8b)](#快速开始)
[![License MIT](https://img.shields.io/badge/license-MIT-238636)](LICENSE)

SwingLocale 在菜单项、按钮和标签等 Swing 文本组件中显示中文译文，同时保留英文原文，方便对照官方文档。它通过 Java Agent 在运行时加载外部词典，无需修改 Burp Suite 的原始 JAR。自 v1.0.1 起，选项卡（Tab）标题保留英文，不再汉化，详见[常见问题](#常见问题)。

## 汉化效果

![Burp Suite 的发现页，顶部菜单、左侧导航和操作按钮同时显示中文和英文](docs/swinglocale-discover.jpg)

*Burp Suite Professional 2026.12.4 · 发现（Discover）页。左侧导航保留英文名称，方便对照官方文档。页面中的英文介绍保留原文。*

| 英文原文 | 界面显示 |
| --- | --- |
| Help | 帮助（Help） |
| Cancel | 取消（Cancel） |
| New scan | 新建扫描（New scan） |

> 本项目仅提供界面汉化，不包含 Burp Suite 主程序、JDK 或激活组件。请自备从 PortSwigger 官方获取的合法授权版本。其他版本的汉化覆盖范围可能不同。

## 快速开始

1. 从 [发行页](https://github.com/dicclong/burp-suite-zh-cn/releases/tag/v1.0.1) 下载 **SwingLocale-v1.0.1.zip** 并解压。也可以单独下载 `SwingLocale.jar` 和 `cn.txt`，放在同一目录。
2. 在这两个文件所在的目录打开终端。Agent 需要 Java 17 或更高版本，同时请满足所用 Burp Suite 版本的 Java 要求。
3. 将下方示例中的路径替换为本机 Burp Suite JAR 的实际路径，再运行命令。如果已有启动命令，请保留原有参数，将 `-javaagent:SwingLocale.jar=cn.txt` 放在 `-jar` **之前**。

```sh
java -javaagent:SwingLocale.jar=cn.txt -jar "/path/to/burpsuite_pro.jar"
```

从其他目录启动时，请为 Agent 和词典指定完整路径。路径含空格时，用双引号包住整个 Agent 参数。Windows 示例：

```bat
java "-javaagent:D:\Burp Locale\SwingLocale.jar=D:\Burp Locale\cn.txt" -jar "D:\Burp Suite\burpsuite_pro.jar"
```

**确认加载**　查看终端中的 `SwingLocale:` 日志，再检查顶部菜单 Help 是否显示“帮助（Help）”、按钮 Cancel 是否显示“取消（Cancel）”。随附词典的加载结果如下（v1.0.1 词典未变），修改词典后数字会变化。

```text
SwingLocale: 5325 rows, 4756 distinct labels, 431 dynamic patterns
```

**停用汉化**　移除 SwingLocale 对应的 `-javaagent` 参数并重启即可，词典可以保留。

## 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 启动后完全没有中文 | 检查终端日志、两个文件的路径，以及 Agent 参数是否位于 `-jar` 之前。可先运行下方的词典自检。 |
| 启动项目时报 `Failed to create injector` / `IndexOutOfBoundsException: Index -1 out of bounds for length 1`，英文版正常 | v1.0.0 的已知问题：Agent 抢先改写了选项卡标题，Burp 按原英文标题 `indexOfTab` 返回 -1 所致。v1.0.1 起不再翻译选项卡标题，请更新 `SwingLocale.jar`；详见[兼容性说明](docs/COMPATIBILITY.md)第 10 节。 |
| 出现 `UnsupportedClassVersionError` | 运行 `java -version`，确认实际启动程序的 Java 版本满足要求。 |
| 设置树、表格、编辑区或选项卡标题仍显示英文 | 这些控件不在翻译范围内。列表、下拉框、自绘控件、含 `<` 或超过 180 个字符的文本会跳过；选项卡标题自 v1.0.1 起保留英文。 |
| 按钮上的文字显示不全 | 中英双语需要更多空间。可缩短对应词条的译文，重启后检查。 |
| 升级后部分译文消失 | 新版本可能调整了英文文案或控件类型。先核对原文，再查看[兼容性说明](docs/COMPATIBILITY.md)。 |

## 修改词典与贡献翻译

日常使用时编辑启动命令指定的 `cn.txt`。向仓库提交翻译时，请修改 [dictionary/cn.txt](dictionary/cn.txt)。文件使用 UTF-8 编码，每行一组原文和译文，中间用一个 **Tab 制表符** 分隔。

```text
Help	帮助
Cancel	取消
New scan	新建扫描
```

- 修改前先搜索英文原文，避免重复。遇到重复键时，后面的词条会覆盖前面的词条。以 `#` 开头的行是注释。
- 一般只需填写中文译文，组件会在需要时追加英文原文。保存后重启以重新加载词典。
- 对于包含变量的文案，译文可用 `$1`、`$2` 引用正则捕获组。过于复杂的表达式会被跳过，详见[规则限制](docs/COMPATIBILITY.md)。
- [white.txt](dictionary/white.txt) 用于维护词典时筛选应保留英文的文本，运行时不会加载。

在发行包目录中运行以下命令，可检查词典加载、示例译文和按钮命令保留逻辑，无需启动 Burp Suite。

```sh
java -Djava.awt.headless=true -jar SwingLocale.jar cn.txt
```

提交翻译修正时，请在 PR 中说明原文、译文和所在界面。反馈漏译或显示异常时，请在 [Issues](https://github.com/dicclong/burp-suite-zh-cn/issues) 中注明 Burp Suite 版本、Java 版本、操作系统和复现步骤。附图前请遮盖敏感信息。

## 从源码构建

安装 JDK 17 或更高版本，在仓库根目录执行对应脚本。

**Windows PowerShell**

```powershell
.\scripts\build.ps1
```

**Linux / macOS**

```sh
bash scripts/build.sh
```

构建产物为 `lib/SwingLocale.jar`。在仓库根目录使用源码附带的词典运行自检：

```sh
java -Djava.awt.headless=true -jar lib/SwingLocale.jar dictionary/cn.txt
```

<details>
<summary>实现原理与翻译范围</summary>

[SwingLocale.java](src/SwingLocale.java) 通过 Java Agent 随 JVM 启动，仅使用公开的 AWT 和 Swing API，无需依赖 Burp Suite 内部类名。

1. 监听窗口打开和组件添加事件，在事件分派线程上遍历新组件，通过 `WeakHashMap` 记录已处理的组件。
2. 处理 `JLabel` 和 `AbstractButton`，监听文本变化，更新动态加载的文案。为保证兼容性，自 v1.0.1 起不再改写 `JTabbedPane` 的选项卡标题（其中的按钮和标签仍会递归翻译），原因见[兼容性说明](docs/COMPATIBILITY.md)第 10 节。
3. 静态词条按去除首尾空白后的原文精确匹配，动态规则匹配完整字符串。替换异常时保留原文。
4. 当按钮的 `ActionCommand` 与原显示文本相同时，先固定原命令，再更新显示文本，降低翻译对按钮行为的影响。

</details>

## 词典来源与许可

词典整理自社区历年翻译成果，包含 2026.11 的补充译文。本项目在此基础上整理重复词条、调整双语显示并筛选动态规则。感谢参与翻译和校对的社区贡献者。

项目采用 [MIT 许可证](LICENSE)。Burp Suite 是 PortSwigger 的产品，本项目由社区独立维护，与 PortSwigger 无关联。仅供学习和个人使用，请遵守原软件许可协议。
