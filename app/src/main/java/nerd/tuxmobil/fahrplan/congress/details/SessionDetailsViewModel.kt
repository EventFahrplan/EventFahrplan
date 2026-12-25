package nerd.tuxmobil.fahrplan.congress.details

import android.os.Build
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nerd.tuxmobil.fahrplan.congress.alarms.AlarmServices
import nerd.tuxmobil.fahrplan.congress.alarms.SessionAlarmViewModelDelegate
import nerd.tuxmobil.fahrplan.congress.commons.BuildConfigProvision
import nerd.tuxmobil.fahrplan.congress.commons.ExternalNavigation
import nerd.tuxmobil.fahrplan.congress.dataconverters.toRoom
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsDestination.PickAlarmTime
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.AddToCalendar
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.NavigateTo
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.NavigateToRoom
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.OpenFeedback
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.RequestPostNotificationsPermission
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.RequestScheduleExactAlarmsPermission
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.ShareJson
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.ShareSimple
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsEffect.ShowNotificationsDisabledError
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsState.Success
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAddAlarm
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAddAlarmWithChecks
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAddFavoriteClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAddToCalendarClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAudioChannelClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnDeleteAlarmClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnDeleteFavoriteClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnNavigateToRoomClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnOpenFeedbackClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnSessionLinkClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnShareClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnShareToChaosflixClick
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.navigation.IndoorNavigation
import nerd.tuxmobil.fahrplan.congress.notifications.NotificationHelper
import nerd.tuxmobil.fahrplan.congress.preferences.SettingsRepository
import nerd.tuxmobil.fahrplan.congress.repositories.AppRepository
import nerd.tuxmobil.fahrplan.congress.repositories.ExecutionContext
import nerd.tuxmobil.fahrplan.congress.roomstates.RoomStateFormatting
import nerd.tuxmobil.fahrplan.congress.sharing.JsonSessionFormat
import nerd.tuxmobil.fahrplan.congress.sharing.SimpleSessionFormat
import nerd.tuxmobil.fahrplan.congress.utils.FeedbackUrlComposition
import kotlin.time.Duration.Companion.milliseconds

internal class SessionDetailsViewModel(

    private val repository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val executionContext: ExecutionContext,
    private val logging: Logging,
    private val buildConfigProvision: BuildConfigProvision,
    alarmServices: AlarmServices,
    notificationHelper: NotificationHelper,
    private val externalNavigation: ExternalNavigation,
    private val sessionDetailsParameterFactory: SessionDetailsParameterFactory,
    private val selectedSessionParameterFactory: SelectedSessionParameterFactory,
    private val simpleSessionFormat: SimpleSessionFormat,
    private val jsonSessionFormat: JsonSessionFormat,
    private val feedbackUrlComposition: FeedbackUrlComposition,
    private val indoorNavigation: IndoorNavigation,
    private val roomStateFormatting: RoomStateFormatting,
    runsAtLeastOnAndroidTiramisu: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    private val now: () -> Moment = { Moment.now() },

) : ViewModel(), RoomStateFormatting by roomStateFormatting {

    private companion object {
        const val LOG_TAG = "SessionDetailsViewModel"
    }

    private var sessionAlarmViewModelDelegate: SessionAlarmViewModelDelegate =
        SessionAlarmViewModelDelegate(
            viewModelScope,
            notificationHelper,
            alarmServices,
            runsAtLeastOnAndroidTiramisu,
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SessionDetailsUiState> = combine(
        settingsRepository.settingsStream,
        repository.selectedSession.flatMapLatest { session ->
            audioChannelsAvailability(session).map { enabled -> session to enabled }
        },
    ) { settings, (selectedSession, enabled) ->
        val actions = createToolbarActions(selectedSessionParameterFactory.createSelectedSessionParameter(selectedSession))
        SessionDetailsUiState(
            sessionDetailsState = Success(
                sessionDetailsParameter = sessionDetailsParameterFactory.createSessionDetailsParameters(selectedSession, areAudioChannelsEnabled = enabled),
                toolbarActions = actions,
            ),
            settings = settings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SessionDetailsUiState(),
    )

    private val mutableRoomStateMessage = MutableStateFlow(roomStateFormatting.getText(null))
    val roomStateMessage = mutableRoomStateMessage.asStateFlow()

    private val mutableEffects = Channel<SessionDetailsEffect>()
    val effects = mutableEffects.receiveAsFlow()

    val showRoomState = buildConfigProvision.enableFosdemRoomStates

    init {
        if (buildConfigProvision.enableFosdemRoomStates) {
            updateRoomState()
        }
        sendSessionAlarmEffects()
    }

    private fun audioChannelsAvailability(session: Session) = flow {
        if (session.audioChannels.none { it.url != null }) {
            emit(false)
            return@flow
        }
        val opensAt = session.startsAt.minusMinutes(10)
        val endsAt = session.endsAt
        while (true) {
            val current = now()
            if (current >= endsAt) {
                emit(false)
                return@flow
            }
            val enabled = current >= opensAt
            emit(enabled)
            val nextChange = if (enabled) endsAt else opensAt
            delay(current.durationUntil(nextChange).toWholeMilliseconds().milliseconds)
        }
    }

    private fun sendSessionAlarmEffects() {
        sessionAlarmViewModelDelegate.showAlarmTimePicker
            .onEach { navigateTo(PickAlarmTime) }
            .launchIn(viewModelScope)

        sessionAlarmViewModelDelegate.requestPostNotificationsPermission
            .onEach { sendEffect(RequestPostNotificationsPermission) }
            .launchIn(viewModelScope)

        sessionAlarmViewModelDelegate.requestScheduleExactAlarmsPermission
            .onEach { sendEffect(RequestScheduleExactAlarmsPermission) }
            .launchIn(viewModelScope)

        sessionAlarmViewModelDelegate.notificationsDisabled
            .onEach { sendEffect(ShowNotificationsDisabledError) }
            .launchIn(viewModelScope)
    }

    fun onViewEvent(viewEvent: SessionDetailsViewEvent) = when (viewEvent) {
        is OnSessionLinkClick -> openLink(viewEvent.link)
        OnOpenFeedbackClick -> openFeedback()
        OnShareClick -> share()
        OnShareToChaosflixClick -> shareToChaosflix()
        OnAddToCalendarClick -> addToCalendar()
        OnAddFavoriteClick -> favorSession()
        OnDeleteFavoriteClick -> unfavorSession()
        OnAddAlarmWithChecks -> addAlarmWithChecks()
        is OnAddAlarm -> addAlarm(viewEvent.alarmTime)
        OnDeleteAlarmClick -> deleteAlarm()
        OnNavigateToRoomClick -> navigateToRoom()
        is OnAudioChannelClick -> openLink(viewEvent.url)
    }

    private fun openLink(link: String) {
        val ownPackageName = buildConfigProvision.packageName
        // The default app is the user's choice, it is not required to declare CATEGORY_APP_BROWSER.
        // Being one of the browsable apps rules out the system resolver if no default is set.
        val defaultBrowser = externalNavigation.getDefaultBrowsableApp()
            ?.takeIf { it != ownPackageName && it in externalNavigation.getBrowsableApps() }
        val desiredBrowser = defaultBrowser
            ?: externalNavigation.getBrowserApps().firstOrNull { it != ownPackageName }
        if (desiredBrowser == null) {
            externalNavigation.openLink(link)
        } else {
            externalNavigation.openLinkWithApp(link = link, packageName = desiredBrowser)
        }
    }

    private fun openFeedback() {
        loadSelectedSession { session ->
            val uri = feedbackUrlComposition.getFeedbackUrl(session).toUri()
            sendEffect(OpenFeedback(uri))
        }
    }

    private fun share() {
        loadSelectedSession { session ->
            val timeZoneId = repository.readMeta().timeZoneId
            val socialMediaHashtagsHandles = settingsRepository.getSocialMediaHashtagsHandles()
            sendEffect(ShareSimple(simpleSessionFormat.format(
                session = session,
                timeZoneId = timeZoneId,
                socialMediaHashtagsHandles = socialMediaHashtagsHandles,
            )))
        }
    }

    private fun shareToChaosflix() {
        loadSelectedSession { session ->
            sendEffect(ShareJson(jsonSessionFormat.format(session)))
        }
    }

    private fun addToCalendar() {
        loadSelectedSession { session ->
            sendEffect(AddToCalendar(session))
        }
    }

    private fun favorSession() {
        loadSelectedSession { session ->
            val favoredSession = session.copy(
                isFavorite = true // Required: Update property because updateFavorite refers to its value!
            )
            repository.updateFavorite(favoredSession)
        }
    }

    private fun unfavorSession() {
        loadSelectedSession { session ->
            val unfavoredSession = session.copy(
                isFavorite = false // Required: Update property because updateFavorite refers to its value!
            )
            repository.updateFavorite(unfavoredSession)
        }
    }

    fun canAddAlarms(): Boolean {
        return sessionAlarmViewModelDelegate.canAddAlarms()
    }

    private fun addAlarmWithChecks() {
        sessionAlarmViewModelDelegate.addAlarmWithChecks()
    }

    private fun addAlarm(alarmTime: Int) {
        loadSelectedSession { session ->
            sessionAlarmViewModelDelegate.addAlarm(session, alarmTime)
        }
    }

    private fun deleteAlarm() {
        loadSelectedSession { session ->
            sessionAlarmViewModelDelegate.deleteAlarm(session)
        }
    }

    private fun navigateToRoom() {
        loadSelectedSession { session ->
            val room = session.toRoom()
            val uri = indoorNavigation.getUri(room)
            sendEffect(NavigateToRoom(uri))
        }
    }

    private fun navigateTo(destination: SessionDetailsDestination) {
        sendEffect(NavigateTo(destination))
    }

    private fun loadSelectedSession(onSessionLoaded: (Session) -> Unit) {
        launch {
            onSessionLoaded(repository.loadSelectedSession())
        }
    }

    private fun updateRoomState() {
        combine(repository.selectedSession, repository.roomStates) { session, result ->
            result
                .onSuccess { rooms ->
                    val state = rooms.singleOrNull { it.name.trim().equals(session.roomName, ignoreCase = true) }?.state
                    if (state == null) {
                        logging.e(LOG_TAG, """Error matching room names. Unknown room name: "${session.roomName}".""")
                    }
                    mutableRoomStateMessage.value = roomStateFormatting.getText(state)
                }
                .onFailure {
                    logging.e(LOG_TAG, "Error fetching room states: $it")
                    mutableRoomStateMessage.value = roomStateFormatting.getFailureText(it)
                }
        }.launchIn(viewModelScope)
    }

    private fun launch(block: suspend CoroutineScope.() -> Unit) {
        viewModelScope.launch(executionContext.database, block = block)
    }

    private fun sendEffect(effect: SessionDetailsEffect) {
        viewModelScope.launch {
            mutableEffects.send(effect)
        }
    }

}
