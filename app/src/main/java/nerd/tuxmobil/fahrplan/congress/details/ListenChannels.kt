package nerd.tuxmobil.fahrplan.congress.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.designsystem.texts.Text
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme
import nerd.tuxmobil.fahrplan.congress.extensions.showToast

@Composable
internal fun ListenChannels(channels: List<ListeningChannel>, enabled: Boolean) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val colors = EventFahrplanTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        channels.forEach { channel ->
            Button(
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary.copy(alpha = 0.18f),
                    contentColor = colors.onSurface,
                ),
                onClick = {
                    try {
                        uriHandler.openUri(channel.url)
                    } catch (_: IllegalArgumentException) {
                        context.showToast(R.string.share_error_activity_not_found, showShort = true)
                    }
                },
            ) {
                Text(
                    modifier = Modifier.clearAndSetSemantics { contentDescription = channel.contentDescription },
                    text = channel.title,
                )
            }
        }
    }
}
