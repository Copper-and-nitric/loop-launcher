// Test program: find pojav_environ in libpojavexec.so
#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <string.h>
#include <unistd.h>

#define TAG "PclaTest"

typedef struct {
    void* native_window;
    void* other_fields[10];
} pojav_environ_t;

int main(void) {
    void* h = dlopen("libpojavexec.so", RTLD_NOW | RTLD_NOLOAD);
    if (!h) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "dlopen failed: %s", dlerror());
        return 1;
    }

    const char* syms[] = {
        "pojav_environ",
        "_pojav_environ",
        "g_pojav_environ",
        "_g_pojav_environ",
    };

    for (size_t i = 0; i < sizeof(syms) / sizeof(syms[0]); i++) {
        void* p = dlsym(h, syms[i]);
        if (p) {
            __android_log_print(ANDROID_LOG_INFO, TAG, "找到 %s: %p", syms[i], p);

            // Try to read native_window (offset 0)
            pojav_environ_t* env = (pojav_environ_t*)p;
            __android_log_print(ANDROID_LOG_INFO, TAG, "  native_window=%p", env->native_window);

            // Try to read other fields
            for (int j = 0; j < 10; j++) {
                __android_log_print(ANDROID_LOG_INFO, TAG, "  other_fields[%d]=%p", j, env->other_fields[j]);
            }
        }
    }

    dlclose(h);
    return 0;
}
