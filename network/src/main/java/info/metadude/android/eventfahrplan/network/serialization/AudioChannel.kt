package info.metadude.android.eventfahrplan.network.serialization

import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.MARKDOWN_LINKS_DELIMITER
import info.metadude.android.eventfahrplan.commons.schedule.markdownLinkSegment
import java.net.URI

/** Resolve explicit audio references from schedule v1 XML, v1 JSON and v2 JSON. */
class AudioChannel(private val type: String?, private val ref: String?, private val language: String?) {

    companion object {
        const val ORIGINAL_PREFIX = "original:"

        @JvmStatic
        fun toMarkdownLinks(channels: List<AudioChannel>, baseUrl: String?, spokenLanguage: String?): String {
            if (channels.isEmpty()) return ""
            val base = baseUrl?.let { runCatching { URI(it.trim()) }.getOrNull() }
            return channels.sortedBy { it.type != "original" }
                .mapNotNull { it.toMarkdownLink(base, spokenLanguage) }
                .distinct()
                .joinToString(MARKDOWN_LINKS_DELIMITER)
        }
    }

    private fun toMarkdownLink(base: URI?, spokenLanguage: String?): String? {
        val title = when (type) {
            "original" -> ORIGINAL_PREFIX + (language ?: spokenLanguage).languageTag()
            "interpretation" -> language.languageTag().ifEmpty { return null }
            else -> return null
        }
        val reference = ref?.trim()?.ifEmpty { null } ?: return null
        val uri = runCatching { base?.resolve(reference) ?: URI(reference) }.getOrNull() ?: return null
        if (uri.host == null || uri.scheme?.lowercase() !in listOf("http", "https")) return null
        // Parentheses would interfere with Markdown link parsing.
        return markdownLinkSegment(title, uri.toString().replace("(", "%28").replace(")", "%29"))
    }

    private fun String?.languageTag() = this?.trim()?.takeIf { tag ->
        tag.all { it.isLetterOrDigit() || it == '-' }
    }.orEmpty()
}
