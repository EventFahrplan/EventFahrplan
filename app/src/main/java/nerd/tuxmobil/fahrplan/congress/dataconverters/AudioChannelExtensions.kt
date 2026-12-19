package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.AUDIO_STREAM
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.INTERPRETATION
import info.metadude.android.eventfahrplan.network.models.Session
import java.net.URI

internal fun Session.resolveAudioChannels(): List<AudioChannel> {
    if (audioChannels.isEmpty()) return emptyList()
    val links = audioChannels.mapNotNull { it.resolve(language) }
        .distinct()
        .sortedBy { it.type == INTERPRETATION }
    val linkedLanguages = links.filter { it.type == INTERPRETATION }.flatMap { it.languages }
    val announcements = audioChannels.filter { it.type == INTERPRETATION && it.url == null }
        .flatMap { it.languages }
        .mapNotNull { it.languageTag() }
        .distinctBy { it.lowercase() }
        .filterNot { tag -> linkedLanguages.any { it.equals(tag, ignoreCase = true) } }
        .map { AudioChannel(INTERPRETATION, url = null, languages = listOf(it)) }
    return links + announcements
}

private fun AudioChannel.resolve(spokenLanguage: String): AudioChannel? {
    val reference = url?.trim() ?: return null
    val uri = runCatching { URI(reference) }.getOrNull() ?: return null
    if (uri.host == null || uri.scheme?.lowercase() !in listOf("http", "https")) return null
    val tags = if (type == AUDIO_STREAM && languages.isEmpty()) {
        listOfNotNull(spokenLanguage.languageTag())
    } else {
        languages.mapNotNull { it.languageTag() }.distinctBy { it.lowercase() }
    }
    return copy(url = uri.toString(), languages = tags)
}

private fun String.languageTag() = trim().takeIf { tag ->
    tag.isNotEmpty() && tag.all { it.isLetterOrDigit() || it == '-' }
}
