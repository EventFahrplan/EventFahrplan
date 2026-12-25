package nerd.tuxmobil.fahrplan.congress.details

import androidx.annotation.DrawableRes
import info.metadude.android.eventfahrplan.commons.extensions.sanitizeMarkdown
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.FormattingDelegate
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolving
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsParameter.SessionDetails
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Html
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Markdown
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAudioChannelClick
import nerd.tuxmobil.fahrplan.congress.models.AudioChannel
import nerd.tuxmobil.fahrplan.congress.models.MarkupLanguage
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatting
import nerd.tuxmobil.fahrplan.congress.utils.MarkdownConversion
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import nerd.tuxmobil.fahrplan.congress.utils.SessionUrlComposition
import nerd.tuxmobil.fahrplan.congress.wiki.containsWikiLink
import java.net.URI

class SessionDetailsParameterFactory(
    private val repository: SessionDetailsRepository,
    private val resources: ResourceResolving,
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
        areAudioChannelsEnabled: Boolean,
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
        val interpretations = session.audioChannels.filter { it.isInterpretation }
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
            interpretation = getInterpretation(interpretations),
            audioChannelUiStates = session.audioChannels.mapNotNull { it.toAudioChannelUiState(areAudioChannelsEnabled) },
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

    /**
     * Returns the interpreted languages with the icon of the interpretation provider
     * or `null` if the session is not interpreted.
     */
    private fun getInterpretation(interpretations: List<AudioChannel>): SessionDetailsIconProperty<String>? {
        if (interpretations.isEmpty()) return null
        val text = getInterpretationText(interpretations)
        return SessionDetailsIconProperty(
            value = text,
            contentDescription = text,
            icon = getInterpretationIcon(interpretations),
        )
    }

    private fun getInterpretationText(interpretations: List<AudioChannel>): String {
        val languages = interpretations.flatMap { it.languages }
            .map(sessionPropertiesFormatting::getAudioChannelTitle)
            .distinct()
        return if (languages.isEmpty()) {
            resources.getString(R.string.session_details_translation_available)
        } else {
            resources.getString(R.string.session_details_interpreted_into, languages.joinToString(", "))
        }
    }

    /**
     * Returns the c3lingo icon if all interpretations link to c3lingo, otherwise a generic icon.
     */
    @DrawableRes
    private fun getInterpretationIcon(interpretations: List<AudioChannel>): Int {
        val urls = interpretations.mapNotNull { it.url }
        val isC3lingo = urls.isNotEmpty() && urls.all {
            URI(it).host.equals("audio.c3lingo.org", ignoreCase = true)
        }
        return if (isC3lingo) R.drawable.ic_c3lingo else R.drawable.ic_translate
    }

    private fun AudioChannel.toAudioChannelUiState(enabled: Boolean): AudioChannelUiState? {
        val link = url ?: return null
        val label = when {
            languages.isNotEmpty() -> languages.joinToString(", ", transform = sessionPropertiesFormatting::getAudioChannelTitle)
            !title.isNullOrBlank() -> title
            !isInterpretation -> resources.getString(R.string.session_details_audio)
            else -> resources.getString(R.string.session_details_interpretation)
        }
        val description = if (languages.isEmpty()) label else resources.getString(R.string.session_details_listen_in_language, label)
        return AudioChannelUiState(
            audioChannel = SessionDetailsProperty(
                value = label,
                contentDescription = description,
            ),
            enabled = enabled,
            viewEvent = OnAudioChannelClick(link),
        )
    }

    fun getMarkupProperty(text: String) = when (markupLanguage) {
        MarkupLanguage.Html -> Html(text)
        MarkupLanguage.Markdown -> Markdown(text.sanitizeMarkdown())
    }

}
