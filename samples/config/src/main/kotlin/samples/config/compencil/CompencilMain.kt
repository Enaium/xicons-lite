package samples.config.compencil

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.*
import samples.config.icons.compencil.AntdIcons
import samples.config.icons.compencil.FluentIcons
import samples.config.icons.compencil.antd.Alert
import samples.config.icons.compencil.antd.CheckCircle
import samples.config.icons.compencil.fluent.Add24
import samples.config.icons.compencil.fluent.Alert24
import samples.config.icons.compencil.fluent.AnimalDog24
import kotlin.use

@Composable
private fun Gallery() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("XIcons Lite - Configured SVG folders (Compencil)")
                Spacer(Modifier.height(12.dp))
                Row {
                    Icon(FluentIcons.Filled.AnimalDog24, contentDescription = "AnimalDog24")
                    Spacer(Modifier.width(8.dp))
                    Icon(FluentIcons.Filled.Alert24, contentDescription = "Alert24")
                    Spacer(Modifier.width(8.dp))
                    Icon(FluentIcons.Regular.Add24, contentDescription = "Add24")
                    Spacer(Modifier.width(8.dp))
                    Icon(AntdIcons.Filled.CheckCircle, contentDescription = "CheckCircle")
                    Spacer(Modifier.width(8.dp))
                    Icon(AntdIcons.Twotone.Alert, contentDescription = "Alert")
                }
            }
        }
    }
}

fun main() {
    loadDesktopTextEngine().use { engine ->
        SdlApplication().run(
            WindowConfig(
                title = "XIcons Lite - Annotations - Compencil",
                width = 720,
                height = 140,
            )
        ) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                Gallery()
            }
        }
    }
}
