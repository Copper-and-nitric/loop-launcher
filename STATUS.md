# PCLA Surface Bridge 修复状态

## 当前时间
2026-12-18（离开前）

## 已完成
1. ✅ 创建 `surface_bridge.c`：JNI 桥接代码（arm64-only）
2. ✅ 创建 `build.sh`：本地编译脚本
3. ✅ 修改 `CMakeLists.txt`：只编译 arm64-v8a
4. ✅ 修改 `.github/workflows/build.yml`：CI 中添加编译步骤
5. ✅ 创建 `SURFACE_BRIDGE_FIX.md`：测试说明文档

## 待完成
1. ⏳ 编译 `libpcla_surface.so`
2. ⏳ 推送代码到 GitHub
3. ⏳ 在真机测试 Surface 交接
4. ⏳ 更新 `VERIFY.md`，标记 Surface 交接为"已验证"

## 下一步操作
1. **编译 .so**：
   ```bash
   cd project/app/src/main/cpp
   ./build.sh
   ```

2. **推送代码**：
   ```bash
   git push origin master
   ```

3. **测试**：
   - 打开 App → 启动页
   - 点「① 下载并解压」（安装 1.16.5）
   - 点「实验·同进程启动」
   - 看 logcat 标签 "PclaSurface"：
     - 成功：`✓ Surface 已交给 libpojavexec.so，native_window=0x...`
     - 失败：`找不到 pojav_environ` / `JNI_OnLoad 失败` / `ANativeWindow_fromSurface 失败`

## 文件清单
- `project/app/src/main/cpp/surface_bridge.c`（新建）
- `project/app/src/main/cpp/build.sh`（新建）
- `project/app/src/main/cpp/CMakeLists.txt`（修改：只编译 arm64）
- `project/app/src/main/cpp/test_pojav.c`（新建，调试用）
- `.github/workflows/build.yml`（修改：添加编译步骤）
- `project/docs/SURFACE_BRIDGE_FIX.md`（新建）

## 技术细节
- **方案**：方案 B（arm64-only，直接访问 pojav_environ->native_window）
- **原理**：JNI_OnLoad 找到 pojav_environ，install(surface) 用 ANativeWindow_fromSurface 赋值
- **架构**：只支持 arm64-v8a（天玑 700）

## 已提交但未推送的 commit
1. `3522ca2` - feat(sdk): 在 CI 中编译 surface_bridge.so (方案 B)
2. `0d408a1` - feat(sdk): 添加本地编译脚本 build.sh

## 注意事项
- Token 已移除，避免安全风险
- 推送失败是因为网络问题（GnuTLS recv error / 连接失败）
- 需要手动推送代码

## 联系方式
- GitHub: Copper-and-nitric
- Gitee: copper-and-nitric-acid
