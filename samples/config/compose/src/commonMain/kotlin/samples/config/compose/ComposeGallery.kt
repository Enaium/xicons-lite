package samples.config.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import samples.config.icons.compose.AntdIcons
import samples.config.icons.compose.FluentIcons
import samples.config.icons.compose.antd.Alert
import samples.config.icons.compose.antd.CheckCircle
import samples.config.icons.compose.fluent.Add24
import samples.config.icons.compose.fluent.AnimalDog24

@Composable
fun ComposeGallery() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp)) {
            Icon(FluentIcons.Filled.AnimalDog24, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(FluentIcons.Regular.Add24, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AntdIcons.Filled.CheckCircle, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AntdIcons.Twotone.Alert, contentDescription = null)
        }
        Text(" XIcons Lite - configured folders (Compose)")
    }
}
