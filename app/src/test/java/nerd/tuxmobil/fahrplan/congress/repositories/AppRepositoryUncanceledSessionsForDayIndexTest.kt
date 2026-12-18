package nerd.tuxmobil.fahrplan.congress.repositories

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import info.metadude.android.eventfahrplan.database.models.Favorite
import info.metadude.android.eventfahrplan.database.repositories.AlarmsDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.FavoritesDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.SessionsDatabaseRepository
import kotlinx.coroutines.test.runTest
import nerd.tuxmobil.fahrplan.congress.TestExecutionContext
import nerd.tuxmobil.fahrplan.congress.exceptions.ExceptionHandling
import nerd.tuxmobil.fahrplan.congress.models.RoomData
import nerd.tuxmobil.fahrplan.congress.models.ScheduleData
import nerd.tuxmobil.fahrplan.congress.preferences.SharedPreferencesRepository
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.coroutines.CoroutineContext
import info.metadude.android.eventfahrplan.database.models.Alarm as AlarmDatabaseModel
import info.metadude.android.eventfahrplan.database.models.Location as LocationDatabaseModel
import info.metadude.android.eventfahrplan.database.models.Session as SessionDatabaseModel
import nerd.tuxmobil.fahrplan.congress.models.Alarm as AlarmAppModel
import nerd.tuxmobil.fahrplan.congress.models.Session as SessionAppModel

/**
 * Covers [AppRepository.uncanceledSessionsForDayIndex].
 */
class AppRepositoryUncanceledSessionsForDayIndexTest {

    private val sessionId = "123"
    private val dayIndex = 1
    private val roomName = "Room 1"
    private val alarmsDatabaseRepository = InMemoryAlarmRepository()
    private val favoritesDatabaseRepository = InMemoryFavoritesDatabaseRepository()
    private val roomProvider = object : RoomProvider {
        override val prioritizedRooms: List<String> = emptyList()
        override val deprioritizedRooms: List<String> = emptyList()
    }
    private val sessionsTransformer = SessionsTransformer(roomProvider)

    private val testableAppRepository: AppRepository
        get() = with(AppRepository) {
            val executionContext = TestExecutionContext
            initialize(
                context = mock(),
                logging = mock(),
                executionContext = executionContext,
                databaseScope = DatabaseScope.of(executionContext, StandardOutputExceptionHandler),
                networkScope = mock(),
                okHttpClient = mock(),
                alarmsDatabaseRepository = alarmsDatabaseRepository,
                sessionsDatabaseRepository = createSessionsDatabaseRepository(),
                favoritesDatabaseRepository = favoritesDatabaseRepository,
                scheduleNetworkRepository = mock(),
                engelsystemRepository = mock(),
                sharedPreferencesRepository = createSharedPreferencesRepository(),
                settingsRepository = mock(),
                sessionsTransformer = sessionsTransformer,
            )
            return this
        }

    @Nested
    inner class Alarm {

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session with alarm when updateAlarm is invoked`() =
            runTest {
                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = false, // initially no alarm
                    ))

                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate scheduling an alarm
                    testableAppRepository.updateAlarm(createAlarm())
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = true, // alarm is now set
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without alarm when deleteAlarmForAlarmId is invoked`() =
            runTest {
                testableAppRepository.updateAlarm(createAlarm())

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = true, // initially alarm is set
                    ))

                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate canceling specific alarm
                    testableAppRepository.deleteAlarmForAlarmId(0)
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = false, // alarm is now canceled
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without alarm when deleteAlarmForSessionId is invoked`() =
            runTest {
                testableAppRepository.updateAlarm(createAlarm())

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = true, // initially alarm is set
                    ))

                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate canceling specific alarm
                    testableAppRepository.deleteAlarmForSessionId(sessionId)
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = false, // alarm is now canceled
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without alarm when deleteAllAlarms is invoked`() =
            runTest {
                testableAppRepository.updateAlarm(createAlarm())

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = true, // initially alarm is set
                    ))

                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate canceling all alarms
                    testableAppRepository.deleteAllAlarms()
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = false, // alarm is now canceled
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without alarm when onAlarmFired is invoked`() =
            runTest {
                testableAppRepository.updateAlarm(createAlarm())

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = true, // initially alarm is set
                    ))

                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate the alarm firing
                    testableAppRepository.onAlarmFired(sessionId)
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false,
                        hasAlarm = false, // fired alarm is now deleted
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

    }

    @Nested
    inner class Favorites {

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session with favorite when updateFavorite is invoked`() =
            runTest {
                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = false, // initially no favorite
                        hasAlarm = false,
                    ))
                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate favoring a session
                    testableAppRepository.updateFavorite(SessionAppModel(sessionId))
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = true, // favorite is now set
                        hasAlarm = false,
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without favorite when deleteFavorite is invoked`() =
            runTest {
                testableAppRepository.updateFavorite(createSession(isFavorite = true, hasAlarm = false))

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = true, // initially with favorite
                        hasAlarm = false,
                    ))
                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate removing favorite from session
                    testableAppRepository.deleteFavorites(sessionId)
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false, // favorite is now removed
                        hasAlarm = false,
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

        @Test
        fun `uncanceledSessionsForDayIndex emits ScheduleData containing session without favorite when deleteAllFavorites is invoked`() =
            runTest {
                testableAppRepository.updateFavorite(createSession(isFavorite = true, hasAlarm = false))

                testableAppRepository.uncanceledSessionsForDayIndex.test {
                    val expectedScheduleData1 = createScheduleData(createSession(
                        isFavorite = true, // initially with favorite
                        hasAlarm = false,
                    ))
                    val actualScheduleData1 = awaitItem()
                    assertThat(actualScheduleData1).isEqualTo(expectedScheduleData1)

                    // Simulate removing favorites from all sessions
                    testableAppRepository.deleteAllFavorites()
                    val expectedScheduleData2 = createScheduleData(createSession(
                        isFavorite = false, // favorite is now removed
                        hasAlarm = false,
                    ))
                    val actualScheduleData2 = awaitItem()
                    assertThat(actualScheduleData2).isEqualTo(expectedScheduleData2)
                }
            }

    }

    private fun createSharedPreferencesRepository(): SharedPreferencesRepository {
        val repository = mock<SharedPreferencesRepository>()
        whenever(repository.getDisplayDayIndex())
            .thenReturn(dayIndex)
        return repository
    }

    @Test
    fun `uncanceledSessionsForDayIndex emits ScheduleData without sessions which have no room`() =
        runTest {
            testableAppRepository.uncanceledSessionsForDayIndex.test {
                val actualScheduleData = awaitItem()
                val actualSessionIds = actualScheduleData.roomDataList.flatMap { it.sessions }.map { it.sessionId }
                assertThat(actualSessionIds).containsExactly(sessionId)
            }
        }

    private fun createSessionsDatabaseRepository(): SessionsDatabaseRepository {
        val repository = mock<SessionsDatabaseRepository>()
        val session = SessionDatabaseModel(sessionId, dayIndex = dayIndex, roomName = roomName)
        val sessionWithoutRoom = SessionDatabaseModel(
            sessionId = "e5f6a7b8-0000-4000-8000-000000000001",
            dayIndex = dayIndex,
            location = LocationDatabaseModel(name = "Bits & Bäume habitat"),
        )
        whenever(repository.querySessionsForDayIndexOrderedByDateUtc(any()))
            .thenReturn(listOf(session, sessionWithoutRoom))
        return repository
    }

    private fun createAlarm() = AlarmAppModel(
        dayIndex = dayIndex,
        sessionId = sessionId,
        sessionTitle = "",
        firesAt = Moment.ofEpochMilli(0),
    )

    private fun createScheduleData(session: SessionAppModel): ScheduleData {
        return ScheduleData(
            dayIndex = dayIndex,
            roomDataList = listOf(
                RoomData(
                    roomName = roomName,
                    sessions = listOf(session),
                )
            )
        )
    }

    private fun createSession(isFavorite: Boolean, hasAlarm: Boolean) = SessionAppModel(
        sessionId = sessionId,
        dayIndex = dayIndex,
        roomName = roomName,
        isFavorite = isFavorite,
        hasAlarm = hasAlarm,
    )

}

private class InMemoryAlarmRepository : AlarmsDatabaseRepository {

    private var alarms = listOf<AlarmDatabaseModel>()

    override fun update(values: ContentValues, sessionId: String): Long {
        val alarm = AlarmDatabaseModel(sessionId = sessionId)
        alarms = listOf(alarm)
        return 0L
    }

    override fun query(): List<AlarmDatabaseModel> {
        return alarms
    }

    override fun query(sessionId: String): List<AlarmDatabaseModel> {
        throw NotImplementedError("Not needed for this test.")
    }

    override fun query(query: SQLiteDatabase.() -> Cursor): List<AlarmDatabaseModel> {
        throw NotImplementedError("Not needed for this test.")
    }

    override fun deleteAll(): Int {
        val affected = alarms.size
        alarms = emptyList()
        return affected
    }

    override fun deleteForAlarmId(alarmId: Int): Int {
        val affected = alarms.size
        alarms = emptyList()
        return affected
    }

    override fun deleteForSessionId(sessionId: String): Int {
        val affected = alarms.size
        alarms = emptyList()
        return affected
    }

    override fun delete(query: SQLiteDatabase.() -> Int): Int {
        throw NotImplementedError("Not needed for this test.")
    }

}

private class InMemoryFavoritesDatabaseRepository : FavoritesDatabaseRepository {

    private var favorites = listOf<Favorite>()

    override fun update(values: ContentValues, sessionId: String): Long {
        val favorite = Favorite(
            sessionId = sessionId,
            isFavorite = true,
        )
        favorites = listOf(favorite)
        return 0L
    }

    override fun query(): List<Favorite> {
        return favorites
    }

    override fun queryBySessionId(sessionId: String): Favorite? {
        return favorites.singleOrNull { it.sessionId == sessionId }
    }

    override fun delete(sessionIds: Set<String>): Int {
        val affected = favorites.size
        favorites = emptyList()
        return affected
    }

    override fun deleteAll(): Int {
        val affected = favorites.size
        favorites = emptyList()
        return affected
    }
}

private object StandardOutputExceptionHandler : ExceptionHandling {
    override fun onExceptionHandling(context: CoroutineContext, throwable: Throwable) {
        println("Exception: $throwable")
    }
}
