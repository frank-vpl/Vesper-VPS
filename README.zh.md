<div align="center">

[English](README.md) · [فارسی](README.fa.md) · [中文](README.zh.md) · [Русский](README.ru.md)

<img src="docs/brand/vesper.svg" width="120" alt="Vesper VPS logo" />

# Vesper VPS

**原生 Android SSH 与 VPS 管理器 — 服务器舰队、终端、SFTP、隧道与加密凭据保险库，无需账号，无云依赖。**

[![Latest release](https://img.shields.io/github/v/release/frank-vpl/Vesper-VPS?style=for-the-badge&label=Latest%20release&color=101719)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/frank-vpl/Vesper-VPS/total?style=for-the-badge&label=Downloads&color=73E2BE)](https://github.com/frank-vpl/Vesper-VPS/releases)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[![Stars](https://img.shields.io/github/stars/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/stargazers)
[![Forks](https://img.shields.io/github/forks/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/forks)
[![Issues](https://img.shields.io/github/issues/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/issues)
[![Last commit](https://img.shields.io/github/last-commit/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/commits)

[Download](https://github.com/frank-vpl/Vesper-VPS/releases/latest) · [Getting started](docs/Getting-Started.md) · [Documentation](docs/README.md) · [Changelog](CHANGELOG.md) · [Discussions](https://github.com/frank-vpl/Vesper-VPS/discussions)

</div>

---

## 亮点

- **舰队优先** — 主机搜索、收藏、可点按分组、添加/编辑主机时的可搜索分组选择器、备注、操作系统徽章与 SSH 地址快速解析
- **真实 SSH 会话** — 多会话、密码与密钥认证、首次指纹确认与严格主机密钥验证
- **终端 + SFTP** — 带特殊键与代码片段的 PTY 终端，以及 SFTP 浏览、上传和下载
- **加密保险库** — 设备加密凭据、RSA-3072 密钥生成与口令保护的加密备份
- **无账号、无广告、无分析、无云** — 服务器与秘密只留在你的设备上
- **8 种语言** — 英语、波斯语与阿拉伯语 RTL、简体中文、俄语、土耳其语、德语和法语

- **阅读、选择与 Metrics** — 长按在终端内选择文本，可拖动手柄、边缘滚动并使用浮动工具栏；软换行会作为一条命令复制。Read 模式隐藏输入控件、阻止终端写入，并提供搜索、全选和顶部/底部快捷方式；点铅笔返回 Edit。Metrics 在一次按需请求中显示 Linux 版本、内核、架构、运行时间、CPU 拓扑与活动、负载、可用内存、交换空间、根磁盘和网络计数器。
- **会话、片段与命令补全** — 从 Fleet 一键恢复会话、分组主机筛选、搜索与快速连接；在 Toolkit 和终端下方搜索紧凑代码片段并插入/运行；根据当前服务器历史在光标附近补全命令（Settings → Terminal 可关闭，默认开启）；正常 shell 退出（`exit`、`logout` 或 Ctrl+D）会关闭会话，即使 SSH 退出状态在 EOF 后到达，断线仍可重试。
- **全屏终端** — 全屏终端：直接输入、会话切换、两种扩展键盘布局、输出搜索、粘贴审查和双指缩放；有界 VT 屏幕支持 ANSI 颜色、备用屏幕、应用光标键和尺寸调整。Fleet、可搜索 Toolkit、SFTP 面包屑与文件夹搜索、实时外观预览和八种语言均可使用。
- **主题、键盘、保存密码与 SFTP** — 43 个带实时预览的终端主题、完整扩展键盘（F1–F12、粘滞 Ctrl/Alt/Shift 与符号）、可编辑且支持插入/运行的代码片段、保存在加密保险库中的主机密码（默认用户名 `root`），以及带百分比、大小、速度、预计时间和取消功能的 SFTP 上传/下载进度；长按远程文件或文件夹即可复制、移动、重命名或删除
- **默认隐藏 IP** — 主机与会话列表会将地址遮罩为 `*****.89` 并提供眼睛开关；编辑表单与连接仍使用真实地址

## 屏幕截图

<div align="center">

<img src="docs/screenshots/fleet-dark.jpg" width="19%" alt="深色模式下的服务器列表" />
<img src="docs/screenshots/terminal.jpg" width="19%" alt="运行 neofetch 的终端" />
<img src="docs/screenshots/keyboard.jpg" width="19%" alt="带 F1-F12 的附加键盘" />
<img src="docs/screenshots/metrics.jpg" width="19%" alt="服务器指标" />
<img src="docs/screenshots/files.jpg" width="19%" alt="SFTP 文件浏览器" />

<img src="docs/screenshots/sessions-dark.jpg" width="19%" alt="深色模式下的会话工具" />
<img src="docs/screenshots/themes.jpg" width="19%" alt="终端主题选择器" />
<img src="docs/screenshots/terminal-light.jpg" width="19%" alt="浅色主题终端" />
<img src="docs/screenshots/terminal-dracula.jpg" width="19%" alt="Dracula 主题终端" />
<img src="docs/screenshots/snippets.jpg" width="19%" alt="Toolkit 中的代码片段" />

<img src="docs/screenshots/credentials.jpg" width="19%" alt="加密凭据" />
<img src="docs/screenshots/settings.jpg" width="19%" alt="安全、隐藏 IP 与备份设置" />
<img src="docs/screenshots/fleet-light.jpg" width="19%" alt="浅色模式下的服务器列表" />
<img src="docs/screenshots/sessions-light.jpg" width="19%" alt="浅色模式下的会话工具" />

</div>

> 来自 Android 应用的真实截图。服务器地址和主机名已为隐私做模糊处理。

## 概览

Vesper VPS 是一款使用 Kotlin 与 Jetpack Compose 构建的原生应用，用于在 Android 上管理你自己的 VPS 舰队。添加主机、通过 SSH 连接、在终端执行命令、用 SFTP 传输文件、按需查看 Linux 服务器健康状态，并打开本地 TCP 端口转发 — 全部在一个为紧凑手机、平板与低配设备设计的 Material 3 界面中完成。

## 功能

### 舰队与连接

- 主机创建、编辑与删除，支持搜索、收藏、分组、最近排序、备注与 24 种彩色操作系统徽章
- 粘贴 SSH 命令或 URI 快速连接
- 多 SSH 会话，支持密码或 SSH 密钥认证
- 首次连接确认 SHA-256 主机指纹，之后严格验证；密钥变更会被阻止，绝不静默替换
- 明确的重连与重试，带有限指数退避与抖动

### 终端、文件与隧道

- PTY 终端，流式 UTF-8 输出、有限回滚、ANSI 光标/擦除解析、Ctrl/Tab/Esc/方向/功能键、隐藏输入，以及先插入供检查再发送的代码片段
- SFTP 目录浏览、建文件夹、通过 Android Storage Access Framework 上传下载，无需广泛文件权限
- 按需 Linux 健康信息：运行时间、根文件系统、内存、内核与负载，经 SSH 获取
- 绑定 127.0.0.1 的本地 TCP SSH 转发，连接期间可增删

### 保险库、备份与隐私

- 设备加密的可复用密码与私钥、密钥文件导入、RSA-3072 密钥生成与可复制公钥
- 口令保护的认证 ZIP 备份与恢复：主机、凭据、分组与代码片段
- 已知主机管理、可选截图保护、无命令日志的有限活动历史
- 无账号、广告、分析、内嵌 WebView 或云依赖；系统云备份已禁用

### 体验

- 原创薄荷/石油色 Material 3 视觉，浅色、深色与跟随系统
- 手机底部导航；大屏平板导航轨与双栏舰队
- 8 种界面语言，包括波斯语与阿拉伯语 RTL；终端地址与输出保持 LTR
- 活动会话前台服务通知、可选保活与低功耗模式

## 下载

从 [GitHub Releases](https://github.com/frank-vpl/Vesper-VPS/releases/latest) 获取最新签名 APK。Vesper VPS 需要 Android 6.0（API 23）或更高版本。只有一个适用于所有架构的通用 APK — 应用不含原生库。

| 构建 | 适用对象 |
| --- | --- |
| **universal** | 所有 Android 设备 — 你唯一需要的构建 |

> 安装前请用每个版本附带的 SHA-256 校验和验证下载文件。

## 快速开始

1. **下载并安装**[最新版本](https://github.com/frank-vpl/Vesper-VPS/releases/latest)的通用 APK。
2. **添加凭据**：在 Toolkit → Credentials 中添加，或使用临时密码/密钥，然后在 Fleet 中添加主机。
3. **连接并验证** — 首次连接时，先独立核对显示的 SHA-256 主机指纹与你的服务器或服务商一致，再接受。

## 项目状态

Vesper VPS 正在积极公开开发中。终端并非完整 xterm 模拟器，因此不保证高级 curses/TUI 程序。请先用非关键服务器测试，并报告问题时附上 Android 版本与设备型号。

## 从源码构建

要求：JDK 17、Android SDK 平台 37 与 Build Tools 36.0.0。

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

CI 通过 GitHub Actions 构建、测试、签名并发布 — 见 `.github/workflows/android.yml`。

## 技术栈

- **界面** — Kotlin · Jetpack Compose · Material 3
- **SSH** — mwiede JSch 分支 · SFTP · 本地端口转发
- **存储** — Android Keystore · AES-256-GCM 加密保险库
- **构建** — Gradle · GitHub Actions

## 开发者

**Hossein Pira** — Telegram [@h3dev](https://t.me/h3dev) · GitHub [@frank-vpl](https://github.com/frank-vpl) · h3dev.pira@gmail.com

## 许可证

Vesper VPS 是采用 [GNU General Public License v3.0](LICENSE) 的自由软件。第三方组件及其许可证见 [licenses/README.md](licenses/README.md)。
