package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel.Type.INTERPRETATION
import info.metadude.android.eventfahrplan.network.models.Session
import java.net.URI

internal fun Session.resolveAudioChannels(): List<AudioChannel> {
    if (audioChannels.isEmpty()) return emptyList()
    val base = audioBaseUrl?.let { runCatching { URI(it.trim()) }.getOrNull() }
    val links = audioChannels.mapNotNull { it.resolve(base, language) }
        .distinct()
        .sortedBy { it.type == INTERPRETATION }
    val linkedLanguages = links.filter { it.type == INTERPRETATION }.mapNotNull { it.language?.lowercase() }
    val announcements = audioChannels.filter { it.type == INTERPRETATION && it.url == null }
        .mapNotNull { it.language.languageTag() }
        .distinctBy { it.lowercase() }
        .filterNot { it.lowercase() in linkedLanguages }
        .map { AudioChannel(INTERPRETATION, url = null, language = it) }
    return links + announcements
}

private fun AudioChannel.resolve(base: URI?, spokenLanguage: String): AudioChannel? {
    val reference = url?.trim()?.ifEmpty { null } ?: return null
    val uri = runCatching { base?.resolve(reference) ?: URI(reference) }.getOrNull() ?: return null
    if (uri.host == null || uri.scheme?.lowercase() !in listOf("http", "https")) return null
    // Stage audio inherits the spoken language. A list such as "de,en" is not a single tag and stays unset.
    val tag = (language ?: spokenLanguage.takeIf { type != INTERPRETATION }).languageTag()
    return copy(url = uri.toString(), language = tag)
}

private fun String?.languageTag() = this?.trim()?.takeIf { tag ->
    tag.isNotEmpty() && tag.all { it.isLetterOrDigit() || it == '-' }
}
