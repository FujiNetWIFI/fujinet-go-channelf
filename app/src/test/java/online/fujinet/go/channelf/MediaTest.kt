package online.fujinet.go.channelf

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MediaTest {
    @get:Rule val tmp = TemporaryFolder()
    private val problem = { b: ByteArray -> if (b.size <= Media.MAX_CART) null else "too big" }
    private fun raw(fill: Int, size: Int = 2048) = ByteArray(size) { fill.toByte() }
    private fun app(fill: Int) = raw(fill, 0x4000).also { "FUJI".toByteArray().copyInto(it, 0x3FFC) }
    private fun file(name: String, bytes: ByteArray) = File(tmp.root, name).apply { writeBytes(bytes) }
    private fun zip(vararg files: Pair<String, ByteArray>): File = tmp.newFile("Game (World).zip").also { f ->
        ZipOutputStream(f.outputStream()).use { z -> for ((n, b) in files) { z.putNextEntry(ZipEntry(n)); z.write(b) } }
    }

    @Test fun aPlainFile() {
        for ((given, want) in listOf("game.CHF" to "game.bin", "small.bin" to "small.bin")) {
            val c = Media.cartIn(file(given, raw(1)), problem)
            assertEquals(want, c.name)
            assertArrayEquals(raw(1), c.image)
        }
        // a FujiNet program is known by its claim, whatever it is called
        assertEquals("one with no such name.bin", Media.cartIn(file("one with no such name", app(1)), problem).name)
    }

    @Test fun theCartridgeInAZip() {
        val c = Media.cartIn(zip("readme.txt" to raw(9, 300), "a/game.bin" to raw(2)), problem)
        assertEquals("Game (World).bin", c.name)
        assertArrayEquals(raw(2), c.image)
    }

    @Test fun aProgramByItsClaimInAZip() = assertArrayEquals(app(4), Media.cartIn(zip("notes.txt" to raw(5, 300), "odd" to app(4)), problem).image)

    @Test fun keptUnderASafeName() {
        val kept = Media.keepCart(file("game.chf", raw(3)), tmp.newFolder("carts"), problem)
        assertEquals("game.bin", kept.name)
        assertArrayEquals(raw(3), kept.readBytes())
    }

    @Test fun whatIsNotOne() {
        assertThrows(IllegalStateException::class.java) { Media.cartIn(zip("tiny.bin" to raw(1, 4), "readme.txt" to raw(1)), problem) }
        for ((name, size) in listOf("huge.bin" to Media.MAX_CART + 1, "empty.bin" to 0, "letter.txt" to 500))
            assertThrows(IllegalStateException::class.java) { Media.cartIn(file(name, raw(1, size)), problem) }
        assertThrows(IllegalStateException::class.java) { Media.cartIn(file("bad.bin", raw(1))) { "no" } }
    }

    @Test fun namesAreSafe() {
        assertEquals("passwd", Media.safeName("../../etc/passwd"))
        assertEquals("a_b", Media.safeName("a:b"))
        assertEquals("file", Media.safeName(".."))
    }
}
