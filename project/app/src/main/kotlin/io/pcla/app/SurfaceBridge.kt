package io.pcla.app

import android.view.Surface

/**
 * Hand the Android Surface to the bundled libpojavexec.so.
 *
 * Native side: src/main/cpp/surface_bridge.c finds `pojav_environ` in libpojavexec.so with
 * dlsym and writes `ANativeWindow_fromSurface(surface)` into its `pojavWindow` field.
 * The JNI method names must stay in sync with Java_io_pcla_app_SurfaceBridge_install/probe.
 */
object SurfaceBridge {
    init {
        System.loadLibrary("pcla_surface")
    }

    private external fun install(surface: Surface): Int
    private external fun uninstall(): Int
    private external fun probe(): String

    /** Which Surface entry points libpojavexec.so has, for the self-check card. */
    fun describe(): String = runCatching { probe() }.getOrElse { "加载失败：${it.message}" }

    /**
     * null means success; otherwise a Chinese-language reason.
     *
     * Always goes through the C guard: the native side checks `pojav_environ` before writing
     * `pojavWindow`, so "library loaded but pojav_environ not found" becomes a readable error
     * instead of a SIGSEGV that takes the whole :game process down.
     */
    fun attach(surface: Surface): String? {
        return when (val r = runCatching { install(surface) }.getOrElse { -99 }) {
            0 -> null
            -3 -> "Surface 还没准备好"
            -4 -> "libpojavexec.so 还没加载，或找不到 pojav_environ（先加载原生库再交接）"
            -5 -> "ANativeWindow_fromSurface 失败：Surface 已失效？"
            -99 -> "调用 native 时崩了，见 logcat（tag PclaSurface）"
            else -> "native 返回 $r"
        }
    }

    /** Release the ANativeWindow we handed over when the Surface goes away; null means done (or nothing held). */
    fun detach(): String? {
        return when (val r = runCatching { uninstall() }.getOrElse { -99 }) {
            0, -1, -2 -> null
            -99 -> "释放 native window 时崩了，见 logcat（tag PclaSurface）"
            else -> "native 返回 $r"
        }
    }
}
