# 存储权限修复（Android 11+）

## 问题
- 下载失败，存档无法保存到外部存储
- 当前使用 `context.filesDir`（私有目录 `/data/data/io.pcla.app/`）
- 用户希望存档保存在 `/storage/emulated/0/Android/data/io.pcla.app/`

## 修复内容

### 1. AndroidManifest.xml
添加 `MANAGE_EXTERNAL_STORAGE` 权限：
```xml
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE"
    tools:ignore="ScopedStorage" />
```

### 2. MainActivity.kt
添加权限请求逻辑：
- Android 11+：请求 `MANAGE_EXTERNAL_STORAGE`（系统设置界面）
- Android 6-10：请求 `READ_EXTERNAL_STORAGE`
- 权限被拒绝时降级到私有目录

### 3. GameInstaller.kt
修改存储路径逻辑：
```kotlin
// 优先使用外部存储（Android/data），失败时降级到私有目录
val root = try {
    val externalDir = File(context.getExternalFilesDir("game")?.absolutePath ?: "",
                           "game").apply { mkdirs() }
    if (externalDir.exists()) {
        externalDir
    } else {
        // 降级：使用私有目录作为备份
        File(context.filesDir, "game").apply { mkdirs() }
    }
} catch (e: Exception) {
    // 权限异常时降级到私有目录
    File(context.filesDir, "game").apply { mkdirs() }
}
```

## 权限流程

1. **App 启动时**：
   - Android 11+ → 弹出系统设置界面请求 `MANAGE_EXTERNAL_STORAGE`
   - Android 6-10 → 弹出系统权限对话框请求 `READ_EXTERNAL_STORAGE`

2. **用户授权后**：
   - 存档保存到 `/storage/emulated/0/Android/data/io.pcla.app/game/`
   - 下载文件也优先保存在这里

3. **权限被拒绝**：
   - 降级到私有目录 `/data/data/io.pcla.app/files/game/`
   - 日志提示：`⚠️ 存储权限被拒绝，存档将保存到私有目录`

## 目录结构

### 授权后
```
/storage/emulated/0/Android/data/io.pcla.app/
├── game/                    ← 游戏文件、存档
│   ├── versions/           ← 版本目录
│   ├── assets/             ← 资源文件
│   └── saves/              ← 存档（未来）
└── files/
    └── crash/              ← 崩溃日志（私有）
```

### 未授权
```
/data/data/io.pcla.app/
├── files/
│   ├── game/               ← 游戏文件、存档（降级）
│   └── crash/              ← 崩溃日志
└── cache/
```

## 测试步骤

1. 卸载旧版本 App
2. 安装新版本
3. 首次启动时，Android 11+ 会弹出设置界面，点击「全部允许」
4. 返回 App，尝试下载游戏
5. 检查 `/storage/emulated/0/Android/data/io.pcla.app/` 是否有文件

## 注意事项

1. **MANAGE_EXTERNAL_STORAGE** 是危险权限，需要用户手动授权
2. 授权后，App 可以访问整个外部存储，但建议只读写自己的 `Android/data` 目录
3. 降级机制保证未授权时也能正常使用（只是存档在私有目录）
4. 崩溃日志始终保存在私有目录，避免权限问题

## 下一步

- [ ] 测试权限请求流程
- [ ] 测试下载是否成功
- [ ] 测试存档是否保存到外部存储
- [ ] 更新 README 说明存储路径
