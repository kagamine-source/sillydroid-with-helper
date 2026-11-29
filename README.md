# SillyDroid with Helper — 安卓原生 SillyTavern 重制版（内置酒馆助手 · 一键安装免配置）

> **无需 Termux · 无需 Node.js · 无需电脑部署或任何环境配置，下载 APK 即可在安卓手机一键安装畅玩酒馆。**

**SillyDroid with Helper** 是面向移动端深度重制的原生 Android（Kotlin + Jetpack Compose）SillyTavern 客户端**增强版**。在完整保留原生酒馆流畅体验的同时，内置了受 [酒馆助手（JS-Slash-Runner）](https://n0vi028.github.io/JS-Slash-Runner-Doc/guide/%E5%85%B3%E4%BA%8E%E9%85%92%E9%A6%86%E5%8A%A9%E6%89%8B/%E4%BB%8B%E7%BB%8D.html) 启发重构的 **5 大原生增强模块**（正则引擎、HTML 前端状态栏沙箱、分层变量与宏、快捷指令条、后台静默自动总结），开箱即用。

---

## 版本选择（双版本互链）

我们提供两个独立版本，请按日常游玩习惯自由选择：

| 特性对比 | [SillyDroid（标准版）](https://github.com/kagamine-source/sillydroid) | **SillyDroid with Helper（本仓库 · 增强版）** |
| :--- | :---: | :---: |
| **一键安装 APK / 零环境配置** | ✅ | ✅ |
| **原生暗色几何极简 UI + 双视窗模式** | ✅ | ✅ |
| **角色卡（PNG / JSON）、世界书、预设、多会话分支** | ✅ | ✅ |
| **自定义 OpenAI 兼容 / Gemini API + 思考链折叠** | ✅ | ✅ |
| **全量本地 Room 存储 + JSON 一键备份/恢复** | ✅ | ✅ |
| **正则替换引擎（显示/提示词双通道 + ST 正则导入导出）** | — | ✅ |
| **HTML / CSS / JS 前端状态栏沙箱渲染** | — | ✅ |
| **分层变量系统、扩展宏与 `$` 隐藏元数据剥离** | — | ✅ |
| **底部快捷指令条（发送 / 填词 / 改变量 / 总结）** | — | ✅ |
| **后台静默自动总结（可选轻量模型写回世界书/作者注释）** | — | ✅ |
| **适合人群** | 偏好纯粹轻量化文字对话、不玩状态栏复杂卡的用户 | 游玩带状态栏 / 数值系统 / 长剧情记忆卡的进阶玩家 |

👉 如果你只需要纯净轻量、零额外插件负担的基础客户端，请前往标准版仓库：**[SillyDroid — 安卓原生 SillyTavern 重制版（标准版）](https://github.com/kagamine-source/sillydroid)**。

---

## 一键安装指南（零门槛）

1. 前往本仓库的 **[Releases](https://github.com/kagamine-source/sillydroid-with-helper/releases)**（或进入 **Actions → Build SillyDroid APK** 下载最新构建产物 `SillyDroid-Debug-APK`）。
2. 在安卓手机上直接点击安装 `.apk` 文件（支持 Android 7.0+ / API 24+）。
3. 打开应用后：
   - 点击底部 **「连接」** 配置你自己的 API 端点、密钥并拉取模型列表；
   - 点击 **「角色」** 导入 PNG / JSON 角色卡（支持 V2 / V3 规范）即可开聊。

> 注：本应用不内置任何预设角色卡或硬编码模型，所有数据均保存在设备本地。

---

## 核心特性一览

### 一、原生 SillyTavern 移动体验
- **双视窗切换**：支持视觉小说（Galgame）沉浸舞台与经典时间线长对话两种视图，内置简约暗色几何界面。
- **完整角色与世界书生态**：支持 SillyTavern PNG（tEXt/chara 块）与 JSON 角色卡导入导出、世界书关键词/常驻条目按深度插入、作者注释与预设参数管理。
- **灵活对话控制**：多会话存档分支、消息多刷（Swipe）切换、继续生成、重新生成、思考过程（`<think>`）自动折叠与展开。
- **全量数据备份**：一键导出/恢复全部角色卡、会话记录、世界书、预设以及酒馆助手规则与变量配置。

### 二、内置「助手」增强工具箱（With Helper 专属）
点击底部菜单栏 **「助手」** 即可管理全部 5 项进阶能力：

1. **正则替换引擎（正则）**
   - 支持全局与单角色绑定规则、`/pattern/flags` 与 `{{match}}` 语法、楼层深度区间（Min/Max Depth）。
   - **显示通道与提示词通道分离**：可仅美化界面显示而不污染发给模型的上下文，或仅精简发给模型的历史提示词。
   - 内置即时测试器，兼容 SillyTavern 标准正则 JSON 导入与导出。
2. **HTML / CSS / JS 前端状态栏沙箱（渲染）**
   - 自动识别对话中的 HTML 状态面板（支持 ```` ```html ```` 代码块、完整文档及 `<style>+<div>` 卡片）并在隔离沙箱中自适应高度渲染。
   - 提供 `window.TavernHelper` 交互桥接（`sendAction` / `triggerSlash` / `getVariables` / `setVariable`），并支持一键切换源码预览与折叠。
   - 严格沙箱隔离：禁用本地文件/存储读取，拦截外链跳转与外部网络请求，保障角色卡隐私安全。
3. **分层变量系统与扩展宏（变量）**
   - 按 **消息 > 会话 > 角色 > 全局** 四层优先级覆盖解析，支持 `{{getvar::...}}`、`{{getglobalvar::...}}`、`{{setvar::k::v}}`、`{{addvar::k::delta}}`、`{{format_variables}}` 及提示词自动注入。
   - 自动保护以 `$` 开头的隐藏元数据键（含嵌套 JSON 中的 `$` 字段）：前端状态栏可正常读取，发送给 AI 时自动剥离以节省 Token。
4. **快捷指令条（快捷）**
   - 位于底部输入框上方，可全局或按角色配置一键按钮：直接发送动作、填充输入框文本、快速增减变量（如 `好感度+=5; 地点=星穹站台`）或立即触发总结。
5. **后台静默自动总结（总结）**
   - 在独立后台协程中按设定轮数自动（或手动一键）提炼近期剧情，自动过滤 `<think>` 思考块与 HTML 状态栏代码。
   - 可指定轻量独立模型执行总结，并将结果自动写入当前角色的常驻世界书条目或预设作者注释。

---

## 自行编译（可选）

本仓库已配置 GitHub Actions 工作流（`.github/workflows/android-apk.yml`），推送至 `main` 分支或手动触发 `workflow_dispatch` 即可自动编译并输出已签名 APK。

本地构建要求 JDK 21 与 Android SDK 36：

```bash
gradle assembleDebug
```

---

## 致谢与参考

本项目的架构设计与生态兼容离不开以下优秀开源项目与规范仓库的启发与支持：

### 生态与规范参考
- [SillyTavern/SillyTavern](https://github.com/SillyTavern/SillyTavern) — 酒馆核心交互范式、提示词组装、世界书（World Info / Lorebook）、预设参数与正则替换脚本 JSON 格式基准
- [N0VI028/JS-Slash-Runner](https://github.com/N0VI028/JS-Slash-Runner)（酒馆助手 / Tavern Helper · [官方文档](https://n0vi028.github.io/JS-Slash-Runner-Doc/guide/%E5%85%B3%E4%BA%8E%E9%85%92%E9%A6%86%E5%8A%A9%E6%89%8B/%E4%BB%8B%E7%BB%8D.html)） — 前端 HTML/CSS/JS 状态栏沙箱、`window.TavernHelper` 交互桥接、分层变量与 `$` 隐藏元数据、快捷指令及自动总结工作流的核心设计参考
- [malfoyslastname/character-card-spec-v2](https://github.com/malfoyslastname/character-card-spec-v2) — Character Card V2（`chara_card_v2`）PNG 文本块与 JSON 角色卡及内嵌世界书编解码规范参考
- [kwaroran/character-card-spec-v3](https://github.com/kwaroran/character-card-spec-v3) — Character Card V3 向后兼容角色卡扩展字段参考

### 开源技术栈与构建依赖
- [JetBrains/kotlin](https://github.com/JetBrains/kotlin) & [Kotlin/kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) — Kotlin 语言与流式响应协程架构
- [androidx/androidx](https://github.com/androidx/androidx) — Jetpack Compose、Material 3、Room 本地数据库与 Lifecycle 组件
- [square/okhttp](https://github.com/square/okhttp) — OpenAI 兼容接口与 Gemini API 的流式 SSE 网络客户端
- [coil-kt/coil](https://github.com/coil-kt/coil) — 角色头像与背景立绘异步图像加载
- [google/ksp](https://github.com/google/ksp) — Kotlin Symbol Processing（Room 注解编译期代码生成）
- [robolectric/robolectric](https://github.com/robolectric/robolectric) — 本地 JVM 单元测试与逻辑验证框架
