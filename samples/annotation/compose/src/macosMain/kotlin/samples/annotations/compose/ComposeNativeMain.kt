package samples.annotations.compose

import androidx.compose.ui.window.Window
import platform.AppKit.NSApplication
import platform.AppKit.NSApplicationActivationPolicy

fun main() {
    val application = NSApplication.sharedApplication
    application.setActivationPolicy(NSApplicationActivationPolicy.NSApplicationActivationPolicyRegular)
    Window(title = "XIcons Lite - Annotations - Compose (macOS)") {
        ComposeGallery()
    }
    application.run()
}
