package info.metadude.android.eventfahrplan.database.extensions

import androidx.core.content.contentValuesOf
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.ADDRESS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.GEOLOCATION
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.NAME
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.SAME_AS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.URL
import info.metadude.android.eventfahrplan.database.models.Location

/**
 * Separator for the [Location.sameAs] URIs stored in a single column.
 * URIs cannot contain unescaped whitespace (RFC 3986), therefore a space is safe.
 */
internal const val SAME_AS_SEPARATOR = " "

fun Location.toContentValues() = contentValuesOf(
        NAME to name,
        ADDRESS to address,
        GEOLOCATION to geolocation,
        SAME_AS to if (sameAs.isEmpty()) null else sameAs.joinToString(SAME_AS_SEPARATOR),
        URL to url,
)
