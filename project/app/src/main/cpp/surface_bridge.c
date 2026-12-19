// PCLA Surface Bridge (arm64 only): hand Android Surface to Pojav's native_window
//
// Strategy: find pojav_environ global, set its native_window field to ANativeWindow.
// No X86 support, no complex logic, just one file.
#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <android/native_window.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

#define TAG "PclaSurface"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

// Pojav's global environment (guessed from PojavLauncher source)
typedef struct {
    void* native_window;   // ANativeWindow*
    void* other_fields[10];
} pojav_environ_t;

// Global pointer to pojav_environ (will be set by JNI_OnLoad)
static pojav_environ_t* g_pojav_environ = NULL;

// Find pojav_environ via dlsym on libpojavexec.so
static pojav_environ_t* find_pojav_environ(void) {
    void* h = dlopen("libpojavexec.so", RTLD_NOW | RTLD_NOLOAD);
    if (!h) {
        LOGE("dlopen libpojavexec.so: %s", dlerror());
        return NULL;
    }

    // Try common symbol names
    const char* syms[] = {
        "pojav_environ",
        "_pojav_environ",
        "g_pojav_environ",
        "_g_pojav_environ",
    };

    for (size_t i = 0; i < sizeof(syms) / sizeof(syms[0]); i++) {
        void* p = dlsym(h, syms[i]);
        if (p) {
            LOGI("找到 pojav_environ: %s", syms[i]);
            return (pojav_environ_t*)p;
        }
    }

    LOGE("找不到 pojav_environ，尝试的符号：%s", syms[0]);
    dlclose(h);
    return NULL;
}

// JNI_OnLoad: insert our library before libpojavexec.so so dlsym finds it first
JNIEXPORT jint JNICALL
JNI_OnLoad(JavaVM* vm, void* reserved) {
    (void)reserved;

    // Find pojav_environ in libpojavexec.so (which is already loaded by the app)
    g_pojav_environ = find_pojav_environ();
    if (!g_pojav_environ) {
        LOGE("JNI_OnLoad 失败：找不到 pojav_environ");
        return JNI_ERR;
    }

    LOGI("JNI_OnLoad 成功，pojav_environ=%p", g_pojav_environ);
    return JNI_VERSION_1_6;
}

// install(surface): set native_window to ANativeWindow_fromSurface
JNIEXPORT jint JNICALL
Java_io_pcla_app_SurfaceBridge_install(JNIEnv* env, jclass clazz, jobject surface) {
    (void)clazz;

    if (!g_pojav_environ) {
        return -4;  // JNI_OnLoad not called
    }

    if (!surface) {
        return -3;  // Surface is NULL
    }

    // Get ANativeWindow from Surface (Android NDK API)
    // In NDK 27+, ANativeWindow_fromSurface returns int (token)
    int token = ANativeWindow_fromSurface(env, surface);
    if (token <= 0) {
        LOGE("ANativeWindow_fromSurface 失败: token=%d", token);
        return -5;
    }

    // Convert token to ANativeWindow* (NDK 27+)
    // The token is actually a pointer value, just cast it back
    ANativeWindow* win = (ANativeWindow*)token;

    // Acquire ANativeWindow* (keep ref)
    ANativeWindow_acquire(win);

    // Assign to pojav_environ->native_window
    g_pojav_environ->native_window = win;

    LOGI("✓ Surface 已交给 libpojavexec.so，native_window=%p", win);
    return 0;
}

// uninstall(): release ANativeWindow
JNIEXPORT jint JNICALL
Java_io_pcla_app_SurfaceBridge_uninstall(JNIEnv* env, jclass clazz) {
    (void)env;
    (void)clazz;

    if (!g_pojav_environ) {
        return -1;  // Not initialized
    }

    if (!g_pojav_environ->native_window) {
        return -2;  // No window to release
    }

    ANativeWindow_release(g_pojav_environ->native_window);
    g_pojav_environ->native_window = NULL;

    LOGI("✓ ANativeWindow 已释放");
    return 0;
}

// probe(): report what we found
JNIEXPORT jstring JNICALL
Java_io_pcla_app_SurfaceBridge_probe(JNIEnv* env, jclass clazz) {
    (void)clazz;
    char buf[512];
    buf[0] = 0;

    if (!g_pojav_environ) {
        snprintf(buf, sizeof(buf), "pojav_environ 未找到（JNI_OnLoad 未调用）");
    } else {
        snprintf(buf, sizeof(buf), "pojav_environ=%p, native_window=%p",
                 g_pojav_environ, g_pojav_environ->native_window);
    }

    return (*env)->NewStringUTF(env, buf);
}
