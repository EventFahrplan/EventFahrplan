package nerd.tuxmobil.fahrplan.congress.utils

import info.metadude.android.eventfahrplan.commons.temporal.DateFormatter
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolving
import nerd.tuxmobil.fahrplan.congress.models.Session

class ContentDescriptionFormatter(
    private val resourceResolving: ResourceResolving,
    private val languageTextProvider: LanguageTextProvider = LanguageTextProvider(resourceResolving),
) : ContentDescriptionFormatting {

    override fun getSessionIdContentDescription(sessionId: String) =
        if (sessionId.isEmpty()) "" else resourceResolving.getString(
            R.string.session_list_item_session_id_content_description, sessionId
        )

    override fun getDurationContentDescription(duration: Duration) =
        resourceResolving.getString(R.string.session_list_item_duration_content_description, duration.toWholeMinutes().toInt())

    override fun getTitleContentDescription(title: String) =
        if (title.isEmpty()) "" else resourceResolving.getString(
            R.string.session_list_item_title_content_description, title
        )

    override fun getSubtitleContentDescription(subtitle: String): String =
        if (subtitle.isEmpty()) "" else resourceResolving.getString(
            R.string.session_list_item_subtitle_content_description, subtitle
        )

    override fun getRoomNameContentDescription(roomName: String): String {
        return resourceResolving.getString(R.string.session_list_item_room_content_description, roomName)
    }

    override fun getLocationContentDescription(locationText: String): String =
        if (locationText.isEmpty()) "" else resourceResolving.getString(
            R.string.session_details_location_content_description, locationText
        )

    override fun getRoomOrLocationNameContentDescription(session: Session): String =
        if (session.roomName.isEmpty() && session.roomOrLocationName.isNotEmpty()) {
            getLocationContentDescription(session.roomOrLocationName)
        } else {
            getRoomNameContentDescription(session.roomName)
        }

    override fun getSpeakersContentDescription(speakersCount: Int, formattedSpeakerNames: String): String =
        if (speakersCount == 0 || formattedSpeakerNames.isEmpty()) {
            resourceResolving.getString(R.string.session_list_item_zero_speakers_content_description)
        } else {
            resourceResolving.getQuantityString(
                R.plurals.session_list_item_speakers_content_description,
                speakersCount,
                formattedSpeakerNames
            )
        }

    override fun getTrackNameContentDescription(trackName: String): String {
        return resourceResolving.getString(
            R.string.session_list_item_track_content_description,
            trackName,
        )
    }

    override fun getLanguageContentDescription(languageCode: String): String {
        return languageTextProvider.getLanguageContentDescription(languageCode)
    }

    override fun getStartTimeContentDescription(startTimeText: String) =
        resourceResolving.getString(R.string.session_list_item_start_time_content_description, startTimeText)

    override fun getEndTimeContentDescription(endTimeText: String) =
        resourceResolving.getString(R.string.session_list_item_end_time_content_description, endTimeText)

    private fun getFavoriteContentDescription(isFavorite: Boolean): String {
        val stringResource = if (isFavorite)
            R.string.session_list_item_favored_content_description
        else
            R.string.session_list_item_not_favored_content_description
        return resourceResolving.getString(stringResource)
    }

    override fun getStateContentDescription(session: Session, useDeviceTimeZone: Boolean): String {
        val roomNameContentDescription: String = getRoomNameContentDescription(session.roomName)
        val startsAtText = DateFormatter
            .newInstance(useDeviceTimeZone)
            .getFormattedTimeShort(session.startsAt, session.timeZoneOffset)
        val endsAtText = DateFormatter
            .newInstance(useDeviceTimeZone)
            .getFormattedTimeShort(session.endsAt, session.timeZoneOffset)
        val startsAtContentDescription = getStartTimeContentDescription(startsAtText)
        val endsAtContentDescription = getEndTimeContentDescription(endsAtText)
        val isFavoriteContentDescription = getFavoriteContentDescription(session.isFavorite)
        return "$isFavoriteContentDescription, $startsAtContentDescription, $endsAtContentDescription, $roomNameContentDescription"
    }

    override fun getDaySeparatorContentDescription(dayIndex: Int, formattedDate: String): String {
        return resourceResolving.getString(R.string.day_separator_content_description, dayIndex, formattedDate)
    }

}
