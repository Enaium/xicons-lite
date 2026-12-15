package samples.config.compose

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "XIcons Lite - Configured SVG folders - Compose") {
        ComposeGallery()
    }
}
