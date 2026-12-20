// PCLA Surface Bridge (arm64 only): hand the Android Surface to Pojav's native window.
//
// libpojavexec.so owns the real `pojav_environ` struct. Only its first field is needed here:
//   struct pojav_environ_s { struct ANativeWindow* pojavWindow; ... };
// Mirror just that field instead of guessing the rest of the layout.
#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <stdio.h>
#include <string.h>

#define TAG "PclaSurface"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

typedef struct {
    ANativeWindow* pojavWindow;
} pojav_environ_t;

static pojav_environ_t* g_pojav_environ = NULL;

// libpojavexec exports `struct pojav_environ_s *pojav_environ;` — an 8-byte pointer variable.
// dlsym() returns the address of that variable, so dereference it once to reach the struct.
static pojav_environ_t* find_pojav_environ(void) {
    if (g_pojav_environ) return g_pojav_environ;

    void* h = dlopen("libpojavexec.so", RTLD_NOW | RTLD_NOLOAD);
    if (!h) {
        LOGE("dlopen libpojavexec.so: %s", dlerror());
        return NULL;
    }

    const char* syms[] = {
        "pojav_environ",
        "_pojav_environ",
        "g_pojav_environ",
        "_g_pojav_environ",
    };
    pojav_environ_t* env = NULL;
    for (size_t i = 0; i < sizeof(syms) / sizeof(syms[0]); i++) {
        void* p = dlsym(h, syms[i]);
        if (p) {
            env = *(pojav_environ_t**) p;
            LOGI("找到 %s: %p", syms[i], (void*) env);
            break;
        }
    }
    if (!env) {
        LOGE("找不到 pojav_environ（libpojavexec.so 还没加载？）");
    }
    dlclose(h);
    g_pojav_environ = env;
    return env;
}

// Never fail the library load just because libpojavexec is not loaded yet: the launcher UI may
// touch SurfaceBridge before GameActivity loads the Pojav libraries. Resolve lazily in install().
JNIEXPORT jint JNICALL
JNI_OnLoad(JavaVM* vm, void* reserved) {
    (void) vm;
    (void) reserved;

    if (find_pojav_environ()) {
        LOGI("JNI_OnLoad 成功，pojav_environ=%p", (void*) g_pojav_environ);
    } else {
        LOGI("JNI_OnLoad：libpojavexec 尚未加载，稍后再找 pojav_environ");
    }
    return JNI_VERSION_1_6;
}

// install(surface): set pojav_environ->pojavWindow to ANativeWindow_fromSurface
JNIEXPORT jint JNICALL
Java_io_pcla_app_SurfaceBridge_install(JNIEnv* env, jobject thiz, jobject surface) {
    (void) thiz;

    if (!surface) {
        return -3;  // Surface is NULL
    }
    if (!find_pojav_environ()) {
        return -4;  // libpojavexec not loaded yet / pojav_environ not found
    }

    // ANativeWindow_fromSurface() returns an owned ANativeWindow*; uninstall() releases it.
    ANativeWindow* win = ANativeWindow_fromSurface(env, surface);
    if (!win) {
        LOGE("ANativeWindow_fromSurface 失败");
        return -5;
    }

    g_pojav_environ->pojavWindow = win;
    LOGI("✓ Surface 已交给 libpojavexec.so，pojavWindow=%p", (void*) win);
    return 0;
}

// uninstall(): release the ANativeWindow we handed over
JNIEXPORT jint JNICALL
Java_io_pcla_app_SurfaceBridge_uninstall(JNIEnv* env, jobject thiz) {
    (void) env;
    (void) thiz;

    if (!find_pojav_environ()) {
        return -1;  // Not initialized
    }
    if (!g_pojav_environ->pojavWindow) {
        return -2;  // No window to release
    }

    ANativeWindow_release(g_pojav_environ->pojavWindow);
    g_pojav_environ->pojavWindow = NULL;

    LOGI("✓ ANativeWindow 已释放");
    return 0;
}

// probe(): report what we found
JNIEXPORT jstring JNICALL
Java_io_pcla_app_SurfaceBridge_probe(JNIEnv* env, jobject thiz) {
    (void) thiz;
    char buf[512];

    if (!find_pojav_environ()) {
        snprintf(buf, sizeof(buf), "pojav_environ 未找到（libpojavexec.so 还没加载？）");
    } else {
        snprintf(buf, sizeof(buf), "pojav_environ=%p, pojavWindow=%p",
                 (void*) g_pojav_environ, (void*) g_pojav_environ->pojavWindow);
    }

    return (*env)->NewStringUTF(env, buf);
}
