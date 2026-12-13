package nerd.tuxmobil.fahrplan.congress.details

import info.metadude.android.eventfahrplan.commons.extensions.sanitizeMarkdown
import info.metadude.android.eventfahrplan.network.serialization.AudioChannel.Companion.ORIGINAL_PREFIX
import nerd.tuxmobil.fahrplan.congress.commons.FormattingDelegate
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsParameter.SessionDetails
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Html
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Markdown
import nerd.tuxmobil.fahrplan.congress.models.MarkupLanguage
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatting
import nerd.tuxmobil.fahrplan.congress.utils.MarkdownConversion
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import nerd.tuxmobil.fahrplan.congress.utils.SessionUrlComposition
import nerd.tuxmobil.fahrplan.congress.wiki.containsWikiLink

class SessionDetailsParameterFactory(
    private val repository: SessionDetailsRepository,
    private val markupLanguage: MarkupLanguage,
    private val sessionPropertiesFormatting: SessionPropertiesFormatting,
    private val contentDescriptionFormatting: ContentDescriptionFormatting,
    private val formattingDelegate: FormattingDelegate,
    private val markdownConversion: MarkdownConversion,
    private val sessionUrlComposition: SessionUrlComposition,
    private val defaultEngelsystemRoomName: String,
    private val customEngelsystemRoomName: String,
) {

    fun createSessionDetailsParameters(
        session: Session,
    ): SessionDetails {
        val useDeviceTimeZone = repository.readUseDeviceTimeZoneEnabled()
        val formattedZonedDateTimeShort = formattingDelegate.getFormattedDateTimeShort(
            useDeviceTimeZone = useDeviceTimeZone,
            moment = session.startsAt,
            timeZoneOffset = session.timeZoneOffset,
        )
        val formattedZonedDateTimeLong = formattingDelegate.getFormattedDateTimeLong(
            useDeviceTimeZone = useDeviceTimeZone,
            moment = session.startsAt,
            timeZoneOffset = session.timeZoneOffset,
        )
        val formattedStartsAtDate = formattingDelegate.getFormattedDateShort(
            useDeviceTimeZone = useDeviceTimeZone,
            moment = session.startsAt,
            timeZoneOffset = session.timeZoneOffset,
        )
        val formattedEndsAtDate = formattingDelegate.getFormattedDateShort(
            useDeviceTimeZone = useDeviceTimeZone,
            moment = session.endsAt,
            timeZoneOffset = session.timeZoneOffset,
        )
        // Only show the end date if the session ends on another day than it starts.
        val formattedEndsAt = if (formattedStartsAtDate == formattedEndsAtDate) {
            formattingDelegate.getFormattedTimeShort(
                useDeviceTimeZone = useDeviceTimeZone,
                moment = session.endsAt,
                timeZoneOffset = session.timeZoneOffset,
            )
        } else {
            formattingDelegate.getFormattedDateTimeShort(
                useDeviceTimeZone = useDeviceTimeZone,
                moment = session.endsAt,
                timeZoneOffset = session.timeZoneOffset,
            )
        }
        val formattedSessionId = sessionPropertiesFormatting.getFormattedSessionId(session.sessionId)
        val formattedSpeakerNames = sessionPropertiesFormatting.getFormattedSpeakers(session)
        val formattedLanguages = sessionPropertiesFormatting.getLanguageText(session)
        val formattedAudioChannels = markdownConversion.extractLinks(session.audioChannels) { title, url ->
            val tag = title.removePrefix(ORIGINAL_PREFIX)
            ListeningChannel(
                title = if (tag.isEmpty()) "" else sessionPropertiesFormatting.getAudioChannelTitle(tag),
                url = url,
                isOriginal = title.startsWith(ORIGINAL_PREFIX),
            )
        }
        val linksHtml = sessionPropertiesFormatting.getFormattedLinks(session.links)
        val formattedLinks = markdownConversion.markdownLinksToHtmlLinks(linksHtml)
        val formattedRoomName = sessionPropertiesFormatting.getRoomName(
            roomName = session.roomName,
            defaultEngelsystemRoomName = defaultEngelsystemRoomName,
            customEngelsystemRoomName = customEngelsystemRoomName,
        )
        val formattedLocation = sessionPropertiesFormatting.getFormattedLocation(session.location)
        val sessionLink = when (session.links.containsWikiLink()) {
            true -> "" // Session link is one of the wiki links.
            false -> {
                val sessionUrl = sessionUrlComposition.getSessionUrl(session)
                sessionPropertiesFormatting.getFormattedUrl(sessionUrl)
            }
        }

        return SessionDetails(
            id = SessionDetailsProperty(
                value = formattedSessionId,
                contentDescription = contentDescriptionFormatting.getSessionIdContentDescription(session.sessionId),
            ),
            title = SessionDetailsProperty(
                value = session.title,
                contentDescription = contentDescriptionFormatting.getTitleContentDescription(session.title),
            ),
            subtitle = SessionDetailsProperty(
                value = session.subtitle,
                contentDescription = contentDescriptionFormatting.getSubtitleContentDescription(session.subtitle),
            ),
            speakerNames = SessionDetailsProperty(
                value = formattedSpeakerNames,
                contentDescription = contentDescriptionFormatting.getSpeakersContentDescription(session.speakers.count(), formattedSpeakerNames),
            ),
            speakerCount = session.speakers.count(),
            languages = SessionDetailsProperty(
                value = formattedLanguages,
                contentDescription = contentDescriptionFormatting.getLanguageContentDescription(session.language),
            ),
            abstract = getMarkupProperty(session.abstractt),
            description = getMarkupProperty(session.description),
            trackName = session.track, // Content description (headline + track name) is composed in composable.
            audioChannels = formattedAudioChannels,
            audioWindowMillis = session.startsAt.minusMinutes(10).toMilliseconds() until session.endsAt.toMilliseconds(),
            links = formattedLinks,
            startsAt = SessionDetailsProperty(
                value = formattedZonedDateTimeShort,
                contentDescription = contentDescriptionFormatting.getStartTimeContentDescription(formattedZonedDateTimeLong),
            ),
            endsAt = SessionDetailsProperty(
                value = formattedEndsAt,
                contentDescription = contentDescriptionFormatting.getEndTimeContentDescription(formattedEndsAt),
            ),
            roomName = SessionDetailsProperty(
                value = formattedRoomName,
                contentDescription = contentDescriptionFormatting.getRoomNameContentDescription(formattedRoomName),
            ),
            location = SessionDetailsProperty(
                value = formattedLocation,
                contentDescription = contentDescriptionFormatting.getLocationContentDescription(formattedLocation),
            ),
            isRecordingOptOut = session.recordingOptOut,
            sessionLink = sessionLink, // Content description (headline + URL) is merged in composable.
        )
    }

    fun getMarkupProperty(text: String) = when (markupLanguage) {
        MarkupLanguage.Html -> Html(text)
        MarkupLanguage.Markdown -> Markdown(text.sanitizeMarkdown())
    }

}
