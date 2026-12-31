package online.fujinet.go.channelf.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import online.fujinet.go.channelf.Session
import online.fujinet.go.channelf.core.Native

/** The desktop's chf_bios_choice. */
val BIOS_CHOICES = listOf("Automatic", "Channel F (sl31253)", "System II (sl90025)", "None: FujiNet programs only")
const val BIOS_NONE = 3

/** Also where a Videocart leads that has no BIOS to run on. */
@Composable
fun BiosPage(ui: Ui) = Page(ui, "BIOS", help = "the-bios") {
    val changes by Session.changes.collectAsState()
    val waiting by Session.waiting.collectAsState()
    waiting?.let {
        Text("${it.nameWithoutExtension} is a Videocart, and they need the console's BIOS. It starts when that is in.",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Accent)
    }
    Text("The BIOS is Fairchild's own copyrighted program, so it does not come with this app: import a copy of yours. " +
        "It is two files, the second half and either first half. The app knows them by what is in them, whatever they are called. " +
        "CONFIG and FujiNet's programs run without it.", Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Dim)
    Item("Import…", "The files, or a zip that holds them, such as MAME's channelf.zip", Icons.Default.FileOpen, first = true) { ui.closeAll(); ui.importBios() }
    if (ui.tv) Item("Help", "How to do this on a TV", Icons.AutoMirrored.Filled.HelpOutline) { ui.open(Screen.HELP, "on-a-tv") }
    for (i in 0 until Native.romCount()) {
        val there = remember(changes) { Native.romAvailable(i) }
        val file = remember { File(Native.romFile(i)) }
        Item(Native.romTitle(i), if (there) "Imported" else "Not imported", end = {
            if (there) IconButton({ file.delete(); Session.restart() }) { Icon(Icons.Default.Delete, "Remove ${file.name}", tint = Dim) }
        })
    }
}
