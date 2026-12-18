package nerd.tuxmobil.fahrplan.congress.sharing

import info.metadude.android.eventfahrplan.commons.temporal.DateFormatter
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.SessionUrlComposer
import nerd.tuxmobil.fahrplan.congress.wiki.containsWikiLink
import org.threeten.bp.ZoneId

class SimpleSessionFormat {

    private companion object {
        const val LINE_BREAK = "\n"
        const val COMMA = ","
        const val SPACE = " "
        const val HORIZONTAL_DIVIDERS = "---"
        const val NO_SOCIAL_MEDIA_HASHTAGS_HANDLES = ""
    }

    fun format(
        session: Session,
        timeZoneId: ZoneId?,
        socialMediaHashtagsHandles: String = BuildConfig.SOCIAL_MEDIA_HASHTAGS_HANDLES,
        liveStreamsUrl: String = BuildConfig.LIVE_STREAMS_URL,
        videoRecordingsUrl: String = BuildConfig.VIDEO_RECORDINGS_URL,
    ): String {
        val builder = StringBuilder()
        builder.appendSession(session, timeZoneId)
        if (liveStreamsUrl.isNotEmpty() && !session.links.containsWikiLink()) {
            builder.appendLiveStreamsUrl(liveStreamsUrl)
        }
        if (videoRecordingsUrl.isNotEmpty() && !session.links.containsWikiLink()) {
            builder.appendVideoRecordingsUrl(videoRecordingsUrl)
        }
        if (socialMediaHashtagsHandles.isNotEmpty()) {
            builder.append(LINE_BREAK)
            builder.append(LINE_BREAK)
            builder.append(socialMediaHashtagsHandles)
        }
        return builder.toString()
    }

    fun format(sessions: List<Session>, timeZoneId: ZoneId?): String? {
        if (sessions.isEmpty()) {
            return null
        }
        val sessionsSize = sessions.size
        if (sessionsSize == 1) {
            return format(sessions[0], timeZoneId, NO_SOCIAL_MEDIA_HASHTAGS_HANDLES)
        }
        val builder = StringBuilder()
        for (i in 0 until sessionsSize) {
            val session = sessions[i]
            builder.appendSession(session, timeZoneId)
            if (i < sessionsSize - 1) {
                builder.appendDivider()
            }
        }
        return builder.toString()
    }

    private fun StringBuilder.appendSession(session: Session, timeZoneId: ZoneId?) {
        val useDeviceTimeZone = false // Always share in the original session time zone.
        val shareableStartTime = DateFormatter.newInstance(useDeviceTimeZone).getFormattedShareable(session.startsAt, timeZoneId)
        append(session.title)
        append(LINE_BREAK)
        append(shareableStartTime)
        val place = session.getPlace()
        if (place.isNotEmpty()) {
            append(COMMA)
            append(SPACE)
            append(place)
        }
        if (!session.links.containsWikiLink()) {
            append(LINE_BREAK)
            append(LINE_BREAK)
            val sessionUrl = SessionUrlComposer().getSessionUrl(session)
            append(sessionUrl)
        }
    }

    /**
     * Returns the room name followed by the location name and address, if any,
     * separated by commas. Empty parts are skipped.
     */
    private fun Session.getPlace() = listOfNotNull(roomName, location?.name, location?.address)
        .filter { it.isNotEmpty() }
        .joinToString("$COMMA$SPACE")

    private fun StringBuilder.appendLiveStreamsUrl(liveStreamsUrl: String) {
        append(LINE_BREAK)
        append(liveStreamsUrl)
    }

    private fun StringBuilder.appendVideoRecordingsUrl(videoRecordingsUrl: String) {
        append(LINE_BREAK)
        append(videoRecordingsUrl)
    }

    private fun StringBuilder.appendDivider() {
        append(LINE_BREAK)
        append(LINE_BREAK)
        append(HORIZONTAL_DIVIDERS)
        append(LINE_BREAK)
        append(LINE_BREAK)
    }
}
