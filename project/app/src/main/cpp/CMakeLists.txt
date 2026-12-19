cmake_minimum_required(VERSION 3.22.1)
project(pcla_surface C)

# Find ByteHook library (from Gradle dependencies)
find_package(bytehook REQUIRED CONFIG)

# Only arm64-v8a (天玑 700 支持的架构)
add_library(pcla_surface SHARED surface_bridge.c native_env.c)

# JNI headers only; do not link libpojavexec — that .so must be opened by the system dlopen,
# linking it directly would bind same-named symbols at process start.
target_link_libraries(pcla_surface
    log
    bytehook::bytehook
)
