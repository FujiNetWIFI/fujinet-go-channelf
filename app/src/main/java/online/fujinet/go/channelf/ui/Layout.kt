package online.fujinet.go.channelf.ui

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import online.fujinet.go.channelf.core.Machine

/*
 * Where the picture and the touch controls go, for any screen: plain numbers in,
 * plain numbers out, in pixels. The console's hand controller is one knob that
 * tilts eight ways, twists both ways, and is pulled up and pushed down. One
 * thumb tilts it here, and the other has the rest beside it: a large PUSH with
 * PULL and the two twists round it, or a strip to slide along for the twists.
 */

data class Box(val x: Float, val y: Float, val w: Float, val h: Float) {
    val right get() = x + w
    val bottom get() = y + h
    val cx get() = x + w / 2
    val cy get() = y + h / 2
    fun contains(px: Float, py: Float) = px >= x && px < right && py >= y && py < bottom
    fun inset(d: Float) = Box(x + d, y + d, w - 2 * d, h - 2 * d)
    fun top(height: Float) = copy(h = height)
    fun below(height: Float) = Box(x, y + height, w, h - height)
    fun left(width: Float) = copy(w = width)
    fun after(width: Float) = Box(x + width, y, w - width, h)
    /** How far a point is from it; 0 inside. */
    fun distance(px: Float, py: Float) = hypot(max(0f, max(x - px, px - right)), max(0f, max(y - py, py - bottom)))
}

enum class Art { CASE, WELL, WOOD }
/** [pad] is the controller whose name a well has. */
data class Body(val art: Art, val box: Box, val pad: Int = -1)

enum class Kind { STICK, ACTIONS, STRIP, KEY, RESET, PADS, MODE }

/** Something to touch: drawn in [box], and hit within [reach]. A [Kind.KEY]'s
 *  [pad] is the button, 0 to 3. */
data class Part(
    val kind: Kind,
    val box: Box,
    val reach: Box,
    val pad: Int = 0,
    val label: String = "",
    val legend: String = "",
    /** The twists are on a strip of their own, and [box] has PULL and PUSH. */
    val strip: Boolean = false,
)

data class Scene(val picture: Box, val bodies: List<Body> = emptyList(), val parts: List<Part> = emptyList()) {
    /** The part under a finger. Where reaches overlap the nearest wins. */
    fun hit(x: Float, y: Float): Int {
        var best = -1
        var bestD = Float.MAX_VALUE
        parts.forEachIndexed { i, p ->
            if (p.reach.contains(x, y)) {
                val d = p.box.distance(x, y)
                if (d < bestD) { bestD = d; best = i }
            }
        }
        return best
    }
}

// ---- the stick ----

/** The eight ways, clockwise from forward, as masks. */
val RING = with(Machine) { intArrayOf(FORWARD, FORWARD or RIGHT, RIGHT, BACK or RIGHT, BACK, BACK or LEFT, LEFT, FORWARD or LEFT) }

/** What a stick pushed to ([dx], [dy]) from its centre holds: eight 45-degree
 *  sectors, nothing within a fifth of the reach. The sector that is [held]
 *  gives way a little late, so a thumb resting on a line does not flicker. */
fun stickBits(dx: Float, dy: Float, radius: Float, held: Int = 0): Int {
    if (hypot(dx, dy) < radius * if (held != 0) 0.16f else 0.2f) return 0
    val clockwise = Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble()))
    val was = RING.indexOf(held)
    if (was >= 0 && abs(Math.IEEEremainder(clockwise - was * 45, 360.0)) < 27) return held
    return RING[Math.floorMod(Math.round(clockwise / 45).toInt(), 8)]
}

// ---- the other thumb's ----

/** What there is to press beside the stick, and what each holds. */
fun actionBoxes(b: Box, strip: Boolean): List<Pair<Int, Box>> = with(Machine) {
    fun at(x: Float, y: Float, w: Float, h: Float) = Box(b.x + x * b.w, b.y + y * b.h, w * b.w, h * b.h)
    if (strip) listOf(PUSH to at(0.42f, 0f, 0.58f, 1f), PULL to at(0f, 0f, 0.37f, 1f))
    else listOf(
        PUSH to at(0.29f, 0.31f, 0.42f, 0.69f), PULL to at(0.2f, 0f, 0.6f, 0.26f),
        TWIST_CCW to at(0f, 0.31f, 0.25f, 0.69f), TWIST_CW to at(0.75f, 0.31f, 0.25f, 0.69f),
    )
}

/** The one that a finger is on or nearest to. The one it [held] gives way late. */
fun actionBits(x: Float, y: Float, b: Box, strip: Boolean, held: Int = 0): Int =
    actionBoxes(b, strip).minBy { (mask, box) -> box.distance(x, y) - if (mask == held) b.w * 0.04f else 0f }.first

/** The strip: a finger that slides right twists clockwise, and left the other
 *  way, for as long as it stays there, as the knob does while it is held
 *  twisted. The middle follows the finger at a short distance, so that turning
 *  back is always as near. */
class Twist(private val dead: Float) {
    private var middle = 0f
    var bits = 0
        private set

    fun down(x: Float) { middle = x; bits = 0 }
    fun move(x: Float): Int {
        val lead = dead * 2.2f
        middle = middle.coerceIn(x - lead, x + lead)
        val off = x - middle
        // back over the middle lets go; past the dead part holds
        bits = when {
            off > dead -> Machine.TWIST_CW
            off < -dead -> Machine.TWIST_CCW
            bits == Machine.TWIST_CW && off > dead * 0.4f -> bits
            bits == Machine.TWIST_CCW && off < -dead * 0.4f -> bits
            else -> 0
        }
        return bits
    }
}
/** How far a finger slides before the strip twists, in dp. */
const val TWIST_DEAD = 7f

data class LayoutOptions(
    val controls: Boolean = true,
    /** 0 for the right controller (player 1), 1 for the left, 2 for both where there is room. */
    val pads: Int = Layout.BOTH,
    val strip: Boolean = false,
    /** The picture's width over its height. */
    val ratio: Float = 4f / 3f,
    val swapSides: Boolean = false,                     // the stick under the right thumb
)

object Layout {
    private const val TABLET_DP = 600
    const val BOTH = 2

    /** The largest box in [area] with [ratio]. */
    fun fit(area: Box, ratio: Float): Box {
        val w = min(area.w, area.h * ratio)
        val h = w / ratio
        return Box(area.x + (area.w - w) / 2, area.y + (area.h - h) / 2, w, h)
    }

    /** Two controllers fit side by side. */
    fun roomy(w: Float, h: Float, dp: Float) = min(w, h) >= TABLET_DP * dp

    /** The controllers that [o] puts on a screen of this size, from left to
     *  right: player 2 has the console's left one. */
    fun shown(o: LayoutOptions, roomy: Boolean) = when {
        o.pads != BOTH -> listOf(o.pads)
        roomy -> listOf(1, 0)
        else -> listOf(0)
    }

    fun compute(w: Float, h: Float, dp: Float, o: LayoutOptions): Scene {
        val all = Box(0f, 0f, w, h)
        if (!o.controls) return Scene(all)
        return Builder(dp, o, roomy(w, h, dp)).run {
            // a screen that is nearly square, such as a fold's cover, has no room at its sides
            if (h >= w || (w < h * 1.3f && w < TABLET_DP * dp)) portrait(all) else landscape(all)
        }
    }

    private class Builder(val dp: Float, val o: LayoutOptions, val tablet: Boolean) {
        val bodies = ArrayList<Body>()
        val parts = ArrayList<Part>()
        val shown = shown(o, tablet)
        val both = shown.size == 2

        fun portrait(all: Box): Scene {
            // the controls want this much, and a low window gives the picture the rest
            val want = 300 * dp
            val picture = Box(0f, 0f, all.w, min(all.w / o.ratio, max(110 * dp, all.h - want)))
            val case = all.below(picture.h + 2 * dp)
            bodies += Body(Art.CASE, case)
            val rest = case.inset(6 * dp)
            val row = min(54 * dp, rest.h * 0.18f)
            keys(rest.top(row), listOf(0, 1, 2, 3, RESET, PADS, MODE))
            val room = rest.below(row + 6 * dp)
            val high = min(room.h, if (both) min(room.w * 0.42f, 400 * dp) else min(max(room.w * 0.78f, 270 * dp), 480 * dp))
            // what is left over is the console's walnut, and the knob stays near the thumbs
            val spare = room.h - high
            val wood = if (spare > 40 * dp) min(spare - 6 * dp, 64 * dp) else 0f
            if (wood > 0) bodies += Body(Art.WOOD, room.top(wood))
            val low = (spare - if (wood > 0) wood + 6 * dp else 0f) / 2
            controllers(Box(room.x, room.bottom - low - high, room.w, high))
            return Scene(picture, bodies, parts)
        }

        /** The controllers side by side, each with its two halves in one well. */
        private fun controllers(area: Box) {
            val w = if (both) area.w / 2 - 3 * dp else area.w
            shown.forEachIndexed { i, pad ->
                val b = Box(area.x + i * (area.w - w), area.y, w, area.h)
                bodies += Body(Art.WELL, b, pad)
                val inner = b.inset(10 * dp).below(name(b))
                val strip = if (o.strip) max(inner.h * 0.22f, 46 * dp) else 0f
                val upper = inner.top(inner.h - strip)
                val move = upper.w * 0.52f
                stick(if (o.swapSides) upper.after(upper.w - move) else upper.left(move), pad)
                actions((if (o.swapSides) upper.left(upper.w - move) else upper.after(move)), pad)
                if (o.strip) strip(inner.below(inner.h - strip), pad)
            }
        }

        /** The height of a well's name, where there is room for one. */
        private fun name(b: Box) = if (b.h > 210 * dp) 14 * dp else 0f

        fun landscape(all: Box): Scene {
            val menu = 44 * dp                              // the menu button, top right
            if (both) {
                val low = min(all.h * 0.42f, 330 * dp)
                val upper = all.top(all.h - low - 2 * dp)
                val margin = max((all.w - upper.h * o.ratio) / 2, 180 * dp)
                val left = upper.left(margin).inset(6 * dp)
                val right = upper.after(all.w - margin).below(menu).inset(6 * dp)
                bodies += Body(Art.CASE, all.below(all.h - low))
                controllers(all.below(all.h - low).inset(6 * dp))
                for ((side, what) in listOf(left to listOf(PADS, MODE, RESET), right to listOf(0, 1, 2, 3))) {
                    bodies += Body(Art.CASE, side.top(66 * dp))
                    keys(side.top(66 * dp).inset(5 * dp), what)
                }
                return Scene(fit(Box(margin, 0f, all.w - 2 * margin, upper.h), o.ratio), bodies, parts)
            }
            val wide = max(min(all.w * 0.225f, (if (tablet) 270 else 210) * dp), 158 * dp)
            val margin = max((all.w - all.h * o.ratio) / 2, wide)
            val picture = fit(Box(margin, 0f, all.w - 2 * margin, all.h), o.ratio)
            val left = Box(all.x, all.y, margin - 2 * dp, all.h)
            val right = Box(all.w - margin + 2 * dp, all.y + menu, margin - 2 * dp, all.h - menu)
            bodies += Body(Art.CASE, left)
            bodies += Body(Art.CASE, right)
            val row = min(50 * dp, all.h * 0.14f)
            keys(left.inset(5 * dp).top(row), listOf(PADS, MODE, RESET))
            // the four numbered ones over the right thumb, two by two
            keys(right.inset(5 * dp).top(row), listOf(0, 1))
            keys(right.inset(5 * dp).below(row).top(row), listOf(2, 3))
            // both end at the same height, so that the thumbs are level
            val high = min(right.h - 10 * dp - 2 * row - 5 * dp, margin * 1.25f)
            for ((side, first) in listOf(left to true, right to false)) {
                val b = side.inset(5 * dp).let { Box(it.x, it.bottom - high, it.w, high) }
                bodies += Body(Art.WELL, b, if (first) shown[0] else -1)
                val inner = b.inset(8 * dp).below(name(b))
                if (first != o.swapSides) stick(inner, shown[0])
                else if (!o.strip) actions(inner, shown[0])
                else {
                    val strip = max(inner.h * 0.38f, 48 * dp)
                    actions(inner.top(inner.h - strip), shown[0])
                    strip(inner.below(inner.h - strip), shown[0])
                }
            }
            return Scene(picture, bodies, parts)
        }

        private fun stick(area: Box, pad: Int) {
            val r = min(min(area.w, area.h) / 2 - 2 * dp, 130 * dp)
            parts += Part(Kind.STICK, Box(area.cx - r, area.cy - r, 2 * r, 2 * r), area, pad)
        }

        private fun actions(area: Box, pad: Int) {
            val b = area.inset(3 * dp)
            val w = min(b.w, 250 * dp)
            val h = if (o.strip) min(b.h, w * 0.7f) else min(b.h, w * 1.05f)
            parts += Part(Kind.ACTIONS, Box(b.cx - w / 2, b.cy - h / 2, w, h), area, pad, strip = o.strip)
        }

        private fun strip(area: Box, pad: Int) {
            val b = area.inset(3 * dp)
            val h = min(b.h, 84 * dp)
            parts += Part(Kind.STRIP, Box(b.x, b.cy - h / 2, b.w, h), area, pad)
        }

        /** The console's buttons by number, and the two that are the app's. */
        private fun keys(box: Box, wanted: List<Int>) {
            val each = box.w / wanted.size
            wanted.forEachIndexed { i, key ->
                val r = Box(box.x + i * each, box.y, each, box.h)
                parts += when (key) {
                    RESET -> Part(Kind.RESET, r.inset(3 * dp), r, label = "RESET")
                    PADS -> Part(Kind.PADS, r.inset(3 * dp), r, label = if (both) "BOTH" else if (shown[0] == 0) "RIGHT" else "LEFT", legend = "HAND")
                    MODE -> Part(Kind.MODE, r.inset(3 * dp), r, label = if (o.strip) "STRIP" else "KEYS", legend = "TWIST")
                    else -> Part(Kind.KEY, r.inset(3 * dp), r, key, "${key + 1}", Machine.LEGENDS[key])
                }
            }
        }
    }

    private const val RESET = 4
    private const val PADS = 5
    private const val MODE = 6
}
