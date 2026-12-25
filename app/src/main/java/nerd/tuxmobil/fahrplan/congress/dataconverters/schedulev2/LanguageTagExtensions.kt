package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

/**
 * Returns the trimmed language tag or `null` if it is empty or contains
 * characters other than letters, digits and hyphens.
 */
internal fun String.languageTag() = trim().takeIf { tag ->
    tag.isNotEmpty() && tag.all { it.isLetterOrDigit() || it == '-' }
}

/**
 * Returns the valid language tags, dropping case-insensitive duplicates.
 * The first spelling of a tag is kept.
 */
internal fun List<String>.toDistinctLanguageTags() = this
    .mapNotNull { it.languageTag() }
    .distinctBy { it.lowercase() }

internal fun List<String>.containsLanguageTag(languageTag: String) =
    any { it.equals(languageTag, ignoreCase = true) }
