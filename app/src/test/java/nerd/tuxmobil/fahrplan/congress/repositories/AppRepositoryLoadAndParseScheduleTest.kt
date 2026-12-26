@file:OptIn(ExperimentalCoroutinesApi::class)

package nerd.tuxmobil.fahrplan.congress.repositories

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.commons.testing.MainDispatcherTestExtension
import info.metadude.android.eventfahrplan.commons.testing.verifyInvokedNever
import info.metadude.android.eventfahrplan.commons.testing.verifyInvokedOnce
import info.metadude.android.eventfahrplan.database.repositories.AlarmsDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.FavoritesDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.MetaDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.SessionsDatabaseRepository
import info.metadude.android.eventfahrplan.network.fetching.HttpStatus.HTTP_NOT_MODIFIED
import info.metadude.android.eventfahrplan.network.models.HttpHeader
import info.metadude.android.eventfahrplan.network.repositories.ScheduleNetworkRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import nerd.tuxmobil.fahrplan.congress.TestExecutionContext
import nerd.tuxmobil.fahrplan.congress.commons.BuildConfigProvider
import nerd.tuxmobil.fahrplan.congress.utils.ScheduleFileFormat.SCHEDULE_V1_XML
import nerd.tuxmobil.fahrplan.congress.dataconverters.toAppFetchScheduleResult
import nerd.tuxmobil.fahrplan.congress.engelsystem.EngelsystemUriParsingResult.Error
import nerd.tuxmobil.fahrplan.congress.engelsystem.EngelsystemUriParsingResult.Error.Type.HOST_MISSING
import nerd.tuxmobil.fahrplan.congress.hub.HubFavoritesImporter
import nerd.tuxmobil.fahrplan.congress.hub.HubImportResult
import nerd.tuxmobil.fahrplan.congress.models.ScheduleData
import nerd.tuxmobil.fahrplan.congress.net.FetchScheduleResult
import nerd.tuxmobil.fahrplan.congress.net.HttpStatus
import nerd.tuxmobil.fahrplan.congress.net.ParseResult
import nerd.tuxmobil.fahrplan.congress.net.ParseScheduleResult
import nerd.tuxmobil.fahrplan.congress.preferences.SettingsRepository
import nerd.tuxmobil.fahrplan.congress.preferences.SharedPreferencesRepository
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.FetchFailure
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.Fetching
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.InitialFetching
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.InitialParsing
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.ParseFailure
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.ParseSuccess
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.Parsing
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.anyString
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.io.IOException
import info.metadude.android.eventfahrplan.database.models.Favorite as DatabaseFavorite
import info.metadude.android.eventfahrplan.database.models.Meta as DatabaseMeta
import info.metadude.android.eventfahrplan.database.models.Session as DatabaseSession
import info.metadude.android.eventfahrplan.network.fetching.FetchScheduleResult as NetworkFetchScheduleResult
import info.metadude.android.eventfahrplan.network.fetching.HttpStatus as NetworkHttpStatus
import info.metadude.android.eventfahrplan.network.models.Meta as NetworkMeta
import info.metadude.android.eventfahrplan.network.models.Session as NetworkSession
import nerd.tuxmobil.fahrplan.congress.models.Session as AppSession

private typealias OnFetchingDone = (fetchScheduleResult: FetchScheduleResult) -> Unit
private typealias OnParsingDone = (parseScheduleResult: ParseResult) -> Unit
private typealias OnFetchScheduleFinished = (fetchScheduleResult: NetworkFetchScheduleResult) -> Unit

/**
 * Covers [AppRepository.loadSchedule] and the private `parseSchedule` function.
 *
 * The following public properties are checked:
 * - [AppRepository.loadScheduleState]
 * - [AppRepository.favoriteSessions]
 * - [AppRepository.changedSessions]
 * - [AppRepository.selectedSession]
 * - [AppRepository.uncanceledSessionsForDayIndex]
 */
@ExtendWith(MainDispatcherTestExtension::class)
class AppRepositoryLoadAndParseScheduleTest {

    private companion object {
        const val HOST_NAME = "https://example.com"
        const val EMPTY_ENGELSYSTEM_URL = ""
    }

    private val alarmsDatabaseRepository = mock<AlarmsDatabaseRepository>()
    private val favoritesDatabaseRepository = mock<FavoritesDatabaseRepository>()
    private val sessionsDatabaseRepository = mock<SessionsDatabaseRepository>()
    private val metaDatabaseRepository = mock<MetaDatabaseRepository>()
    private val scheduleNetworkRepository = TestScheduleNetworkRepository()
    private val sharedPreferencesRepository = mock<SharedPreferencesRepository>()
    private val settingsRepository = mock<SettingsRepository> {
        on { getAlternativeScheduleUrl() } doReturn ""
    }
    private val sessionsTransformer = mock<SessionsTransformer>()
    private val logging = mock<Logging>()
    private var hubImporter: HubFavoritesImporter? = null

    private val testableAppRepository: AppRepository
        get() = with(AppRepository) {
            initialize(
                context = mock(),
                logging = logging,
                executionContext = TestExecutionContext,
                buildConfigProvision = BuildConfigProvider(
                    enableEngelsystemShifts = true,
                    scheduleFileFormat = SCHEDULE_V1_XML,
                ),
                databaseScope = mock(),
                networkScope = NetworkScope.of(TestExecutionContext) { _, _ -> },
                okHttpClient = mock(),
                alarmsDatabaseRepository = alarmsDatabaseRepository,
                favoritesDatabaseRepository = favoritesDatabaseRepository,
                sessionsDatabaseRepository = sessionsDatabaseRepository,
                metaDatabaseRepository = metaDatabaseRepository,
                scheduleNetworkRepository = scheduleNetworkRepository,
                engelsystemRepository = mock(),
                sharedPreferencesRepository = sharedPreferencesRepository,
                settingsRepository = settingsRepository,
                sessionsTransformer = sessionsTransformer,
                hubFavoritesImporter = hubImporter,
            )
            return this
        }

    @Test
    fun `imports Hub favorites after the schedule is parsed`() = runTest {
        var imports = 0
        hubImporter = object : HubFavoritesImporter {
            override suspend fun importFavorites(): HubImportResult? {
                imports++
                return null
            }
        }
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = true)
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_OK))
        advanceUntilIdle()
        assertThat(imports).isEqualTo(0)

        scheduleNetworkRepository.onParsingDone(true, "1.0")
        advanceUntilIdle()
        assertThat(imports).isEqualTo(1)
    }

    @Test
    fun `unchanged schedule waits for Hub import completion`() = runTest {
        val finishImport = CompletableDeferred<Unit>()
        var imports = 0
        var completed = false
        hubImporter = object : HubFavoritesImporter {
            override suspend fun importFavorites(): HubImportResult? {
                imports++
                finishImport.await()
                return null
            }
        }
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = false, onHubFavoritesImportDone = { completed = true })
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_NOT_MODIFIED))
        advanceUntilIdle()
        assertThat(imports).isEqualTo(1)
        assertThat(completed).isFalse()

        finishImport.complete(Unit)
        advanceUntilIdle()
        assertThat(completed).isTrue()
    }

    @Test
    fun `does not import Hub favorites after a failed fetch or parse`() = runTest {
        var imports = 0
        hubImporter = object : HubFavoritesImporter {
            override suspend fun importFavorites(): HubImportResult? {
                imports++
                return null
            }
        }
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = false)
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_NOT_FOUND))
        repository.loadSchedule(isUserRequest = false)
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_OK))
        scheduleNetworkRepository.onParsingDone(false, "1.0")
        advanceUntilIdle()
        assertThat(imports).isEqualTo(0)
    }

    @Test
    fun `reports Hub import completion even when the import fails`() = runTest {
        var completed = false
        hubImporter = object : HubFavoritesImporter {
            override suspend fun importFavorites(): HubImportResult? = throw IOException("offline")
        }
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = false, onHubFavoritesImportDone = { completed = true })
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_NOT_MODIFIED))
        advanceUntilIdle()
        assertThat(completed).isTrue()
        verify(logging).report("AppRepository", "Hub favorites import failed")
    }

    @Test
    fun `unchanged schedule completes when Hub integration is disabled`() = runTest {
        var completed = false
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = false, onHubFavoritesImportDone = { completed = true })
        scheduleNetworkRepository.onFetchScheduleFinished(createFetchScheduleResult(NetworkHttpStatus.HTTP_NOT_MODIFIED))
        assertThat(completed).isTrue()
    }

    @Test
    fun `loadScheduleState emits InitialFetching when invoking loadSchedule for the first time`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 0)
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false)
            repository.loadScheduleState.test {
                val actualState = awaitItem()
                assertThat(actualState).isEqualTo(InitialFetching)
            }
        }

    @Test
    fun `loadScheduleState emits Fetching when invoking loadSchedule once a schedule has been stored`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false)
            repository.loadScheduleState.test {
                val actualState = awaitItem()
                assertThat(actualState).isEqualTo(Fetching)
            }
        }

    @Test
    fun `loadScheduleState emits Fetching once per invocation when invoking loadSchedule multiple times`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false)
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(Fetching)

                repository.loadSchedule(isUserRequest = false)
                assertThat(awaitItem()).isEqualTo(Fetching)

                advanceUntilIdle()
                expectNoEvents()
            }
            assertThat(scheduleNetworkRepository.fetchScheduleInvocationCount).isEqualTo(2)
        }

    @Test
    fun `loadScheduleState emits InitialParsing HTTP 200 when schedule has been loaded for the first time`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 0)
            val success = createFetchScheduleResult(NetworkHttpStatus.HTTP_OK)
            val onFetchingDone: OnFetchingDone = { result ->
                assertThat(result).isEqualTo(success.toAppFetchScheduleResult())
            }
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false, onFetchingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(success)
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(InitialParsing)
            }
            verifyInvokedOnce(sharedPreferencesRepository).setScheduleLastFetchedAt(any())
            verifyInvokedOnce(metaDatabaseRepository).insert(any())
        }

    @Test
    fun `loadScheduleState emits InitialParsing HTTP 200 when schedule has been loaded and stored`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            val success = createFetchScheduleResult(NetworkHttpStatus.HTTP_OK)
            val onFetchingDone: OnFetchingDone = { result ->
                assertThat(result).isEqualTo(success.toAppFetchScheduleResult())
            }
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false, onFetchingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(success)
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(Parsing)
            }
            verifyInvokedOnce(sharedPreferencesRepository).setScheduleLastFetchedAt(any())
            verifyInvokedOnce(metaDatabaseRepository).insert(any())
        }

    @Test
    fun `loadScheduleState emits FetchFailure HTTP 304 when schedule has not been modified`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL // early exit to bypass here
            val notModified = createFetchScheduleResult(HTTP_NOT_MODIFIED)
            val onFetchingDone: OnFetchingDone = { result ->
                assertThat(result).isEqualTo(notModified.toAppFetchScheduleResult())
            }
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false, onFetchingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(notModified)
            repository.loadScheduleState.test {
                val expected =
                    createFetchFailure(HttpStatus.HTTP_NOT_MODIFIED, isUserRequest = false)
                assertThat(awaitItem()).isEqualTo(expected)
            }
            verifyInvokedOnce(sharedPreferencesRepository).setScheduleLastFetchedAt(any())
            verifyInvokedNever(metaDatabaseRepository).insert(any())
        }

    @Test
    fun `loadScheduleState emits FetchFailure HTTP 404 when schedule cannot be loaded`() = runTest {
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        val notFound = createFetchScheduleResult(NetworkHttpStatus.HTTP_NOT_FOUND)
        val onFetchingDone: OnFetchingDone = { result ->
            assertThat(result).isEqualTo(notFound.toAppFetchScheduleResult())
        }
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = true, onFetchingDone)
        scheduleNetworkRepository.onFetchScheduleFinished(notFound)
        repository.loadScheduleState.test {
            val expectedResult = createFetchFailure(HttpStatus.HTTP_NOT_FOUND, isUserRequest = true)
            assertThat(awaitItem()).isEqualTo(expectedResult)
        }
        verifyInvokedNever(sharedPreferencesRepository).setScheduleLastFetchedAt(any())
        verifyInvokedNever(metaDatabaseRepository).insert(any())
    }

    /**
     * Quickly passing through the loading part and only checking parsing part here.
     */
    @Test
    fun `loadScheduleState emits ParseSuccess when parsing finished successfully`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            val success = createFetchScheduleResult(NetworkHttpStatus.HTTP_OK)
            val repository = testableAppRepository
            val onParsingDone: OnParsingDone = { result ->
                assertThat(result).isEqualTo(ParseScheduleResult(isSuccess = true, "1.0.0"))
            }
            repository.loadSchedule(isUserRequest = false, onFetchingDone = {}, onParsingDone = onParsingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(success)

            // onUpdateSessions
            val storedSessions = listOf(DatabaseSession(sessionId = "55", isFavorite = true, changedLanguage = true))
            whenever(sessionsDatabaseRepository.querySessionsOrderedByDateUtc()) doReturn storedSessions
            whenever(sessionsDatabaseRepository.querySessionsWithoutRoom(any())) doReturn storedSessions
            whenever(favoritesDatabaseRepository.query()) doReturn emptyList()
            whenever(alarmsDatabaseRepository.query()) doReturn emptyList()

            scheduleNetworkRepository.onUpdateSessions(emptyList())

            verifyInvokedOnce(sharedPreferencesRepository).setChangesSeen(any())
            verifyInvokedOnce(sessionsDatabaseRepository).updateSessions(any(), any(), any(), any())

            assertFavoriteSessionsProperty(repository)
            assertChangedSessionsProperty(repository)
            assertSelectedSessionProperty(repository)
            assertUncanceledSessionsForDayIndexProperty(repository)

            // onUpdateMeta
            scheduleNetworkRepository.onUpdateMeta(NetworkMeta())
            verify(metaDatabaseRepository, times(2)).insert(any())

            // onParsingDone
            whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL // early exit to bypass here
            scheduleNetworkRepository.onParsingDone(true, "1.0.0")
            advanceUntilIdle()
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(ParseSuccess)
            }
        }

    private suspend fun assertFavoriteSessionsProperty(repository: AppRepository) {
        repository.favoriteSessions.test {
            val session = AppSession(sessionId = "55", isFavorite = true)
            assertThat(awaitItem()).isEqualTo(listOf(session))
        }
    }

    private suspend fun assertChangedSessionsProperty(repository: AppRepository) {
        repository.changedSessions.test {
            val session = AppSession(
                sessionId = "55",
                isFavorite = true,
                changedLanguage = true,
            )
            assertThat(awaitItem()).isEqualTo(listOf(session))
        }
    }

    private suspend fun assertSelectedSessionProperty(repository: AppRepository) {
        whenever(sessionsDatabaseRepository.querySessionBySessionId(any())) doReturn DatabaseSession(
            "23"
        )
        whenever(favoritesDatabaseRepository.queryBySessionId(any())) doReturn DatabaseFavorite(
            sessionId = "23",
            isFavorite = false
        )
        whenever(alarmsDatabaseRepository.query(anyString())) doReturn emptyList()
        whenever(sharedPreferencesRepository.getSelectedSessionId()) doReturn "23"
        repository.selectedSession.test {
            assertThat(awaitItem()).isEqualTo(AppSession("23"))
        }
    }

    private suspend fun assertUncanceledSessionsForDayIndexProperty(repository: AppRepository) {
        whenever(sessionsTransformer.transformSessions(any(), any())) doReturn ScheduleData(
            dayIndex = 0,
            roomDataList = emptyList()
        )
        repository.uncanceledSessionsForDayIndex.test {
            assertThat(awaitItem()).isEqualTo(
                ScheduleData(
                    dayIndex = 0,
                    roomDataList = emptyList()
                )
            )
        }
    }

    @Test
    fun `loadScheduleState emits ParseFailure when parsing finished with an error`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
            val success = createFetchScheduleResult(NetworkHttpStatus.HTTP_OK)
            val onParsingDone: OnParsingDone = { result ->
                assertThat(result).isEqualTo(ParseScheduleResult(isSuccess = false, "1.0.0"))
            }
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false, onParsingDone = onParsingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(success)

            // onParsingDone
            whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL // early exit to bypass here
            scheduleNetworkRepository.onParsingDone(false, "1.0.0")
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(ParseFailure(ParseScheduleResult(false, "1.0.0")))
            }
            // Reset ETag &b Last-Modified if parsing failed
            verify(metaDatabaseRepository, times(2)).insert(any())
        }

    @Test
    fun `loadScheduleState emits ParseFailure when initial parsing finished with an error`() =
        runTest {
            whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 0)
            val success = createFetchScheduleResult(NetworkHttpStatus.HTTP_OK)
            val onParsingDone: OnParsingDone = { result ->
                assertThat(result).isEqualTo(ParseScheduleResult(isSuccess = false, "1.0.0"))
            }
            val repository = testableAppRepository
            repository.loadSchedule(isUserRequest = false, onParsingDone = onParsingDone)
            scheduleNetworkRepository.onFetchScheduleFinished(success)

            // onParsingDone
            whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn EMPTY_ENGELSYSTEM_URL // early exit to bypass here
            scheduleNetworkRepository.onParsingDone(false, "1.0.0")
            repository.loadScheduleState.test {
                assertThat(awaitItem()).isEqualTo(ParseFailure(ParseScheduleResult(false, "1.0.0")))
            }
            // Reset ETag &b Last-Modified if parsing failed
            verify(metaDatabaseRepository, times(2)).insert(any())
        }

    @Test
    fun `engelsystemUriParsingErrorState emits error when Engelsystem loading failed`() = runTest {
        whenever(metaDatabaseRepository.query()) doReturn DatabaseMeta(numDays = 1)
        whenever(settingsRepository.getEngelsystemShiftsUrl()) doReturn "https://?key=a1b2c3"
        val fetchResult = createFetchScheduleResult(HTTP_NOT_MODIFIED) // to skip fast to loadShifts
        val onFetchingDone: OnFetchingDone = { result ->
            assertThat(result).isEqualTo(fetchResult.toAppFetchScheduleResult())
        }
        val repository = testableAppRepository
        repository.loadSchedule(isUserRequest = false, onFetchingDone)
        scheduleNetworkRepository.onFetchScheduleFinished(fetchResult)
        repository.engelsystemUriParsingErrorState.test {
            assertThat(awaitItem()).isEqualTo(Error(HOST_MISSING, "https://?key=a1b2c3"))
        }
    }

    private fun createFetchScheduleResult(httpStatus: NetworkHttpStatus) =
        NetworkFetchScheduleResult(
            httpStatus = httpStatus,
            scheduleXml = "some fahrplan xml",
            httpHeader = HttpHeader(eTag = "a1b2bc3", lastModified = "2023-12-31T23:59:59+01:00"),
            hostName = HOST_NAME
        )

    private fun createFetchFailure(httpStatus: HttpStatus, isUserRequest: Boolean) =
        FetchFailure(
            httpStatus,
            hostName = HOST_NAME,
            exceptionMessage = "",
            isUserRequest = isUserRequest
        )


    private class TestScheduleNetworkRepository : ScheduleNetworkRepository {

        var fetchScheduleInvocationCount = 0
            private set

        lateinit var onFetchScheduleFinished: OnFetchScheduleFinished
            private set

        lateinit var onUpdateSessions: (sessions: List<NetworkSession>) -> Unit
            private set

        lateinit var onUpdateMeta: (meta: NetworkMeta) -> Unit
            private set

        lateinit var onParsingDone: (result: Boolean, version: String) -> Unit
            private set

        override fun fetchSchedule(
            okHttpClient: OkHttpClient,
            url: String,
            httpHeader: HttpHeader,
            onFetchScheduleFinished: OnFetchScheduleFinished
        ) {
            fetchScheduleInvocationCount += 1
            this.onFetchScheduleFinished = onFetchScheduleFinished
        }

        override fun parseSchedule(
            scheduleXml: String,
            httpHeader: HttpHeader,
            onUpdateSessions: (sessions: List<NetworkSession>) -> Unit,
            onUpdateMeta: (meta: NetworkMeta) -> Unit,
            onParsingDone: (isSuccess: Boolean, version: String) -> Unit
        ) {
            this.onUpdateSessions = onUpdateSessions
            this.onUpdateMeta = onUpdateMeta
            this.onParsingDone = onParsingDone
        }

    }

}
