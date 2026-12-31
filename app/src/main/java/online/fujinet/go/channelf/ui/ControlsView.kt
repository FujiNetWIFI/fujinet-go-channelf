package online.fujinet.go.channelf.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import online.fujinet.go.channelf.Hands
import online.fujinet.go.channelf.core.Controls
import online.fujinet.go.channelf.core.Machine
import online.fujinet.go.channelf.core.Native

/**
 * The touch controls. A plain View, not Compose: touches come here unbuffered,
 * straight from the event to the machine, and any number of fingers each hold
 * their own part.
 *
 * It also shows what every other source holds (a gamepad, a keyboard), as the
 * desktop's Controllers window does.
 */
@SuppressLint("ViewConstructor")
class ControlsView(context: Context) : View(context), Choreographer.FrameCallback {
    private val art = ControllerArt()
    private val dp = resources.displayMetrics.density

    var scene = Scene(Box(0f, 0f, 0f, 0f))
        set(value) { if (field != value) { releaseAll(); art.forget(); field = value; invalidate() } }
    var haptics = true
    var showBindings = false
        set(value) { if (field != value) { field = value; invalidate() } }
    var onPads: () -> Unit = {}
    var onMode: () -> Unit = {}

    private class Hold(val part: Part) { var bits = 0; var x = 0f }
    private val holds = HashMap<Int, Hold>()
    private val twist = List(Machine.PADS) { Twist(TWIST_DEAD * dp) }
    private val knobs = List(Machine.PADS) { Knob() }

    private var now = Controls()
    private var next = Controls()

    init { contentDescription = "Controllers" }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); Choreographer.getInstance().postFrameCallback(this) }
    override fun onDetachedFromWindow() {
        releaseAll()
        Choreographer.getInstance().removeFrameCallback(this)
        super.onDetachedFromWindow()
    }

    override fun doFrame(frameTimeNanos: Long) {
        Choreographer.getInstance().postFrameCallback(this)
        if (scene.parts.isEmpty()) return
        next.look()
        if (!next.v.contentEquals(now.v)) {
            now = next.also { next = now }
            invalidate()
        }
        if (knobs.foldIndexed(false) { pad, moved, k -> k.toward(now.pad(pad)) || moved }) invalidate()
    }

    // ---- touch ---------------------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.actionMasked == MotionEvent.ACTION_DOWN) { releaseAll(); requestUnbufferedDispatch(e) }
                val i = e.actionIndex
                down(e.getPointerId(i), e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_MOVE ->
                for (i in 0 until e.pointerCount) holds[e.getPointerId(i)]?.let { move(it, e.getX(i), e.getY(i)) }
            // where a finger lifts is not a movement: it rolls as it goes
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP ->
                holds.remove(e.getPointerId(e.actionIndex))?.let { up(it, true) }
            MotionEvent.ACTION_CANCEL -> releaseAll()
        }
        return true
    }

    private fun down(id: Int, x: Float, y: Float) {
        val p = scene.parts.getOrNull(scene.hit(x, y)) ?: return
        // a second finger on the same stick or strip changes nothing
        if ((p.kind == Kind.STICK || p.kind == Kind.STRIP) && holds.values.any { it.part === p }) return
        val h = Hold(p)
        h.x = x
        holds[id] = h
        when (p.kind) {
            Kind.STICK, Kind.ACTIONS -> move(h, x, y)
            Kind.STRIP -> { twist[p.pad].down(x); buzz() }
            Kind.KEY, Kind.RESET -> { sendKeys(); buzz() }
            Kind.PADS, Kind.MODE -> buzz()
        }
        invalidate()
    }

    /** A finger stays with the part it came down on, and slides over the whole of it. */
    private fun move(h: Hold, x: Float, y: Float) {
        val b = h.part.box
        val bits = when (h.part.kind) {
            Kind.STICK -> stickBits(x - b.cx, y - b.cy, b.w / 2, h.bits)
            Kind.ACTIONS -> actionBits(x, y, b, h.part.strip, h.bits)
            Kind.STRIP -> { h.x = x; invalidate(); twist[h.part.pad].move(x) }
            else -> return
        }
        if (bits == h.bits) return
        val more = if (h.part.kind == Kind.STICK) h.bits == 0 else bits and h.bits.inv() != 0
        h.bits = bits
        send(h.part.pad)
        if (more) buzz()
    }

    private fun up(h: Hold, lifted: Boolean) {
        val p = h.part
        when (p.kind) {
            Kind.STICK, Kind.ACTIONS, Kind.STRIP -> send(p.pad)
            Kind.KEY, Kind.RESET -> sendKeys()
            Kind.PADS -> if (lifted) onPads()
            Kind.MODE -> if (lifted) onMode()
        }
        invalidate()
    }

    /** Every finger's part of a controller at once. */
    private fun send(pad: Int) = Hands.hold(Hands.From.SCREEN, pad,
        holds.values.fold(0) { all, h -> if (h.part.pad == pad) all or h.bits else all })

    private fun sendKeys() = Hands.keys(Hands.From.SCREEN, holds.values.fold(0) { all, h ->
        when (h.part.kind) { Kind.KEY -> all or (1 shl h.part.pad); Kind.RESET -> all or Machine.RESET; else -> all }
    })

    fun releaseAll() {
        val all = holds.values.toList()
        holds.clear()
        all.forEach { up(it, false) }
    }

    private fun buzz() {
        if (haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    // ---- drawing ----------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        for (b in scene.bodies) art.body(canvas, b, dp)
        for (p in scene.parts) when (p.kind) {
            Kind.STICK -> art.stick(canvas, p.box, now.pad(p.pad), knobs[p.pad], dp)
            Kind.ACTIONS -> art.actions(canvas, p.box, p.strip, now.pad(p.pad), dp)
            Kind.STRIP -> art.strip(canvas, p.box, now.pad(p.pad), holds.values.firstOrNull { it.part === p }?.x, dp)
            Kind.KEY -> art.button(canvas, p, now.keys shr p.pad and 1 != 0, dp)
            Kind.RESET -> art.button(canvas, p, now.keys and Machine.RESET != 0, dp)
            Kind.PADS, Kind.MODE -> art.button(canvas, p, holds.values.any { it.part === p }, dp)
        }
        if (showBindings) scene.parts.forEach { tags(canvas, it) }
    }

    private fun tags(canvas: Canvas, p: Part) {
        fun tag(target: Int, x: Float, y: Float, widest: Float) {
            val key = Native.bindingKey(target)
            val button = Native.bindingButton(target)
            val names = listOfNotNull(
                if (key != 0) Native.keysymName(key).replace("Keypad ", "KP ") else null,
                if (button >= 0) Native.padButtonName(button) else null)
            if (names.isNotEmpty()) art.tag(canvas, x, y, names.joinToString(" / "), dp, widest)
        }
        fun mine(contact: Int) = Machine.target(p.pad, contact)
        val b = p.box
        when (p.kind) {
            Kind.STICK -> for (i in RING.indices step 2) {
                val a = Math.toRadians(i * 45.0)
                tag(mine(RING[i]), b.cx + (Math.sin(a) * b.w * 0.37f).toFloat(), b.cy - (Math.cos(a) * b.w * 0.37f).toFloat() + 14 * dp, b.w * 0.34f)
            }
            Kind.ACTIONS -> for ((contact, box) in actionBoxes(b, p.strip)) tag(mine(contact), box.cx, box.bottom - 10 * dp, box.w)
            Kind.STRIP -> {
                tag(mine(Machine.TWIST_CCW), b.x + b.w * 0.25f, b.bottom - 9 * dp, b.w * 0.45f)
                tag(mine(Machine.TWIST_CW), b.x + b.w * 0.75f, b.bottom - 9 * dp, b.w * 0.45f)
            }
            Kind.KEY -> tag(Machine.keyTarget(p.pad), b.cx, b.y + 4 * dp, b.w)
            Kind.RESET -> tag(Machine.keyTarget(4), b.cx, b.y + 4 * dp, b.w)
            Kind.PADS, Kind.MODE -> Unit
        }
    }
}
