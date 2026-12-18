# Surface Bridge 修复（方案 B）

## 目标
把 Android Surface 交给 Pojav 的 native_window 字段，解决跨进程 Surface 交接问题。

## 修改内容
1. `surface_bridge.c`：新的 JNI 桥，直接访问 pojav_environ->native_window
2. `CMakeLists.txt`：只编译 arm64-v8a（天玑 700）

## 实现原理
- JNI_OnLoad：在 libpojavexec.so 加载后，通过 dlsym 找到 pojav_environ
- install(surface)：用 ANativeWindow_fromSurface(env, surface) 获取 ANativeWindow，赋值给 pojav_environ->native_window

## 编译
```bash
cd project
./gradlew :app:assembleDebug
```

## 测试
1. 打开 App → 启动页
2. 点「① 下载并解压」（安装 1.16.5）
3. 点「实验·同进程启动」
4. 看日志里是否有：
   - "JNI_OnLoad 成功，pojav_environ=0x..."
   - "✓ Surface 已交给 libpojavexec.so，native_window=0x..."

5. 如果失败，查看 logcat 标签 "PclaSurface" 或 "PclaTest"
   - "找不到 pojav_environ" → 符号名不对
   - "ANativeWindow_fromSurface 失败" → Surface 为空或环境问题
   - "JNI_OnLoad 失败" → libpojavexec.so 没加载

## 可能的问题
1. pojav_environ 符号名不对 → 需要更新 surface_bridge.c 中的符号列表
2. 结构体定义不对 → 需要调整 pojav_environ_t 的字段
3. 权限问题 → 确保 libpojavexec.so 已加载

## 下一步
如果测试成功，更新 VERIFY.md，把 Surface 交接标记为"已验证"。
