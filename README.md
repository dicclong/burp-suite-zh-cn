# Burp Suite V12.4 Pro 中文汉化（SwingLocale 运行时方案）

> **适配版本：Burp Suite V12.4 Pro（2026.12.4）**
> 本汉化 Agent 与词典基于 Burp Suite V12.4 Pro 制作并验证；其他版本的兼容性问题见 [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)。

不修改 Burp Suite 的 JAR、不依赖内部混淆类名，通过一个轻量 Java Agent 在运行时把 Swing 界面文案按词典翻译成中文。

> 本仓库**只包含汉化**（Agent 源码 + 词典 + 说明），**不包含任何激活、破解、注册机或商业版主程序**。使用前请自备从 PortSwigger 官方获取并合法授权的 Burp Suite。

## 汉化思路

### 1. 不去改 JAR，而是在 JVM 层面挂载 Agent

Burp Suite 的界面是运行时用 Swing 动态构建的，直接改 JAR 里的资源文件既脆弱又绑定版本。`SwingLocale` 以 `-javaagent` 方式在目标 JVM 启动时加载（`Premain-Class: SwingLocale`），无需改动应用 JAR：

```bash
java -javaagent:/path/to/SwingLocale.jar=/path/to/cn.txt -jar /path/to/burpsuite_community.jar
```

移除 `-javaagent` 参数重启即可停用，完全无侵入。

### 2. 监听 AWT 事件，遍历组件树注入译文

- 通过 `Toolkit.getDefaultToolkit().addAWTEventListener` 监听 `ContainerEvent.COMPONENT_ADDED` 和 `WindowEvent.WINDOW_OPENED`，在新窗口/新组件出现时用 `EventQueue.invokeLater` 异步遍历组件树。
- 只处理三类可安全注入文本的标准 Swing 控件：`JLabel`、`AbstractButton`（按钮/菜单/复选框/单选框）、`JTabbedPane`（选项卡标题）。
- 对已处理控件注册 `PropertyChangeListener`，监听 `text` / `indexForTitle` 变化，翻译后加载或动态刷新的文案。
- 用 `WeakHashMap` 记录已访问组件，避免重复处理。

### 3. 词典驱动：静态词条 + 动态正则

词典为 UTF-8 文本，每行 `英文<TAB>译文`，`#` 开头为注释：

- **静态词条**：按原文 `strip()` 后精确匹配。
- **动态词条**：译文含 `$1`、`$2` 等捕获组引用的行，作为正则规则用 `Pattern.matches` 全串匹配后 `replaceFirst` 替换（如 `(.*)[Hh]iding ([2-5]xx) responses(.*) → $1隐藏$2响应$3`）。
- 同一键重复出现时，按读取顺序**后一条覆盖前一条**（与旧版行为兼容，建议词典中保持键唯一）。
- 启动时会向 stderr 打印 `SwingLocale: N rows, M distinct labels, K dynamic patterns`，便于确认词典已加载。

### 4. 安全护栏，避免改坏界面和逻辑

- **跳过不安全的控件**：`JTextComponent`（编辑区）、`JTable`、`JTree`、`JList`、`JComboBox`、`CellRendererPane` 一律不碰。
- **跳过不安全的文本**：长度超过 180、含 `<`（HTML 片段）、已含中文的字符串原样返回。
- **保留按钮的 ActionCommand**：翻译显示文字前，如果 `ActionCommand` 等于旧文本，则先把旧文本写回 `ActionCommand`，保证依赖文字判断的代码逻辑不受影响。
- **双语对照**：译文不包含原英文时自动追加 `（English）`，方便对照英文文档；界面中已含中文的文本不会二次翻译。
- **正则规则限制**：只接受长度 < 90 且不含 `.*.*`、`)+`、`)*` 的动态规则（当前词典 483 条含 `$n` 的规则中 431 条生效，其余过复杂被忽略）；替换抛异常时回退原文。
- **仅使用 Swing 公开 API**，不调用 Burp 内部类。

### 5. 词典维护与保留清单

`dictionary/white.txt` 是维护时使用的“保留英文/不翻译”正则清单（运行时不会被加载），用于筛选待翻译词条时排除不能动的文本：HTTP 头与协议名、代码标识符与方法签名、日期/文件路径/URL、MIME 扩展名、产品名与专名（Burp AI、MCP Server、Collaborator 等）、代码或 HTML 片段、设置树/对话框等无注入点的字符串。

## 目录结构

```
.
├── src/SwingLocale.java        # Agent 源码（单文件，无第三方依赖）
├── dictionary/cn.txt           # 汉化词典（5325 行，其中 483 条动态规则）
├── dictionary/white.txt        # 维护期保留英文清单（正则，运行时不用）
├── scripts/build.ps1           # Windows 构建脚本
├── scripts/build.sh            # Linux/macOS 构建脚本
├── scripts/launch-example.bat  # 启动示例（仅挂载汉化 Agent）
├── docs/COMPATIBILITY.md       # 先前版本兼容性问题说明
└── lib/                        # 构建产物（jar），发布包见 Releases
```

## 快速开始

要求 **Java 17 或更高版本**（`SwingLocale.class` 字节码主版本 61；Burp Suite 2026.x 自带 Java 21）。

### 方式一：直接用 Release 里的 JAR

1. 从 Releases 下载 `SwingLocale.jar`（或 `SwingLocale-v1.0.0.zip`，内含 jar + 词典 + 启动示例）。
2. 在 Burp Suite 原有启动命令后追加 `-javaagent`，例如：

```bat
java -javaagent:SwingLocale.jar=cn.txt -jar burpsuite_community.jar
```

或使用 `scripts/launch-example.bat`，把 Burp 的 JAR 路径作为第一个参数传入。词典默认取 JAR 同目录的 `cn.txt`，也可以显式传路径：`-javaagent:SwingLocale.jar="D:\burplocale\cn.txt"`。

### 方式二：自行编译

```powershell
# Windows
powershell -ExecutionPolicy Bypass -File scripts/build.ps1
# Linux / macOS
bash scripts/build.sh
```

产物为 `lib/SwingLocale.jar`。

### 本地预览自检

```bash
java -Djava.awt.headless=true -jar lib/SwingLocale.jar dictionary/cn.txt
```

会加载词典并断言 `Help / Cancel / Dashboard / Hiding 4xx responses` 等样例词条翻译与 `ActionCommand` 保留逻辑通过，用于验证词典格式与 Agent 是否正常。

## 兼容性与已知限制（摘要）

完整说明见 [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)，要点：

- 旧版词典依赖“放入 Burp 安装目录 + Translator 外置加载”，在 Burp 2026.x 已失效；本方案改为 JVM 级 `-javaagent`，与 Burp 版本解耦。
- 词典存在历史分块与重复键；已整理为排序去重后的单文件词典，仍保留“后者覆盖前者”的兼容规则。
- 含 HTML、超过 180 字符的文案，以及自绘控件、设置树、编辑区、表格、树、列表、下拉框等无法注入文本，只能保留英文。
- 双语“中文（English）”在窄按钮/表头上可能被截断；依赖显示文字判断的逻辑已通过保留 `ActionCommand` 规避，仍建议先在测试环境验证。
- 需 Java 17+；旧版 Java 8/11 会报 `UnsupportedClassVersionError`。

## 词典来源与声明

- 词典词条为社区翻译积累（旧词典注释记录 2023.1 界面大改、2023.5 缩放适配、2023.11、2024.11 及 Burp 2026.11 补充翻译等节点），本仓库在其基础上做了去重、排序、双语化与规则收敛整理。
- Burp Suite 是 PortSwigger 的商业软件，本仓库与 PortSwigger 无关。
- 本仓库仅用于界面汉化的学习与个人使用，请在使用合法授权的前提下自行承担使用风险。