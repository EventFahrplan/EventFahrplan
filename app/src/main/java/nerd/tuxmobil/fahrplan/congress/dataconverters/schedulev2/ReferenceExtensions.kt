package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import info.metadude.android.eventfahrplan.commons.extensions.sanitize
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.android.eventfahrplan.network.models.AudioChannel.Type.AUDIO_STREAM
import info.metadude.kotlin.library.schedule.v2.models.Reference
import java.net.URI

/**
 * Returns `null` unless this is an audio reference with an absolute HTTP(S) URL.
 * An audio stream without languages falls back to the only [spokenLanguages] entry.
 */
internal fun Reference.toAudioChannel(spokenLanguages: List<String>): AudioChannel? {
    val audioChannelType = type.toAudioChannelType() ?: return null
    val uri = url.toHttpUriOrNull() ?: return null
    val languageTags = if (audioChannelType == AUDIO_STREAM && languages.isNullOrEmpty()) {
        listOfNotNull(spokenLanguages.singleOrNull()?.languageTag())
    } else {
        languages.orEmpty().toDistinctLanguageTags()
    }
    return AudioChannel(
        type = audioChannelType,
        url = uri.toString(),
        languages = languageTags,
        mimeType = mimeType,
        title = title.sanitize().ifEmpty { null },
    )
}

private fun String.toHttpUriOrNull(): URI? {
    val uri = runCatching { URI(trim()) }.getOrNull() ?: return null
    val isHttp = uri.scheme?.lowercase() in listOf("http", "https")
    return uri.takeIf { isHttp && it.host != null }
}
