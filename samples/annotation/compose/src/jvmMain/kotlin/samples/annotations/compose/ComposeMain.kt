package samples.annotations.compose

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "XIcons Lite - Annotations - Compose") {
        ComposeGallery()
    }
}
