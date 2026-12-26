package nerd.tuxmobil.fahrplan.congress.repositories

import android.content.Context
import android.net.Uri
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import info.metadude.android.eventfahrplan.commons.extensions.onFailure
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import info.metadude.android.eventfahrplan.database.extensions.toContentValue
import info.metadude.android.eventfahrplan.database.extensions.toContentValues
import info.metadude.android.eventfahrplan.database.models.ColumnStatistic
import info.metadude.android.eventfahrplan.database.models.Favorite
import info.metadude.android.eventfahrplan.database.repositories.AlarmsDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.FavoritesDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.MetaDatabaseRepository
import info.metadude.android.eventfahrplan.database.repositories.SessionsDatabaseRepository
import info.metadude.android.eventfahrplan.network.repositories.RealScheduleNetworkRepository
import info.metadude.android.eventfahrplan.network.repositories.ScheduleNetworkRepository
import info.metadude.kotlin.library.engelsystem.models.Shift
import info.metadude.kotlin.library.engelsystem.repositories.EngelsystemRepository
import info.metadude.kotlin.library.engelsystem.repositories.models.GetShiftsState
import info.metadude.kotlin.library.engelsystem.repositories.simple.SimpleEngelsystemRepository
import info.metadude.kotlin.library.roomstates.base.models.Room
import info.metadude.kotlin.library.roomstates.repositories.RoomStatesRepository
import info.metadude.kotlin.library.roomstates.repositories.simple.SimpleRoomStatesRepository
import info.metadude.kotlin.library.schedule.repositories.ScheduleRepository
import info.metadude.kotlin.library.schedule.repositories.simple.SimpleScheduleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import nerd.tuxmobil.fahrplan.congress.applinks.Slug
import nerd.tuxmobil.fahrplan.congress.changes.ScheduleChanges
import nerd.tuxmobil.fahrplan.congress.changes.ScheduleChanges.Companion.computeSessionsWithChangeFlags
import nerd.tuxmobil.fahrplan.congress.commons.BuildConfigProvider
import nerd.tuxmobil.fahrplan.congress.commons.BuildConfigProvision
import nerd.tuxmobil.fahrplan.congress.dataconverters.cropToDayRangesExtent
import nerd.tuxmobil.fahrplan.congress.dataconverters.sanitize
import nerd.tuxmobil.fahrplan.congress.dataconverters.shiftRoomIndicesOfMainSchedule
import nerd.tuxmobil.fahrplan.congress.dataconverters.toAlarmDatabaseModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toAlarmsAppModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toDateInfos
import nerd.tuxmobil.fahrplan.congress.dataconverters.toDayIndices
import nerd.tuxmobil.fahrplan.congress.dataconverters.toDayRanges
import nerd.tuxmobil.fahrplan.congress.dataconverters.toFavoriteDatabaseModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toMetaAppModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toSessionAppModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toSessionsAppModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toSessionsDatabaseModel
import nerd.tuxmobil.fahrplan.congress.dataconverters.toSessionsNetworkModel
import nerd.tuxmobil.fahrplan.congress.datasources.ScheduleSource
import nerd.tuxmobil.fahrplan.congress.datasources.ScheduleSourceRepository
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsRepository
import nerd.tuxmobil.fahrplan.congress.engelsystem.EngelsystemUriParser
import nerd.tuxmobil.fahrplan.congress.engelsystem.EngelsystemUriParsingResult
import nerd.tuxmobil.fahrplan.congress.exceptions.AppExceptionHandler
import nerd.tuxmobil.fahrplan.congress.hub.HubAuthenticationException
import nerd.tuxmobil.fahrplan.congress.hub.HubFavoritesImporter
import nerd.tuxmobil.fahrplan.congress.hub.HubImportResult
import nerd.tuxmobil.fahrplan.congress.hub.matchHubFavorites
import nerd.tuxmobil.fahrplan.congress.models.Alarm
import nerd.tuxmobil.fahrplan.congress.models.ConferenceTimeFrame
import nerd.tuxmobil.fahrplan.congress.models.ConferenceTimeFrame.Known
import nerd.tuxmobil.fahrplan.congress.models.ConferenceTimeFrame.Unknown
import nerd.tuxmobil.fahrplan.congress.models.NextFetch
import nerd.tuxmobil.fahrplan.congress.models.ScheduleData
import nerd.tuxmobil.fahrplan.congress.net.CustomHttpClient
import nerd.tuxmobil.fahrplan.congress.net.FetchScheduleResult
import nerd.tuxmobil.fahrplan.congress.net.HttpStatus
import nerd.tuxmobil.fahrplan.congress.net.LoadShiftsResult
import nerd.tuxmobil.fahrplan.congress.net.ParseResult
import nerd.tuxmobil.fahrplan.congress.net.ParseShiftsResult
import nerd.tuxmobil.fahrplan.congress.preferences.RealSharedPreferencesRepository
import nerd.tuxmobil.fahrplan.congress.preferences.SettingsRepository
import nerd.tuxmobil.fahrplan.congress.preferences.SharedPreferencesRepository
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.ParseFailure
import nerd.tuxmobil.fahrplan.congress.repositories.LoadScheduleState.ParseSuccess
import nerd.tuxmobil.fahrplan.congress.schedule.Conference
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewModel
import nerd.tuxmobil.fahrplan.congress.search.SearchRepository
import okhttp3.OkHttpClient
import java.io.IOException
import java.security.GeneralSecurityException
import info.metadude.android.eventfahrplan.database.models.Meta as MetaDatabaseModel
import info.metadude.android.eventfahrplan.database.models.Session as SessionDatabaseModel
import info.metadude.android.eventfahrplan.network.models.Meta as MetaNetworkModel
import info.metadude.android.eventfahrplan.network.models.Session as SessionNetworkModel
import nerd.tuxmobil.fahrplan.congress.models.HttpHeader as HttpHeaderAppModel
import nerd.tuxmobil.fahrplan.congress.models.Meta as MetaAppModel
import nerd.tuxmobil.fahrplan.congress.models.Session as SessionAppModel

object AppRepository : SearchRepository,
    ScheduleSourceRepository,
    SessionDetailsRepository {

    /**
     * Name used as the display title for the Engelsystem column and
     * for the database column. Do not change it!
     * Also used in app/src/<flavor>/res/xml/track_resource_names.xml.
     */
    const val ENGELSYSTEM_ROOM_NAME = "Engelshifts"
    private const val ALL_DAYS = -1

    /**
     * [SQLiteDatabase#insert][android.database.sqlite.SQLiteDatabase.insert]
     * returns -1 if an error occurred.
     */
    private const val DATABASE_UPDATE_ERROR = -1L

    private const val LOG_TAG = "AppRepository"
    private lateinit var logging: Logging

    private val parentJobs = mutableMapOf<String, Job>()
    private var loadScheduleStateObserverJob: Job? = null
    private var loadShiftsObserverJob: Job? = null
    private lateinit var executionContext: ExecutionContext
    private lateinit var buildConfigProvision: BuildConfigProvision
    private lateinit var databaseScope: DatabaseScope
    private lateinit var networkScope: NetworkScope

    private lateinit var alarmsDatabaseRepository: AlarmsDatabaseRepository
    private lateinit var favoritesDatabaseRepository: FavoritesDatabaseRepository
    private lateinit var sessionsDatabaseRepository: SessionsDatabaseRepository
    private lateinit var metaDatabaseRepository: MetaDatabaseRepository

    private lateinit var engelsystemRepository: EngelsystemRepository
    private lateinit var sharedPreferencesRepository: SharedPreferencesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var roomStatesRepository: RoomStatesRepository
    private lateinit var sessionsTransformer: SessionsTransformer
    private lateinit var scheduleSource: ScheduleSource
    private var hubFavoritesImporter: HubFavoritesImporter? = null

    private val mutableLoadScheduleState = MutableSharedFlow<LoadScheduleState>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /**
     * Emits the status on how loading (fetching and parsing) the schedule incl. Engelsystem shifts
     * works out. Only the latest emission is retained.
     */
    val loadScheduleState: Flow<LoadScheduleState> = mutableLoadScheduleState

    private val mutableEngelsystemUriParsingErrorState = MutableSharedFlow<EngelsystemUriParsingResult.Error?>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /**
     * Emits errors which occurred while parsing the URL for the Engelsystem shifts.
     */
    val engelsystemUriParsingErrorState: Flow<EngelsystemUriParsingResult.Error?> = mutableEngelsystemUriParsingErrorState

    private fun refreshMeta() {
        logging.d(LOG_TAG, "Refreshing meta ...")
        val requestIdentifier = "refreshMeta"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshMetaSignal.emit(Unit)
        }
    }

    private val refreshMetaSignal = MutableSharedFlow<Unit>()

    /**
     * Emits meta from the database.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val meta: Flow<MetaAppModel> by lazy {
        refreshMetaSignal
            .onStart { emit(Unit) }
            .mapLatest { readMeta() }
            .flowOn(executionContext.database)
    }

    private val refreshFavoriteSessionsSignal = MutableSharedFlow<Unit>()

    private fun refreshFavoriteSessions() {
        logging.d(LOG_TAG, "Refreshing favorite sessions ...")
        val requestIdentifier = "refreshFavoriteSessions"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshFavoriteSessionsSignal.emit(Unit)
        }
    }

    /**
     * Emits all sessions from the database which have been favored but not canceled.
     * The returned list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val favoriteSessions: Flow<List<SessionAppModel>> by lazy {
        refreshFavoriteSessionsSignal
            .onStart { emit(Unit) }
            .mapLatest { loadFavoriteSessions().toSessionsAppModel() }
            .flowOn(executionContext.database)
    }

    private val refreshSessionsWithoutShiftsSignal = MutableSharedFlow<Unit>()

    private fun refreshSessionsWithoutShifts() {
        logging.d(LOG_TAG, "Refreshing sessions without shifts ...")
        val requestIdentifier = "refreshSessionsWithoutShifts"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshSessionsWithoutShiftsSignal.emit(Unit)
        }
    }

    /**
     * Emits all sessions excluding Engelsystem shifts from the database.
     * The returned list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionsWithoutShifts: Flow<List<SessionAppModel>> by lazy {
        refreshSessionsWithoutShiftsSignal
            .onStart { emit(Unit) }
            .mapLatest { loadSessionsForAllDays(includeEngelsystemShifts = false).toSessionsAppModel() }
            .flowOn(executionContext.database)
    }

    private val refreshSessionsSignal = MutableSharedFlow<Unit>()

    private fun refreshSessions() {
        logging.d(LOG_TAG, "Refreshing sessions ...")
        val requestIdentifier = "refreshSessions"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshSessionsSignal.emit(Unit)
        }
    }

    /**
     * Emits all sessions from the database.
     * The returned list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val sessions: Flow<List<SessionAppModel>> by lazy {
        refreshSessionsSignal
            .onStart { emit(Unit) }
            .mapLatest { loadSessionsForAllDays().toSessionsAppModel() }
            .flowOn(executionContext.database)
    }

    private val refreshChangedSessionsSignal = MutableSharedFlow<Unit>()

    private fun refreshChangedSessions() {
        logging.d(LOG_TAG, "Refreshing changed sessions ...")
        val requestIdentifier = "refreshChangedSessions"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshChangedSessionsSignal.emit(Unit)
        }
    }

    /**
     * Emits all sessions from the database which have been marked as changed, canceled or new.
     * The returned list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val changedSessions: Flow<List<SessionAppModel>> by lazy {
        refreshChangedSessionsSignal
            .onStart { emit(Unit) }
            .mapLatest { loadChangedSessions().toSessionsAppModel() }
            .flowOn(executionContext.database)
    }

    private val refreshUncanceledSessionsSignal = MutableSharedFlow<Unit>()

    private fun refreshUncanceledSessions() {
        logging.d(LOG_TAG, "Refreshing uncanceled sessions ...")
        val requestIdentifier = "refreshUncanceledSessions"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshUncanceledSessionsSignal.emit(Unit)
        }
    }

    /**
     * Emits [ScheduleData] containing all uncanceled sessions for the currently configured day
     * from the database. The contained sessions list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uncanceledSessionsForDayIndex: Flow<ScheduleData> by lazy {
        refreshUncanceledSessionsSignal
            .onStart { emit(Unit) }
            .mapLatest { loadUncanceledSessionsForDayIndex() }
            .distinctUntilChanged() // If server does not respond with HTTP 304 (Not modified).
            .flowOn(executionContext.database)
    }

    private val refreshSelectedSessionSignal = MutableSharedFlow<Unit>()

    private fun refreshSelectedSession() {
        logging.d(LOG_TAG, "Refreshing selected session ...")
        val requestIdentifier = "refreshSelectedSession"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshSelectedSessionSignal.emit(Unit)
        }
    }

    /**
     * Emits the session from the database which has been selected.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedSession: Flow<SessionAppModel> by lazy {
        refreshSelectedSessionSignal
            .onStart { emit(Unit) }
            .mapLatest { loadSelectedSession() }
            .flowOn(executionContext.database)
    }

    private val refreshAlarmsSignal = MutableSharedFlow<Unit>()

    private val mutableAlarmFiringEvents = MutableSharedFlow<String>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /**
     * Emits the session ID of an alarm which has actually fired.
     * Manual alarm deletions do not emit an event.
     */
    val alarmFiringEvents: Flow<String> = mutableAlarmFiringEvents

    private fun refreshAlarms() {
        logging.d(LOG_TAG, "Refreshing alarms ...")
        val requestIdentifier = "refreshAlarms"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshAlarmsSignal.emit(Unit)
        }
    }

    /**
     * Emits all alarms from the database
     * The contained sessions list might be empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val alarms: Flow<List<Alarm>> by lazy {
        refreshAlarmsSignal
            .onStart { emit(Unit) }
            .mapLatest { readAlarms() }
            .flowOn(executionContext.database)
    }

    private val refreshScheduleStatisticSignal = MutableSharedFlow<Unit>()

    private fun refreshScheduleStatistic() {
        logging.d(LOG_TAG, "Refreshing schedule statistic ...")
        val requestIdentifier = "refreshScheduleStatistic"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshScheduleStatisticSignal.emit(Unit)
        }
    }

    /**
     * Emits the statistic for each column of the schedule database.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val scheduleStatistic: Flow<List<ColumnStatistic>> by lazy {
        refreshScheduleStatisticSignal
            .onStart { emit(Unit) }
            .mapLatest { readScheduleStatistic() }
            .flowOn(executionContext.database)
    }

    private val refreshSearchHistorySignal = MutableSharedFlow<Unit>()

    private fun refreshSearchHistory() {
        logging.d(LOG_TAG, "Refreshing search history ...")
        val requestIdentifier = "refreshSearchHistory"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshSearchHistorySignal.emit(Unit)
        }
    }

    /**
     * Emits the search history from the database.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val searchHistory: Flow<List<String>> by lazy {
        refreshSearchHistorySignal
            .onStart { emit(Unit) }
            .mapLatest { readSearchHistory() }
            .distinctUntilChanged()
            .flowOn(executionContext.database)
    }

    private val refreshRoomStatesSignal = MutableSharedFlow<Unit>()

    private fun refreshRoomStates() {
        if (buildConfigProvision.enableFosdemRoomStates) {
            logging.d(LOG_TAG, "Refreshing room states ...")
            val requestIdentifier = "refreshRoomStates"
            parentJobs[requestIdentifier] = networkScope.launchNamed(requestIdentifier) {
                refreshRoomStatesSignal.emit(Unit)
            }
        }
    }

    /**
     * Emits the room states from the live network request.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val roomStates: Flow<Result<List<Room>>> by lazy {
        refreshRoomStatesSignal
            .onStart { emit(Unit) }
            .flatMapLatest {
                if (buildConfigProvision.enableFosdemRoomStates) roomStatesRepository.getRooms(buildConfigProvision.fosdemRoomStatesUrl)
                else emptyFlow()
            }
            .flowOn(executionContext.network)
    }

    private val refreshScheduleNextFetchSignal = MutableSharedFlow<Unit>()

    private fun refreshScheduleNextFetch() {
        logging.d(LOG_TAG, "Refreshing schedule next fetch ...")
        val requestIdentifier = "refreshScheduleNextFetch"
        parentJobs[requestIdentifier] = databaseScope.launchNamed(requestIdentifier) {
            refreshScheduleNextFetchSignal.emit(Unit)
        }
    }

    /**
     * Emits the schedule [next fetch][NextFetch].
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val scheduleNextFetch: Flow<NextFetch> by lazy {
        refreshScheduleNextFetchSignal
            .onStart { emit(Unit) }
            .mapLatest { readScheduleNextFetch() }
            .flowOn(executionContext.database)
    }

    fun initialize(
            context: Context,
            logging: Logging,
            buildConfigProvision: BuildConfigProvision = BuildConfigProvider(),
            executionContext: ExecutionContext = AppExecutionContext,
            databaseScope: DatabaseScope = DatabaseScope.of(executionContext, AppExceptionHandler(logging)),
            networkScope: NetworkScope = NetworkScope.of(executionContext, AppExceptionHandler(logging)),
            okHttpClient: OkHttpClient = CustomHttpClient.createHttpClient(context),
            alarmsDatabaseRepository: AlarmsDatabaseRepository = AlarmsDatabaseRepository.get(context, logging),
            favoritesDatabaseRepository: FavoritesDatabaseRepository = FavoritesDatabaseRepository.get(context),
            sessionsDatabaseRepository: SessionsDatabaseRepository = SessionsDatabaseRepository.get(context, logging),
            metaDatabaseRepository: MetaDatabaseRepository = MetaDatabaseRepository.get(context),
            scheduleNetworkRepository: ScheduleNetworkRepository = RealScheduleNetworkRepository(
                logging = logging,
                useLegacySessionId = buildConfigProvision.useLegacySessionIdInsteadOfGuid,
            ),
            scheduleRepository: ScheduleRepository = SimpleScheduleRepository(
                callFactory = okHttpClient,
                logging = { jsonElement, throwable -> logging.e(LOG_TAG, "Skipping: $jsonElement, $throwable") },
            ),
            engelsystemRepository: EngelsystemRepository = SimpleEngelsystemRepository(okHttpClient),
            sharedPreferencesRepository: SharedPreferencesRepository = RealSharedPreferencesRepository(context),
            settingsRepository: SettingsRepository = SettingsRepository.getInstance(context),
            roomStatesRepository: RoomStatesRepository = SimpleRoomStatesRepository(
                callFactory = okHttpClient,
            ),
            sessionsTransformer: SessionsTransformer = SessionsTransformer.createSessionsTransformer(),
            scheduleSource: ScheduleSource = ScheduleSource.create(
                scheduleFileFormat = buildConfigProvision.scheduleFileFormat,
                networkScope = networkScope,
                okHttpClient = okHttpClient,
                scheduleNetworkRepository = scheduleNetworkRepository,
                scheduleRepository = scheduleRepository,
                scheduleSourceRepository = this,
                logging = logging,
                useLegacySessionId = buildConfigProvision.useLegacySessionIdInsteadOfGuid,
            ),
            hubFavoritesImporter: HubFavoritesImporter? = null,
    ) {
        this.logging = logging
        this.executionContext = executionContext
        this.buildConfigProvision = buildConfigProvision
        this.databaseScope = databaseScope
        this.networkScope = networkScope
        this.alarmsDatabaseRepository = alarmsDatabaseRepository
        this.favoritesDatabaseRepository = favoritesDatabaseRepository
        this.sessionsDatabaseRepository = sessionsDatabaseRepository
        this.metaDatabaseRepository = metaDatabaseRepository
        this.engelsystemRepository = engelsystemRepository
        this.sharedPreferencesRepository = sharedPreferencesRepository
        this.settingsRepository = settingsRepository
        this.roomStatesRepository = roomStatesRepository
        this.sessionsTransformer = sessionsTransformer
        this.scheduleSource = scheduleSource
        this.hubFavoritesImporter = hubFavoritesImporter

        observeLoadScheduleState()
    }

    fun cancelLoading() {
        loadShiftsObserverJob?.cancel()
        loadShiftsObserverJob = null
        scheduleSource.cancelLoading()
        val jobs = parentJobs.values.toList()
        parentJobs.clear()
        jobs.forEach(Job::cancel)
    }

    private fun observeLoadScheduleState() {
        loadScheduleStateObserverJob?.cancel()
        loadScheduleStateObserverJob = networkScope.launchNamed("loadScheduleState") {
            scheduleSource.loadScheduleState.collectLatest {
                mutableLoadScheduleState.emit(it)
            }
        }
    }

    fun loadSchedule(
        isUserRequest: Boolean,
        onFetchingDone: (fetchScheduleResult: FetchScheduleResult) -> Unit = {},
        onParsingDone: (parseScheduleResult: ParseResult) -> Unit = {},
        onLoadingShiftsDone: (loadShiftsResult: LoadShiftsResult) -> Unit = {},
        onHubFavoritesImportDone: () -> Unit = {},
    ) {
        scheduleSource.loadSchedule(
            meta = readMeta(),
            isUserRequest = isUserRequest,
            onFetchingDone = { result ->
                onFetchingDone(result)
                if (result.isNotModified) importHubFavoritesAfterSchedule(onHubFavoritesImportDone)
            },
            onParsingDone = { result ->
                onParsingDone(result)
                if (result.isSuccess) importHubFavoritesAfterSchedule(onHubFavoritesImportDone)
            },
            onLoadShifts = { loadShifts(onLoadingShiftsDone) },
        )
    }

    private fun importHubFavoritesAfterSchedule(onDone: () -> Unit) {
        val importer = hubFavoritesImporter
        if (importer == null) {
            onDone()
            return
        }
        networkScope.launchNamed("importHubFavoritesAfterSchedule") {
            try {
                importer.importFavorites()
            } catch (_: HubAuthenticationException) {
                logging.report(LOG_TAG, "Hub favorites authentication failed")
            } catch (_: IOException) {
                logging.report(LOG_TAG, "Hub favorites import failed")
            } catch (_: GeneralSecurityException) {
                logging.report(LOG_TAG, "Hub favorites token storage failed")
            } finally {
                onDone()
            }
        }
    }

    /**
     * Loads personal shifts from the Engelsystem and joins them with the conference schedule.
     * Once loading is done (successful or not) the given [onLoadingShiftsDone] function is invoked.
     */
    private fun loadShifts(onLoadingShiftsDone: (loadShiftsResult: LoadShiftsResult) -> Unit) {
        if (!buildConfigProvision.enableEngelsystemShifts) {
            return
        }
        when (val parseUriResult = readEngelsystemShiftsUri()) {
            is EngelsystemUriParsingResult.Empty -> {
                logging.d(LOG_TAG, "Engelsystem shifts URL is empty.")
                deleteAllEngelsystemShiftsForAllDays()
            }

            is EngelsystemUriParsingResult.Error -> {
                logging.e(LOG_TAG, "Engelsystem shifts URL is invalid: ${parseUriResult.url}")
                mutableEngelsystemUriParsingErrorState.tryEmit(parseUriResult)
            }

            is EngelsystemUriParsingResult.Parsed -> {
                val uri = parseUriResult.uri
                loadShiftsObserverJob?.cancel()
                loadShiftsObserverJob = networkScope.launchNamed("loadShifts") {
                    suspend fun notifyLoadingShiftsDone(loadShiftsResult: LoadShiftsResult) {
                        networkScope.withUiContext {
                            onLoadingShiftsDone(loadShiftsResult)
                        }
                    }

                    val requestHttpHeader = readEngelsystemHttpHeader()
                    engelsystemRepository.getShiftsState(
                        requestETag = requestHttpHeader.eTag,
                        requestLastModifiedAt = requestHttpHeader.lastModified,
                        url = "${uri.baseUrl}/${uri.pathPart}",
                        apiKey = uri.apiKey,
                    ).collectLatest { state ->
                        when (state) {
                            is GetShiftsState.Success -> {
                                updateShifts(state.shifts)
                                updateEngelsystemHttpHeader(HttpHeaderAppModel(eTag = state.responseETag, lastModified = state.responseLastModifiedAt))
                                notifyLoadingShiftsDone(LoadShiftsResult.Success)
                                updateLastEngelsystemShiftsHash()
                            }

                            is GetShiftsState.Error -> {
                                if (state.isNotModified) {
                                    logging.d(LOG_TAG, "Error: $state")
                                    val loadShiftsResult = LoadShiftsResult.Success
                                    mutableLoadScheduleState.tryEmit(ParseSuccess)
                                    notifyLoadingShiftsDone(loadShiftsResult)
                                } else {
                                    logging.e(LOG_TAG, "Error: $state")
                                    val loadShiftsError = LoadShiftsResult.Error(httpStatusCode = state.httpStatusCode, exceptionMessage = state.errorMessage)
                                    mutableLoadScheduleState.tryEmit(ParseFailure(ParseShiftsResult.of(loadShiftsError)))
                                    notifyLoadingShiftsDone(loadShiftsError)
                                }
                            }

                            is GetShiftsState.Failure -> {
                                logging.e(LOG_TAG, "Failure: ${state.throwable.message}")
                                state.throwable.printStackTrace()
                                val loadShiftsException = LoadShiftsResult.Exception(state.throwable)
                                mutableLoadScheduleState.tryEmit(ParseFailure(ParseShiftsResult.of(loadShiftsException)))
                                notifyLoadingShiftsDone(loadShiftsException)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateLastEngelsystemShiftsHash() {
        val identifier = "updateLastEngelsystemShiftsHash"
        parentJobs[identifier]?.cancel()
        parentJobs[identifier] = databaseScope.launchNamed(identifier) {
            val lastShiftsHash = readLastEngelsystemShiftsHash()
            val currentShiftsHash = readEngelsystemShiftsHash()
            logging.d(LOG_TAG, "Shifts hash (OLD) = $lastShiftsHash")
            logging.d(LOG_TAG, "Shifts hash (NEW) = $currentShiftsHash")
            val shiftsChanged = currentShiftsHash != lastShiftsHash
            if (shiftsChanged) {
                updateLastEngelsystemShiftsHash(currentShiftsHash)
            }
        }
    }

    /**
     * Inserts shifts or updates the locally stored shifts. Canceled shifts are deleted.
     * Shifts which take place before or after the main conference days are omitted.
     * New [shifts] are joined with conference schedule session.
     */
    private fun updateShifts(shifts: List<Shift>) {
        if (shifts.isEmpty()) {
            return
        }
        val dayRanges = loadSessionsForAllDays(includeEngelsystemShifts = false)
                .toDayRanges()
        val oldShifts = loadEngelsystemShiftsForAllDays().toSessionsNetworkModel()
        val sessionizedShifts = shifts
                .also { logging.d(LOG_TAG, "Shifts unfiltered = ${it.size}") }
                .cropToDayRangesExtent(dayRanges)
                .also { logging.d(LOG_TAG, "Shifts filtered = ${it.size}") }
                .toSessionsNetworkModel(logging, ENGELSYSTEM_ROOM_NAME, dayRanges)
                .sanitize()
        val shiftChanges = computeSessionsWithChangeFlags(sessionizedShifts, oldShifts)
        if (oldShifts.isEmpty() || shiftChanges.foundChanges) {
            val toBeUpdatedSessions = loadSessionsForAllDays(false) // Drop all shifts before ...
                .toSessionsNetworkModel()
                .toMutableList()
                .let {
                    when {
                        // Shift rooms to make space for the Engelshifts room
                        oldShifts.isEmpty() -> it.shiftRoomIndicesOfMainSchedule(sessionizedShifts.toDayIndices())
                        // Prevent shifting room indices increasing the gap more and more
                        else -> it
                    }
                }
                .plus(sessionizedShifts) // ... adding them again.
                .toList()
            val toBeDeletedSessions = oldShifts
                .filter { persisted -> sessionizedShifts.none { newOrUpdated -> persisted.sessionId == newOrUpdated.sessionId } }
                .also { logging.d(LOG_TAG, "Shifts to be removed = ${it.size}") }
            updateSessions(
                toBeUpdatedSessions.toSessionsDatabaseModel(),
                toBeDeletedSessions.toSessionsDatabaseModel(),
            )
        }
    }

    /**
     * Loads the session which has been selected at last.
     */
    @WorkerThread
    fun loadSelectedSession(): SessionAppModel {
        val sessionId = readSelectedSessionId()
        return readSessionBySessionId(sessionId).toSessionAppModel()
    }

    /**
     * Loads the conference time frame derived from the stored session data of all days.
     *
     * Keep code in sync with [FahrplanViewModel.requestScheduleUpdateAlarm]!
     */
    fun loadConferenceTimeFrame(): ConferenceTimeFrame {
        val sessions = loadSessionsForAllDays()
        val timeFrame = if (sessions.isEmpty()) null else Conference.ofSessions(sessions.toSessionsAppModel()).timeFrame
        return if (timeFrame == null) Unknown else Known(timeFrame.start, timeFrame.endInclusive)
    }

    /**
     * Loads all sessions from the database including Engelsystem shifts.
     * The returned list might be empty.
     */
    @WorkerThread
    fun loadSessionsForAllDays() = loadSessionsForAllDays(true)
        .also { logging.d(LOG_TAG, "${it.size} sessions with alarm flag.") }

    /**
     * Load all sessions for the currently configured day from the database which have not been
     * canceled and returns them as [ScheduleData]. Sessions without a room, e.g. those which
     * only take place at a location, are excluded because they cannot be placed in a room column.
     * The contained list of sessions might be empty.
     */
    @WorkerThread
    fun loadUncanceledSessionsForDayIndex(): ScheduleData {
        val dayIndex = readDisplayDayIndex()
        val sessions = loadUncanceledSessionsForDayIndex(dayIndex)
            .filter { it.roomName.isNotEmpty() }
            .toSessionsAppModel()
        return sessionsTransformer.transformSessions(dayIndex, sessions)
    }

    /**
     * Loads all sessions from the database which have not been canceled.
     * The returned list might be empty.
     */
    fun loadUncanceledSessionsForDayIndex(dayIndex: Int) = loadSessionsForDayIndex(dayIndex, true)
            .filterNot { it.changedIsCanceled }
            .also { logging.d(LOG_TAG, "${it.size} uncanceled sessions.") }

    /**
     * Loads all sessions from the database which have been favored but not canceled.
     * The returned list might be empty.
     */
    @WorkerThread
    private fun loadFavoriteSessions() = loadSessionsForAllDays(true)
            .filter { it.isFavorite && !it.changedIsCanceled }
            .also { logging.d(LOG_TAG, "${it.size} favorite sessions.") }

    /**
     * Loads all sessions from the database which have been marked as changed, canceled or new.
     * The returned list might be empty.
     */
    // TODO Stop exposing database layer model to the app layer.
    @WorkerThread
    @VisibleForTesting
    fun loadChangedSessions(): List<SessionDatabaseModel> = loadSessionsForAllDays(true)
            .filter { it.isChanged || it.changedIsCanceled || it.changedIsNew }
            .also { logging.d(LOG_TAG, "${it.size} sessions changed.") }

    /**
     * Loads all sessions from the database which have been marked as changed, canceled or new
     * and which are relevant according to the schedule changes favorites filter setting:
     * only favorite sessions if the filter is enabled, otherwise all of them.
     * The returned list might be empty.
     */
    // TODO Stop exposing database layer model to the app layer.
    @WorkerThread
    fun loadFilteredChangedSessions(): List<SessionDatabaseModel> {
        val changedSessions = loadChangedSessions()
        return if (settingsRepository.isScheduleChangesFavoritesFilterEnabled()) {
            changedSessions.filter { it.isFavorite }
        } else {
            changedSessions
        }
    }

    /**
     * Loads all Engelsystem shifts for all days from the database.
     */
    private fun loadEngelsystemShiftsForAllDays() =
        readEngelsystemShiftsOrderedByDateUtc()

    /**
     * Deletes all Engelsystem shifts for all days from the database.
     */
    private fun deleteAllEngelsystemShiftsForAllDays() {
        val toBeDeletedSessions = readEngelsystemShiftsOrderedByDateUtc()
        updateSessions(emptyList(), toBeDeletedSessions)
        updateEngelsystemHttpHeader(HttpHeaderAppModel(eTag = "", lastModified = ""))
        updateLastEngelsystemShiftsHash(0)
    }

    /**
     * Loads all sessions from the database which take place on all days.
     * To exclude Engelsystem shifts pass false to [includeEngelsystemShifts].
     */
    private fun loadSessionsForAllDays(includeEngelsystemShifts: Boolean) =
            loadSessionsForDayIndex(ALL_DAYS, includeEngelsystemShifts)

    /**
     * Loads all sessions from the database which take place on the specified [day][dayIndex].
     * All days can be loaded if -1 is passed as the [day][dayIndex].
     * To exclude Engelsystem shifts pass false to [includeEngelsystemShifts].
     */
    private fun loadSessionsForDayIndex(dayIndex: Int, includeEngelsystemShifts: Boolean): List<SessionDatabaseModel> {
        val sessions = if (dayIndex == ALL_DAYS) {
            logging.d(LOG_TAG, "Loading sessions for all days.")
            if (includeEngelsystemShifts) {
                readSessionsOrderedByDateUtc()
            } else {
                readSessionsOrderedByDateUtcExcludingEngelsystemShifts()
            }
        } else {
            logging.d(LOG_TAG, "Loading sessions for day $dayIndex.")
            readSessionsForDayIndexOrderedByDateUtc(dayIndex)
        }
        logging.d(LOG_TAG, "Got ${sessions.size} rows.")

        val favoriteSessionIds = readFavorites()
            .asSequence()
            .filter { it.isFavorite }
            .map { it.sessionId }
            .toSet()

        val sessionsWithFavorites = sessions.map { session ->
            if (session.sessionId in favoriteSessionIds) {
                session.copy(isFavorite = true)
            } else {
                session
            }
        }

        val alarmSessionIds = readAlarmSessionIds()
        val sessionsWithAlarms = sessionsWithFavorites.map { session ->
            if (session.sessionId in alarmSessionIds) {
                session.copy(hasAlarm = true)
            } else {
                session
            }
        }

        return sessionsWithAlarms
    }

    @WorkerThread
    fun readAlarms(sessionId: String = "") = if (sessionId.isEmpty()) {
        alarmsDatabaseRepository.query().toAlarmsAppModel()
    } else {
        alarmsDatabaseRepository.query(sessionId).toAlarmsAppModel()
    }

    private fun readAlarmSessionIds() = readAlarms().map { it.sessionId }.toSet()

    fun deleteAlarmForAlarmId(alarmId: Int) {
        if (alarmsDatabaseRepository.deleteForAlarmId(alarmId) > 0) {
            refreshAlarms()
            refreshSelectedSession()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    @WorkerThread
    fun deleteAllAlarms() {
        if (alarmsDatabaseRepository.deleteAll() > 0) {
            refreshAlarms()
            refreshSelectedSession()
            refreshSessions()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    @WorkerThread
    fun deleteAlarmForSessionId(sessionId: String) {
        if (alarmsDatabaseRepository.deleteForSessionId(sessionId) > 0) {
            refreshAfterAlarmDeletion()
        }
    }

    /**
     * Deletes the alarm of the given session and emits a firing event on [alarmFiringEvents].
     * No event is emitted if no alarm was stored, e.g. for a stale system alarm.
     */
    @WorkerThread
    fun onAlarmFired(sessionId: String) {
        if (alarmsDatabaseRepository.deleteForSessionId(sessionId) > 0) {
            mutableAlarmFiringEvents.tryEmit(sessionId)
            refreshAfterAlarmDeletion()
        }
    }

    private fun refreshAfterAlarmDeletion() {
        refreshAlarms()
        refreshSelectedSession()
        refreshSessions()
        refreshRoomStates()
        refreshUncanceledSessions()
    }

    @WorkerThread
    fun updateAlarm(alarm: Alarm) {
        val alarmDatabaseModel = alarm.toAlarmDatabaseModel()
        val values = alarmDatabaseModel.toContentValues()
        if (alarmsDatabaseRepository.update(values, alarm.sessionId) != DATABASE_UPDATE_ERROR) {
            refreshAlarms()
            refreshSelectedSession()
            refreshSessions()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    private fun readFavorites() =
            favoritesDatabaseRepository.query()

    @WorkerThread
    @Synchronized
    fun updateFavorite(session: SessionAppModel) {
        val favoriteDatabaseModel = session.toFavoriteDatabaseModel()
        val values = favoriteDatabaseModel.toContentValues()
        if (favoritesDatabaseRepository.update(values, session.sessionId) != DATABASE_UPDATE_ERROR) {
            refreshFavoriteSessions()
            refreshChangedSessions()
            refreshSessions()
            refreshSelectedSession()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    @WorkerThread
    @Synchronized
    fun importHubFavorites(eventIds: Set<String>): HubImportResult {
        val sessions = sessionsDatabaseRepository.querySessionsOrderedByDateUtc()
        if (sessions.isEmpty()) throw IOException("No schedule available for Hub favorites import")
        val existing = readFavorites().filter { it.isFavorite }.map { it.sessionId }.toSet()
        val matching = matchHubFavorites(eventIds, sessions, existing)
        var added = 0
        try {
            for (sessionId in matching.sessionIds) {
                val favorite = Favorite(sessionId, true)
                if (favoritesDatabaseRepository.update(favorite.toContentValues(), sessionId) == DATABASE_UPDATE_ERROR) {
                    throw IOException("Could not save Hub favorite")
                }
                added++
            }
        } finally {
            if (added > 0) {
                refreshFavoriteSessions()
                refreshChangedSessions()
                refreshSessions()
                refreshSelectedSession()
                refreshRoomStates()
                refreshUncanceledSessions()
            }
        }
        return HubImportResult(added = added, unavailable = matching.unavailable)
    }

    @WorkerThread
    @Synchronized
    fun deleteFavorites(vararg sessionIds: String) {
        if (favoritesDatabaseRepository.delete(sessionIds.toSet()) > 0) {
            refreshFavoriteSessions()
            refreshChangedSessions()
            refreshSessions()
            refreshSelectedSession()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    @WorkerThread
    @Synchronized
    fun deleteAllFavorites() {
        if (favoritesDatabaseRepository.deleteAll() > 0) {
            refreshFavoriteSessions()
            refreshChangedSessions()
            refreshSelectedSession()
            refreshRoomStates()
            refreshUncanceledSessions()
        }
    }

    private fun readSessionBySessionId(sessionId: String): SessionDatabaseModel {
        val session = sessionsDatabaseRepository.querySessionBySessionId(sessionId)
        return enrichSession(session)
    }

    private fun readSessionsBySlug(slug: Slug): List<SessionDatabaseModel> {
        val sessions = when (slug) {
            is Slug.HubSlug -> sessionsDatabaseRepository.querySessionsBySlugInSlug(slug.value)
            is Slug.PretalxSlug -> sessionsDatabaseRepository.querySessionsBySlugInFeedbackUrl(slug.value)
        }
        return sessions.map(::enrichSession)
    }

    private fun enrichSession(session: SessionDatabaseModel): SessionDatabaseModel {
        val isFavorite = favoritesDatabaseRepository
            .queryBySessionId(session.sessionId)
            ?.isFavorite ?: false

        val hasAlarm = alarmsDatabaseRepository
            .query(session.sessionId)
            .isNotEmpty()

        return if (isFavorite || hasAlarm) {
            session.copy(
                isFavorite = isFavorite,
                hasAlarm = hasAlarm,
            )
        } else {
            session
        }
    }

    private fun readSessionsForDayIndexOrderedByDateUtc(dayIndex: Int) =
            sessionsDatabaseRepository.querySessionsForDayIndexOrderedByDateUtc(dayIndex)

    private fun readSessionsOrderedByDateUtc() =
            sessionsDatabaseRepository.querySessionsOrderedByDateUtc()

    private fun readSessionsOrderedByDateUtcExcludingEngelsystemShifts() =
            sessionsDatabaseRepository.querySessionsWithoutRoom(ENGELSYSTEM_ROOM_NAME)

    private fun readEngelsystemShiftsOrderedByDateUtc() =
        sessionsDatabaseRepository.querySessionsWithinRoom(ENGELSYSTEM_ROOM_NAME)

    private fun readScheduleStatistic() =
        sessionsDatabaseRepository.queryScheduleStatistic()

    private fun readSelectedSessionId(): String {
        val id = sharedPreferencesRepository.getSelectedSessionId()
        check(id.isNotEmpty()) { "Selected session is empty." }
        return id
    }

    @WorkerThread
    fun updateSelectedSessionId(sessionId: String): Boolean {
        val isSet = sharedPreferencesRepository.setSelectedSessionId(sessionId).onFailure {
            error("Error persisting selected session ID '$sessionId'.")
        }
        return isSet.also {
            refreshSelectedSession()
            refreshRoomStates()
        }
    }

    fun updateSelectedSessionIdFromSlug(slug: Slug): Boolean {
        val sessions = readSessionsBySlug(slug)
        return when {
            sessions.isEmpty() -> {
                logging.e(LOG_TAG, "No sessions found for slug '$slug'.")
                false
            }

            sessions.size > 1 -> {
                logging.e(LOG_TAG, "Multiple sessions found for slug '$slug': $sessions")
                false
            }

            else -> updateSelectedSessionId(sessions.first().sessionId)
        }
    }

    private fun readEngelsystemHttpHeader() = HttpHeaderAppModel(
        eTag = sharedPreferencesRepository.getEngelsystemETag(),
        lastModified = sharedPreferencesRepository.getEngelsystemLastModified(),
    )

    private fun updateEngelsystemHttpHeader(httpHeader: HttpHeaderAppModel) {
        sharedPreferencesRepository.setEngelsystemETag(httpHeader.eTag)
        sharedPreferencesRepository.setEngelsystemLastModified(httpHeader.lastModified)
    }

    private fun readLastEngelsystemShiftsHash() =
            sharedPreferencesRepository.getLastEngelsystemShiftsHash()

    private fun updateLastEngelsystemShiftsHash(hash: Int) =
            sharedPreferencesRepository.setLastEngelsystemShiftsHash(hash)

    private fun readEngelsystemShiftsHash() =
            sessionsDatabaseRepository.querySessionsWithinRoom(ENGELSYSTEM_ROOM_NAME).hashCode()

    @WorkerThread
    fun readDateInfos() =
            readSessionsOrderedByDateUtc().toDateInfos()

    override fun updateSessions(sessions: List<SessionNetworkModel>) {
        val scheduleChanges = computeScheduleChanges(sessions)
        if (scheduleChanges.foundNoteworthyChanges) {
            updateScheduleChangesSeen(false)
        }
        updateSessions(
            toBeUpdatedSessions = scheduleChanges.sessionsWithChangeFlags.toSessionsDatabaseModel(),
            toBeDeletedSessions = scheduleChanges.oldCanceledSessions.toSessionsDatabaseModel(),
        )
    }

    private fun computeScheduleChanges(sessions: List<SessionNetworkModel>): ScheduleChanges {
        val oldSessions = loadSessionsForAllDays(false).toSessionsNetworkModel()
        val newSessions = sessions.sanitize()
        return computeSessionsWithChangeFlags(newSessions, oldSessions)
    }

    @VisibleForTesting
    fun updateSessions(toBeUpdatedSessions: List<SessionDatabaseModel>, toBeDeletedSessions: List<SessionDatabaseModel> = emptyList()) {
        val toBeUpdated = toBeUpdatedSessions.map { it.sessionId to it.toContentValues() }
        val locationBySessionId = toBeUpdatedSessions
            .mapNotNull { session -> session.location?.let { session.sessionId to it.toContentValues() } }
            .toMap()
        val toBeDeleted = toBeDeletedSessions.map { it.sessionId }

        val audioChannelsBySessionId = toBeUpdatedSessions
            .associate { it.sessionId to it.audioChannels.map { ch -> ch.toContentValue() } }

        sessionsDatabaseRepository.updateSessions(
            contentValuesBySessionId = toBeUpdated,
            locationContentValuesBySessionId = locationBySessionId,
            audioChannelsContentValuesBySessionId = audioChannelsBySessionId,
            toBeDeletedSessionIds = toBeDeleted,
        )
        refreshFavoriteSessions()
        refreshSessions()
        refreshSessionsWithoutShifts()
        refreshChangedSessions()
        refreshSelectedSession()
        refreshRoomStates()
        refreshUncanceledSessions()
        refreshScheduleStatistic()
    }

    /**
     * Returns a unique session alarm notification ID for the given [session ID][sessionId].
     */
    fun createSessionAlarmNotificationId(sessionId: String): Int {
        val values = sessionId.toContentValues()
        return sessionsDatabaseRepository.insertSessionId(values)
    }

    /**
     * Deletes data associated with the given session alarm [notificationId] and
     * returns a boolean value indicating the success or failure of this operation.
     */
    @WorkerThread
    fun deleteSessionAlarmNotificationId(notificationId: Int): Boolean {
        return (sessionsDatabaseRepository.deleteSessionIdByNotificationId(notificationId) > 0).onFailure {
            logging.e(LOG_TAG, "Failure deleting sessionId for notificationId = $notificationId")
        }
    }

    @WorkerThread
    fun readMeta() =
            metaDatabaseRepository.query().toMetaAppModel()

    /**
     * Updates the `Meta` information in the database.
     *
     * The [MetaNetworkModel.httpHeader] properties should only be written if a
     * network response is received with a status code of HTTP 200 (OK).
     *
     * See also: [HttpStatus.HTTP_OK]
     */
    @VisibleForTesting
    override fun updateMeta(meta: MetaDatabaseModel) {
        val values = meta.toContentValues()
        if (metaDatabaseRepository.insert(values) != DATABASE_UPDATE_ERROR) {
            refreshMeta()
        }
    }

    fun readScheduleRefreshIntervalDefaultValue() =
        settingsRepository.getScheduleRefreshIntervalDefaultValue()

    fun readScheduleRefreshInterval() = settingsRepository.getScheduleRefreshInterval()

    fun readAlarmTime() = settingsRepository.getAlarmTime()

    /**
     * Returns the alarm tone `Uri` or `null` for silent alarms to be used for notifications.
     */
    fun readAlarmToneUri(): Uri? = settingsRepository.getAlarmTone()

    @WorkerThread
    override fun readUseDeviceTimeZoneEnabled() = settingsRepository.isUseDeviceTimeZoneEnabled()

    fun readAlternativeHighlightingEnabled() = settingsRepository.isAlternativeHighlightingEnabled()

    fun readFastSwipingEnabled() = settingsRepository.isFastSwipingEnabled()

    fun readShowScheduleUpdateDialogEnabled() = settingsRepository.isShowScheduleUpdateDialogEnabled()

    fun readScheduleChangesFavoritesFilterEnabled() = settingsRepository.isScheduleChangesFavoritesFilterEnabled()

    fun updateScheduleChangesFavoritesFilterEnabled(enabled: Boolean) =
        settingsRepository.setScheduleChangesFavoritesFilter(enabled)

    fun readShowOnLockscreenEnabled() = settingsRepository.isShowOnLockscreenEnabled()

    @WorkerThread
    fun readAutoUpdateEnabled() = settingsRepository.isAutoUpdateEnabled()

    override fun readScheduleUrl(): String {
        val alternateScheduleUrl = settingsRepository.getAlternativeScheduleUrl()
        return alternateScheduleUrl.ifEmpty {
            buildConfigProvision.scheduleUrl
        }
    }

    private fun readEngelsystemShiftsUri(): EngelsystemUriParsingResult {
        val url = settingsRepository.getEngelsystemShiftsUrl()
        return EngelsystemUriParser().parseUri(url)
    }

    fun readScheduleLastFetchedAt() =
            sharedPreferencesRepository.getScheduleLastFetchedAt()

    override fun updateScheduleLastFetchedAt() = with(Moment.now()) {
        sharedPreferencesRepository.setScheduleLastFetchedAt(toMilliseconds())
    }

    fun readScheduleNextFetch(): NextFetch {
        return NextFetch(
            Moment.ofEpochMilli(sharedPreferencesRepository.getScheduleNextFetchAt()),
            Duration.ofMilliseconds(sharedPreferencesRepository.getScheduleNextFetchInterval()),
        )
    }

    fun updateScheduleNextFetch(nextFetch: NextFetch) {
        sharedPreferencesRepository.setScheduleNextFetchAt(nextFetch.nextFetchAt.toMilliseconds())
        sharedPreferencesRepository.setScheduleNextFetchInterval(nextFetch.interval.toWholeMilliseconds())
        refreshScheduleNextFetch()
    }

    fun deleteScheduleNextFetch() {
        sharedPreferencesRepository.resetScheduleNextFetchAt()
        sharedPreferencesRepository.resetScheduleNextFetchInterval()
        refreshScheduleNextFetch()
    }

    @WorkerThread
    fun readScheduleChangesSeen() =
            sharedPreferencesRepository.getChangesSeen()

    @WorkerThread
    fun updateScheduleChangesSeen(changesSeen: Boolean) =
            sharedPreferencesRepository.setChangesSeen(changesSeen)

    @WorkerThread
    fun readDisplayDayIndex() =
            sharedPreferencesRepository.getDisplayDayIndex()

    @WorkerThread
    fun updateDisplayDayIndex(displayDayIndex: Int) {
        sharedPreferencesRepository.setDisplayDayIndex(displayDayIndex)
        refreshUncanceledSessions()
        refreshSessionsWithoutShifts()
    }

    fun readInsistentAlarmsEnabled() = settingsRepository.isInsistentAlarmsEnabled()

    private fun readSearchHistory(): List<String> {
        return sharedPreferencesRepository.getSearchHistory()
    }

    override fun updateSearchHistory(history: List<String>) {
        sharedPreferencesRepository.setSearchHistory(history)
        refreshSearchHistory()
    }

}
