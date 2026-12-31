package online.fujinet.go.channelf.core

/** chfsession.h's numbers. */
object Machine {
    const val WIDTH = 204
    const val HEIGHT = 232
    /** A PAL console's lines are taller: the same picture, this high. */
    private const val PAL_HEIGHT = 290

    val CONSOLES = listOf("Channel F", "Channel F System II", "Saba Videoplay (PAL)", "Saba Videoplay 2 (PAL)")
    fun pal(console: Int) = console >= 2

    const val PADS = 2                                  // the right controller is player 1's
    // a controller's contacts, as the console reads them
    const val RIGHT = 0x01
    const val LEFT = 0x02
    const val BACK = 0x04
    const val FORWARD = 0x08
    const val TWIST_CCW = 0x10
    const val TWIST_CW = 0x20
    const val PULL = 0x40
    const val PUSH = 0x80

    /** The console's buttons, 1 to 4, and RESET, as bits of a mask. */
    val LEGENDS = listOf("TIME", "MODE", "HOLD", "START")
    const val RESET = 1 shl 4

    // the targets that keys and gamepad buttons are given to
    const val DEBUG_TARGET = 22                         // the desktop's debugger
    const val TARGETS = 23
    fun target(pad: Int, contact: Int) = pad * 8 + Integer.numberOfTrailingZeros(contact)
    fun keyTarget(key: Int) = PADS * 8 + key            // 4 is RESET

    /** The picture's width over its height: as a television shows it, or with square pixels. */
    fun ratio(tv: Boolean, console: Int): Float =
        if (tv) 4f / 3f else WIDTH / (if (pal(console)) PAL_HEIGHT else HEIGHT).toFloat()
}

/** What the running cartridge is. */
enum class Kind { CONFIG, GAME, APP }

/** What [Native.controls] fills in. */
class Controls {
    val v = IntArray(9)
    fun look() = apply { Native.controls(v) }

    /** What is held on a controller, a bit for each contact. */
    fun pad(pad: Int) = v[pad]
    /** Buttons 1 to 4 and RESET. */
    val keys get() = v[2]
    val padGeneration get() = v[3]
    val running get() = v[4] != 0
    /** The running image's, however it was booted; 0 for CONFIG. */
    val crc get() = v[5]
    /** 1 up, 0 down, -1 not running. */
    val link get() = v[6]
    val kind get() = Kind.entries[v[7]]
    val needsBios get() = v[8] != 0
}
