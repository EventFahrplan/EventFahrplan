package info.metadude.android.eventfahrplan.database.models

/**
 * Database model representing the location at which a [Session] takes place.
 * Stored in a separate table. Sessions reference it via [Session.locationId].
 */
data class Location(

        val name: String,
        val address: String? = null,
        val geolocation: String? = null, // GeoJSON object
        val sameAs: List<String> = emptyList(), // URIs
        val url: String? = null,

)
