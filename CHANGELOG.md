# 更新日志 / Changelog

本文件双语并列：每条先中文，再英文。
All entries are bilingual: Chinese first, then English.

版本号对应 `project/app/build.gradle.kts` 的 `versionName`。

---

## [0.7.3-alpha] — 2026-12-20

> 0.3.0–0.7.2 是未单独归档的开发构建；本条目覆盖当前 0.7.3-alpha 的全部变化。
> 0.3.0–0.7.2 were unreleased dev builds; this entry covers everything in 0.7.3-alpha.

### 变更 / Changed

- **界面重做**：深色底 + 荧光绿主色、底部四栏（启动 / 版本 / 下载 / 设置）、版本英雄卡、最近版本列表、实测数据条与推荐卡；体检/降级并入「版本」「设置」页。
  **New UI**: dark surface with lime accent, four-tab bottom bar (Home / Versions / Downloads / Settings), hero version card, recent list, measured stats strip; device check and degrade advisor moved into Versions/Settings.

- **图标包**：接入 IconKitchen 生成的 adaptive icon（mipmap + monochrome），应用内标题使用同一枚 logo。
  **Icon pack**: IconKitchen adaptive icon (mipmap + monochrome) wired into the manifest and reused as the in-app logo.

### 新增 / Added

- **双主题**：设置里可切换「荧光绿 · 暗色」与「PCL · 蓝白」（#1370F3 + 浅灰底），状态栏、卡片、按钮一起换。
  **Two skins**: Settings switches between the lime-dark skin and PCL's blue-on-light palette, including bars and cards.

- **FCL 式下载页**：分类（游戏 / 整合包 / 模组 / 资源包 / 光影 / 链接）、版本搜索、正式版/快照筛选、分页列表；「游戏」分类直接读版本清单并安装，原直链队列收进「链接」。
  **FCL-style downloads**: categories, search, release/snapshot filter and a paged list; the 游戏 tab installs straight from the version manifest, the old URL queue moved under 链接.

### 修复 / Fixed

- **启动闪退隔离**：`GameActivity` 移到独立 `:game` 进程，原生层崩了只会带回启动器，不再整 App 闪退；新增「设置 → 启动日志」，记录 Surface / JVM 每一步。
  **Crash isolation**: GameActivity now runs in `:game`; a native crash no longer takes the launcher down, and Settings → Launch log records each Surface/JVM step.

- `PclRow` 改成真正的 `Row`，任务列表里的 `weight` 不再被当成 Column 的权重。
  **PclRow** is a real Row now, so `weight` inside task rows behaves.

- **离线 / 微软正版登录**：补齐账号登录；修复建窗崩溃，并让崩溃信息直接可读。
  **Offline / Microsoft login**: account sign-in added; window-creation crashes fixed and made readable.

- **下载失败回退**：下载失败或 SHA-1 校验失败时自动换镜像，并改为原子落盘，避免留下半个文件。
  **Download fallback**: failed downloads or SHA-1 mismatches now fall back to the next mirror and write atomically, so no half-written files are left behind.

- **存储权限**：Android 11+ 申请 `MANAGE_EXTERNAL_STORAGE`，存档优先落到 `Android/data`。
  **Storage**: Android 11+ requests `MANAGE_EXTERNAL_STORAGE`; saves go to `Android/data` when available.

- **Surface 交接**：JNI 桥把 Android Surface 交给 `libpojavexec.so`；修正 NDK 27 下 `ANativeWindow_fromSurface` 的头文件与返回类型，并正确解引用 `pojav_environ` 指针。
  **Surface handoff**: the JNI bridge hands the Android Surface to `libpojavexec.so`; fixed the NDK 27 `ANativeWindow_fromSurface` header/return type and the `pojav_environ` pointer dereference.

- **启动日志**：逐个原生库记录加载结果，启动日志里直接显示版本号。
  **Launch log**: records each native library load and shows the app version.

- **CI / 构建**：绕过 `android-actions/setup-android` 的 `sdkmanager tools` 失败；恢复误删的 adaptive icon、Java 17 `universal.tar.xz` 与 `gradle-wrapper.jar`；修复 `MainActivity` 的 `Environment` 导入。CI 使用固定签名密钥（GitHub secrets），debug 包可覆盖升级。
  **CI / build**: bypassed the `sdkmanager tools` failure in `android-actions/setup-android`; restored the accidentally deleted adaptive icons, Java 17 `universal.tar.xz` and `gradle-wrapper.jar`; fixed the `Environment` import in `MainActivity`. CI now signs with a fixed key (GitHub secrets), so debug APKs can be installed over each other.

- **运行时修复**：统一游戏目录（安装写 `Android/data`、启动却查 `filesDir`）；微软登录改为 App 内 WebView 拦截 redirect；下载器补 429 重试上限、Range 200 处理与取消传播；rules 改为最后命中生效；版本排序按数字段比较。
  **Runtime fixes**: one game directory for install/assemble/UI (install wrote `Android/data` while launch read `filesDir`); Microsoft login now uses an in-app WebView to catch the redirect; downloader got a 429 retry cap, Range 200 handling and cancellation propagation; rule matching is last-match-wins; version ordering compares numeric segments.

- **下载修复**：natives jar 的大小改用 classifiers 里的 size（之前误用 artifact 的大小，导致 text2speech 的 natives-linux 报「大小不对」）；清单 JSON 被截断时换源重试并校验 Content-Length；`libraries.minecraft.net` 也走 BMCLAPI maven 镜像。
  **Download fixes**: natives jars now use the classifier size (the artifact size was used before, which made text2speech natives-linux fail with "size mismatch"); a truncated manifest JSON now retries the next source with a Content-Length check; `libraries.minecraft.net` goes through the BMCLAPI maven mirror.

- **本轮补修**：client.jar 也走 BMCLAPI 镜像并校验清单里的 SHA-1/大小（之前 `piston-data.mojang.com` 没映射，且 client 只按「文件非空」判定已存在）；版本 json 改为原子写、下载连接读取完即释放；下载页版本清单增加截断校验与重试；磁盘资源拷贝改临时文件+改名，避免中断留下半截 jar；Surface 销毁时释放 ANativeWindow；令牌过期时登录页会真正弹出，登录页按系统返回键不再退出 App；微软登录 WebView 两条跳转回调都拦截，换令牌期间保持 busy。
  **Fixes in this pass**: client.jar now goes through the BMCLAPI mirror and is verified against the manifest SHA-1/size (previously `piston-data.mojang.com` was unmapped and the client counted as installed if it was merely non-empty); version json writes are atomic and HTTP connections are disconnected after reading; the download page's version manifest got truncation checks and retries; asset copies write to a temp file before renaming so a kill cannot leave a half-written jar; the ANativeWindow is released when the Surface is destroyed; expired tokens now actually open the login screen, system Back on the login screen no longer exits the app; the Microsoft login WebView intercepts both redirect callbacks and stays busy while exchanging the token.

---

## [0.2.0-alpha] — 2026-10-26

### 新增 / Added

- **多文件下载队列**：一次贴多行地址，并发默认 2、上限 8；单条链路切碎不会更快（实测单连接 1.30 MB/s、4 分片 1.24 MB/s、8 分片 1.06 MB/s 且开始吃 429），所以并发对象是「多文件」。
  **Multi-file download queue**: paste several URLs at once, 2 concurrent by default (max 8). Splitting one stream is *not* faster here (measured: 1.30 MB/s single, 1.24 MB/s at 4 segments, 1.06 MB/s at 8 and hitting 429), so concurrency is applied across files.

- **换源链**：主源失败或 SHA-1 对不上时自动换下一个源，失败次数多的源排到后面。
  **Mirror chain**: falls back to the next mirror on failure or hash mismatch; flaky mirrors sink to the bottom.

- **429 自适应并发**：撞到限流就把并发减半，连续 8 个文件成功再 +1，避免在阈值附近抖动。
  **Adaptive concurrency**: halved on 429/503, +1 after 8 consecutive successes, so it does not oscillate around the limit.

- **下载页支持队列**：多行输入（`URL` 或 `URL SHA-1`）、总进度、瞬时速度、逐任务状态。
  **Queue UI**: multi-line input (`URL` or `URL SHA-1`), overall progress, live speed, per-task status.

### 修复 / Fixed

- `:app` 拿不到 `okhttp` 类型（`implementation` → `api`，并补 `HttpDownloader.create` 工厂），CI 的 `compileDebugKotlin` 因此失败过。
  `:app` could not see `okhttp` types (`implementation` → `api`, plus a `HttpDownloader.create` factory); this is what broke CI's `compileDebugKotlin`.

- 默认堆会开到 3686 MB：渲染距离不再参与堆计算，默认堆固定为机型实测基线 2048 MB，只在有运行时证据（young GC 回收率 < 10%）时才由降级阶梯抬一档。
  Default heap used to reach 3686 MB. Render distance no longer affects heap; the default is now the measured 2048 MB baseline, and only runtime evidence (young-GC reclaim < 10%) may raise it, one step at a time.

### 工程 / Tooling

- GitHub Actions 两个 job：`纯逻辑自检` 与 `打 Debug APK`，产物 `PCLA-debug`。
  Two CI jobs: `纯逻辑自检` (pure-logic self-test) and `打 Debug APK`; artifact `PCLA-debug`.

---

## [0.1.0-alpha] — 2026-10-25

### 新增 / Added

- **设备探测**：EGL14 离屏上下文读 `GL_RENDERER` / `GL_VERSION`，不打扰界面。
  **Device probe**: reads `GL_RENDERER` / `GL_VERSION` via an off-screen EGL14 context, without touching the UI.
- **档位决策**：按 SoC / GPU / 内存给出默认堆、渲染距离与版本推荐（8 GB 天玑 700：堆 2048 MB、RD 4、首选 1.16.5）。
  **Tuning**: derives heap, render distance and version ranking from SoC / GPU / RAM (8 GB Dimensity 700: heap 2048 MB, RD 4, 1.16.5 first).
- **GC 日志分析**：解析 `-Xlog:gc`，输出 STW 次数、p50/p95/p99、停顿占比与簇。
  **GC log analysis**: parses `-Xlog:gc` into STW count, p50/p95/p99, pause share and clusters.
- **降级阶梯**：掉帧时先降渲染距离，缩堆只在内存吃紧时发生。
  **Degrade ladder**: lowers render distance first; heap is shrunk only under memory pressure.
- **PCL 风格 UI**：蓝色主题、标题栏胶囊页签、圆角 3/6，照桌面版 XAML 的尺寸还原。
  **PCL-style UI**: blue theme, capsule tabs, 3/6 dp radii, sizes taken from the desktop XAML.
- **下载模块 v0.1**：< 10 MB 单连接、10–60 MB 4 分片、> 60 MB 动态加片，线程数可配置并夹取 1–16。
  **Download module v0.1**: single connection below 10 MB, 4 segments for 10–60 MB, dynamic above 60 MB; thread count configurable and clamped to 1–16.
- **网络诊断**：拦内网 IP（10/172.16–31/192.168）与 169.254 链路本地地址，并给出人话解释。
  **Network guard**: flags private ranges (10/172.16–31/192.168) and link-local 169.254 with a human explanation.
- **SHA-1 校验**：不匹配时保留坏文件、暂停，并提供删除 / 查看真实 URL / 强行继续三个选项。
  **SHA-1 verification**: on mismatch the bad file is kept and the transfer stops, offering delete / show real URL / force continue.

### 修复 / Fixed

- 自检从 24 项扩到 33 项：并发排序、`p95` 计算、并发标记周期不得计入 STW 等。
  Self-test grew from 24 to 33 checks: ranking, `p95`, and the rule that concurrent-mark cycles must not count as STW.

---

## [0.0.1] — 2026-10-25

- 仓库建立，AGPL-3.0 协议，GitHub Actions 首次构建。
  Repository created under AGPL-3.0; first GitHub Actions build.
