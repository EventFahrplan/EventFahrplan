package nerd.tuxmobil.fahrplan.congress.details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.AUDIO_STREAM
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.INTERPRETATION
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.ORIGINAL
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.ButtonBox
import nerd.tuxmobil.fahrplan.congress.designsystem.icons.IconDecorativeVector
import nerd.tuxmobil.fahrplan.congress.designsystem.texts.Text
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme

@Composable
internal fun ListenLink(channels: List<ListeningChannel>, onListen: () -> Unit) {
    val colors = EventFahrplanTheme.colorScheme
    val isC3lingo = remember(channels) {
        val urls = channels.mapNotNull { it.url }
        urls.isNotEmpty() && urls.all { it.toUri().host.equals("audio.c3lingo.org", ignoreCase = true) }
    }
    val listen = stringResource(R.string.session_details_listen)
    val playable = channels.any { it.url != null }
    val interpretations = channels.filter { it.type == INTERPRETATION }
    val languages = interpretations.map { it.title }.filter { it.isNotEmpty() }.distinct()
    val label = when {
        languages.isNotEmpty() -> stringResource(R.string.session_details_interpreted_into, languages.joinToString(", "))
        interpretations.isNotEmpty() -> stringResource(R.string.session_details_translation_available)
        else -> listen
    }

    DisableSelection {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (playable) Modifier.clickable(role = Role.Button, onClickLabel = listen, onClick = onListen) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.session_details_icon_padding)),
        ) {
            MetadataItem(
                modifier = Modifier.weight(1f, fill = false),
                text = label.uppercase(),
                contentDescription = label,
                icon = if (isC3lingo) R.drawable.ic_c3lingo else R.drawable.ic_translate,
            )
            if (playable) {
                IconDecorativeVector(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    modifier = Modifier.size(16.dp),
                    tint = colors.sessionDetailBarIcon,
                )
            }
        }
    }
}

// Collection restarts on return to the screen. Only the two boundaries need a wake-up.
internal fun audioAvailability(window: LongRange, now: () -> Long = System::currentTimeMillis) = flow {
    val untilOpen = window.first - now()
    if (untilOpen > 0) {
        emit(false)
        delay(untilOpen)
    }
    val untilClose = window.last + 1 - now()
    if (untilClose > 0) {
        emit(true)
        delay(untilClose)
    }
    emit(false)
}

@Composable
internal fun ListenChannels(channels: List<ListeningChannel>, windowMillis: LongRange) {
    val availability = remember(windowMillis) { audioAvailability(windowMillis) }
    val enabled by availability.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis() in windowMillis)
    val uriHandler = LocalUriHandler.current
    val colors = EventFahrplanTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        channels.forEach { channel ->
            val url = channel.url ?: return@forEach
            val title = when {
                channel.type == ORIGINAL && channel.title.isEmpty() -> stringResource(R.string.session_details_original_sound)
                channel.type == ORIGINAL -> stringResource(R.string.session_details_original_language, channel.title)
                channel.title.isNotEmpty() -> channel.title
                channel.type == AUDIO_STREAM -> stringResource(R.string.session_details_audio)
                else -> stringResource(R.string.session_details_interpretation)
            }
            val description = when {
                channel.title.isEmpty() -> title
                channel.type == ORIGINAL -> stringResource(R.string.session_details_original_description, channel.title)
                else -> stringResource(R.string.session_details_listen_in_language, title)
            }
            ButtonBox(
                modifier = Modifier
                    .clickable(enabled = enabled, role = Role.Button) {
                        if (System.currentTimeMillis() in windowMillis) uriHandler.openUri(url)
                    }
                    .widthIn(min = 48.dp)
                    .heightIn(min = 40.dp),
                color = if (enabled) colors.primary.copy(alpha = 0.18f) else colors.onSurface.copy(alpha = 0.06f),
            ) {
                Text(
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description }.padding(horizontal = 10.dp),
                    text = title,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.45f),
                )
            }
        }
    }
}
