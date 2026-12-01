@file:JvmName("XmlPullParsers")

package info.metadude.android.eventfahrplan.network.serialization

import info.metadude.android.eventfahrplan.commons.extensions.sanitize
import org.xmlpull.v1.XmlPullParser

fun XmlPullParser.getSanitizedText(): String =
    text.sanitize()

fun XmlPullParser.getSanitizedAttributeNullableValue(name: String): String? {
    val sanitized = getAttributeValue(null, name).sanitize()
    return sanitized.ifEmpty { null }
}

private val UUID_PATTERN = Regex("""^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$""")

/**
 * Returns the sanitized value of the guid attribute with the given [name] or null if it is
 * missing or empty. A value in UUID format is lowercased to match the normalized form
 * produced by the JSON schedule parsers so that guids stay stable across formats.
 */
fun XmlPullParser.getSanitizedGuidAttributeNullableValue(name: String): String? {
    val sanitized = getSanitizedAttributeNullableValue(name) ?: return null
    return if (UUID_PATTERN.matches(sanitized)) sanitized.lowercase() else sanitized
}
