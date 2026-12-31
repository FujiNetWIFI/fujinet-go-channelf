package online.fujinet.go.channelf.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.RadialGradient
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import online.fujinet.go.channelf.core.Machine

/** A knob as it is painted: eased toward what is held. */
class Knob {
    var tiltX = 0f; private set
    var tiltY = 0f; private set
    var twist = 0f; private set                         // -1 counter-clockwise to 1 clockwise
    var height = 0f; private set                        // -1 pushed to 1 pulled

    /** Whether it moved. */
    fun toward(held: Int): Boolean = with(Machine) {
        // opposite contacts held together cancel
        fun way(plus: Int, minus: Int) = (if (held and plus != 0) 1f else 0f) - if (held and minus != 0) 1f else 0f
        var x = way(RIGHT, LEFT)
        var y = way(BACK, FORWARD)
        if (x != 0f && y != 0f) { x *= 0.7071f; y *= 0.7071f }
        val was = floatArrayOf(tiltX, tiltY, twist, height)
        fun ease(from: Float, to: Float) = if (abs(to - from) < 0.01f) to else from + (to - from) * 0.4f
        tiltX = ease(tiltX, x)
        tiltY = ease(tiltY, y)
        twist = ease(twist, way(TWIST_CW, TWIST_CCW))
        height = ease(height, way(PULL, PUSH))
        tiltX != was[0] || tiltY != was[1] || twist != was[2] || height != was[3]
    }
}

/** The hand controllers and the console's buttons, drawn as the desktop app's
 *  Controllers window has them, from photographs of the console. */
class ControllerArt {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private fun c(rgb: Int) = 0xFF000000.toInt() or rgb
    private fun solid(rgb: Int): Paint { fill.shader = null; fill.color = c(rgb); return fill }
    private fun stroke(rgb: Int, w: Float): Paint { line.color = c(rgb); line.strokeWidth = w; return line }
    private fun Canvas.round(b: Box, r: Float, p: Paint) = drawRoundRect(b.x, b.y, b.right, b.bottom, r, r, p)

    // A scene's parts are few and stay put: what they are drawn with is made once.
    private val shaders = HashMap<Any, Shader>()
    fun forget() = shaders.clear()
    private fun shaded(b: Box, top: Int, bottom: Int): Paint {
        fill.color = Color.BLACK
        fill.shader = shaders.getOrPut(b to top) { LinearGradient(0f, b.y, 0f, b.bottom, c(top), c(bottom), Shader.TileMode.CLAMP) }
        return fill
    }

    private fun Canvas.label(s: String, b: Box, size: Float, rgb: Int) {
        text.color = c(rgb)
        text.textSize = 100f
        text.textSize = min(size, 100f * b.w / text.measureText(s))
        drawText(s, b.cx, b.cy + text.textSize * 0.36f, text)
    }

    fun body(canvas: Canvas, b: Body, dp: Float) = with(canvas) {
        val x = b.box
        when (b.art) {
            Art.CASE -> {
                round(x, 10 * dp, shaded(x, 0x3A3A3D, 0x1F1F21))
                round(x.inset(dp / 2), 10 * dp, stroke(0x0B0B0C, dp))
                drawLine(x.x + 12 * dp, x.y + 1.5f * dp, x.right - 12 * dp, x.y + 1.5f * dp, stroke(0x58585C, dp))
            }
            Art.WELL -> {
                round(x, 12 * dp, solid(0x2A2A2D))
                if (b.pad >= 0 && x.h > 210 * dp) label(if (b.pad == 0) "RIGHT CONTROLLER · PLAYER 1" else "LEFT CONTROLLER · PLAYER 2",
                    Box(x.x + 8 * dp, x.y + 6 * dp, x.w - 16 * dp, 14 * dp), 10.5f * dp, ACCENT)
            }
            Art.WOOD -> {
                fill.color = Color.BLACK
                fill.shader = shaders.getOrPut(b) {
                    LinearGradient(0f, x.y, 0f, x.bottom, intArrayOf(c(0x6E4C39), c(0x58402F), c(0x47332A)), null, Shader.TileMode.CLAMP)
                }
                round(x, 5 * dp, fill)
                // a few wandering lines of grain
                val lines = (x.h / (5 * dp)).toInt().coerceAtLeast(2)
                for (i in 0 until lines) {
                    val y = x.y + 3 * dp + i * (x.h - 6 * dp) / (lines - 1)
                    grain.rewind()
                    grain.moveTo(x.x + 2 * dp, y)
                    var at = x.x + 2 * dp
                    while (at < x.right - 2 * dp) {
                        grain.lineTo(at, (y + 1.6f * dp * sin(at / dp * 0.045f + i * 1.7f)).coerceIn(x.y + dp, x.bottom - dp))
                        at += 6 * dp
                    }
                    drawPath(grain, stroke(if (i % 2 == 1) 0x3A2A21 else 0x7C5A44, dp * 0.8f))
                }
                round(x, 5 * dp, stroke(0x241812, dp))
                text.letterSpacing = 0.14f
                label("CHANNEL F", x.inset(8 * dp), min(x.h * 0.42f, 20 * dp), ACCENT)
                text.letterSpacing = 0f
            }
        }
    }
    private val grain = Path()

    /** A key's cap over its own side; lit in the accent. */
    private fun Canvas.cap(b: Box, r: Float, lit: Boolean, face: Int, side: Int, dp: Float): Box {
        val deep = min(3 * dp, b.h * 0.08f)
        val top = b.copy(y = b.y + if (lit) deep * 0.6f else 0f, h = b.h - deep)
        round(b.below(deep), r, solid(if (lit) ACCENT_SIDE else side))
        round(top, r, solid(if (lit) ACCENT else face))
        round(top, r, stroke(if (lit) 0xFFFFFF else mix(face, 0, 0.5f), (if (lit) 2f else 1f) * dp))
        return top
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        var out = 0
        for (s in intArrayOf(16, 8, 0)) {
            val from = a shr s and 255
            out = out or ((from + ((b shr s and 255) - from) * t).toInt() shl s)
        }
        return out
    }

    /** One of the console's buttons, or one of the app's two. */
    fun button(canvas: Canvas, p: Part, lit: Boolean, dp: Float) = with(canvas) {
        val reset = p.kind == Kind.RESET
        val ours = p.kind == Kind.PADS || p.kind == Kind.MODE
        val top = cap(p.box, 6 * dp, lit, if (reset) 0x9B2B23 else if (ours) 0x2A2A2D else PART, if (reset) 0x4F1410 else SIDE, dp)
        val ink = if (lit) DARK else if (ours) DIM else INK
        val inner = Box(top.x + 3 * dp, top.y, top.w - 6 * dp, top.h)
        if (p.legend.isEmpty()) label(p.label, inner, min(13 * dp, top.h * 0.42f), ink)
        else {
            val big = if (ours) min(12 * dp, top.h * 0.32f) else min(20 * dp, top.h * 0.48f)
            label(p.label, inner.top(top.h * 0.62f), big, if (ours && !lit) INK else ink)
            label(p.legend, inner.below(top.h * 0.6f).top(top.h * 0.3f), min(11 * dp, top.h * 0.27f), ink)
        }
    }

    private val arrow = Path().apply { moveTo(0f, -1f); lineTo(0.9f, 0.6f); lineTo(-0.9f, 0.6f); close() }
    private fun Canvas.arrow(x: Float, y: Float, size: Float, turn: Float, rgb: Int, long: Float = 1f) {
        val n = save()
        translate(x, y); rotate(turn); scale(size, size * long)
        drawPath(arrow, solid(rgb))
        restoreToCount(n)
    }

    private val wedge = Path()

    /** The knob from above, in a ring of its eight ways. */
    fun stick(canvas: Canvas, b: Box, held: Int, knob: Knob, dp: Float) = with(canvas) {
        val r = b.w / 2 - 3 * dp
        drawCircle(b.cx, b.cy, r + 3 * dp, solid(0x0D0D0E))
        drawCircle(b.cx, b.cy, r + dp, solid(0x18181A))
        val outer = r - dp
        val inner = r * 0.5f + dp
        val way = held and 0x0F
        for (i in RING.indices) {
            val lit = way == RING[i]
            val from = i * 45f - 90 - 21.5f
            wedge.rewind()
            wedge.arcTo(b.cx - outer, b.cy - outer, b.cx + outer, b.cy + outer, from, 43f, true)
            wedge.arcTo(b.cx - inner, b.cy - inner, b.cx + inner, b.cy + inner, from + 43f, -43f, false)
            wedge.close()
            drawPath(wedge, solid(if (lit) ACCENT else PART))
            drawPath(wedge, stroke(if (lit) 0xFFFFFF else 0x1E1E20, (if (lit) 2f else 1f) * dp))
            val a = i * PI.toFloat() / 4
            val mid = (inner + outer) / 2
            arrow(b.cx + sin(a) * mid, b.cy - cos(a) * mid, r * if (i % 2 == 0) 0.085f else 0.065f, i * 45f, if (lit) DARK else INK)
        }
        cap(b.cx + knob.tiltX * r * 0.16f, b.cy + knob.tiltY * r * 0.16f, r * 0.5f - 4 * dp, knob, held != 0, dp)
    }

    /** The cap: turned by a twist, smaller when pushed and larger when pulled. */
    private fun Canvas.cap(x: Float, y: Float, r: Float, knob: Knob, lit: Boolean, dp: Float) {
        val size = 1 + 0.16f * knob.height
        fill.shader = null
        fill.color = 0x8C000000.toInt()
        drawCircle(x + (2 + 3 * knob.height) * dp, y + (4 + 3 * knob.height) * dp, r * size, fill)
        val n = save()
        translate(x, y); rotate(knob.twist * 25); scale(size, size)
        fill.color = Color.BLACK
        fill.shader = shaders.getOrPut(r) { RadialGradient(-r * 0.3f, -r * 0.3f, r * 1.25f, c(0x6A6A72), c(0x26262A), Shader.TileMode.CLAMP) }
        drawCircle(0f, 0f, r, fill)
        drawCircle(0f, 0f, r, stroke(if (lit) ACCENT else 0x0E0E10, (if (lit) 3f else 1.5f) * dp))
        for (i in -2..2) {                                  // the grip
            val at = i * r * 0.2f
            val half = sqrt(r * r * 0.64f - at * at)
            drawLine(-half, at, half, at, stroke(0x151517, 1.5f * dp))
        }
        line.strokeCap = Paint.Cap.ROUND
        drawLine(0f, -r * 0.94f, 0f, -r * 0.72f, stroke(ACCENT, 3 * dp))
        line.strokeCap = Paint.Cap.BUTT
        restoreToCount(n)
    }

    private fun Canvas.turning(x: Float, y: Float, r: Float, clockwise: Boolean, rgb: Int, dp: Float) {
        val from = if (clockwise) -135f else -45f
        val span = if (clockwise) 243f else -243f
        line.strokeCap = Paint.Cap.ROUND
        drawArc(x - r, y - r, x + r, y + r, from, span, false, stroke(rgb, 3 * dp))
        line.strokeCap = Paint.Cap.BUTT
        val a = Math.toRadians((from + span).toDouble())
        arrow(x + r * cos(a).toFloat(), y + r * sin(a).toFloat(), min(7 * dp, r * 0.55f), from + span + if (clockwise) 180f else 0f, rgb, 1.4f)
    }

    fun actions(canvas: Canvas, b: Box, strip: Boolean, held: Int, dp: Float) = with(canvas) {
        for ((contact, box) in actionBoxes(b, strip)) action(canvas, box, contact, held and contact != 0, dp)
    }

    /** PULL, PUSH or a twist. */
    fun action(canvas: Canvas, box: Box, contact: Int, lit: Boolean, dp: Float) = with(canvas) {
        run {
            val push = contact == Machine.PUSH
            val top = cap(box, min(14 * dp, box.w * 0.18f), lit, if (push) 0x4A4A50 else PART, SIDE, dp)
            val ink = if (lit) DARK else INK
            val inner = Box(top.x + 4 * dp, top.y, top.w - 8 * dp, top.h)
            when (contact) {
                Machine.PULL, Machine.PUSH -> {
                    val wide = top.w > top.h * 1.6f        // the arrow beside its name, or over it
                    val size = min(min(top.w, top.h) * if (wide) 0.2f else 0.15f, 16 * dp)
                    val down = if (push) 180f else 0f
                    if (wide) {
                        arrow(top.x + top.w * 0.22f, top.cy, size, down, ink)
                        label(if (push) "PUSH" else "PULL", inner.after(inner.w * 0.32f), min(15 * dp, top.h * 0.4f), ink)
                    } else {
                        arrow(top.cx, top.cy - top.h * 0.1f, size, down, ink)
                        label(if (push) "PUSH" else "PULL", inner.below(top.h * 0.58f).top(top.h * 0.24f), min(17 * dp, top.h * 0.2f), ink)
                    }
                }
                else -> {
                    val clockwise = contact == Machine.TWIST_CW
                    turning(top.cx, top.cy - top.h * 0.08f, min(top.w * 0.28f, 16 * dp), clockwise, ink, dp)
                    label("TWIST", inner.below(top.h * 0.66f).top(top.h * 0.2f), 10 * dp, ink)
                }
            }
        }
    }

    /** The strip, and the finger on it. */
    fun strip(canvas: Canvas, b: Box, held: Int, finger: Float?, dp: Float) = with(canvas) {
        round(b, b.h / 2, solid(0x151517))
        round(b, b.h / 2, stroke(0x0B0B0C, dp))
        val n = save()
        clipRect(b.x + b.h / 2, b.y, b.right - b.h / 2, b.bottom)
        var x = b.x + b.h / 2
        while (x < b.right - b.h / 2) {                     // ridges, as round the knob
            drawLine(x, b.y + b.h * 0.3f, x, b.bottom - b.h * 0.3f, stroke(0x2F2F33, 1.5f * dp))
            x += 7 * dp
        }
        restoreToCount(n)
        val r = min(b.h * 0.24f, 14 * dp)
        turning(b.x + b.h * 0.55f, b.cy, r, false, if (held and Machine.TWIST_CCW != 0) ACCENT else INK, dp)
        turning(b.right - b.h * 0.55f, b.cy, r, true, if (held and Machine.TWIST_CW != 0) ACCENT else INK, dp)
        if (finger == null) label("SLIDE TO TWIST", Box(b.x + b.h, b.y, b.w - 2 * b.h, b.h), 11 * dp, DIM)
        else {
            val at = finger.coerceIn(b.x + b.h / 2, b.right - b.h / 2)
            drawCircle(at, b.cy, b.h * 0.42f, stroke(ACCENT, 3 * dp))
        }
    }

    /** The one that a remote is on. */
    fun chosen(canvas: Canvas, b: Box, dp: Float) = canvas.round(b.inset(-3 * dp), 9 * dp, stroke(0xFFFFFF, 3 * dp))

    fun tag(canvas: Canvas, x: Float, y: Float, s: String, dp: Float, widest: Float) {
        text.textSize = 10 * dp
        val w = min(text.measureText(s) + 8 * dp, widest)
        fill.shader = null
        fill.color = 0xD0000000.toInt()
        val b = Box(x - w / 2, y - 7.5f * dp, w, 15 * dp)
        canvas.round(b, 5 * dp, fill)
        canvas.label(s, Box(b.x + 3 * dp, b.y, b.w - 6 * dp, b.h), 10 * dp, 0xFFFFFF)
    }

    private companion object {
        const val PART = 0x3C3C41
        const val SIDE = 0x161618
        const val INK = 0xE4E0D6
        const val DIM = 0x9A968C
        const val DARK = 0x1E1A14
        const val ACCENT = 0xF2C300
        const val ACCENT_SIDE = 0x856B00
    }
}
