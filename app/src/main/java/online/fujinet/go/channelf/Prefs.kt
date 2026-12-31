package online.fujinet.go.channelf

import online.fujinet.go.channelf.core.Native

/** Settings of this app's own, kept in the session's store beside the desktop's. */
class Flag(private val key: String, private val def: Boolean) {
    var on: Boolean
        get() = Native.getInt(key, if (def) 1 else 0) != 0
        set(v) { Native.setInt(key, if (v) 1 else 0); Session.changed() }
}

/** Which controllers are on the screen, whether they twist by a strip, and
 *  whether the stick is under the right thumb. */
data class Touch(val pads: Int = BOTH, val strip: Boolean = false, val swap: Boolean = false) {
    companion object {
        const val BOTH = 2

        /** Kept for each cartridge; CONFIG is 0. */
        fun of(crc: Int): Touch {
            val kept = Native.getStr(key(crc), "").split(' ')
            return Touch(kept[0].toIntOrNull()?.takeIf { it in 0..BOTH } ?: BOTH, kept.getOrNull(1) == "strip", kept.getOrNull(2) == "swap")
        }
        fun keep(crc: Int, t: Touch) {
            Native.setStr(key(crc), "${t.pads} ${if (t.strip) "strip" else "keys"} ${if (t.swap) "swap" else "-"}")
            Session.changed()
        }
        private fun key(crc: Int) = "touch_%08x".format(crc)
    }
}

object Prefs {
    val controls = Flag("touch_controls", true)
    val haptics = Flag("touch_haptics", true)
    val fullscreen = Flag("fullscreen", false)
    val showBindings = Flag("controllers_show_bindings", false)
    val soundBehind = Flag("sound_behind", false)
}
