package info.metadude.android.eventfahrplan.database.repositories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable
import info.metadude.android.eventfahrplan.database.extensions.toContentValues
import info.metadude.android.eventfahrplan.database.models.Location
import info.metadude.android.eventfahrplan.database.models.Session
import info.metadude.android.eventfahrplan.database.sqliteopenhelper.SessionsDBOpenHelper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RealSessionsDatabaseRepositoryLocationsTest {

    private companion object {
        const val DATABASE_NAME = "lectures"
        val CONGRESS_CENTER = Location(
            name = "Congress Center Hamburg",
            address = "Congressplatz 1, 20355 Hamburg",
            geolocation = """{"type":"Point","coordinates":[9.9856,53.5575]}""",
            sameAs = listOf(
                "https://www.openstreetmap.org/relation/2554571#v6",
                "https://www.wikidata.org/wiki/Q896114",
            ),
            url = "https://example.com/cch",
        )
        val CONFERENCE_CENTER = Location(name = "Conference Center")
    }

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var openHelper: SessionsDBOpenHelper
    private lateinit var repository: SessionsDatabaseRepository

    @BeforeEach
    fun setUp() {
        context.deleteDatabase(DATABASE_NAME)
        openHelper = SessionsDBOpenHelper(context)
        repository = RealSessionsDatabaseRepository(openHelper, NoLogging)
    }

    @AfterEach
    fun tearDown() {
        openHelper.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun updateSessionsStoresIdenticalLocationsOnce() {
        update(
            session("a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER),
            session("a1b2c3d4-0000-4000-8000-000000000002", CONGRESS_CENTER),
            session("a1b2c3d4-0000-4000-8000-000000000003", CONFERENCE_CENTER),
        )
        assertThat(locationsCount()).isEqualTo(2)
        assertThat(locationsBySessionId()).containsExactly(
            "a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER,
            "a1b2c3d4-0000-4000-8000-000000000002", CONGRESS_CENTER,
            "a1b2c3d4-0000-4000-8000-000000000003", CONFERENCE_CENTER,
        )
    }

    @Test
    fun updateSessionsMatchesLocationsAcrossUpdates() {
        update(session("a1b2c3d4-0000-4000-8000-000000000001", CONFERENCE_CENTER))
        update(session("a1b2c3d4-0000-4000-8000-000000000002", CONFERENCE_CENTER))
        assertThat(locationsCount()).isEqualTo(1)
    }

    @Test
    fun updateSessionsWithoutLocationReadsNoLocation() {
        update(session("a1b2c3d4-0000-4000-8000-000000000001", location = null))
        assertThat(locationsCount()).isEqualTo(0)
        assertThat(locationsBySessionId()).containsExactly("a1b2c3d4-0000-4000-8000-000000000001", null)
    }

    @Test
    fun updateSessionsDeletesLocationWhichIsNoLongerReferenced() {
        update(session("a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER))
        update(session("a1b2c3d4-0000-4000-8000-000000000001", CONFERENCE_CENTER))
        assertThat(locationsCount()).isEqualTo(1)
        assertThat(locationsBySessionId()).containsExactly("a1b2c3d4-0000-4000-8000-000000000001", CONFERENCE_CENTER)

        update(session("a1b2c3d4-0000-4000-8000-000000000001", location = null))
        assertThat(locationsCount()).isEqualTo(0)
    }

    @Test
    fun updateSessionsDeletesLocationOfDeletedSession() {
        update(
            session("a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER),
            session("a1b2c3d4-0000-4000-8000-000000000002", CONFERENCE_CENTER),
        )
        repository.updateSessions(emptyList(), emptyMap(), emptyMap(), listOf("a1b2c3d4-0000-4000-8000-000000000002"))
        assertThat(locationsCount()).isEqualTo(1)
        assertThat(locationsBySessionId()).containsExactly("a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER)
    }

    @Test
    fun queryScheduleStatisticCountsSessionsWithAndWithoutLocation() {
        update(
            session("a1b2c3d4-0000-4000-8000-000000000001", CONGRESS_CENTER),
            session("a1b2c3d4-0000-4000-8000-000000000002", CONGRESS_CENTER),
            session("a1b2c3d4-0000-4000-8000-000000000003", location = null),
        )
        val statistic = repository.queryScheduleStatistic().single { it.name == "location_id" }
        assertThat(statistic.countNone).isEqualTo(1)
        assertThat(statistic.countPresent).isEqualTo(2)
    }

    private fun session(sessionId: String, location: Location?) =
        Session(sessionId = sessionId, location = location)

    private fun update(vararg sessions: Session) {
        val contentValues = sessions.map { it.sessionId to it.toContentValues() }
        val locations = sessions
            .mapNotNull { session -> session.location?.let { session.sessionId to it.toContentValues() } }
            .toMap()
        repository.updateSessions(contentValues, locations, emptyMap(), emptyList())
    }

    private fun locationsBySessionId() = repository.querySessionsOrderedByDateUtc()
        .associate { it.sessionId to it.location }

    private fun locationsCount() = openHelper.readableDatabase
        .rawQuery("SELECT COUNT(*) FROM ${LocationsTable.NAME}", null)
        .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

    private object NoLogging : Logging {
        override fun d(tag: String, message: String) = Unit
        override fun e(tag: String, message: String) = Unit
        override fun report(tag: String, message: String) = Unit
    }

}
