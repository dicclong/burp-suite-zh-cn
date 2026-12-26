# 先前版本兼容性问题说明

> **适配版本：Burp Suite V12.4 Pro（2026.12.4）**。旧版词典/方案与该版本及其他版本的兼容性问题如下。

本文记录旧版汉化词典/方案在当前 Burp Suite（V12.4 Pro，2026.12.x）下的兼容性问题，以及 `SwingLocale` 方案如何规避。数据来自旧词典备份（5353 行、5173 个唯一键）与当前词典（5325 行、5155 个唯一键）的对比。

## 1. 旧加载机制在 2026.x 已失效

- 旧词典注释写明：`# 放置在 BurpSuite 安装目录即可生效 (Translator 外置 cn*.txt 自动加载)`，即依赖 Burp 旧版加载点 / Translator 插件读取 Burp 安装目录下的 `cn*.txt`。
- Burp 2026.x 的界面由 Swing 运行时动态构建，不再读取外部 `cn*.txt`，且内部类名/资源键随版本变化，改 JAR 或依赖旧加载点的方案跨大版本即失效。
- 现方案：`SwingLocale` 以 `-javaagent` 在 JVM 启动时挂载，只通过 Swing 公开 API 翻译 `JLabel` / `AbstractButton` 的显示文本，不改 Burp JAR、不引用 Burp 内部类，与 Burp 版本解耦。`JTabbedPane` 的选项卡标题保留英文，原因见第 10 节。

## 2. 大版本界面改动导致词条失配（静默回退英文）

旧词典经历了多次界面调整：`2023.1 大改变`、`缩放 2023.5`、`2023/05/23`、`2023/11/12`、`2024/11/22`、`Burp 2026.11 补充翻译`。

对比最近一次备份（2026-12-26 01:36）与当前词典：

- 旧版有 **33 个键**在当前版本中已不存在（包括 upstream proxy rule 说明、证书 host 说明、`Streaming response [double-click to cancel]`、`Payload Options [Extension-generated]` 等长句帮助文本），界面改版后这些键不再匹配。
- 当前词典相对旧版新增 **5 个键**（如 Burp 新版本文案）。
- 键对不上时 Agent **静默保留英文，不报错**。更新 Burp 后建议先看启动日志 `SwingLocale: N rows, ...` 确认词典已加载，再对照界面补充新词条。

## 3. 重复键与“后来覆盖前者”

- 旧词典按主题分块（`# ===== Exit wizard / 登录流程 =====`、`# ===== AI / Burp AT =====`、`# ===== 自定义扫描检查 =====` 等），同一键多次出现：旧词典 5353 行中唯一键 5173 个（180 行重复），当前 5325 行中唯一键 5155 个（170 行重复）。
- 重复键的译文并不一致，最终以读取顺序**最后一条**为准。例如：
  - `About` 出现两次：`Burp Suite 关于Burp Suite（About）` 与 `关于（About）`
  - `Back` 两次：`返回（Back）` 与 `上一步（Back）`
  - `Apply` 两次：均为 `应用（Apply）`
- 旧版译文取决于分块顺序，整理/重排后会“变脸”。当前词典已排序整理，但 `SwingLocale` 仍保留“重复静态词条取最后一条”的兼容规则；维护时建议保证键唯一。

## 4. 正则规则过复杂会被丢弃

- `SwingLocale` 只有在译文匹配 `.*[$][0-9].*` 时才把该行作为动态正则，并附加限制：键长度 `< 90`，且不含 `.*.*`、`)+`、`)*`，否则忽略。
- 当前词典 483 条含 `$n` 的动态规则中，仅 **431 条**被加载，**52 条**因过长或过复杂被静默丢弃（旧词典中同样存在此类规则）。
- 编写动态规则请用简短的前后缀捕获形式，如 `(.*)[Hh]iding ([2-5]xx) responses(.*)`；需要前后缀时用 `$1…$2` 而非嵌套量词。

## 5. HTML 与长文本没有注入点

- `SwingLocale.translate` 对以下文本原样返回：含 `<` 的（HTML 片段）、长度超过 180 的、已含中文的、空白的。
- 新版 Burp 中设置树（`BasicTreeUI` 自绘）、部分 HTML 对话框、扩展详情页（如 MCP 扩展的长 HTML 页脚）等没有可注入的文本点，旧版和现版都无法翻译，只能保留英文；此类字符串在 `dictionary/white.txt` 中以正则列入保留清单。
- 不支持的控件：`JTextComponent`（编辑区）、`JTable`、`JTree`、`JList`、`JComboBox`、`CellRendererPane`、自绘控件。

## 6. 从“纯中文替换”改为“中文（English）”双语

- 旧版多为纯中文替换，带来两类问题：① 窄按钮、表头宽度是按英文设计的，中文长度不一致可能截断；② 依赖显示文字做判断的应用逻辑（例如按钮文字同时作为 `ActionCommand`）可能被改坏。
- 现版：译文不含原英文时自动追加 `（English）`；翻译按钮前若 `ActionCommand` 等于旧文本，先保留旧文本再改显示文本。双语可读性更好，但窄按钮仍可能截断，**请先在测试环境验证**。

## 7. Java 版本要求

- `SwingLocale.class` 字节码主版本为 **61（Java 17）**，源码使用 `instanceof` 模式匹配（Java 16+）与 `Path.of`（Java 11+），需 **Java 17 及以上**运行；Burp Suite 2026.x 自带 Java 21。
- 在 Java 8/11 上加载会报 `UnsupportedClassVersionError`，表现为汉化完全无效且 Burp 可能无法启动。
- 旧启动脚本里的 `--add-opens ...` 与 `-noverify` 是目标程序/旧 loader 自身反射的需要；汉化 Agent 只用 Swing 公开 API，无需这些参数，也不需要 `-noverify`。

## 8. 汉化与激活混在一起的历史包袱

- 旧包把汉化（`cn.txt`、`SwingLocale`、启动脚本）与激活 loader 混放在同一目录并由同一个 `.bat` 启动，换版本或迁移机器时容易一起带走，也造成分发上的合规问题。
- 本仓库只保留汉化相关文件：`src/SwingLocale.java`、`dictionary/cn.txt`、`dictionary/white.txt`、启动示例与构建脚本；**不含任何激活/破解组件、商业版 JAR、JDK 或浏览器**。启动示例仅演示如何挂载汉化 Agent，需自备合法授权的 Burp Suite。

## 9. 升级/迁移检查清单

1. 确认运行环境为 Java 17+（Burp 自带 JDK 即可）。
2. 启动命令只追加 `-javaagent:<SwingLocale.jar>=<cn.txt>`，不改原 JAR。
3. 看 stderr 是否输出 `SwingLocale: N rows, ...`（词典加载成功）。
4. 在设置、Repeater、Intruder、Scanner 等界面抽查译文；新版本新增/改写的文案按“英文<TAB>译文”格式补充，避免重复键与过复杂正则。
5. 遇到文本截断或界面异常，先移除 `-javaagent` 重启对照确认。
6. 旧版 JAR 若在启动/新建项目时出现 `ErrorInjectingConstructor` 或 `IndexOutOfBoundsException: Index -1 out of bounds for length 1`，请升级到 v1.0.1 或更高版本的 `SwingLocale.jar`（原因见第 10 节）；先移除 `-javaagent` 用英文版对照，可快速确认与激活/许可证无关。

## 10. 为什么不再翻译 JTabbedPane 选项卡标题（v1.0.1，2026-12-26）

### 现象

使用 v1.0.0 的 `SwingLocale.jar` 时，在“新建项目/启动项目”阶段可能报：

```text
An error occurred when starting a project with the selected options.

Failed to create Burp project: Unable to create injector, see the following errors:

1) [Guice/ErrorInjectingConstructor]: IndexOutOfBoundsException: Index -1 out of bounds for length 1
  at burp.Zd6g.<init>(Unknown Source)
  ...
```

同一个词典和 JAR 有时能进主界面、有时报错，英文版始终正常。

### 根因

Burp 启动时会在后台 `SwingWorker` 线程中构建面板，代码模式为：

```java
tabs.addTab(tab.text(), component);          // 1. 按英文标题添加选项卡
int index = tabs.indexOfTab(tab.text());     // 2. 按同一标题定位索引
tabs.setTabComponentAt(index, tab.comp());   // 3. 给该选项卡设置自定义标题组件
```

v1.0.0 的 Agent 会遍历 `JTabbedPane`，把 `getTitleAt(i)` 读到的英文标题替换成中文。该改写发生在事件分派线程（EDT）上，与后台构建线程并发：

- 若改写发生在第 1 步之后、第 2 步之前，`indexOfTab(英文标题)` 找不到已被改成中文的标题，返回 `-1`；
- 第 3 步 `setTabComponentAt(-1, ...)` 内部调用 `ArrayList.get(-1)`，抛出 `IndexOutOfBoundsException: Index -1 out of bounds for length 1`；
- Guice 把它包装成 `ErrorInjectingConstructor`，即上面的报错。

这是线程竞态，所以同一套文件“时好时坏”；也与具体哪个词条命中当时的选项卡标题有关（任意会被用作选项卡标题的词条都可能触发），并非某个翻译错误或激活组件导致。

### 修复

- `SwingLocale` 不再改写 `JTabbedPane` 的选项卡标题，同时移除 `indexForTitle` 监听与容器事件中的 `update(JTabbedPane)` 调用；
- `JTabbedPane` 内的按钮、标签仍会正常递归翻译；`JLabel` / `AbstractButton` 的处理与词典未改动，自检同步改为断言选项卡标题保持英文、标题内的标签仍被翻译；
- 结果：按钮、标签、任务配置等继续保持中英双语，选项卡标题（如 `Summary`、`Audit items`、`Issues`）保留英文，启动不再出现上述越界。

### 升级建议

- 将 `SwingLocale.jar` 更新到 v1.0.1 或更高版本（词典 `cn.txt` 无需改动）；
- 上次异常退出后，Burp 会询问 “Safe mode（是否不加载扩展启动）”，选择“否（No）”即可正常启动。
