package samples.config.compencil

import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.LocalTextEngine
import kotlin.use

fun main() {
    loadDesktopTextEngine().use { engine ->
        SdlApplication().run(
            WindowConfig(
                title = "XIcons Lite - Configured SVG folders - Compencil (native)",
                width = 720,
                height = 140,
            )
        ) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                CompencilGallery()
            }
        }
    }
}
