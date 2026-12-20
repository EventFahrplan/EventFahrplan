package nerd.tuxmobil.fahrplan.congress.designsystem.colors

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import nerd.tuxmobil.fahrplan.congress.R
import androidx.compose.material3.ColorScheme as Material3ColorScheme

@Composable
internal fun darkColorScheme() = androidx.compose.material3.darkColorScheme(
    primary = colorResource(R.color.colorAccent),
    onPrimary = colorResource(R.color.on_primary), // used by Switch -> checked thumb
    background = colorResource(R.color.background_primary),
    onBackground = colorResource(R.color.text_primary), // used by LazyColumn -> Text header
    surface = colorResource(android.R.color.transparent), // used by ListItem background
    onSurface = colorResource(R.color.text_primary), // used by ListItem -> headlineContent
    onSurfaceVariant = colorResource(R.color.text_secondary), // used by SearchBarDefaults.InputField placeholder, ListItem -> overlineContent
    surfaceContainer = colorResource(R.color.colorPrimaryDark), // used by DropdownMenu
    surfaceContainerHigh = colorResource(R.color.background_secondary), // used by AlertDialog background
    surfaceContainerHighest = colorResource(R.color.colorPrimaryDark), // used by ButtonBox background -> ButtonNavigation
).toColorScheme(
    listItemPrefixSymbol = colorResource(R.color.session_details_list_item_prefix_symbol),
    divider = colorResource(R.color.divider),
    multiChoiceBackground = colorResource(R.color.multi_choice_background),
    searchBarDivider = colorResource(R.color.colorAccent),
    sessionListHeaderDayDate = colorResource(R.color.session_list_header_day_date),
    textLink = colorResource(R.color.text_link_on_dark),
    textLinkPressedBackground = colorResource(R.color.text_link_pressed_background_on_dark),
    textPastContent = colorResource(R.color.text_past_content_on_dark),
    // AppBar
    appBarContainer = colorResource(R.color.colorPrimary),
    appBarTitleText = colorResource(R.color.text_primary),
    appBarNavigationIcon = colorResource(R.color.text_primary),
    appBarActionIcon = colorResource(R.color.app_bar_action_icon),
    // Button
    buttonContent = colorResource(R.color.background_primary),
    buttonContainer = colorResource(R.color.colorAccent),
    // Alarms screen
    sessionAlarmItemBellIconText = colorResource(R.color.session_alarm_item_bell_icon_text),
    // Session details screen
    sessionDetailBarText = colorResource(R.color.session_detailbar_text),
    sessionDetailBarIcon = colorResource(R.color.session_detailbar_icon),
    sessionDetailsRoomStateInfoBackground = colorResource(R.color.session_details_room_state_info_background),
    sessionDetailsRoomStateInfoText = colorResource(R.color.session_details_room_state_info_text),
    // Session card
    sessionCardSelectionStroke = colorResource(R.color.session_drawable_selection_stroke),
    sessionCardBellIcon = colorResource(R.color.session_item_alarm_icon),
    sessionCardTrackNameBackground = colorResource(R.color.session_item_track_name_background),
    sessionCardTrackNameText = colorResource(R.color.session_item_track_name_text),
    // Schedule statistic screen
    scheduleStatisticBarWarningLevel1Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_1),
    scheduleStatisticBarWarningLevel2Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_2),
    scheduleStatisticBarWarningLevel3Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_3),
    scheduleStatisticBarNoWarningBackground = colorResource(R.color.schedule_statistic_bar_background_no_warning),
    // Schedule changes screen
    scheduleChangeUnchangedText = colorResource(R.color.session_list_item_text),
    scheduleChangeNewText = colorResource(R.color.schedule_change_new_on_dark),
    scheduleChangeCanceledText = colorResource(R.color.schedule_change_canceled_on_dark),
    scheduleChangeChangedText = colorResource(R.color.schedule_change_on_dark),
    scheduleChangeBarBackground = colorResource(R.color.schedule_changes_statistic_bar_background_on_dark),
    // Search filter
    searchFilterChipContainer = colorResource(R.color.search_filter_chip_container),
    searchFilterChipSelectedContainer = colorResource(R.color.search_filter_chip_selected_container),
    searchFilterChipLabel = colorResource(R.color.search_filter_chip_label),
    searchFilterChipSelectedLabel = colorResource(R.color.search_filter_chip_selected_label),
    searchFilterChipBorder = colorResource(R.color.search_filter_chip_border),
)

@Composable
internal fun lightColorScheme() = androidx.compose.material3.lightColorScheme(
    primary = colorResource(R.color.colorAccent),
    onPrimary = colorResource(R.color.on_primary),
    background = colorResource(R.color.background_primary_inverted),
    onBackground = colorResource(R.color.text_primary_inverted),
    surface = colorResource(android.R.color.transparent),
    onSurface = colorResource(R.color.text_primary_inverted),
    onSurfaceVariant = colorResource(R.color.text_secondary_inverted),
    surfaceContainer = colorResource(R.color.colorPrimaryDark),
    surfaceContainerHigh = colorResource(R.color.background_secondary),
    surfaceContainerHighest = colorResource(R.color.colorPrimaryDark),
).toColorScheme(
    listItemPrefixSymbol = colorResource(R.color.session_details_list_item_prefix_symbol),
    divider = colorResource(R.color.divider),
    multiChoiceBackground = colorResource(R.color.multi_choice_background),
    searchBarDivider = colorResource(R.color.colorAccent),
    sessionListHeaderDayDate = colorResource(R.color.session_list_header_day_date),
    textLink = colorResource(R.color.text_link_on_light),
    textLinkPressedBackground = colorResource(R.color.text_link_pressed_background_on_light),
    textPastContent = colorResource(R.color.text_past_content_on_light),
    // AppBar
    appBarContainer = colorResource(R.color.colorPrimary),
    appBarTitleText = colorResource(R.color.text_primary),
    appBarNavigationIcon = colorResource(R.color.text_primary),
    appBarActionIcon = colorResource(R.color.app_bar_action_icon),
    // Button
    buttonContent = colorResource(R.color.background_primary),
    buttonContainer = colorResource(R.color.colorAccent),
    // Alarms screen
    sessionAlarmItemBellIconText = colorResource(R.color.session_alarm_item_bell_icon_text),
    // Session details screen
    sessionDetailBarText = colorResource(R.color.session_detailbar_text),
    sessionDetailBarIcon = colorResource(R.color.session_detailbar_icon),
    sessionDetailsRoomStateInfoBackground = colorResource(R.color.session_details_room_state_info_background),
    sessionDetailsRoomStateInfoText = colorResource(R.color.session_details_room_state_info_text),
    // Session card
    sessionCardSelectionStroke = colorResource(R.color.session_drawable_selection_stroke),
    sessionCardBellIcon = colorResource(R.color.session_item_alarm_icon),
    sessionCardTrackNameBackground = colorResource(R.color.session_item_track_name_background),
    sessionCardTrackNameText = colorResource(R.color.session_item_track_name_text),
    // Schedule statistic screen
    scheduleStatisticBarWarningLevel1Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_1),
    scheduleStatisticBarWarningLevel2Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_2),
    scheduleStatisticBarWarningLevel3Background = colorResource(R.color.schedule_statistic_bar_background_warning_level_3),
    scheduleStatisticBarNoWarningBackground = colorResource(R.color.schedule_statistic_bar_background_no_warning),
    // Schedule changes screen
    scheduleChangeUnchangedText = colorResource(R.color.session_list_item_text),
    scheduleChangeNewText = colorResource(R.color.schedule_change_new_on_light),
    scheduleChangeCanceledText = colorResource(R.color.schedule_change_canceled_on_light),
    scheduleChangeChangedText = colorResource(R.color.schedule_change_on_light),
    scheduleChangeBarBackground = colorResource(R.color.schedule_changes_statistic_bar_background_on_light),
    // Search filter
    searchFilterChipContainer = colorResource(R.color.search_filter_chip_container),
    searchFilterChipSelectedContainer = colorResource(R.color.search_filter_chip_selected_container),
    searchFilterChipLabel = colorResource(R.color.search_filter_chip_label),
    searchFilterChipSelectedLabel = colorResource(R.color.search_filter_chip_selected_label),
    searchFilterChipBorder = colorResource(R.color.search_filter_chip_border),
)

internal val LocalColorScheme = staticCompositionLocalOf<ColorScheme> {
    error("No ColorScheme provided")
}

private fun Material3ColorScheme.toColorScheme(
    listItemPrefixSymbol: Color,
    divider: Color,
    multiChoiceBackground: Color,
    searchBarDivider: Color,
    sessionListHeaderDayDate: Color,
    textLink: Color,
    textLinkPressedBackground: Color,
    textPastContent: Color,
    appBarContainer: Color,
    appBarTitleText: Color,
    appBarNavigationIcon: Color,
    appBarActionIcon: Color,
    buttonContent: Color,
    buttonContainer: Color,
    sessionAlarmItemBellIconText: Color,
    sessionDetailBarText: Color,
    sessionDetailBarIcon: Color,
    sessionDetailsRoomStateInfoBackground: Color,
    sessionDetailsRoomStateInfoText: Color,
    sessionCardSelectionStroke: Color,
    sessionCardBellIcon: Color,
    sessionCardTrackNameBackground: Color,
    sessionCardTrackNameText: Color,
    scheduleStatisticBarWarningLevel1Background: Color,
    scheduleStatisticBarWarningLevel2Background: Color,
    scheduleStatisticBarWarningLevel3Background: Color,
    scheduleStatisticBarNoWarningBackground: Color,
    scheduleChangeUnchangedText: Color,
    scheduleChangeNewText: Color,
    scheduleChangeCanceledText: Color,
    scheduleChangeChangedText: Color,
    scheduleChangeBarBackground: Color,
    searchFilterChipContainer: Color,
    searchFilterChipSelectedContainer: Color,
    searchFilterChipLabel: Color,
    searchFilterChipSelectedLabel: Color,
    searchFilterChipBorder: Color,
): ColorScheme {
    return ColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = surfaceTint,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        primaryFixed = primaryFixed,
        primaryFixedDim = primaryFixedDim,
        onPrimaryFixed = onPrimaryFixed,
        onPrimaryFixedVariant = onPrimaryFixedVariant,
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = onSecondaryFixed,
        onSecondaryFixedVariant = onSecondaryFixedVariant,
        tertiaryFixed = tertiaryFixed,
        tertiaryFixedDim = tertiaryFixedDim,
        onTertiaryFixed = onTertiaryFixed,
        onTertiaryFixedVariant = onTertiaryFixedVariant,

        // Custom colors
        listItemPrefixSymbol = listItemPrefixSymbol,
        divider = divider,
        multiChoiceBackground = multiChoiceBackground,
        searchBarDivider = searchBarDivider,
        sessionListHeaderDayDate = sessionListHeaderDayDate,
        textLink = textLink,
        textLinkPressedBackground = textLinkPressedBackground,
        textPastContent = textPastContent,
        appBarContainer = appBarContainer,
        appBarTitleText = appBarTitleText,
        appBarNavigationIcon = appBarNavigationIcon,
        appBarActionIcon = appBarActionIcon,
        buttonContent = buttonContent,
        buttonContainer = buttonContainer,
        sessionAlarmItemBellIconText = sessionAlarmItemBellIconText,
        sessionDetailBarText = sessionDetailBarText,
        sessionDetailBarIcon = sessionDetailBarIcon,
        sessionDetailsRoomStateInfoBackground = sessionDetailsRoomStateInfoBackground,
        sessionDetailsRoomStateInfoText = sessionDetailsRoomStateInfoText,
        sessionCardSelectionStroke = sessionCardSelectionStroke,
        sessionCardBellIcon = sessionCardBellIcon,
        sessionCardTrackNameBackground = sessionCardTrackNameBackground,
        sessionCardTrackNameText = sessionCardTrackNameText,
        scheduleStatisticBarWarningLevel1Background = scheduleStatisticBarWarningLevel1Background,
        scheduleStatisticBarWarningLevel2Background = scheduleStatisticBarWarningLevel2Background,
        scheduleStatisticBarWarningLevel3Background = scheduleStatisticBarWarningLevel3Background,
        scheduleStatisticBarNoWarningBackground = scheduleStatisticBarNoWarningBackground,
        scheduleChangeUnchangedText = scheduleChangeUnchangedText,
        scheduleChangeNew = scheduleChangeNewText,
        scheduleChangeCanceled = scheduleChangeCanceledText,
        scheduleChangeChanged = scheduleChangeChangedText,
        scheduleChangeBarBackground = scheduleChangeBarBackground,
        searchFilterChipContainer = searchFilterChipContainer,
        searchFilterChipSelectedContainer = searchFilterChipSelectedContainer,
        searchFilterChipLabel = searchFilterChipLabel,
        searchFilterChipSelectedLabel = searchFilterChipSelectedLabel,
        searchFilterChipBorder = searchFilterChipBorder,
    )
}
