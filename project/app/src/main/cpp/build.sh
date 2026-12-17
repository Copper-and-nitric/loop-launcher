#!/bin/bash
# 编译 surface_bridge.so (arm64-v8a)
# 使用方法：
#   1. 安装 NDK：ANDROID_NDK_HOME=/path/to/ndk
#   2. 运行：./build.sh

set -e

# 默认 NDK 路径
NDK_HOME=${ANDROID_NDK_HOME:-$HOME/Android/Sdk/ndk/27.0.12077973}

if [ ! -d "$NDK_HOME" ]; then
    echo "错误：找不到 NDK，请设置 ANDROID_NDK_HOME"
    echo "示例：ANDROID_NDK_HOME=$HOME/Android/Sdk/ndk/27.0.12077973 ./build.sh"
    exit 1
fi

echo "使用 NDK：$NDK_HOME"

# 创建 build 目录
mkdir -p build
cd build

# 使用 CMake 编译 arm64-v8a
cmake -DCMAKE_TOOLCHAIN_FILE=$NDK_HOME/build/cmake/android.toolchain.cmake \
      -DANDROID_ABI=arm64-v8a \
      -DANDROID_PLATFORM=android-26 \
      ..

# 编译
cmake --build . --config Debug

# 检查产物
if [ -f "libpcla_surface.so" ]; then
    echo "✓ 编译成功：project/app/src/main/cpp/build/libpcla_surface.so"
    ls -lh libpcla_surface.so
else
    echo "✗ 编译失败"
    exit 1
fi
