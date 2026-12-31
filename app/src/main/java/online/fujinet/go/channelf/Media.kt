package online.fujinet.go.channelf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.WorkerThread
import java.io.File
import java.util.zip.ZipInputStream
import online.fujinet.go.channelf.core.Native
import online.fujinet.go.channelf.ui.BIOS_NONE

/** Files the user picks: copied in, then used from there. */
object Media {
    private const val MAX = 64L * 1024 * 1024
    const val MAX_CART = 256 * 1024 - 1                  // the session's own limit
    private const val MIN_CART = 16
    private val EXTENSIONS = listOf("bin", "chf")

    class Cart(val name: String, val image: ByteArray)

    private fun cartFolder(context: Context) = File(context.filesDir, "channelf/carts").apply { mkdirs() }

    /** Cartridges opened before, newest first. */
    fun carts(context: Context): List<File> =
        cartFolder(context).listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()

    fun remove(cart: File) { cart.delete() }

    fun openFile(context: Context, file: File) = play(keepCart(file, cartFolder(context)))

    /** Takes in a BIOS, or plays a cartridge. Either may be in a zip. */
    @WorkerThread
    fun open(context: Context, uri: Uri) = withCopy(context, uri) { copy ->
        if (Native.isRom(copy.path)) importBios(listOf(copy)) else play(keepCart(copy, cartFolder(context)))
    }

    /** The BIOS page's: several files, and nothing else will do. */
    @WorkerThread
    fun openBios(context: Context, uris: List<Uri>) {
        var got = false
        val said = ArrayList<String>()
        for (uri in uris) withCopy(context, uri) { copy ->
            Native.romImport(copy.path).let { got = got || it.startsWith("+"); said += it.drop(1) }
        }
        biosDone(got, said)
    }

    private fun importBios(files: List<File>): Boolean {
        val lines = files.map { Native.romImport(it.path) }
        val got = lines.any { it.startsWith("+") }
        biosDone(got, lines.map { it.drop(1) })
        return got
    }

    /** Says what came of it, and starts what waited for it. */
    @WorkerThread
    private fun biosDone(got: Boolean, said: List<String>) {
        val whole = Native.haveBios() || Native.getInt("bios", 0) == BIOS_NONE
        Session.say(said.distinct().joinToString("\n").replace(" Takes effect at the next power cycle (Reset to CONFIG).", "") + if (got && !whole) "\nThe BIOS needs the other half too: see BIOS in the Settings" else "")
        if (!got) return
        val waiting = Session.waiting.value
        if (waiting != null && whole && !Native.cartNeedsBios(waiting.path)) play(waiting) else Session.restartNow()
    }

    /** Where files may be put from outside, for a device without a file picker. */
    fun dropFolder(context: Context): File? = context.getExternalFilesDir(null)

    /** Takes in what is in the drop folder: a BIOS, and cartridges for the list or the SD. A single one is played. */
    @WorkerThread
    fun importLeft(context: Context, toSd: Boolean = false): Boolean {
        val files = dropFolder(context)?.listFiles()?.filter { it.isFile }.orEmpty()
        val (roms, others) = files.partition { Native.isRom(it.path) }
        val bios = roms.isNotEmpty() && importBios(roms)
        if (bios) roms.forEach(::remove)                    // the app has its own copy now
        val carts = others.mapNotNull { file ->
            runCatching { if (toSd) keepOnSd(context, file) else keepCart(file, cartFolder(context)).path }.getOrNull()?.also { remove(file) }
        }
        if (carts.size == 1 && !toSd) play(File(carts[0]))
        else if (carts.isNotEmpty()) Session.say("${carts.size} found: " + if (toSd) "on the SD host, for CONFIG to boot" else "under Cartridges")
        if (carts.isNotEmpty()) Session.changed()
        return bios || carts.isNotEmpty()
    }

    /** A Videocart without a BIOS waits for one, and the BIOS page opens. */
    @WorkerThread
    fun play(cart: File) {
        cart.setLastModified(System.currentTimeMillis())
        if (Native.cartNeedsBios(cart.path)) {
            if (Native.getInt("bios", 0) == BIOS_NONE) Session.say("This Videocart needs the BIOS, which is set to None in the Settings")
            else Session.waitForBios(cart)
        } else Session.insertNow(cart.path)
    }

    /** Copies the cartridge that [file] is, or holds, into [folder]. */
    fun keepCart(file: File, folder: File, problem: (ByteArray) -> String? = Native::cartProblem): File =
        cartIn(file, problem).let { cart -> File(folder, safeName(cart.name)).apply { writeBytes(cart.image) } }

    /** What cannot run is refused here, before it is played. From a zip: the
     *  first file named like a cartridge that is one, or that claims the
     *  FujiNet. Nothing else in it will do: a text file could pass for a game. */
    fun cartIn(file: File, problem: (ByteArray) -> String?): Cart {
        fun extension(name: String) = name.substringAfterLast('.', "").lowercase()
        fun named(name: String, image: ByteArray) = extension(name) in EXTENSIONS || isApp(image)
        if (!isZip(file)) {
            val image = if (file.length() in MIN_CART..MAX_CART) file.readBytes() else ByteArray(0)
            check(image.isNotEmpty() && named(file.name, image)) { "${file.name} is not a Channel F cartridge" }
            problem(image)?.let { error("${file.name}: $it") }
            return Cart(file.nameWithoutExtension + ".bin", image)
        }
        val image = zipped(file).firstOrNull { it.second.size >= MIN_CART && named(it.first, it.second) && problem(it.second) == null }
            ?.second ?: error("There is no Channel F cartridge in ${file.name}")
        return Cart(file.nameWithoutExtension + ".bin", image)
    }

    /** Copies it to FujiNet's SD card, if the FujiNet cartridge could boot it. */
    @WorkerThread
    private fun keepOnSd(context: Context, file: File): String {
        val folder = File(context.cacheDir, "sd").apply { deleteRecursively(); mkdirs() }
        try {
            val said = Native.importToSd(keepCart(file, folder).path)
            check(said.startsWith("+")) { said.drop(1) }
            return File(said.drop(1)).name
        } finally { folder.deleteRecursively() }
    }

    /** A FujiNet program claims the cartridge's mailbox at the end of its first 16K. */
    private fun isApp(image: ByteArray) = image.size >= 0x4000 && String(image, 0x3FFC, 4, Charsets.ISO_8859_1) == "FUJI"

    private fun isZip(file: File) = file.inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code }

    /** What a zip holds, but for what is too big to be a cartridge. */
    private fun zipped(file: File): List<Pair<String, ByteArray>> = buildList {
        ZipInputStream(file.inputStream()).use { entries ->
            while (size < 100) {
                val entry = entries.nextEntry ?: break
                if (!entry.isDirectory) entries.readAtMost(MAX_CART)?.let { add(entry.name to it) }
            }
        }
    }

    private fun ZipInputStream.readAtMost(max: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > max) return null
            out.write(buffer, 0, n)
        }
    }

    @WorkerThread
    fun importToSd(context: Context, uri: Uri) = withCopy(context, uri) { copy ->
        Session.say("${keepOnSd(context, copy)} is on the SD host: boot it from CONFIG")
    }

    private inline fun withCopy(context: Context, uri: Uri, use: (File) -> Unit) {
        val dir = File(context.cacheDir, "picked").apply { deleteRecursively(); mkdirs() }
        try {
            val copy = File(dir, name(context, uri))
            val input = context.contentResolver.openInputStream(uri) ?: error("The file could not be read")
            input.use { from ->
                copy.outputStream().use { to ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = from.read(buffer)
                        if (n < 0) break
                        total += n
                        check(total <= MAX) { "The file is too large" }
                        to.write(buffer, 0, n)
                    }
                }
            }
            use(copy)
        } finally {
            dir.deleteRecursively()
        }
    }

    // The provider names the file: keep only what a name may hold.
    private fun name(context: Context, uri: Uri): String {
        val given = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment ?: "file"
        return safeName(given)
    }

    fun safeName(given: String): String =
        given.substringAfterLast('/').replace(Regex("""[\\:*?"<>|\u0000-\u001f]"""), "_").trimStart('.').ifBlank { "file" }.takeLast(120)
}
