package info.metadude.android.eventfahrplan.network.models

/**
 * Network model representing the location at which a [Session] takes place.
 */
data class Location(

        val name: String,
        val address: String? = null,
        val geolocation: String? = null, // GeoJSON object
        val sameAs: List<String> = emptyList(), // URIs
        val url: String? = null,

)
