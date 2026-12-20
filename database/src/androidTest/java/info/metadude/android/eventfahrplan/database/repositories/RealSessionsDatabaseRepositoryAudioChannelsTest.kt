package info.metadude.android.eventfahrplan.database.repositories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.AudioChannelsTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.AUDIO_CHANNELS
import info.metadude.android.eventfahrplan.database.extensions.toContentValue
import info.metadude.android.eventfahrplan.database.extensions.toContentValues
import info.metadude.android.eventfahrplan.database.models.AudioChannel
import info.metadude.android.eventfahrplan.database.models.AudioChannel.Type.AUDIO_STREAM
import info.metadude.android.eventfahrplan.database.models.AudioChannel.Type.INTERPRETATION
import info.metadude.android.eventfahrplan.database.models.Session
import info.metadude.android.eventfahrplan.database.sqliteopenhelper.SessionsDBOpenHelper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RealSessionsDatabaseRepositoryAudioChannelsTest {

    private companion object {
        const val DATABASE_NAME = "lectures"
        val STREAM = AudioChannel(
            type = AUDIO_STREAM,
            url = "https://example.org/#main",
            languages = listOf("en"),
        )
        val INTERPRETATION_WITHOUT_LANGUAGES = AudioChannel(
            type = INTERPRETATION,
            url = "https://example.org/#interpretation",
            languages = emptyList(),
            title = "Interpretation (en, audio)",
        )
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
    fun updateSessionsStoresAudioChannelsInOrder() {
        update(
            "a1b2c3d4-0000-4000-8000-000000000001" to listOf(
                STREAM,
                INTERPRETATION_WITHOUT_LANGUAGES,
            )
        )
        assertThat(audioChannelsOf("a1b2c3d4-0000-4000-8000-000000000001"))
            .containsExactly(STREAM, INTERPRETATION_WITHOUT_LANGUAGES).inOrder()
    }

    @Test
    fun audioChannelWithoutLanguagesIsReadWithoutLanguages() {
        update("a1b2c3d4-0000-4000-8000-000000000001" to listOf(INTERPRETATION_WITHOUT_LANGUAGES))
        val audioChannel = audioChannelsOf("a1b2c3d4-0000-4000-8000-000000000001").single()
        assertThat(audioChannel.languages).isEmpty()
    }

    @Test
    fun querySessionsOrderedByDateUtcReadsAudioChannelsOfEachSession() {
        update(
            "a1b2c3d4-0000-4000-8000-000000000001" to listOf(
                STREAM,
                INTERPRETATION_WITHOUT_LANGUAGES,
            ),
            "a1b2c3d4-0000-4000-8000-000000000002" to listOf(STREAM),
            "a1b2c3d4-0000-4000-8000-000000000003" to emptyList(),
        )
        val audioChannelsBySessionId = repository.querySessionsOrderedByDateUtc()
            .associate { it.sessionId to it.audioChannels }
        assertThat(audioChannelsBySessionId).containsExactly(
            "a1b2c3d4-0000-4000-8000-000000000001",
            listOf(STREAM, INTERPRETATION_WITHOUT_LANGUAGES),
            "a1b2c3d4-0000-4000-8000-000000000002",
            listOf(STREAM),
            "a1b2c3d4-0000-4000-8000-000000000003",
            emptyList<AudioChannel>(),
        )
    }

    /**
     * Engelsystem shift updates read all sessions and write them back.
     */
    @Test
    fun writingBackSessionsReadInBulkKeepsTheirAudioChannels() {
        update(
            "a1b2c3d4-0000-4000-8000-000000000001" to listOf(
                STREAM,
                INTERPRETATION_WITHOUT_LANGUAGES,
            )
        )
        val sessions = repository.querySessionsOrderedByDateUtc()
        repository.updateSessions(
            sessions.map { it.sessionId to it.toContentValues() },
            emptyMap(),
            sessions.associate { session -> session.sessionId to session.audioChannels.map { it.toContentValue() } },
            emptyList(),
        )
        assertThat(audioChannelsOf("a1b2c3d4-0000-4000-8000-000000000001"))
            .containsExactly(STREAM, INTERPRETATION_WITHOUT_LANGUAGES).inOrder()
    }

    @Test
    fun updateSessionsDeletesAudioChannelsOfDeletedSession() {
        update(
            "a1b2c3d4-0000-4000-8000-000000000001" to listOf(STREAM),
            "a1b2c3d4-0000-4000-8000-000000000002" to listOf(STREAM),
        )
        repository.updateSessions(
            emptyList(),
            emptyMap(),
            emptyMap(),
            listOf("a1b2c3d4-0000-4000-8000-000000000002"),
        )
        assertThat(audioChannelsCount()).isEqualTo(1)
    }

    @Test
    fun queryScheduleStatisticCountsSessionsWithAndWithoutAudioChannels() {
        update(
            "a1b2c3d4-0000-4000-8000-000000000001" to listOf(
                STREAM,
                INTERPRETATION_WITHOUT_LANGUAGES,
            ),
            "a1b2c3d4-0000-4000-8000-000000000002" to listOf(STREAM),
            "a1b2c3d4-0000-4000-8000-000000000003" to emptyList(),
        )
        val statistic = repository.queryScheduleStatistic().single { it.name == AUDIO_CHANNELS }
        assertThat(statistic.countNone).isEqualTo(1)
        assertThat(statistic.countPresent).isEqualTo(2)
    }

    private fun update(vararg audioChannelsBySessionId: Pair<String, List<AudioChannel>>) {
        val contentValues = audioChannelsBySessionId.map { (sessionId, _) ->
            sessionId to Session(sessionId = sessionId).toContentValues()
        }
        val audioChannels = audioChannelsBySessionId.associate { (sessionId, audioChannels) ->
            sessionId to audioChannels.map { it.toContentValue() }
        }
        repository.updateSessions(
            contentValues,
            emptyMap(),
            audioChannels,
            emptyList(),
        )
    }

    private fun audioChannelsOf(sessionId: String) =
        repository.querySessionBySessionId(sessionId).audioChannels

    private fun audioChannelsCount() = openHelper.readableDatabase
        .rawQuery("SELECT COUNT(*) FROM ${AudioChannelsTable.NAME}", null)
        .use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private object NoLogging : Logging {
        override fun d(tag: String, message: String) = Unit
        override fun e(tag: String, message: String) = Unit
        override fun report(tag: String, message: String) = Unit
    }

}
