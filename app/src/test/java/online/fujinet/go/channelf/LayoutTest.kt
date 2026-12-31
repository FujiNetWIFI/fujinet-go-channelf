package online.fujinet.go.channelf

import android.view.KeyEvent
import online.fujinet.go.channelf.core.Machine
import online.fujinet.go.channelf.ui.Box
import online.fujinet.go.channelf.ui.Kind
import online.fujinet.go.channelf.ui.Layout
import online.fujinet.go.channelf.ui.LayoutOptions
import online.fujinet.go.channelf.ui.REMOTE_SPOTS
import online.fujinet.go.channelf.ui.RING
import online.fujinet.go.channelf.ui.Scene
import online.fujinet.go.channelf.ui.Twist
import online.fujinet.go.channelf.ui.actionBits
import online.fujinet.go.channelf.ui.actionBoxes
import online.fujinet.go.channelf.ui.spotBeside
import online.fujinet.go.channelf.ui.stickBits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    private data class Device(val name: String, val w: Float, val h: Float, val dp: Float)
    private val devices = listOf(
        Device("phone", 1080f, 2140f, 2.625f), Device("phone on its side", 2300f, 1080f, 2.625f),
        Device("small phone", 720f, 1180f, 2f), Device("small phone on its side", 1280f, 670f, 2f),
        Device("cover screen", 1056f, 900f, 2.6f), Device("tablet", 1600f, 2400f, 2f),
        Device("tablet on its side", 2560f, 1500f, 2f), Device("split screen", 1080f, 1000f, 2.625f),
    )
    private fun roomy(d: Device) = Layout.roomy(d.w, d.h, d.dp)
    private fun all(test: (String, Device, LayoutOptions, Scene) -> Unit) {
        for (d in devices) for (pads in 0..2) for (strip in listOf(false, true))
            for (tv in listOf(true, false)) for (console in listOf(0, 2)) for (swap in listOf(true, false)) {
                val o = LayoutOptions(true, pads, strip, Machine.ratio(tv, console), swap)
                test("${d.name} $o", d, o, Layout.compute(d.w, d.h, d.dp, o))
            }
    }
    private fun Box.inside(o: Box) = x >= o.x - 1 && y >= o.y - 1 && right <= o.right + 1 && bottom <= o.bottom + 1
    private fun Box.meets(o: Box) = x < o.right - 1 && o.x < right - 1 && y < o.bottom - 1 && o.y < bottom - 1

    @Test fun everythingIsOnTheScreenAndApart() = all { name, d, _, s ->
        val screen = Box(0f, 0f, d.w, d.h)
        assertTrue(name, s.picture.inside(screen) && s.picture.w > 0)
        val menu = Box(d.w - 44 * d.dp, 0f, 44 * d.dp, 44 * d.dp)
        for (b in s.bodies) assertTrue("$name $b", b.box.inside(screen) && !b.box.meets(s.picture))
        for (p in s.parts) {
            assertTrue("$name $p", p.box.inside(screen) && p.box.w > 0 && p.box.h > 0 && p.box.inside(p.reach))
            assertTrue("$name $p on the picture", !p.reach.meets(s.picture))
            if (d.w > d.h) assertTrue("$name $p under the menu button", !p.reach.meets(menu))
        }
        for ((i, a) in s.parts.withIndex()) for (b in s.parts.drop(i + 1)) assertTrue("$name $a $b", !a.reach.meets(b.reach))
    }

    @Test fun everyControlIsThereAndAnswers() = all { name, d, o, s ->
        val pads = if (o.pads != Layout.BOTH) listOf(o.pads) else if (roomy(d)) listOf(0, 1) else listOf(0)
        for (kind in listOf(Kind.STICK, Kind.ACTIONS) + if (o.strip) listOf(Kind.STRIP) else emptyList())
            assertEquals("$name $kind", pads, s.parts.filter { it.kind == kind }.map { it.pad }.sorted())
        assertEquals(name, listOf(0, 1, 2, 3), s.parts.filter { it.kind == Kind.KEY }.map { it.pad }.sorted())
        for (kind in listOf(Kind.RESET, Kind.PADS, Kind.MODE)) assertEquals("$name $kind", 1, s.parts.count { it.kind == kind })
        assertEquals(name, pads.size * (if (o.strip) 3 else 2) + 7, s.parts.size)
        s.parts.forEachIndexed { i, p -> assertEquals("$name ${p.label}", i, s.hit(p.box.cx, p.box.cy)) }
    }

    @Test fun fingersFit() = all { name, d, _, s ->
        for (p in s.parts) when (p.kind) {
            Kind.STICK -> assertTrue("$name $p", p.box.w >= 84 * d.dp)
            Kind.ACTIONS -> for ((bit, b) in actionBoxes(p.box, p.strip))
                assertTrue("$name $bit ${b.w / d.dp} ${b.h / d.dp}", b.w >= 28 * d.dp && b.h >= 22 * d.dp)
            Kind.STRIP -> assertTrue("$name $p", p.box.w >= 120 * d.dp && p.box.h >= 38 * d.dp)
            else -> assertTrue("$name $p", p.reach.w >= 40 * d.dp && p.reach.h >= 34 * d.dp)
        }
    }

    @Test fun thePictureIsNotTiny() = all { name, d, _, s -> assertTrue("$name ${s.picture}", s.picture.h >= 80 * d.dp && s.picture.w >= 100 * d.dp) }

    @Test fun playerTwoIsOnTheLeftAndTheSidesSwap() = all { name, _, o, s ->
        val sticks = s.parts.filter { it.kind == Kind.STICK }.sortedBy { it.box.x }
        if (sticks.size == 2) assertEquals(name, listOf(1, 0), sticks.map { it.pad })
        for (stick in sticks) {
            val other = s.parts.first { it.kind == Kind.ACTIONS && it.pad == stick.pad }
            assertEquals(name, o.swapSides, other.box.x < stick.box.x)
        }
    }

    @Test fun withoutControlsThePictureHasItAll() {
        val s = Layout.compute(1920f, 1080f, 2f, LayoutOptions(controls = false))
        assertEquals(Box(0f, 0f, 1920f, 1080f), s.picture)
        assertTrue(s.parts.isEmpty())
    }

    @Test fun theStickHasEightWays() = with(Machine) {
        assertEquals(0, stickBits(5f, 5f, 100f))
        assertEquals(FORWARD, stickBits(10f, -90f, 100f))
        assertEquals(FORWARD or RIGHT, stickBits(70f, -70f, 100f))
        assertEquals(RIGHT, stickBits(400f, 20f, 100f))
        assertEquals(BACK or RIGHT, stickBits(60f, 70f, 100f))
        assertEquals(BACK, stickBits(0f, 50f, 100f))
        assertEquals(BACK or LEFT, stickBits(-70f, 70f, 100f))
        assertEquals(LEFT, stickBits(-50f, 0f, 100f))
        assertEquals(FORWARD or LEFT, stickBits(-70f, -60f, 100f))
    }

    @Test fun slidingRoundTheStickGoesThroughAllEightAndNeverLetsGo() {
        var held = 0
        val seen = ArrayList<Int>()
        for (deg in 0..360) {
            val a = Math.toRadians(deg.toDouble())
            held = stickBits((Math.sin(a) * 70).toFloat(), (-Math.cos(a) * 70).toFloat(), 100f, held)
            if (seen.lastOrNull() != held) seen += held
        }
        assertEquals(RING.toList() + RING[0], seen)
    }

    @Test fun aThumbOnALineDoesNotFlicker() {
        var held = stickBits(70f * Math.sin(Math.toRadians(21.0)).toFloat(), -70f * Math.cos(Math.toRadians(21.0)).toFloat(), 100f)
        assertEquals(Machine.FORWARD, held)
        for (i in 0..50) {
            val a = Math.toRadians(if (i % 2 == 0) 25.0 else 21.0)
            held = stickBits((70 * Math.sin(a)).toFloat(), (-70 * Math.cos(a)).toFloat(), 100f, held)
            assertEquals(Machine.FORWARD, held)
        }
    }

    private val pad = Box(100f, 50f, 300f, 320f)

    @Test fun theOtherThumbHasFour() {
        for (strip in listOf(false, true)) for ((bit, b) in actionBoxes(pad, strip))
            for ((x, y) in listOf(b.cx to b.cy, b.x + 1 to b.y + 1, b.right - 1 to b.bottom - 1)) assertEquals(bit, actionBits(x, y, pad, strip))
        assertEquals(listOf(Machine.PUSH, Machine.PULL, Machine.TWIST_CCW, Machine.TWIST_CW), actionBoxes(pad, false).map { it.first })
        // between two of them there is always one
        var held = 0
        for (x in 0..500) { held = actionBits(x.toFloat(), 250f, pad, false, held); assertEquals(1, Integer.bitCount(held)) }
        assertEquals(Machine.TWIST_CW, held)
    }

    @Test fun theStripTwistsAsTheFingerSlides() {
        val t = Twist(10f)
        t.down(200f)
        assertEquals(0, t.move(205f))
        assertEquals(Machine.TWIST_CW, t.move(212f))
        assertEquals(Machine.TWIST_CW, t.move(400f))        // and keeps on
        assertEquals(Machine.TWIST_CW, t.move(400f))
        assertEquals(0, t.move(380f))                       // turning back is always as near
        assertEquals(Machine.TWIST_CCW, t.move(365f))
        t.down(365f)
        assertEquals(0, t.bits)
    }

    @Test fun aRemoteReachesEveryControl() {
        val seen = hashSetOf(0)
        val left = ArrayDeque(seen)
        while (left.isNotEmpty()) {
            val at = left.removeFirst()
            for (code in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT) spotBeside(at, code).let { if (seen.add(it)) left += it }
        }
        assertEquals((0 until REMOTE_SPOTS).toSet(), seen)
        assertEquals(8, spotBeside(8, KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(1, spotBeside(1, KeyEvent.KEYCODE_DPAD_UP))
    }
}
