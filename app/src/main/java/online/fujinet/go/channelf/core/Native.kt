package online.fujinet.go.channelf.core

import android.view.Surface

/**
 * The native side: the Fairchild Channel F with the FujiNet cartridge, the desktop's
 * session layer, the display and the audio device (app/src/main/cpp/jni_bridge.cpp,
 * and chfsession.h for what each call means). [create] comes first.
 */
object Native {
    init { System.loadLibrary("channelf") }

    // lifecycle (on the session's worker thread)
    external fun create(configDir: String, dataDir: String): Boolean
    external fun start(): Boolean
    external fun restart(): Boolean
    external fun stop()
    external fun isRunning(): Boolean
    external fun lastError(): String
    /** Plays the cartridge file at [path] in a power cycle; "" is CONFIG. */
    external fun insert(path: String): Boolean
    /** The console's RESET, for a moment. */
    external fun reset()
    /** Null when these bytes can be a cartridge, else why they cannot. */
    external fun cartProblem(image: ByteArray): String?

    /** A Videocart does, while there is none; FujiNet's own programs do not. */
    external fun cartNeedsBios(path: String): Boolean
    /** Onto FujiNet's SD card; "+" and where, or "-" and why not. */
    external fun importToSd(path: String): String

    // the BIOS's ROMs, which the user has
    external fun romCount(): Int
    external fun romTitle(i: Int): String
    external fun romFile(i: Int): String
    external fun romAvailable(i: Int): Boolean
    /** By size and CRC-32; a zip by what is in it. */
    external fun isRom(path: String): Boolean
    /** A line for the user, "+" before it when something was imported. */
    external fun romImport(path: String): String
    /** The first half that runs, by its number above, or -1 for the app's stand-in. */
    external fun biosInUse(): Int
    external fun haveBios(): Boolean

    // picture and sound
    external fun setSurface(surface: Surface?)
    external fun setSurfaceSize(w: Int, h: Int)
    external fun setDisplayOptions(smooth: Boolean, aspect: Boolean)
    external fun setVisible(on: Boolean)
    external fun report(): String
    external fun frameCount(): Long
    external fun screenshot(): IntArray?
    external fun setVolume(percent: Int)
    /** Over the volume, and not saved: 0 while the app is out of sight. */
    external fun setGain(gain: Float)

    // settings
    external fun getInt(key: String, def: Int): Int
    external fun setInt(key: String, value: Int)
    external fun getStr(key: String, def: String): String
    external fun setStr(key: String, value: String)
    external fun flush()

    // input
    external fun press(target: Int, down: Boolean)
    /** Everything the screen and a remote hold of a controller, and of the
     *  console's buttons; see [online.fujinet.go.channelf.Hands]. */
    external fun hold(pad: Int, mask: Int)
    external fun holdKeys(mask: Int)
    external fun releaseAll()
    /** Whether a gamepad's right stick twists, pulls and pushes. */
    external fun setRightStick(on: Boolean)
    /** See jni_bridge.cpp and [Controls]. */
    external fun controls(out: IntArray)
    external fun key(keysym: Int, down: Boolean, ctrl: Boolean): Boolean
    external fun keysymFromEvdev(code: Int): Int
    external fun keysymName(keysym: Int): String
    external fun keyReserved(keysym: Int): Boolean

    // bindings
    external fun targetName(target: Int): String?
    external fun bindingKey(target: Int): Int
    external fun bindingButton(target: Int): Int
    external fun bindKey(target: Int, keysym: Int): String
    external fun bindButton(target: Int, button: Int): String
    external fun bindingClear(target: Int)
    external fun bindingsReset()
    external fun padButtonName(button: Int): String

    // gamepads
    external fun padAdded(device: Int, name: String, descriptor: String, mapped: Boolean)
    external fun padRemoved(device: Int)
    external fun padButton(device: Int, button: Int, down: Boolean)
    external fun padAxes(device: Int, axes: FloatArray)
    external fun padsRelease()
    external fun padCount(): Int
    external fun padName(i: Int): String
    external fun padAssign(i: Int, pad: Int)
    external fun padAssignment(i: Int): Int
    external fun padPort(i: Int): Int
    external fun padEvent(): String
    external fun captureBegin()
    external fun captureCancel()
    external fun capturePoll(): Int

    /** Bit 0: Reset to CONFIG. */
    external fun takeSysaction(): Int

    // FujiNet
    external fun fujinetRunning(): Boolean
    external fun fujinetExternal(): Boolean
    external fun fujinetEndpoint(): String
    external fun webUiUrl(): String
    external fun fujinetLog(): String
    external fun fujinetRestart(): Boolean
    external fun fujinetEnded(): Boolean
    external fun validHostPort(text: String): Boolean
}
