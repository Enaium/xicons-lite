package samples.annotations.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import samples.annotations.AppIcons

@Composable
fun ComposeGallery() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.AnimalDog24Filled, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.Add24Regular, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.Alert24Filled, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.AccessPoint, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.CircleOff, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.Settings, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.CheckCircleFilled, contentDescription = null)
        }
        Box(Modifier.size(24.dp)) {
            Icon(AppIcons.AlertTwotone, contentDescription = null)
        }
        Text(" XIcons Lite - annotations (Compose)")
    }
}
