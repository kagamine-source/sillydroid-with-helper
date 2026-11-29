# SillyDroid — 安卓原生 SillyTavern 重制版（轻量标准版 · 一键安装免配置）

> **无需 Termux · 无需 Node.js · 无需电脑部署或任何环境配置，下载 APK 即可在安卓手机一键安装畅玩酒馆。**

**SillyDroid** 是一款使用 Kotlin + Jetpack Compose 从零打造的原生 Android SillyTavern 客户端重制版。它彻底告别手机端跑 Termux、配置 Node 环境或依赖浏览器网页套壳的繁琐流程，以简约暗色几何界面提供纯粹、顺滑、开箱即用的移动端 AI 角色扮演体验。

---

## 版本选择（双版本互链）

我们提供两个独立版本，请按日常游玩习惯自由选择：

| 特性对比 | **SillyDroid（本仓库 · 标准版）** | [SillyDroid with Helper（增强版）](https://github.com/kagamine-source/sillydroid-with-helper) |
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

👉 如果你需要游玩带 **HTML 前端状态栏、正则脚本、变量数值系统、快捷指令按钮或后台自动总结** 的进阶角色卡，请前往增强版仓库：**[SillyDroid with Helper — 安卓原生 SillyTavern 重制版（内置酒馆助手）](https://github.com/kagamine-source/sillydroid-with-helper)**。

---

## 一键安装指南（零门槛）

1. 前往本仓库的 **[Releases](https://github.com/kagamine-source/sillydroid/releases)**（或进入 **Actions → Build SillyDroid APK** 下载最新构建产物 `SillyDroid-Debug-APK`）。
2. 在安卓手机上直接点击安装 `.apk` 文件（支持 Android 7.0+ / API 24+）。
3. 打开应用后：
   - 点击底部 **「连接」** 配置你自己的 API 地址与密钥，并拉取模型列表；
   - 点击 **「角色」** 导入 PNG / JSON 角色卡（支持 V2 / V3 规范）即可开始对话。

> 注：本应用不内置任何预设角色卡或硬编码模型，所有对话与配置均保存在设备本地。

---

## 核心特性

- **真正的一键安装**：原生 Android 客户端，无需 Termux、无需配置后端服务或反向代理。
- **简约暗色几何视觉**：克制的单色层级与清晰排版，支持视觉小说（Galgame）与经典时间线两种阅读视图一键切换。
- **角色卡与世界书兼容**：原生解析 SillyTavern PNG（tEXt/chara 块）与 JSON 角色卡，支持世界书关键词触发、常驻条目与深度插入控制。
- **多会话与分支体验**：支持多会话存档、分支复制、AI 回复多刷（Swipe）、重新生成、继续生成以及 `<think>` 思考链折叠展示。
- **多接口自由接入**：支持自定义 OpenAI 兼容接口与 Gemini 接口、多连接配置管理、实时拉取可用模型与推理强度调节。
- **本地持久化与一键迁移**：基于 Android Room 本地存储，支持全量 JSON 备份导出与一键导入恢复。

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
- [SillyTavern/SillyTavern](https://github.com/SillyTavern/SillyTavern) — 酒馆核心交互范式、提示词组装、世界书（World Info / Lorebook）与预设生态基准
- [malfoyslastname/character-card-spec-v2](https://github.com/malfoyslastname/character-card-spec-v2) — Character Card V2（`chara_card_v2`）PNG 文本块与 JSON 角色卡及内嵌世界书编解码规范参考
- [kwaroran/character-card-spec-v3](https://github.com/kwaroran/character-card-spec-v3) — Character Card V3 向后兼容角色卡扩展字段参考
- [N0VI028/JS-Slash-Runner](https://github.com/N0VI028/JS-Slash-Runner)（酒馆助手 / Tavern Helper · [官方文档](https://n0vi028.github.io/JS-Slash-Runner-Doc/guide/%E5%85%B3%E4%BA%8E%E9%85%92%E9%A6%86%E5%8A%A9%E6%89%8B/%E4%BB%8B%E7%BB%8D.html)） — 姐妹仓库 [SillyDroid with Helper](https://github.com/kagamine-source/sillydroid-with-helper) 中前端状态栏、分层变量与快捷增强模块的核心参考来源

### 开源技术栈与构建依赖
- [JetBrains/kotlin](https://github.com/JetBrains/kotlin) & [Kotlin/kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) — Kotlin 语言与流式响应协程架构
- [androidx/androidx](https://github.com/androidx/androidx) — Jetpack Compose、Material 3、Room 本地数据库与 Lifecycle 组件
- [square/okhttp](https://github.com/square/okhttp) — OpenAI 兼容接口与 Gemini API 的流式 SSE 网络客户端
- [coil-kt/coil](https://github.com/coil-kt/coil) — 角色头像与背景立绘异步图像加载
- [google/ksp](https://github.com/google/ksp) — Kotlin Symbol Processing（Room 注解编译期代码生成）
- [robolectric/robolectric](https://github.com/robolectric/robolectric) — 本地 JVM 单元测试与逻辑验证框架
