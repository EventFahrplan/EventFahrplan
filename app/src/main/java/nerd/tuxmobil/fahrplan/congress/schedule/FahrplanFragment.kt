package nerd.tuxmobil.fahrplan.congress.schedule

import android.Manifest.permission.POST_NOTIFICATIONS
import android.annotation.SuppressLint
import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
import android.text.TextUtils.TruncateAt
import android.view.Gravity.CENTER
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
import android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
import android.view.ViewGroup
import android.view.ViewTreeObserver.OnScrollChangedListener
import android.widget.ArrayAdapter
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams.MATCH_PARENT
import android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.ActionBar.NAVIGATION_MODE_LIST
import androidx.appcompat.app.ActionBar.OnNavigationListener
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.MenuProvider
import androidx.core.view.children
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.core.widget.NestedScrollView.OnScrollChangeListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.Lifecycle.State.RESUMED
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.recyclerview.widget.RecyclerView.LayoutParams
import info.metadude.android.eventfahrplan.commons.flow.observe
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.alarms.AlarmServices
import nerd.tuxmobil.fahrplan.congress.base.forwardSessionItemClick
import nerd.tuxmobil.fahrplan.congress.base.requireOnSessionItemClickListener
import nerd.tuxmobil.fahrplan.congress.calendar.CalendarSharing
import nerd.tuxmobil.fahrplan.congress.commons.AlarmTimePickerDialog
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolver
import nerd.tuxmobil.fahrplan.congress.contract.BundleKeys
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme
import nerd.tuxmobil.fahrplan.congress.extensions.applyHorizontalInsets
import nerd.tuxmobil.fahrplan.congress.extensions.applyImeBottomPadding
import nerd.tuxmobil.fahrplan.congress.extensions.applyRightInsets
import nerd.tuxmobil.fahrplan.congress.extensions.getLayoutInflater
import nerd.tuxmobil.fahrplan.congress.extensions.isLandscape
import nerd.tuxmobil.fahrplan.congress.extensions.requireViewByIdCompat
import nerd.tuxmobil.fahrplan.congress.extensions.showToast
import nerd.tuxmobil.fahrplan.congress.models.DateInfos
import nerd.tuxmobil.fahrplan.congress.models.ScheduleData
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.net.ConnectivityObserver
import nerd.tuxmobil.fahrplan.congress.net.errors.ErrorMessage
import nerd.tuxmobil.fahrplan.congress.net.errors.ErrorMessage.TitledMessage
import nerd.tuxmobil.fahrplan.congress.net.errors.ErrorMessageScreen
import nerd.tuxmobil.fahrplan.congress.notifications.NotificationHelper
import nerd.tuxmobil.fahrplan.congress.preferences.SettingsRepository
import nerd.tuxmobil.fahrplan.congress.repositories.AppRepository
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnAddAlarmClick
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnAddAlarmsPermissionGranted
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnAlarmTimePicked
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnConnectionAvailable
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnDayRendered
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnDaySelect
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnDeleteAlarmClick
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnErrorMessageDismiss
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnNoAlarmTimePicked
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnRefreshClick
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnScheduleDataReceived
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnSessionAlarmNotificationTapped
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnShareClick
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnShareToChaosflixClick
import nerd.tuxmobil.fahrplan.congress.schedule.FahrplanViewEvent.OnToggleFavoriteClick
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.ADD_TO_CALENDAR
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.SHARE
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.SHARE_JSON
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.SHARE_TEXT
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.TOGGLE_ALARM
import nerd.tuxmobil.fahrplan.congress.schedule.SessionInteractionType.TOGGLE_FAVORITE
import nerd.tuxmobil.fahrplan.congress.schedule.observables.TimeTextViewParameter
import nerd.tuxmobil.fahrplan.congress.sharing.SessionSharer
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatter
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatting
import nerd.tuxmobil.fahrplan.congress.utils.FahrplanMisc
import nerd.tuxmobil.fahrplan.congress.utils.Font
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatter
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import nerd.tuxmobil.fahrplan.congress.utils.TypefaceFactory

class FahrplanFragment : Fragment(), MenuProvider {

    companion object {

        private const val LOG_TAG = "FahrplanFragment"
        const val FRAGMENT_TAG = "schedule"

        const val FIFTEEN_MINUTES = 15
        const val BOX_HEIGHT_MULTIPLIER = 3

        // Constants from LayoutCalculator
        private const val LAYOUT_CALCULATOR_DIVISOR = 5
    }

    private lateinit var postNotificationsPermissionRequestLauncher: ActivityResultLauncher<String>
    private lateinit var scheduleExactAlarmsPermissionRequestLauncher: ActivityResultLauncher<Intent>
    private lateinit var inflater: LayoutInflater
    private lateinit var connectivityObserver: ConnectivityObserver
    private lateinit var roomTitleTypeFace: Typeface
    private var roomTitleLetterSpacing = 0f
    private lateinit var timeTextTypeFace: Typeface
    private lateinit var noContentSubtitleTypeFace: Typeface
    private lateinit var noContentTitleTypeFace: Typeface
    private lateinit var viewModel: FahrplanViewModel

    private val logging = Logging.get()
    private var onHorizontalScrollChangeListener: OnScrollChangedListener? = null
    private var displayDensityScale = 0f
    private var timeTextColumnLayoutWidth = 0
    private val timeTextColumnEdgeToEdge = TimeTextColumnEdgeToEdge { timeTextColumnLayoutWidth }

    /**
     * Cache of the already rendered RoomData
     * Used to redraw only the rooms that visually change (e.g. because a session is favored)
     */
    private val renderedRoomHashByRoomName = mutableMapOf<String, Int>()
    private val deferredRoomColumnRenderers = mutableMapOf<String, () -> Unit>()
    private val renderedAlarmState = RenderedAlarmState()
    private val pendingCardShakes = PendingCardShakes()

    private var currentDayIndex = -1
    private var isHorizontalScrollingProgressLineRequested = false

    override fun onAttach(context: Context) {
        super.onAttach(context)
        val notificationHelper = NotificationHelper(context)
        val appRepository = AppRepository
        val alarmServices = AlarmServices.newInstance(context, appRepository)
        val menuEntriesGenerator = NavigationMenuEntriesGenerator(dayString = getString(R.string.day), todayString = getString(R.string.today))
        val defaultEngelsystemRoomName = AppRepository.ENGELSYSTEM_ROOM_NAME
        val customEngelsystemRoomName = getString(R.string.engelsystem_alias)
        val viewModelFactory = FahrplanViewModelFactory(
            repository = appRepository,
            settingsRepository = SettingsRepository.getInstance(context),
            alarmServices = alarmServices,
            errorMessageFactory = ErrorMessage.Factory(context),
            notificationHelper = notificationHelper,
            navigationMenuEntriesGenerator = menuEntriesGenerator,
            defaultEngelsystemRoomName = defaultEngelsystemRoomName,
            customEngelsystemRoomName = customEngelsystemRoomName
        )
        viewModel = ViewModelProvider(this, viewModelFactory)[FahrplanViewModel::class.java]
        requireOnSessionItemClickListener(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        postNotificationsPermissionRequestLauncher = registerForActivityResult(RequestPermission()) { isGranted ->
            if (isGranted) {
                viewModel.onViewEvent(OnAddAlarmsPermissionGranted)
            } else {
                showMissingPostNotificationsPermissionError()
            }
        }

        scheduleExactAlarmsPermissionRequestLauncher =
            registerForActivityResult(StartActivityForResult()) { result ->
                // User granted the permission earlier.
                if (result.resultCode == RESULT_OK) {
                    viewModel.onViewEvent(OnAddAlarmsPermissionGranted)
                } else {
                    // User granted the permission for the first time.
                    // Screen is resumed with RESULT_CANCELED, no indication
                    // of whether the permission was granted or not.
                    // Hence, the following ugly view model bypass.
                    if (viewModel.canAddAlarms()) {
                        viewModel.onViewEvent(OnAddAlarmsPermissionGranted)
                    } else {
                        showMissingScheduleExactAlarmsPermissionError()
                    }
                }
            }

        requireActivity().addMenuProvider(this, this, RESUMED)
        val context = requireContext()
        val typefaceFactory = TypefaceFactory.getNewInstance(context)
        @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
        if (BuildConfig.FLAVOR == "ccc40c3") {
            roomTitleTypeFace = typefaceFactory.getTypeface(Font.Jersey.Normal)
            roomTitleLetterSpacing = 0.025f
            timeTextTypeFace = typefaceFactory.getTypeface(Font.Hack.Regular)
            noContentTitleTypeFace = typefaceFactory.getTypeface(Font.Hack.Regular)
            noContentSubtitleTypeFace = typefaceFactory.getTypeface(Font.Hack.Regular)
        } else {
            roomTitleTypeFace = typefaceFactory.getTypeface(Font.Roboto.Light)
            timeTextTypeFace = typefaceFactory.getTypeface(Font.Roboto.Regular)
            noContentTitleTypeFace = typefaceFactory.getTypeface(Font.Roboto.Regular)
            noContentSubtitleTypeFace = typefaceFactory.getTypeface(Font.Roboto.Regular)
        }
        connectivityObserver = ConnectivityObserver(context, onConnectionAvailable = {
            logging.d(LOG_TAG, "Network is available.")
            viewModel.onViewEvent(OnConnectionAvailable)
        })
        connectivityObserver.start()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val layoutRootView = inflater.inflate(R.layout.schedule, container, false)
        val verticalScrollView = layoutRootView.requireViewByIdCompat<NestedScrollView>(R.id.verticalScrollView)
        verticalScrollView.setOnScrollChangeListener(
            OnScrollChangeListener { _, _, _, _, _ -> viewModel.preserveVerticalScrollPosition = true }
        )
        return layoutRootView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()
        displayDensityScale = resources.displayMetrics.density

        val roomScroller = view.requireViewByIdCompat<HorizontalScrollView>(R.id.roomScroller)
        val snapScroller = view.requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        snapScroller.setChildScroller(roomScroller)
        roomScroller.setOnTouchListener { _, _ -> true }

        onHorizontalScrollChangeListener = OnScrollChangedListener {
            if (getView() != null) {
                updateHorizontalScrollingProgressLine(snapScroller.scrollX)
                renderVisibleDeferredRoomColumns(snapScroller)
            }
        }
        snapScroller.viewTreeObserver.addOnScrollChangedListener(onHorizontalScrollChangeListener)
        // Columns may become visible without scrolling, e.g. when the viewport is
        // wider than the initial measurement suggested (tablet landscape).
        snapScroller.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            renderVisibleDeferredRoomColumns(snapScroller)
        }

        inflater = view.context.getLayoutInflater()

        timeTextColumnLayoutWidth = calculateTimeTextColumnLayoutWidth()
        view.requireViewByIdCompat<View>(R.id.schedule_time_column_header_space).updateLayoutParams {
            width = timeTextColumnLayoutWidth
        }

        val timeTextColumn = view.requireViewByIdCompat<LinearLayout>(R.id.times_layout)
        timeTextColumnEdgeToEdge.applyInsets(view, timeTextColumn)

        val noContentView = view.requireViewByIdCompat<View>(R.id.schedule_no_content_view)
        noContentView.applyImeBottomPadding()
        noContentView.requireViewByIdCompat<TextView>(R.id.schedule_no_content_title_view)
            .setTypeface(noContentTitleTypeFace, Typeface.BOLD)
        noContentView.requireViewByIdCompat<TextView>(R.id.schedule_no_content_subtitle_view)
            .setTypeface(noContentSubtitleTypeFace, Typeface.NORMAL)

        view.requireViewByIdCompat<ComposeView>(R.id.alarm_time_picker_view)
            .setContent {
                val defaultAlarmTime by viewModel.defaultAlarmTime.collectAsStateWithLifecycle()
                defaultAlarmTime?.let { alarmTime ->
                    EventFahrplanTheme {
                        AlarmTimePickerDialog(
                            title = stringResource(R.string.choose_alarm_time),
                            currentValue = alarmTime,
                            onOptionSelected = { pickedAlarmTime ->
                                viewModel.onViewEvent(OnAlarmTimePicked(pickedAlarmTime))
                                updateMenuItems()
                            },
                            onDismiss = { viewModel.onViewEvent(OnNoAlarmTimePicked) },
                        )
                    }
                }
            }
    }

    override fun onDestroyView() {
        val snapScroller = requireView().requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        snapScroller.viewTreeObserver.removeOnScrollChangedListener(onHorizontalScrollChangeListener)
        onHorizontalScrollChangeListener = null
        deferredRoomColumnRenderers.clear()
        super.onDestroyView()
    }

    @Composable
    private fun ErrorMessage(errorMessage: TitledMessage) {
        EventFahrplanTheme {
            ErrorMessageScreen(
                errorMessage = errorMessage,
                onConfirm = { viewModel.onViewEvent(OnErrorMessageDismiss) },
                onDismiss = { viewModel.onViewEvent(OnErrorMessageDismiss) },
            )
        }
    }

    @SuppressLint("InlinedApi")
    private fun observeViewModel() {
        viewModel.fahrplanParameter
            .observe(this) { (scheduleData, useDeviceTimeZone) ->
                val hasSessions = scheduleData.allSessions.isNotEmpty()
                setNoScheduleViewVisible(!hasSessions)
                viewModel.onViewEvent(OnScheduleDataReceived(Moment.now(), getNormalizedBoxHeight()))
                pendingCardShakes.update(scheduleData)
                if (hasSessions) {
                    viewDay(scheduleData, useDeviceTimeZone)
                    updateHorizontalScrollingProgressLine(0)
                } else {
                    clearDay()
                }
                applyHorizontalScrollingProgressLineVisibility()
            }
        // Already composed room columns observe the requests, so a late firing event shakes
        // the card without re-rendering its column.
        viewModel.firedAlarmParameter.observe(this) { (sessionId, firedAt) ->
            pendingCardShakes.request(sessionId, firedAt)
        }
        viewModel.dayMenuParameter.observe(this) { parameter ->
            buildNavigationMenu(parameter.dayMenuEntries)
            updateNavigationMenuSelection(numDays = parameter.dayMenuEntries.size, dayIndex = parameter.displayDayIndex)
        }
        viewModel.showHorizontalScrollingProgressLine.observe(this) { shouldShow ->
            updateHorizontalScrollingProgressLine(shouldShow)
        }
        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            (requireActivity() as MainActivity).requireViewByIdCompat<ComposeView>(R.id.error_message_view).setContent {
                errorMessage?.let { ErrorMessage(it) }
            }
        }
        viewModel.activateScheduleUpdateAlarm.observe(viewLifecycleOwner) { conferenceTimeFrame ->
            FahrplanMisc.setUpdateAlarm(
                context = requireContext(),
                conferenceTimeFrame = conferenceTimeFrame,
                isInitial = false,
                logging = logging,
                onCancelScheduleNextFetch = AppRepository::deleteScheduleNextFetch,
                onUpdateScheduleNextFetch = AppRepository::updateScheduleNextFetch,
            )
        }
        viewModel.shareSimple.observe(viewLifecycleOwner) { formattedSession ->
            SessionSharer.shareSimple(requireContext(), formattedSession)
        }
        viewModel.shareJson.observe(viewLifecycleOwner) { jsonFormattedSession ->
            val context = requireContext()
            if (!SessionSharer.shareJson(context, jsonFormattedSession)) {
                context.showToast(R.string.share_error_activity_not_found, showShort = true)
            }
        }
        viewModel.timeTextViewParameters.observe(this) { timeTextViewParameters ->
            fillTimes(timeTextViewParameters)
        }
        viewModel.scrollToCurrentSessionParameter.observe(viewLifecycleOwner) { (scheduleData, dateInfos) ->
            val boxHeight = getNormalizedBoxHeight()
            scrollToCurrent(boxHeight, scheduleData, dateInfos)
        }
        viewModel.scrollToSessionParameter.observe(viewLifecycleOwner) { (sessionId, verticalPosition, roomIndex) ->
            scrollTo(sessionId, verticalPosition, roomIndex)
        }
        viewModel.requestPostNotificationsPermission.observe(viewLifecycleOwner) {
            postNotificationsPermissionRequestLauncher.launch(POST_NOTIFICATIONS)
        }
        viewModel.notificationsDisabled.observe(viewLifecycleOwner) {
            showNotificationsDisabledError()
        }
        viewModel.requestScheduleExactAlarmsPermission.observe(viewLifecycleOwner) {
            val intent = Intent(ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData("package:${BuildConfig.APPLICATION_ID}".toUri())
            scheduleExactAlarmsPermissionRequestLauncher.launch(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        val activity = requireActivity()
        activity.invalidateOptionsMenu()
        val intent = activity.intent
        // TODO Consume session alarm in MainActivity and let it orchestrate its fragments
        val sessionId = intent.getStringExtra(BundleKeys.SESSION_ALARM_SESSION_ID)
        if (sessionId != null) {
            val sessionAlarmDayIndex = intent.getIntExtra(BundleKeys.SESSION_ALARM_DAY_INDEX, -1)
            viewModel.onViewEvent(OnSessionAlarmNotificationTapped(
                dayIndex = sessionAlarmDayIndex,
                sessionId = sessionId,
                normalizedBoxHeight = getNormalizedBoxHeight(),
            ))
            intent.removeExtra(BundleKeys.SESSION_ALARM_SESSION_ID) // jump to given sessionId only once
        }
    }

    override fun onDestroy() {
        connectivityObserver.stop()
        super.onDestroy()
    }

    private fun updateHorizontalScrollingProgressLine(scrollX: Int) {
        val roomNameView = requireView().requireViewByIdCompat<LinearLayout>(R.id.roomNameLandscape)
        val horizontalScrollView = requireView().requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        val lineView = requireView().requireViewByIdCompat<View>(R.id.horizontalScrollingProgressLine)

        // Get the width of the content inside the scrollView and the width of the scrollView itself
        val contentWidth = horizontalScrollView.getChildAt(0).width
        val roomNameViewWidth = roomNameView.width

        // Calculate the scrollable width (total content width minus the visible part of the scrollView)
        val scrollableWidth = contentWidth - roomNameViewWidth

        if (scrollableWidth > 0) {
            val maxTranslationX = roomNameViewWidth - lineView.width
            val scrollRatio = scrollX.toFloat() / scrollableWidth
            val newPosition = scrollRatio * maxTranslationX
            lineView.translationX = newPosition
        } else {
            lineView.translationX = 0f
        }
    }

    private fun updateHorizontalScrollingProgressLine(visible: Boolean) {
        isHorizontalScrollingProgressLineRequested = visible
        applyHorizontalScrollingProgressLineVisibility()
    }

    /**
     * Shows the horizontal scrolling progress line only if it has been requested and if room
     * columns are displayed. Without room columns there is nothing to scroll horizontally.
     */
    private fun applyHorizontalScrollingProgressLineVisibility() {
        val layoutRoot = requireView()
        val horizontalScroller = layoutRoot.requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        val hasRoomColumns = (horizontalScroller.getChildAt(0) as LinearLayout).childCount > 0
        val lineView = layoutRoot.requireViewByIdCompat<View>(R.id.horizontalScrollingProgressLine)
        lineView.isInvisible = !isHorizontalScrollingProgressLineRequested || !hasRoomColumns
    }

    /**
     * Updates the session data in the schedule view.
     */
    private fun viewDay(scheduleData: ScheduleData, useDeviceTimeZone: Boolean) {
        val layoutRoot = requireView()
        val horizontalScroller = layoutRoot.requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        horizontalScroller.applyRightInsets()
        horizontalScroller.scrollTo(0, 0)
        val roomCount = scheduleData.roomCount
        horizontalScroller.setRoomsCount(roomCount)

        // Clear the room hash cache when the day changes to ensure fresh data is loaded
        // fixes https://github.com/EventFahrplan/EventFahrplan/issues/767
        if (currentDayIndex != scheduleData.dayIndex) {
            renderedRoomHashByRoomName.clear()
        }

        val roomScroller = layoutRoot.requireViewByIdCompat<HorizontalScrollView>(R.id.roomScroller)
        roomScroller.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val roomTitlesRowLayout = roomScroller.getChildAt(0) as LinearLayout
        roomTitlesRowLayout.applyHorizontalInsets()
        val columnWidth = horizontalScroller.columnWidth
        addRoomTitleViews(roomTitlesRowLayout, columnWidth, scheduleData.roomNames)
        addRoomColumns(horizontalScroller, columnWidth, scheduleData, useDeviceTimeZone)

        MainActivity.instance.shouldScheduleScrollToCurrentTimeSlot {
            if (!viewModel.preserveVerticalScrollPosition) {
                viewModel.onViewEvent(OnDayRendered)
                viewModel.preserveVerticalScrollPosition = false
            }
        }
    }

    /**
     * Removes the room titles and room columns of the previously displayed day,
     * resets the related render caches and the horizontal scroll position.
     */
    private fun clearDay() {
        val layoutRoot = requireView()
        val roomScroller = layoutRoot.requireViewByIdCompat<HorizontalScrollView>(R.id.roomScroller)
        (roomScroller.getChildAt(0) as LinearLayout).removeAllViews()
        val horizontalScroller = layoutRoot.requireViewByIdCompat<HorizontalSnapScrollView>(R.id.horizScroller)
        (horizontalScroller.getChildAt(0) as LinearLayout).removeAllViews()
        renderedRoomHashByRoomName.clear()
        deferredRoomColumnRenderers.clear()
        renderedAlarmState.clear()
        currentDayIndex = -1
        // Reset the active column so returning sessions are rendered starting with the first room.
        horizontalScroller.scrollToColumn(0, fast = true)
    }

    private fun updateNavigationMenuSelection(numDays: Int, dayIndex: Int) {
        val activity = requireActivity() as AppCompatActivity
        val actionbar = activity.supportActionBar
        if (actionbar != null && numDays > 1) {
            actionbar.setSelectedNavigationItem(dayIndex - 1)
        }
    }

    /**
     * Adds `roomCount` room column views as child views to the first child
     * (which is a row layout) of the given [horizontalScroller] layout.
     * To improve performance, rooms that have not changed are not re-rendered.
     * This is controlled by the [renderedRoomHashByRoomName] hash map.
     * Furthermore, when the day changes, previously added child views are removed.
     */
    private fun addRoomColumns(
        horizontalScroller: HorizontalSnapScrollView,
        columnWidth: Int,
        scheduleData: ScheduleData,
        useDeviceTimeZone: Boolean,
    ) {
        val columnsLayout = horizontalScroller.getChildAt(0) as LinearLayout
        val context = horizontalScroller.context
        val roomDataList = scheduleData.roomDataList

        // Calculate layout parameters for all sessions using LayoutCalculator
        val conference = Conference.ofSessions(scheduleData.allSessions)
        val layoutCalculator = LayoutCalculator(standardHeight = getNormalizedBoxHeight())

        val contentDescriptionFormatter = ContentDescriptionFormatter(ResourceResolver(context))
        val sessionPropertiesFormatter = SessionPropertiesFormatter(ResourceResolver(context))
        val isAlternativeHighlightingEnabled = AppRepository.readAlternativeHighlightingEnabled()
        val defaultBackgroundColorByTrackName = TrackBackgrounds.getTrackNameBackgroundColorDefaultPairs(context)
        val favoriteBackgroundColorByTrackName = TrackBackgrounds.getTrackNameBackgroundColorFavoritePairs(context)

        val willClear = currentDayIndex != scheduleData.dayIndex || columnsLayout.childCount != roomDataList.size
        logging.report(LOG_TAG, buildString {
            append("addRoomColumns.entry: ")
            append("thread=${Thread.currentThread().name}, ")
            append("dayIndex=${scheduleData.dayIndex}, ")
            append("currentDayIndex=$currentDayIndex, ")
            append("roomDataList.size=${roomDataList.size}, ")
            append("childCount=${columnsLayout.childCount}, ")
            append("cacheSize=${renderedRoomHashByRoomName.size}, ")
            append("willClear=$willClear")
        })

        // Remove room columns when you change day.
        // Fixes https://github.com/EventFahrplan/EventFahrplan/issues/783
        if (currentDayIndex != scheduleData.dayIndex || columnsLayout.childCount != roomDataList.size) {
            columnsLayout.removeAllViews()
            renderedRoomHashByRoomName.clear()
            deferredRoomColumnRenderers.clear()
            renderedAlarmState.clear()
        }

        currentDayIndex = scheduleData.dayIndex

        val newlyAddedAlarmSessionIds = renderedAlarmState.findNewlyAddedAlarmSessionIds(roomDataList)

        var skippedCount = 0
        var renderedCount = 0

        for (roomIndex in roomDataList.indices) {
            val roomData = roomDataList[roomIndex]
            if (renderedRoomHashByRoomName[roomData.roomName] == roomData.hashCode()) {
                skippedCount++
                continue
            }

            val layoutParamsBySession = layoutCalculator.calculateLayoutParams(roomData, conference)

            // Prepare the room column data with all necessary conversions done up front
            val roomColumnData = prepareRoomColumnData(
                context = context,
                sessions = roomData.sessions,
                layoutParamsBySession = layoutParamsBySession,
                useDeviceTimeZone = useDeviceTimeZone,
                isAlternativeHighlightingEnabled = isAlternativeHighlightingEnabled,
                contentDescriptionFormatter = contentDescriptionFormatter,
                sessionPropertiesFormatter = sessionPropertiesFormatter,
                defaultBackgroundColorByTrackName = defaultBackgroundColorByTrackName,
                favoriteBackgroundColorByTrackName = favoriteBackgroundColorByTrackName,
            )

            val roomColumnView = ComposeView(context).apply {
                clipChildren = false
                clipToPadding = false
                layoutParams = LayoutParams(columnWidth, WRAP_CONTENT)
                tag = roomData.roomName
            }
            val renderRoomColumn = {
                roomColumnView.setContent {
                    RoomColumn(
                        columnData = roomColumnData,
                        newlyAddedAlarmSessionIds = newlyAddedAlarmSessionIds,
                        isCardShakeRequested = pendingCardShakes::isRequested,
                        onCardShakeFinished = pendingCardShakes::onShakeFinished,
                        onAnyCardShakingChange = { isAnyCardShaking ->
                            // Lift the column above its neighbors so the shaking card is not
                            // drawn below the adjacent room columns.
                            roomColumnView.translationZ = if (isAnyCardShaking) {
                                resources.getDimension(R.dimen.session_card_shake_elevation)
                            } else {
                                0f
                            }
                        },
                        onSessionClick = { sessionId ->
                            val session = roomData.sessions.first { it.sessionId == sessionId }
                            logging.d(LOG_TAG, """Click on: "${session.title}"""")
                            forwardSessionItemClick(session.sessionId)
                        },
                        onSessionInteraction = { sessionId, interactionType ->
                            val session = roomData.sessions.first { it.sessionId == sessionId }
                            handleSessionInteraction(session, interactionType)
                        }
                    )
                }
            }
            // The viewport shows max_cols columns. Derive it from the column width
            // because the scroller's own width might not be measured yet.
            val maxColumns = resources.getInteger(R.integer.max_cols)
            val viewportEnd = horizontalScroller.scrollX + columnWidth * maxColumns
            val roomStart = roomIndex * columnWidth
            // The scroll position can be transiently reset to 0 while the active column is
            // still displayed, e.g. when re-rendering after setting an alarm. Also check the
            // active column index to not replace a visible column with a placeholder.
            val activeColumnIndex = horizontalScroller.columnIndex
            val isInitiallyVisible = columnWidth <= 0 ||
                (roomStart < viewportEnd && roomStart + columnWidth > horizontalScroller.scrollX) ||
                roomIndex in activeColumnIndex until activeColumnIndex + maxColumns
            if (isInitiallyVisible) {
                renderRoomColumn()
            } else {
                val placeholderHeight = (roomColumnData.spacings.sumOf { it.value.toDouble() } +
                    roomColumnData.sessionData.sumOf { it.cardHeight.value.toDouble() }).dp
                roomColumnView.setContent {
                    Spacer(Modifier.height(placeholderHeight))
                }
                deferredRoomColumnRenderers[roomData.roomName] = renderRoomColumn
            }

            val didRemove = columnsLayout.childCount > roomIndex
            if (didRemove) {
                columnsLayout.removeViewAt(roomIndex)
            }
            renderedCount++
            logging.report(LOG_TAG, buildString {
                append("addRoomColumns.addView: ")
                append("thread=${Thread.currentThread().name}, ")
                append("roomIndex=$roomIndex, ")
                append("childCount=${columnsLayout.childCount}, ")
                append("room=${roomData.roomName}, ")
                append("didRemove=$didRemove, ")
                append("skippedSoFar=$skippedCount, ")
                append("renderedSoFar=$renderedCount")
            })
            columnsLayout.addView(roomColumnView, roomIndex)
            renderedRoomHashByRoomName[roomData.roomName] = roomData.hashCode()
        }

        renderedAlarmState.remember(roomDataList)

        logging.report(LOG_TAG, buildString {
            append("addRoomColumns.complete: ")
            append("thread=${Thread.currentThread().name}, ")
            append("skipped=$skippedCount, ")
            append("rendered=$renderedCount, ")
            append("finalChildCount=${columnsLayout.childCount}")
        })
    }

    private fun renderVisibleDeferredRoomColumns(horizontalScroller: HorizontalSnapScrollView) {
        if (deferredRoomColumnRenderers.isEmpty()) return
        val viewportStart = horizontalScroller.scrollX
        val viewportEnd = viewportStart + horizontalScroller.width
        val columnsLayout = horizontalScroller.getChildAt(0) as? LinearLayout ?: return
        columnsLayout.children.forEach { child ->
            if (child.left < viewportEnd && child.right > viewportStart) {
                val roomName = child.tag as? String ?: return@forEach
                deferredRoomColumnRenderers.remove(roomName)?.invoke()
            }
        }
    }

    private fun handleSessionInteraction(session: Session, sessionInteractionType: SessionInteractionType) =
        when (sessionInteractionType) {
            TOGGLE_FAVORITE -> {
                viewModel.onViewEvent(OnToggleFavoriteClick(session))
                updateMenuItems()
            }

            TOGGLE_ALARM -> {
                when (session.hasAlarm) {
                    true -> viewModel.onViewEvent(OnDeleteAlarmClick(session))
                    false -> viewModel.onViewEvent(OnAddAlarmClick(session))
                }
                updateMenuItems()
            }

            ADD_TO_CALENDAR -> {
                CalendarSharing(requireContext()).addToCalendar(session)
            }

            SHARE -> {
                @Suppress("KotlinConstantConditions")
                if (!BuildConfig.ENABLE_CHAOSFLIX_EXPORT) {
                    viewModel.onViewEvent(OnShareClick(session))
                } else {
                    // Handled by submenu
                }
            }

            SHARE_TEXT -> {
                viewModel.onViewEvent(OnShareClick(session))
            }

            SHARE_JSON -> {
                viewModel.onViewEvent(OnShareToChaosflixClick(session))
            }
        }

    /**
     * Adds room title views as child views to the given [roomTitlesRowLayout].
     * Previously added child views are removed.
     */
    private fun addRoomTitleViews(
        roomTitlesRowLayout: LinearLayout,
        columnWidth: Int,
        roomNames: List<String>
    ) {
        roomTitlesRowLayout.removeAllViews()
        val titleTextSize = resources.getInteger(R.integer.room_title_size).toFloat()
        val params = LinearLayout.LayoutParams(columnWidth, WRAP_CONTENT, 1f).apply {
            gravity = CENTER
        }
        val paddingRight = sessionPadding
        val context = roomTitlesRowLayout.context
        val titleTextColor = ContextCompat.getColor(context, R.color.schedule_room_name_header_text)
        for (roomName in roomNames) {
            val roomTitle = TextView(context).apply {
                layoutParams = params
                maxLines = 1
                ellipsize = TruncateAt.END
                updatePadding(right = paddingRight)
                gravity = CENTER
                typeface = roomTitleTypeFace
                letterSpacing = roomTitleLetterSpacing
                @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
                text = if (BuildConfig.FLAVOR == "ccc40c3") roomName.uppercase() else roomName
                setTextColor(titleTextColor)
                contentDescription = getString(R.string.session_list_item_room_content_description, roomName)
                textSize = titleTextSize
            }
            roomTitlesRowLayout.addView(roomTitle)
        }
    }

    /**
     * Jump to current time or session, if we are on today's session list
     * Scrolling to a session as an reaction to tapping a session alarm notification
     * is handled in [scrollTo].
     */
    private fun scrollToCurrent(boxHeight: Int, scheduleData: ScheduleData, dateInfos: DateInfos) {
        var columnIndex = -1
        val layoutRootView = requireView()
        if (!layoutRootView.context.isLandscape()) {
            val horizontalSnapScrollView = layoutRootView.findViewById<HorizontalSnapScrollView>(R.id.horizScroller)
            columnIndex = horizontalSnapScrollView.columnIndex
        }
        val nowMoment = Moment.now()
        val conference = Conference.ofSessions(scheduleData.allSessions)
        val scrollAmount = ScrollAmountCalculator(logging).calculateScrollAmount(
            conference = conference,
            dateInfos = dateInfos,
            scheduleData = scheduleData,
            nowMoment = nowMoment,
            currentDayIndex = scheduleData.dayIndex,
            boxHeight = boxHeight,
            columnIndex = columnIndex
        )
        layoutRootView.requireViewByIdCompat<NestedScrollView>(R.id.verticalScrollView).apply {
            scrollTo(0, scrollAmount)
            post { scrollTo(0, scrollAmount) }
        }
    }

    private fun scrollTo(sessionId: String, verticalPosition: Int, roomIndex: Int) {
        val layoutRootView = requireView()
        layoutRootView.requireViewByIdCompat<NestedScrollView>(R.id.verticalScrollView).apply {
            post { scrollTo(0, verticalPosition) }
        }
        val horizontalSnapScrollView = layoutRootView.findViewById<HorizontalSnapScrollView?>(R.id.horizScroller)
        horizontalSnapScrollView?.post { horizontalSnapScrollView.scrollToColumn(roomIndex, fast = false) }
        val activity = requireActivity()
        val sidePaneView = activity.findViewById<FragmentContainerView?>(R.id.detail)
        if (sidePaneView != null) {
            forwardSessionItemClick(sessionId)
        }
    }

    private fun fillTimes(parameters: List<TimeTextViewParameter>) {
        val timeTextColumn = requireView().requireViewByIdCompat<LinearLayout>(R.id.times_layout)
        timeTextColumn.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

        // Preserve the bottom extension view before removing all views
        val bottomViewExtension = timeTextColumnEdgeToEdge.findBottomViewExtension(timeTextColumn)

        timeTextColumn.removeAllViews()
        val timeLinesLayout = requireView().requireViewByIdCompat<LinearLayout>(R.id.schedule_horizontal_times_lines_layout)
        timeLinesLayout.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        timeLinesLayout.removeAllViews()
        var timeTextView: View
        var timeLineView: View
        for ((height, titleText, isNow) in parameters) {
            timeTextView = inflater.inflate(R.layout.schedule_time_column_time_text, null)
            timeTextColumn.addView(timeTextView, MATCH_PARENT, height)
            timeLineView = inflater.inflate(R.layout.schedule_horizontal_time_line, null)
            timeLinesLayout.addView(timeLineView, MATCH_PARENT, height)
            val textColorRes = if (isNow) R.color.schedule_time_column_item_text_emphasized else R.color.schedule_time_column_item_text_normal
            val textColor = ContextCompat.getColor(timeTextView.context, textColorRes)
            timeTextView.requireViewByIdCompat<TextView>(R.id.schedule_time_column_time_text_view).apply {
                text = titleText
                typeface = timeTextTypeFace
                setTextColor(textColor)
                updateLayoutParams {
                    width = timeTextColumnLayoutWidth + timeTextColumnEdgeToEdge.leftWindowInset
                }
                val color = if (isNow) {
                    R.color.schedule_time_column_item_background_emphasized
                } else {
                    R.color.schedule_time_column_item_background_normal
                }
                setBackgroundColor(ContextCompat.getColor(timeTextView.context, color))
            }
        }

        if (bottomViewExtension == null) {
            // Create the bottom extension if it doesn't exist yet
            timeTextColumnEdgeToEdge.appendBottomViewExtension(timeTextColumn)
        } else {
            // Re-add the bottom extension view if it existed
            timeTextColumn.addView(bottomViewExtension)
        }
    }

    /**
     * Returns the width of the time column. The width defined in the resources is a minimum.
     * It does not scale with the font size of the system, so the column is widened when needed
     * to keep the time text in a single line.
     */
    private fun calculateTimeTextColumnLayoutWidth(): Int {
        val minimumWidth = resources.getDimensionPixelSize(R.dimen.schedule_time_column_layout_width)
        val timeTextView = inflater.inflate(R.layout.schedule_time_column_time_text, null)
            .requireViewByIdCompat<TextView>(R.id.schedule_time_column_time_text_view)
        return TimeTextColumnWidthCalculator(timeTextView.paint::measureText).calculateWidth(
            minimumWidth = minimumWidth,
            horizontalPadding = timeTextView.paddingLeft + timeTextView.paddingRight,
        )
    }

    private val sessionPadding: Int
        get() {
            val factor = if (requireContext().isLandscape()) 8 else 10
            return (factor * displayDensityScale).toInt()
        }

    private fun getNormalizedBoxHeight(): Int {
        return resources.getDimension(R.dimen.schedule_time_column_box_height).toInt()
    }

    private fun calculateSessionHeight(session: Session): Int {
        // This uses the same formula as LayoutCalculator.calculateDisplayDistance
        return standardHeight * session.duration.toWholeMinutes().toInt() / LAYOUT_CALCULATOR_DIVISOR
    }

    private val standardHeight: Int
        get() = getNormalizedBoxHeight()

    /**
     * Builds the navigation menu for switching between days.
     * The [dayMenuEntries] can be passed both as an empty list or a list with entries.
     * The empty list is important for [updateNavigationMenuSelection] to work correctly.
     */
    private fun buildNavigationMenu(dayMenuEntries: List<String>) {
        val actionBar = (requireActivity() as AppCompatActivity).supportActionBar
        actionBar!!.navigationMode = NAVIGATION_MODE_LIST
        val arrayAdapter = ArrayAdapter(
            actionBar.themedContext,
            R.layout.support_simple_spinner_dropdown_item_large,
            dayMenuEntries
        )
        arrayAdapter.setDropDownViewResource(R.layout.support_simple_spinner_dropdown_list_item)
        actionBar.setListNavigationCallbacks(arrayAdapter, OnDaySelectedListener(dayMenuEntries.size))
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.fahrplan_menu, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_item_refresh -> viewModel.onViewEvent(OnRefreshClick)
            else -> return false
        }
        return true
    }

    private fun updateMenuItems() {
        // Toggles the icon for "add/delete favorite" or "add/delete alarm".
        // Triggers SessionDetailsFragment.onPrepareOptionsMenu to be called
        requireActivity().invalidateOptionsMenu()
    }

    private fun showMissingPostNotificationsPermissionError() {
        requireContext().showToast(R.string.alarms_disabled_notifications_permission_missing, showShort = false)
    }

    private fun showNotificationsDisabledError() {
        requireContext().showToast(R.string.alarms_disabled_notifications_are_disabled, showShort = false)
    }

    private fun showMissingScheduleExactAlarmsPermissionError() {
        requireContext().showToast(R.string.alarms_disabled_schedule_exact_alarm_permission_missing, showShort = false)
    }

    private fun setNoScheduleViewVisible(visible: Boolean) {
        requireView()
            .requireViewByIdCompat<View>(R.id.schedule_no_content_view)
            .isVisible = visible
    }

    private inner class OnDaySelectedListener(private val numDays: Int) : OnNavigationListener {

        private var isSynthetic = true

        override fun onNavigationItemSelected(itemPosition: Int, itemId: Long): Boolean {
            if (runsAtLeastOnAndroidNougat() && isSynthetic) {
                isSynthetic = false
                return true
            }
            if (itemPosition < numDays) {
                viewModel.onViewEvent(OnDaySelect(itemPosition))
                return true
            }
            return false
        }

        private fun runsAtLeastOnAndroidNougat() = Build.VERSION.SDK_INT > Build.VERSION_CODES.M
    }

    private fun prepareRoomColumnData(
        context: Context,
        sessions: List<Session>,
        layoutParamsBySession: Map<String, LinearLayout.LayoutParams>,
        useDeviceTimeZone: Boolean,
        isAlternativeHighlightingEnabled: Boolean,
        contentDescriptionFormatter: ContentDescriptionFormatting,
        sessionPropertiesFormatter: SessionPropertiesFormatting,
        defaultBackgroundColorByTrackName: Map<String?, Int>,
        favoriteBackgroundColorByTrackName: Map<String?, Int>,
    ): RoomColumnData {
        // Prepare session data and spacings
        val sessionDataList = mutableListOf<SessionCardData>()
        val spacings = mutableListOf<Dp>()

        // Calculate initial spacing
        val firstSession = sessions.firstOrNull()
        if (firstSession != null) {
            val firstParams = layoutParamsBySession[firstSession.sessionId]
            val topMargin = firstParams?.topMargin ?: 0
            val topMarginDp = (topMargin / context.resources.displayMetrics.density).dp
            spacings.add(topMarginDp)
        }

        // Process each session
        sessions.forEachIndexed { index, session ->
            val layoutParams = layoutParamsBySession[session.sessionId]

            val backgroundColorResId = if (session.isFavorite) {
                favoriteBackgroundColorByTrackName[session.track]
                    ?: R.color.track_background_favorite
            } else {
                defaultBackgroundColorByTrackName[session.track] ?: R.color.track_background_default
            }

            val textColorResId = if (session.isFavorite)
                R.color.session_item_text_on_favorite_background
            else
                R.color.session_item_text_on_default_background

            val horizontalPadding = sessionPadding
            val verticalPadding = (horizontalPadding * 0.3).toInt()

            val heightPx = layoutParams?.height ?: calculateSessionHeight(session)
            val heightDp = (heightPx / context.resources.displayMetrics.density).dp
            val showBorder = session.isFavorite && isAlternativeHighlightingEnabled
            val shortSession = session.duration.toWholeMinutes() <= Duration.ofMinutes(15).toWholeMinutes()

            val titleContentDescription = contentDescriptionFormatter
                .getTitleContentDescription(session.title)
            val subtitleContentDescription = contentDescriptionFormatter
                .getSubtitleContentDescription(session.subtitle)
            val speakerNamesText = sessionPropertiesFormatter.getFormattedSpeakers(session)
            val speakerNamesContentDescription = contentDescriptionFormatter
                .getSpeakersContentDescription(session.speakers.size, speakerNamesText)
            val languagesText = sessionPropertiesFormatter.getLanguageText(session)
            val languagesContentDescription = contentDescriptionFormatter
                .getLanguageContentDescription(session.language)
            val trackNameContentDescription = contentDescriptionFormatter
                .getTrackNameContentDescription(session.track)
            val stateContentDescription = contentDescriptionFormatter
                .getStateContentDescription(session, useDeviceTimeZone)

            @Suppress("KotlinConstantConditions")
            val sessionData = SessionCardData(
                sessionId = session.sessionId,
                title = SessionProperty(
                    value = session.title,
                    contentDescription = titleContentDescription,
                    maxLines = if (shortSession) 1 else 2,
                ),
                subtitle = SessionProperty(
                    value = session.subtitle,
                    contentDescription = subtitleContentDescription,
                ),
                speakerNames = SessionProperty(
                    value = speakerNamesText,
                    contentDescription = speakerNamesContentDescription,
                ),
                languages = SessionProperty(
                    value = languagesText,
                    contentDescription = languagesContentDescription,
                ),
                trackName = SessionProperty(
                    value = session.track,
                    contentDescription = trackNameContentDescription,
                ),
                recordingOptOut = SessionProperty(
                    value = session.recordingOptOut,
                    contentDescription = context.getString(R.string.session_item_no_video_content_description),
                ),
                stateContentDescription = stateContentDescription,
                innerHorizontalPadding = horizontalPadding / context.resources.displayMetrics.density,
                innerVerticalPadding = verticalPadding / context.resources.displayMetrics.density,
                cardHeight = heightDp,
                isFavorite = session.isFavorite,
                hasAlarm = session.hasAlarm,
                showBorder = showBorder,
                shouldShowShareSubMenu = BuildConfig.ENABLE_CHAOSFLIX_EXPORT,
                backgroundColor = backgroundColorResId,
                textColor = textColorResId,
            )
            sessionDataList.add(sessionData)

            // Append spacing to the session except for the last one
            if (index < sessions.size - 1) {
                val bottomMargin = layoutParams?.bottomMargin ?: 0
                val bottomMarginDp = (bottomMargin / context.resources.displayMetrics.density).dp
                spacings.add(bottomMarginDp)
            }
        }

        return RoomColumnData(
            sessionData = sessionDataList,
            spacings = spacings,
        )
    }

}
