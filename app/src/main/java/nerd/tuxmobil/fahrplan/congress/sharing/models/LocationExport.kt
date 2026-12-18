package nerd.tuxmobil.fahrplan.congress.sharing.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import nerd.tuxmobil.fahrplan.congress.models.Location

@JsonClass(generateAdapter = true)
data class LocationExport(
    val name: String,
    val address: String? = null,
    val geolocation: Any? = null, // GeoJSON object, exported as is.
    @param:Json(name = "same_as")
    val sameAs: List<String>? = null,
    val url: String? = null,
) {
    constructor(location: Location) : this(
        name = location.name,
        address = location.address,
        geolocation = location.geolocation?.toJsonValue(),
        sameAs = location.sameAs.ifEmpty { null },
        url = location.url,
    )
}

private val jsonValueAdapter by lazy { Moshi.Builder().build().adapter(Any::class.java) }

/**
 * Parses the stored GeoJSON text so that it is exported as a JSON object instead of a string.
 * Returns `null` if the text is not valid JSON.
 */
private fun String.toJsonValue(): Any? = try {
    jsonValueAdapter.fromJson(this)
} catch (_: Exception) {
    null
}
