package online.fujinet.go.channelf

import android.content.Context
import java.io.File

/**
 * Puts FujiNet's files where the native side expects them, under
 * filesDir/channelf/fujinet:
 *
 *  - data/ belongs to the app: a new version replaces it whole, or an update
 *    would run new firmware on old web pages.
 *  - fnconfig.ini and SD/ belong to the user: only what is missing is added.
 *
 * A device that loses power while fnconfig.ini is written can be left with an
 * empty or a cut one. Without its [BOIP] section FujiNet waits on a serial port
 * and the console never reaches it, so such a file is put back as new.
 */
class RuntimeInstaller(private val context: Context) {

    fun install(): File {
        val root = File(context.filesDir, "channelf")
        val fujinet = File(root, "fujinet")
        val config = File(fujinet, "fnconfig.ini")
        if (config.isFile && "[BOIP]" !in config.readText()) config.delete()
        val stamp = File(fujinet, ".installed")
        @Suppress("DEPRECATION")
        val version = context.packageManager.getPackageInfo(context.packageName, 0)
            .let { "${it.versionName} ${it.lastUpdateTime} ${BuildConfig.FUJINET_COMMIT}" }
        if (config.isFile && stamp.isFile && stamp.readText() == version) return root

        val data = File(fujinet, "data")
        val fresh = File(fujinet, "data.new")
        fresh.deleteRecursively()
        copy("fujinet/data", fresh, replace = true)
        data.deleteRecursively()
        check(fresh.renameTo(data)) { "cannot install FujiNet's files" }
        copy("fujinet/fnconfig.ini", config, replace = false)
        // Empty: all FujiNet puts there is a marker file, and CONFIG takes a
        // minute to give up on that when it is opened as a cartridge.
        File(fujinet, "SD").mkdirs()
        stamp.writeText(version)
        return root
    }

    private fun copy(asset: String, dest: File, replace: Boolean) {
        val children = context.assets.list(asset).orEmpty()
        if (children.isNotEmpty()) {
            dest.mkdirs()
            children.forEach { copy("$asset/$it", File(dest, it), replace) }
        } else if (replace || !dest.exists()) {
            // An empty directory looks like a missing file here, and packages
            // hold none: anything else that fails is a real fault.
            val input = try { context.assets.open(asset) } catch (_: java.io.FileNotFoundException) { return }
            dest.parentFile?.mkdirs()
            input.use { from -> dest.outputStream().use { from.copyTo(it); if (asset.endsWith(".ini")) it.fd.sync() } }
        }
    }
}
