package online.fujinet.go.channelf.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.min
import online.fujinet.go.channelf.Hands
import online.fujinet.go.channelf.MainActivity
import online.fujinet.go.channelf.core.Controls
import online.fujinet.go.channelf.core.Machine

/** Its part of the screen. */
const val REMOTE_CONTROLS = 0.24f

/** What a remote has no key for, beside the picture: the console's buttons and
 *  player 1's knob. The arrows go from one to the next, OK holds one, Back puts
 *  them away. */
@Composable
fun RemoteControls(ui: Ui) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
    AndroidView({ RemoteControlsView(it) { ui.closeAll() } },
        Modifier.fillMaxHeight().fillMaxWidth(REMOTE_CONTROLS).padding(10.dp))
}

/** Two in a row, and RESET alone at the end: 1 2, 3 4, PULL PUSH, the twists. */
const val REMOTE_SPOTS = 9
private val CONTACTS = listOf(Machine.PULL, Machine.PUSH, Machine.TWIST_CCW, Machine.TWIST_CW)

fun spotBeside(at: Int, code: Int): Int = when (code) {
    KeyEvent.KEYCODE_DPAD_LEFT -> if (at % 2 == 1) at - 1 else at
    KeyEvent.KEYCODE_DPAD_RIGHT -> if (at % 2 == 0 && at < 8) at + 1 else at
    KeyEvent.KEYCODE_DPAD_UP -> if (at >= 2) at - 2 else at
    KeyEvent.KEYCODE_DPAD_DOWN -> min(at + 2, 8)
    else -> at
}

fun spotBox(b: Box, at: Int): Box {
    val h = b.h / 5
    return if (at == 8) Box(b.x, b.y + 4 * h, b.w, h) else Box(b.x + at % 2 * b.w / 2, b.y + at / 2 * h, b.w / 2, h)
}

@SuppressLint("ViewConstructor")
private class RemoteControlsView(context: Context, private val close: () -> Unit) : View(context) {
    private val art = ControllerArt()
    private val dp = resources.displayMetrics.density
    private val now = Controls()
    private var at = 0
    private var held = -1

    init { isFocusable = true; isFocusableInTouchMode = true; defaultFocusHighlightEnabled = false; contentDescription = "Controls" }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); post { requestFocus() } }
    override fun onDetachedFromWindow() { release(); super.onDetachedFromWindow() }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = art.forget()

    private fun hold(spot: Int) {
        held = spot
        Hands.keys(Hands.From.REMOTE, when (spot) { in 0..3 -> 1 shl spot; 8 -> Machine.RESET; else -> 0 })
        Hands.hold(Hands.From.REMOTE, 0, if (spot in 4..7) CONTACTS[spot - 4] else 0)
        // what the console sees of it comes with its next frame
        invalidate()
        postInvalidateDelayed(50)
    }
    private fun release() { if (held >= 0) hold(-1) }

    override fun onKeyDown(code: Int, event: KeyEvent): Boolean {
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN ->
                at = spotBeside(at, code)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BUTTON_A -> if (event.repeatCount == 0) hold(at)
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> if (event.repeatCount == 0) close()
            else -> return super.onKeyDown(code, event)
        }
        invalidate()
        return true
    }

    override fun onKeyUp(code: Int, event: KeyEvent): Boolean = when (code) {
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BUTTON_A -> {
            val spot = held
            val shortest = if (spot in 0..3) MainActivity.SHORTEST_BUTTON_MS else MainActivity.SHORTEST_MS
            if (event.eventTime - event.downTime >= shortest) release()
            else postDelayed({ if (held == spot) release() }, shortest)
            true
        }
        else -> super.onKeyUp(code, event)
    }

    override fun onDraw(canvas: Canvas) {
        now.look()
        val all = Box(0f, 0f, width.toFloat(), height.toFloat())
        art.body(canvas, Body(Art.CASE, all), dp)
        for (spot in 0 until REMOTE_SPOTS) {
            val b = spotBox(all.inset(8 * dp), spot).inset(5 * dp)
            when (spot) {
                in 0..3 -> art.button(canvas, Part(Kind.KEY, b, b, spot, "${spot + 1}", Machine.LEGENDS[spot]), now.keys shr spot and 1 != 0, dp)
                8 -> art.button(canvas, Part(Kind.RESET, b, b, label = "RESET"), now.keys and Machine.RESET != 0, dp)
                else -> art.action(canvas, b, CONTACTS[spot - 4], now.pad(0) and CONTACTS[spot - 4] != 0, dp)
            }
            if (spot == at) art.chosen(canvas, b, dp)
        }
    }
}
