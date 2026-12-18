package info.metadude.android.eventfahrplan.database.extensions

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.ADDRESS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.GEOLOCATION
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.NAME
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.SAME_AS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable.Columns.URL
import info.metadude.android.eventfahrplan.database.models.Location
import org.junit.jupiter.api.Test

class LocationExtensionsTest {

    @Test
    fun toContentValuesWithPropertiesWithNonNullValues() {
        val location = Location(
                name = "Conference Center",
                address = "Congressplatz 1, 20355 Hamburg",
                geolocation = """{"type":"Point","coordinates":[9.9856,53.5575]}""",
                sameAs = listOf("https://www.openstreetmap.org/relation/2554571#v6", "https://www.wikidata.org/wiki/Q896114"),
                url = "https://example.com",
        )
        val values = location.toContentValues()
        assertThat(values.getAsString(NAME)).isEqualTo("Conference Center")
        assertThat(values.getAsString(ADDRESS)).isEqualTo("Congressplatz 1, 20355 Hamburg")
        assertThat(values.getAsString(GEOLOCATION)).isEqualTo("""{"type":"Point","coordinates":[9.9856,53.5575]}""")
        assertThat(values.getAsString(SAME_AS)).isEqualTo("https://www.openstreetmap.org/relation/2554571#v6 https://www.wikidata.org/wiki/Q896114")
        assertThat(values.getAsString(URL)).isEqualTo("https://example.com")
    }

    @Test
    fun toContentValuesWithPropertiesWithDefaultValues() {
        val location = Location(name = "Conference Center")
        val values = location.toContentValues()
        assertThat(values.getAsString(NAME)).isEqualTo("Conference Center")
        assertThat(values.getAsString(ADDRESS)).isNull()
        assertThat(values.getAsString(GEOLOCATION)).isNull()
        assertThat(values.getAsString(SAME_AS)).isNull()
        assertThat(values.getAsString(URL)).isNull()
    }

}
