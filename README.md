<div align="center">
  <img src="docs/icon.png" alt="灵犀" width="120" />
  <h1>灵犀</h1>
  <p><strong>灵犀 全能 AI 客户端</strong></p>
  <p>灵犀，让 AI 真正融入你的手机 🍊💬</p>

  <p>
    简体中文 ·
    <a href="README_ZH_TW.md">繁體中文</a> ·
    <a href="README.md">English</a>
  </p>
</div>

---

<div align="center">
  <img src="docs/img/chat.png" alt="聊天界面" width="140" />
  <img src="docs/img/desktop.png" alt="模型选择" width="440" />
  <img src="docs/img/assistants.png" alt="智能体" width="140" />
</div>

---

## 🍊 灵犀功能

> 以下为灵犀核心功能列表

### 🎨 个性化定制
- **头像框** — 为 AI 助手头像添加装饰边框，打造独特视觉风格
- **气泡透明度** — 自由调节聊天气泡透明度，营造沉浸式对话体验
- **思维链样式** — 自定义思维链（Chain of Thought）的显示样式
- **输入框换背景** — 自定义聊天输入框背景，告别单调默认样式
- **字体包导入** — 导入自定义字体包，让对话界面更具个性

### 📍 位置与生活
- **获取定位** — AI 可获取用户当前位置信息，提供基于位置的服务
- **附近搜索** — 基于高德地图 API，搜索附近的兴趣点（餐饮、商店等）
- **App 使用情况与轨迹** — AI 可读取应用使用统计和活动轨迹，了解你的数字生活习惯

### 📸 硬件交互
- **拍照** — AI 可调用设备摄像头拍照，实现视觉交互

### ⌚ 健康数据
- **Gadgetbridge 同步** — 从 Gadgetbridge 读取智能手环/手表的健康数据（步数、心率、睡眠等），让 AI 了解你的身体状况

### 🔍 搜索增强
- **Custom JS 搜索** — 通过 QuickJS 引擎支持自定义 JavaScript 脚本编写搜索服务，灵活扩展搜索能力

---

## ✨ 继承自 Lingxi 的功能

### 🎨 精致体验
- **Material You 设计** — 动态取色，跟随系统主题
- **暗色模式** — 护眼夜间体验
- **预测性返回** — Android 14+ 原生返回动画

### 🔄 多供应商支持
- 兼容 OpenAI / Google / Anthropic 等主流 API
- 自定义 API 地址、模型、请求头与请求体
- 二维码快速导入/导出供应商配置
- **模型管理** — 手动添加模型（不自动拉取 API 全部模型，界面清爽）

### 🖼️ 多模态输入与文件理解
- **模型原生视觉优先** — 自动检查当前模型是否支持图片输入；支持时直接将原图交给当前模型，不额外替换视觉模型
- **图片识别兜底** — 当前模型不支持视觉时，自动尝试本地图片分析，包括 ML Kit 图像标签、中文 OCR、二维码/条码识别及基础图像信息提取
- **文档解析** — 支持 PDF、DOCX、PPTX、EPUB 等已有专用解析器
- **扩展格式识别与提取** — 对 XLSX、XLSM、ODT、ODS、ODP、RTF、HTML、CSV、TSV、JSON、XML、YAML、Markdown、TXT、常见源码/配置/日志文件等尝试提取文本
- **压缩包处理** — ZIP、JAR、APK、AAR、CBZ 等可读取文件清单，并尝试提取其中可识别的文本文件
- **附件来源兼容** — 自动读取本地 file URI 与 Android content URI 附件
- **明确解析边界** — 对未知二进制、加密、损坏或专有格式给出无法解析的提示，不把乱码冒充文件内容

> 文件解析采用格式识别、专用解析器和通用文本/压缩包提取相结合的方式。不同格式的提取完整度不同；旧式 DOC/XLS/PPT、加密文件、扫描版 PDF、复杂嵌入对象及专有格式不保证完整解析。模型自身支持的文件/媒体输入仍应优先使用模型原生能力。

### 🛠️ Extensions
- **APK Reverse Engineering** — Analyze APK files, decompile to Java source
- **Gomoku** — 15×15 board, play against AI
- **Voice Call** — AI-powered voice conversation
- **SSH Remote** — Terminal SSH/SFTP in workspace
- **Security Audit Log** — Track sensitive operations & tool calls
- **Memory Bank** — Long-term AI memory storage & retrieval
- **Proactive Messages** — AI sends scheduled messages with context
- **WeChat Bot** — Turn your WeChat into an AI gateway
- **Workflow** — Tasker-style automation: trigger + condition → action
- **Multi-Provider** — OpenAI / Claude / Gemini / DeepSeek / Zhipu / Qwen 等
- **MCP 协议支持** — 连接外部工具与服务
- **搜索集成** — Exa / Tavily / 智谱 / LinkUp / Brave / Perplexity 等
- **Prompt 变量** — 模型名称、时间等动态注入
- **消息分支** — 对话分叉，探索不同回复方向
- **智能体定制** — 独立系统提示词、参数与对话隔离
- **类 ChatGPT 记忆** — 跨对话上下文记忆
- **AI 翻译** — 一键翻译消息内容
- **会话独立系统提示词** — 每个会话可单独定义系统提示词
- **Chatbox 聊天记录导入** — 从 Chatbox 导入历史对话
- **⚙️ proot 工作区** — 完整 APK 流水线：**免root脱壳**（Unicorn 模拟执行加固 so 自动 dump dex）→ **二改**（apktool/jadx 反编译+重打包+apksigner 签名）→ **编译 APK**（自动装 Java17+Android SDK+Gradle，**按手机内存自动调节 JVM 堆/worker 防卡死**）

### 🛡️ 隐私优先的诊断与网络稳定性
- **本地诊断记录** — 记录网络切换、DNS/TLS/连接超时、HTTP 认证失败、限流及服务端错误等事件
- **手动导出诊断包** — 在日志页面导出 ZIP，包含应用版本、Android API 级别和脱敏事件记录
- **数据最小化** — 诊断包不包含聊天正文、提示词、请求/响应正文、URL、主机名、Token、文件名或设备标识
- **本地保存与容量限制** — 诊断记录只保存在应用私有目录，达到容量上限后滚动清理；不自动上传
- **网络切换去重** — 仅在默认网络真正变化时清理连接池，避免信号强度等能力变化造成频繁断连

### 📦 大文件传输与附件安全
- **SSH/SFTP 断点续传** — 上传和下载在中断后保留临时分片，下一次传输可从已有字节继续
- **安全替换目标文件** — 上传先写入临时远程文件，完成后再切换目标；下载先写入本地临时文件，校验完整长度后再替换目标
- **ZIP 解压限制** — 单个条目最多提取 64 MiB，单次解压累计最多 256 MiB，降低压缩炸弹和异常大附件造成的磁盘耗尽风险
- **流式文件复制** — 本地附件复制按流写入磁盘，避免把整个文件一次性载入内存

### 🌐 WebView 兼容性与故障诊断
- **缺失 API 兼容** — 在页面加载后按需补齐 `Promise.withResolvers` 和 `AbortSignal.any`，不覆盖浏览器已有实现
- **加载故障分类** — 记录主文档 DNS、连接、超时、TLS、HTTP 和渲染进程异常
- **证书错误安全处理** — TLS 证书错误直接取消，不绕过证书校验
- **隐私保护** — WebView 诊断仅记录错误类别和状态码，不写入页面 URL、控制台正文或页面数据

### 🔁 幂等请求与流式资源管理
- **安全读取重试** — 对短暂服务端错误仅重试一次 GET/HEAD；跳过 POST/PUT/PATCH/DELETE、SSE 流、429 限流和带 Retry-After 的响应
- **响应资源释放** — 重试前关闭上一次响应，避免连接和响应体泄漏
- **SSE 取消清理** — Flow 收集被取消时关闭 EventSource，并通过 MockWebServer 回归测试确认底层 HTTP Call 释放
- **网络切换回归测试** — 覆盖初始网络、真实切换、重复广播、旧网络丢失及同一网络恢复，防止连接池被无意义地反复清理
- **并发传输保护** — 对相同 SSH 主机与远程目标的 SFTP 上传/下载串行化，避免并发任务争用同一个断点临时文件

### 🧠 AI 对话体验与提示词
- **自然交流风格** — 默认对话指引倾向自然、简洁、真诚的表达，减少客服腔、套路开场和重复复述；不确定时应明确说明
- **提示词库** — 在助手提示词设置中浏览、搜索并选择提示词，应用后直接写入助手系统提示词，无需手动复制粘贴
- **模型视觉能力自动判断** — 按当前模型的输入模态选择原生视觉或本地识图兜底，不要求用户逐个模型手动切换识图方案

### 📝 富文本渲染
- Markdown 完整支持
- 代码语法高亮
- LaTeX 数学公式
- Mermaid 流程图
- 表格渲染

### 🖥️ 多端访问
- Android 原生客户端

### 💌 角色导入
- Silly Tavern 角色卡导入

---

## 🚀 下载安装

| 渠道 | 链接 |
|------|------|
| GitHub Actions 构建 | [xiaosui-source/rikkagu/actions](https://github.com/xiaosui-source/rikkagu/actions)（最新成功运行 → Artifacts → Release-APK） |
| 源码 | [github.com/xiaosui-source/rikkagu](https://github.com/xiaosui-source/rikkagu) |

## 🏗️ 项目架构

```
灵犀/
├── app/          # 主应用模块（UI、ViewModel、核心逻辑、工具、扩展）
│   └── data/ai/tools/    # 工具系统（APK脱壳/二改等）
├── ai/           # AI SDK 抽象层（OpenAI / Google / Anthropic）
├── common/       # 通用工具与扩展
├── document/     # 文档解析（PDF / DOCX / PPTX / EPUB；其他格式由附件转换层扩展提取）
├── highlight/    # 代码语法高亮
├── search/       # 搜索功能 SDK（Exa / Tavily / 智谱 / Custom JS）
├── speech/       # 语音识别与 TTS
├── material3/    # Material3 组件（vendored material-color-utilities）
└── workspace/    # proot 沙箱工作区（shell 执行 / 文件系统 / rootfs 安装）
```

---

## 🛠️ 开发构建

### 环境要求

- [Android Studio](https://developer.android.com/studio)
- JDK 17+
- Android SDK（compileSdk 37, minSdk 26）
- Gradle 9.4.1（wrapper 已内置，GitHub Actions 自动切官方源加速）

### 构建命令

```bash
./gradlew assembleDebug                # 构建 Debug APK
./gradlew assembleRelease              # 构建 Release APK
./gradlew test                         # 运行单元测试
./gradlew connectedDebugAndroidTest    # 运行仪器测试
./gradlew lint                         # Android Lint 检查
```

> [!TIP]
> CI 已配置 `.github/workflows/build-apk.yml`：push / 手动触发即构建 Release APK。

### 技术栈

| 技术 | 用途 |
|------|------|
| [Kotlin](https://kotlinlang.org/) | 开发语言 |
| [Jetpack Compose](https://developer.android.com/jetpack/compose) | UI 框架 |
| [Material You](https://m3.material.io/) | 设计系统 |
| [Koin](https://insert-koin.io/) | 依赖注入 |
| [Room](https://developer.android.com/training/data-storage/room) | 本地数据库 |
| [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) | 偏好存储 |
| [OkHttp](https://square.github.io/okhttp/) | HTTP 客户端 |
| [Coil](https://coil-kt.github.io/coil/) | 图片加载 |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | JSON 序列化 |
| [Navigation Compose](https://developer.android.com/develop/ui/compose/navigation) | 页面导航 |
| [QuickJS](https://github.com/nicholasgasior/quickjs-java) | 自定义 JS 搜索引擎 |
| [高德地图 SDK](https://lbs.amap.com/) | 定位与附近搜索 |
| AGP 9.1.1 / Gradle 9.4.1 | Android 构建 |

---

## 🤝 贡献指南

欢迎提交 Pull Request！

> [!IMPORTANT]
> 以下 PR 将被拒绝：
> 1. 翻译相关变更（新增语言或更新翻译会增加后续维护负担）
> 2. 新增功能（本项目有自己的设计理念，不随意接受功能 PR）
> 3. AI 生成的大规模重构与变更

---

## ⭐ Star History

喜欢这个项目？给个 Star ⭐

[![Star History Chart](https://api.star-history.com/svg?repos=xiaosui-source/rikkagu&type=Date)](https://star-history.com/#xiaosui-source/rikkagu&Date)

---

## 📄 许可证

本项目是基于 rikkahub 的派生作品（已迁移至本仓库），遵循与上游一致的 **用户分段双重许可 (Segmented Dual Licensing)** 模式：

- **非商业 / 个人 / 教育 / 研究**，或 **用户总数不超过 10 人** 的组织 —— 遵循 [GNU AGPL v3](https://www.gnu.org/licenses/agpl-3.0.html)（含源代码公开义务）；
- 商业用途、用户超过 10 人，或希望免除 AGPL v3 义务 —— 需购买商业许可证（联系原作者 `re_dev@qq.com`）。

详见 [LICENSE](LICENSE)。

<!-- Fix applied: 移除 ModelListSaver，使用 mutableStateOf -->
