package online.fujinet.go.channelf

import online.fujinet.go.channelf.core.Machine
import online.fujinet.go.channelf.core.Native

/** The two controllers and the console's buttons as the screen and a remote hold
 *  them: the machine gets the union, so none lets go of another's. Main thread. */
object Hands {
    enum class From { SCREEN, REMOTE }
    private const val KEYS = Machine.PADS               // the buttons, after the controllers
    private val held = Array(Machine.PADS + 1) { IntArray(From.entries.size) }
    private val sent = IntArray(Machine.PADS + 1)

    /** [mask]: a controller's contacts. */
    fun hold(from: From, pad: Int, mask: Int) = set(from, pad, mask)
    /** [mask]: buttons 1 to 4 and RESET, from bit 0. */
    fun keys(from: From, mask: Int) = set(from, KEYS, mask)

    private fun set(from: From, what: Int, mask: Int) {
        held[what][from.ordinal] = mask
        val all = held[what].fold(0) { a, b -> a or b }
        if (all == sent[what]) return
        sent[what] = all
        if (what == KEYS) Native.holdKeys(all) else Native.hold(what, all)
    }

    fun letGo() {
        for (p in held.indices) { held[p].fill(0); sent[p] = 0 }
        Native.releaseAll()
    }
}
