package info.metadude.android.eventfahrplan.database.extensions

import androidx.core.content.contentValuesOf
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.AudioChannelsTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.AudioChannelsTable.Columns
import info.metadude.android.eventfahrplan.database.models.AudioChannel

fun AudioChannel.toContentValue() = contentValuesOf(
    Columns.TYPE to type.name,
    Columns.URL to url,
    Columns.LANGUAGES to languages.toLanguagesColumnValue(),
    Columns.MIME_TYPE to mimeType,
    Columns.TITLE to title,
)

/**
 * Joins the non-empty [languages][AudioChannel.languages] for the [Columns.LANGUAGES] column.
 * The inverse function is [toLanguages].
 */
internal fun List<String>.toLanguagesColumnValue() = this
    .filter { it.isNotEmpty() }
    .joinToString(AudioChannelsTable.Separators.COMMA)

/**
 * Splits a [Columns.LANGUAGES] column value into languages.
 * An empty value results in an empty list, not in a list holding one empty language.
 */
internal fun String.toLanguages() = this
    .split(AudioChannelsTable.Separators.COMMA)
    .filter { it.isNotEmpty() }
