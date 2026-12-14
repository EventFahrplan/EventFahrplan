package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.MARKDOWN_LINKS_DELIMITER
import info.metadude.android.eventfahrplan.commons.schedule.markdownLinkSegment
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.android.eventfahrplan.network.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.MarkdownConverter
import java.net.URI

internal const val ORIGINAL_PREFIX = "original:"

internal fun Session.resolveAudioChannels(): List<AudioChannel> {
    if (audioChannels.isEmpty()) return emptyList()
    val base = audioBaseUrl?.let { runCatching { URI(it.trim()) }.getOrNull() }
    return audioChannels.mapNotNull { it.resolve(base, language) }
        .distinct()
        .sortedBy { it.type != "original" }
}

private fun AudioChannel.resolve(base: URI?, spokenLanguage: String): AudioChannel? {
    val tag = when (type) {
        "original" -> (language ?: spokenLanguage).languageTag()
        "interpretation" -> language.languageTag().ifEmpty { return null }
        else -> return null
    }
    val reference = ref?.trim()?.ifEmpty { null } ?: return null
    val uri = runCatching { base?.resolve(reference) ?: URI(reference) }.getOrNull() ?: return null
    if (uri.host == null || uri.scheme?.lowercase() !in listOf("http", "https")) return null
    // Match the stored URI when comparing an import with the previous schedule.
    val url = uri.toString().replace("(", "%28").replace(")", "%29")
    return copy(ref = url, language = tag)
}

private fun String?.languageTag() = this?.trim()?.takeIf { tag ->
    tag.all { it.isLetterOrDigit() || it == '-' }
}.orEmpty()

internal fun List<AudioChannel>.toAudioChannelLinks() = joinToString(MARKDOWN_LINKS_DELIMITER) { channel ->
    val prefix = if (channel.type == "original") ORIGINAL_PREFIX else ""
    markdownLinkSegment(prefix + channel.language.orEmpty(), requireNotNull(channel.ref))
}

internal fun String.toAudioChannels() = MarkdownConverter.extractLinks(this) { title, url ->
    val type = if (title.startsWith(ORIGINAL_PREFIX)) "original" else "interpretation"
    AudioChannel(type, url, title.removePrefix(ORIGINAL_PREFIX))
}
