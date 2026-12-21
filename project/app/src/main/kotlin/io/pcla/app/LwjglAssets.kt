package io.pcla.app

import android.content.Context
import io.pcla.core.launch.AndroidRuntime
import io.pcla.core.launch.AwtRuntime
import java.io.File

/**
 * Copy the jars and .so files from assets/lwjgl/3.3.3 into the game dir, replacing the x86_64
 * LWJGL set from the manifest. arm64 only; copying is cached by size, so re-entering the game
 * doesn't rewrite 4.7MB each time.
 */
object LwjglAssets {

    data class Installed(val jars: List<String>, val nativesDir: String, val copied: Int)

    fun install(context: Context, root: File): Installed {
        val out = File(root, AndroidRuntime.BUNDLE_DIR)
        val natives = File(out, "natives").apply { mkdirs() }
        var copied = 0

        AndroidRuntime.JARS.forEach { name ->
            if (copyAssetIfNeeded(context, "${AndroidRuntime.BUNDLE_DIR}/$name", File(out, name))) copied++
        }
        AndroidRuntime.NATIVES.forEach { name ->
            val target = File(natives, name)
            if (copyAssetIfNeeded(context, "${AndroidRuntime.BUNDLE_DIR}/natives/$name", target)) copied++
            target.setExecutable(true, false)
        }
        val cacio = File(root, AwtRuntime.BUNDLE_DIR).apply { mkdirs() }
        AwtRuntime.JARS.forEach { name ->
            if (copyAssetIfNeeded(context, "${AwtRuntime.BUNDLE_DIR}/$name", File(cacio, name))) copied++
        }
        return Installed(
            AndroidRuntime.JARS.map { File(out, it).absolutePath } + AwtRuntime.JARS.map { File(cacio, it).absolutePath },
            natives.absolutePath,
            copied,
        )
    }

    /**
     * Copy one asset unless the target already has the full asset length.
     *
     * Writes to a .part file first: if the process is killed mid-copy, the truncated file is not
     * mistaken for a complete jar on the next launch (before, an existing file of any size was
     * accepted, so one interrupted copy broke the classpath until the app data was cleared).
     */
    private fun copyAssetIfNeeded(context: Context, asset: String, target: File): Boolean {
        val want = runCatching {
            context.assets.open(asset).use { it.available().toLong() }
        }.getOrDefault(-1L)
        if (target.isFile && want > 0 && target.length() == want) return false

        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".part")
        tmp.delete()
        context.assets.open(asset).use { input -> tmp.outputStream().use { input.copyTo(it) } }
        val actual = tmp.length()
        if (want > 0 && actual != want) {
            tmp.delete()
            error("asset 拷贝不完整：$asset 期望 $want 字节，实际 $actual")
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        return true
    }
}
