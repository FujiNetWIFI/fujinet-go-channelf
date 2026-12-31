package online.fujinet.go.channelf

import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.MotionEvent.PointerCoords
import android.view.MotionEvent.PointerProperties
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.cos
import kotlin.math.sin
import online.fujinet.go.channelf.core.Controls
import online.fujinet.go.channelf.core.Machine
import online.fujinet.go.channelf.core.Native
import online.fujinet.go.channelf.ui.ControlsView
import online.fujinet.go.channelf.ui.Kind
import online.fujinet.go.channelf.ui.RING
import online.fujinet.go.channelf.ui.actionBoxes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Fingers and keys, all the way to the machine. */
@RunWith(AndroidJUnit4::class)
class MachineTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var view: ControlsView
    // a TV has no touch controls, whatever it says about its screen
    private val touch = !inst.targetContext.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    @Before fun start() {
        inst.runOnMainSync { if (Session.ready) { Prefs.controls.on = true; Touch.keep(0, Touch()) } }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor("running") { Session.state.value == Session.State.RUNNING }
        Session.resetToConfig()
        waitFor("CONFIG") { state().run { running && crc == 0 } }
        layout(Touch())
        SystemClock.sleep(500)
        if (touch) waitFor("a controls view") {
            var found: ControlsView? = null
            scenario.onActivity { found = find(it.window.decorView) }
            found?.let { view = it }
            found != null && found!!.scene.parts.isNotEmpty()
        }
    }

    @After fun end() {
        layout(Touch())
        scenario.close()
    }

    private fun layout(t: Touch) {
        inst.runOnMainSync { Prefs.controls.on = true; Touch.keep(0, t) }
        if (::view.isInitialized) waitFor("$t") { view.scene.parts.any { it.kind == Kind.STRIP } == t.strip }
    }

    private fun find(v: View): ControlsView? = when (v) {
        is ControlsView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it)) }
        else -> null
    }

    private fun waitFor(what: String, ok: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 20_000
        while (!ok()) { assertTrue("no $what", SystemClock.uptimeMillis() < end); SystemClock.sleep(20) }
    }

    private fun state() = Controls().look()

    private fun part(kind: Kind, pad: Int = 0) = view.scene.parts.first { it.kind == kind && it.pad == pad }
    private fun held(p: Int = 0) = state().pad(p)

    // ---- fingers ----
    private val fingers = sortedMapOf<Int, Pair<Float, Float>>()
    private var downAt = 0L

    private fun send(action: Int) {
        val ids = fingers.keys.toList()
        val at = IntArray(2)
        inst.runOnMainSync { view.getLocationOnScreen(at) }
        val props = ids.map { PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }.toTypedArray()
        val coords = ids.map { i -> PointerCoords().apply { x = fingers[i]!!.first + at[0]; y = fingers[i]!!.second + at[1]; pressure = 1f; size = 1f } }.toTypedArray()
        val e = MotionEvent.obtain(downAt, SystemClock.uptimeMillis(), action, ids.size, props, coords, 0, 0, 1f, 1f, 0, 0,
            android.view.InputDevice.SOURCE_TOUCHSCREEN, 0)
        inst.sendPointerSync(e)
        e.recycle()
    }
    private fun index(id: Int) = fingers.keys.indexOf(id) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
    private fun down(id: Int, x: Float, y: Float) {
        if (fingers.isEmpty()) downAt = SystemClock.uptimeMillis()
        fingers[id] = x to y
        send(if (fingers.size == 1) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_POINTER_DOWN or index(id))
    }
    private fun move(id: Int, x: Float, y: Float) { fingers[id] = x to y; send(MotionEvent.ACTION_MOVE) }
    private fun up(id: Int) {
        send(if (fingers.size == 1) MotionEvent.ACTION_UP else MotionEvent.ACTION_POINTER_UP or index(id))
        fingers.remove(id)
    }

    private fun action(contact: Int, pad: Int = 0) = part(Kind.ACTIONS, pad).let { p -> actionBoxes(p.box, p.strip).first { it.first == contact }.second }
    private fun tilt(deg: Double, pad: Int = 0): Pair<Float, Float> {
        val b = part(Kind.STICK, pad).box
        return Math.toRadians(deg).let { b.cx + (sin(it) * b.w * 0.35f).toFloat() to b.cy - (cos(it) * b.h * 0.35f).toFloat() }
    }

    @Test fun roundTheStickWithTheRestHeld() {
        assumeTrue(touch)
        for (p in 0 until Machine.PADS) {
            layout(Touch(p))
            waitFor("controller $p") { view.scene.parts.filter { it.kind == Kind.STICK }.all { it.pad == p } }
            for (contact in listOf(0, Machine.PUSH, Machine.PULL, Machine.TWIST_CCW, Machine.TWIST_CW)) {
                if (contact != 0) action(contact, p).let { down(1, it.cx, it.cy) }
                assertEquals(contact, held(p))
                tilt(0.0, p).let { (x, y) -> down(0, x, y) }
                val seen = arrayListOf(held(p))
                for (deg in 0..360 step 5) {
                    tilt(deg.toDouble(), p).let { (x, y) -> move(0, x, y) }
                    if (held(p) != seen.last()) seen += held(p)
                }
                assertEquals("all eight, and nothing between them", (RING.toList() + RING[0]).map { it or contact }, seen)
                assertEquals("the other controller", 0, held(1 - p))
                part(Kind.STICK, p).box.let { move(0, it.cx, it.cy) }
                assertEquals("the middle", contact, held(p))
                up(0)
                if (contact != 0) up(1)
                assertEquals(0, held(p))
            }
        }
    }

    @Test fun aThumbSlidesFromOneToTheNext() {
        assumeTrue(touch)
        val from = action(Machine.TWIST_CCW)
        val to = action(Machine.TWIST_CW)
        down(0, from.cx, from.cy)
        val seen = arrayListOf(held())
        for (i in 1..40) {
            move(0, from.cx + (to.cx - from.cx) * i / 40, from.cy)
            if (held() != seen.last()) seen += held()
        }
        up(0)
        assertEquals(listOf(Machine.TWIST_CCW, Machine.PUSH, Machine.TWIST_CW), seen)
    }

    @Test fun theStripTwists() {
        assumeTrue(touch)
        layout(Touch(0, strip = true))
        val b = part(Kind.STRIP).box
        down(0, b.cx, b.cy)
        assertEquals(0, held())
        for (i in 1..10) move(0, b.cx + b.w * 0.03f * i, b.cy)
        assertEquals(Machine.TWIST_CW, held())
        action(Machine.PUSH).let { down(1, it.cx, it.cy) }
        assertEquals(Machine.TWIST_CW or Machine.PUSH, held())
        for (i in 1..5) move(0, b.cx + b.w * (0.3f - 0.03f * i), b.cy)
        assertEquals(Machine.TWIST_CCW or Machine.PUSH, held())
        up(0)
        assertEquals(Machine.PUSH, held())
        up(1)
        assertEquals(0, held())
    }

    @Test fun theConsolesButtons() {
        assumeTrue(touch)
        for (k in 0..3) {
            part(Kind.KEY, k).box.let { down(0, it.cx, it.cy) }
            assertEquals(1 shl k, state().keys)
            up(0)
            waitFor("${k + 1} let go") { state().keys == 0 }
        }
        part(Kind.RESET).box.let { down(0, it.cx, it.cy) }
        assertEquals(Machine.RESET, state().keys)
        SystemClock.sleep(200)
        up(0)
        waitFor("RESET let go") { state().keys == 0 }
        waitFor("a picture after it") { lit() > 200 }
    }

    /** How many of the picture's pixels are not its commonest colour. */
    private fun lit() = Native.screenshot()?.let { px -> px.size - px.toList().groupingBy { it }.eachCount().values.max() } ?: 0

    @Test fun aKeyboard() {
        fun key(action: Int, code: Int) = inst.sendKeySync(KeyEvent(action, code))
        for ((code, want) in with(Machine) { listOf(KeyEvent.KEYCODE_DPAD_LEFT to (0 to LEFT), KeyEvent.KEYCODE_Z to (0 to TWIST_CCW),
            KeyEvent.KEYCODE_X to (0 to TWIST_CW), KeyEvent.KEYCODE_C to (0 to PULL), KeyEvent.KEYCODE_SPACE to (0 to PUSH),
            KeyEvent.KEYCODE_NUMPAD_8 to (1 to FORWARD), KeyEvent.KEYCODE_NUMPAD_7 to (1 to TWIST_CCW), KeyEvent.KEYCODE_NUMPAD_0 to (1 to PUSH)) }) {
            key(KeyEvent.ACTION_DOWN, code)
            waitFor("$want") { held(want.first) == want.second && held(1 - want.first) == 0 }
            key(KeyEvent.ACTION_UP, code)
            waitFor("nothing held") { held(want.first) == 0 }
        }
        for (k in 0..3) {
            key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_1 + k)
            waitFor("button ${k + 1}") { state().keys == 1 shl k }
            key(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_1 + k)
            waitFor("nothing held") { state().keys == 0 }
        }
    }

    @Test fun aRemote() {
        fun key(action: Int, code: Int) = inst.sendKeySync(KeyEvent(action, code))
        for ((code, want) in listOf(KeyEvent.KEYCODE_DPAD_CENTER to Machine.PUSH, KeyEvent.KEYCODE_MEDIA_REWIND to Machine.TWIST_CCW,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD to Machine.TWIST_CW)) {
            key(KeyEvent.ACTION_DOWN, code)
            waitFor("$want") { held() == want }
            key(KeyEvent.ACTION_UP, code)
            waitFor("nothing held") { held() == 0 }
        }
        key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_PROG_YELLOW)
        waitFor("HOLD") { state().keys == 4 }
        key(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_PROG_YELLOW)
        waitFor("nothing held") { state().keys == 0 }
    }

    /** Every console: its own pace, and CONFIG on its screen. */
    @Test fun thePictureAndItsPace() {
        try {
            for ((console, want) in listOf(60.53, 60.53, 50.08, 50.08).withIndex().reversed()) {
                Native.setInt("machine", console)
                Session.restart()
                SystemClock.sleep(500)
                waitFor("console $console") { Session.state.value == Session.State.RUNNING && state().running && lit() > 200 }
                val from = Native.frameCount()
                val t = SystemClock.elapsedRealtimeNanos()
                SystemClock.sleep(4000)
                val hz = (Native.frameCount() - from) * 1e9 / (SystemClock.elapsedRealtimeNanos() - t)
                // a screen's own 60 or 50 Hz takes the place of the wall clock
                assertTrue("console $console: $hz frames a second", hz in want - 1.2..want + 1.2)
                assertEquals(Machine.WIDTH * Machine.HEIGHT, Native.screenshot()!!.size)
            }
        } finally { Native.setInt("machine", 0) }
    }

    @Test fun theLayoutIsKeptForEachCartridge() {
        inst.runOnMainSync {
            Touch.keep(0x1234, Touch(1, true, true))
            assertEquals(Touch(1, true, true), Touch.of(0x1234))
            assertEquals(Touch(), Touch.of(0x4321))
            Native.setStr("touch_%08x".format(0x1234), "")
            assertEquals(Touch(), Touch.of(0x1234))
        }
    }

    @Test fun leavingLetsGo() {
        assumeTrue(touch)
        tilt(0.0).let { (x, y) -> down(0, x, y) }
        assertEquals(Machine.FORWARD, held())
        scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        waitFor("the stick let go") { held() == 0 }
        assertTrue("the machine goes on", Native.isRunning())
        scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        fingers.clear()
    }
}
