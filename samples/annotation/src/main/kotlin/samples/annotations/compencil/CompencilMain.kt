package samples.annotations.compencil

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
import samples.annotations.AppIcons

@Composable
private fun Gallery() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("XIcons Lite - Annotations (Compencil)")
                Spacer(Modifier.height(12.dp))
                Row {
                    Icon(AppIcons.AnimalDog24Filled, contentDescription = "AnimalDog24Filled")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.Add24Regular, contentDescription = "Add24Regular")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.Alert24Filled, contentDescription = "Alert24Filled")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.AccessPoint, contentDescription = "AccessPoint")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.CircleOff, contentDescription = "CircleOff")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.Settings, contentDescription = "Settings")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.CheckCircleFilled, contentDescription = "CheckCircleFilled")
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.AlertTwotone, contentDescription = "AlertTwotone")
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
