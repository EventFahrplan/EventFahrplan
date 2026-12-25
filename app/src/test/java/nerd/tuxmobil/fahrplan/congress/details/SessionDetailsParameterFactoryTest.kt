package nerd.tuxmobil.fahrplan.congress.details

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import info.metadude.android.eventfahrplan.commons.temporal.Moment.Companion.MILLISECONDS_OF_ONE_DAY
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.FormattingDelegate
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolving
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Html
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Markdown
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAudioChannelClick
import nerd.tuxmobil.fahrplan.congress.models.AudioChannel
import nerd.tuxmobil.fahrplan.congress.models.MarkupLanguage
import nerd.tuxmobil.fahrplan.congress.models.Location
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatting
import nerd.tuxmobil.fahrplan.congress.utils.MarkdownConversion
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import nerd.tuxmobil.fahrplan.congress.utils.SessionUrlComposition
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.mock
import org.threeten.bp.ZoneOffset

class SessionDetailsParameterFactoryTest {

    private companion object {
        const val SAMPLE_SESSION_URL = "https://conference.net/program/famous-talk.html"
    }

    @Test
    fun `createSessionDetailsParameters returns session details parameters`() {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                title = "Session title",
                subtitle = "Session subtitle",
                speakers = listOf("Jane Doe", "John Doe"),
                language = "de, en",
                abstractt = "Session abstract",
                description = "Session description",
                track = "Session track",
                audioChannels = listOf(
                    AudioChannel(false, listOf("en"), "https://example.org/#floor"),
                    AudioChannel(true, listOf("pl", "en"), "https://audio.c3lingo.org/#more"),
                    AudioChannel(true, listOf("gsg"), null),
                ),
                links = "[VOC projects](https://www.voc.com/projects/),[POC](https://poc.com/QXut1XBymAk)",
                dateUTC = 100,
                duration = Duration.ofMinutes(45),
                roomName = "Main hall",
                recordingOptOut = true,
                url = """<a href="$SAMPLE_SESSION_URL">$SAMPLE_SESSION_URL</a>""",
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.id).isEqualTo(SessionDetailsProperty("ID: 2342", ""))
        assertThat(parameters.title).isEqualTo(SessionDetailsProperty("Session title", ""))
        assertThat(parameters.subtitle).isEqualTo(SessionDetailsProperty("Session subtitle", ""))
        assertThat(parameters.speakerNames).isEqualTo(SessionDetailsProperty("Jane Doe, John Doe", ""))
        assertThat(parameters.languages).isEqualTo(SessionDetailsProperty("de, en", ""))
        assertThat(parameters.abstract).isEqualTo(Markdown("Session abstract"))
        assertThat(parameters.description).isEqualTo(Markdown("Session description"))
        assertThat(parameters.trackName).isEqualTo("Session track")
        assertThat(parameters.interpretation).isEqualTo(
            SessionDetailsIconProperty(
                value = "Interpreted into Polish, English, German Sign Language",
                contentDescription = "Interpreted into Polish, English, German Sign Language",
                icon = R.drawable.ic_c3lingo,
            )
        )
        assertThat(parameters.audioChannelUiStates).containsExactly(
            AudioChannelUiState(
                audioChannel = SessionDetailsProperty("English", "Listen in English"),
                enabled = false,
                viewEvent = OnAudioChannelClick("https://example.org/#floor"),
            ),
            AudioChannelUiState(
                audioChannel = SessionDetailsProperty("Polish, English", "Listen in Polish, English"),
                enabled = false,
                viewEvent = OnAudioChannelClick("https://audio.c3lingo.org/#more"),
            ),
        ).inOrder()
        assertThat(parameters.links).isEqualTo(
            """<a href="https://www.voc.com/projects/">VOC projects</a>,<a href="https://poc.com/QXut1XBymAk">POC</a>"""
        )
        assertThat(parameters.startsAt).isEqualTo(SessionDetailsProperty("01.11.2021 13:00", ""))
        assertThat(parameters.endsAt).isEqualTo(SessionDetailsProperty("13:45", ""))
        assertThat(parameters.roomName).isEqualTo(SessionDetailsProperty("Main hall", ""))
        assertThat(parameters.location).isEqualTo(SessionDetailsProperty("", ""))
        assertThat(parameters.isRecordingOptOut).isTrue()
        assertThat(parameters.sessionLink).isEqualTo(SAMPLE_SESSION_URL)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `createSessionDetailsParameters applies areAudioChannelsEnabled to all audio channels`(enabled: Boolean) {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                audioChannels = listOf(
                    AudioChannel(false, listOf("en"), "https://example.org/#floor"),
                    AudioChannel(true, listOf("pl"), "https://example.org/#pl"),
                ),
            ),
            areAudioChannelsEnabled = enabled,
        )
        assertThat(parameters.audioChannelUiStates.map { it.enabled }).containsExactly(enabled, enabled)
    }

    @Test
    fun `createSessionDetailsParameters returns translate icon if not all interpretations link to c3lingo`() {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                audioChannels = listOf(
                    AudioChannel(true, listOf("pl"), "https://audio.c3lingo.org/#pl"),
                    AudioChannel(true, listOf("en"), "https://example.org/#en"),
                ),
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.interpretation?.icon).isEqualTo(R.drawable.ic_translate)
    }

    @Test
    fun `createSessionDetailsParameters returns formatted location`() {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                location = Location(name = "Bits & Bäume habitat", address = "Congressplatz 1"),
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.location).isEqualTo(SessionDetailsProperty("Bits & Bäume habitat, Congressplatz 1", ""))
    }

    @Test
    fun `createSessionDetailsParameters returns end date and time if session ends on another day`() {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                duration = Duration.ofDays(1),
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.startsAt).isEqualTo(SessionDetailsProperty("01.11.2021 13:00", ""))
        assertThat(parameters.endsAt).isEqualTo(SessionDetailsProperty("02.11.2021 13:00", ""))
    }

    @Test
    fun `createSessionDetailsParameters escapes intra-word asterisks in abstract and description for Markdown`() {
        val parameters = createFactory(MarkupLanguage.Markdown).createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                abstractt = "Für Entwickler*innen",
                description = "•\tFür Nutzer*innen",
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.abstract).isEqualTo(Markdown("Für Entwickler\\*innen"))
        assertThat(parameters.description).isEqualTo(Markdown("* Für Nutzer\\*innen"))
    }

    @Test
    fun `createSessionDetailsParameters keeps abstract and description untouched for HTML`() {
        val parameters = createFactory(MarkupLanguage.Html).createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                abstractt = "Für Entwickler*innen",
                description = "•\tFür Nutzer*innen",
            ),
            areAudioChannelsEnabled = false,
        )
        assertThat(parameters.abstract).isEqualTo(Html("Für Entwickler*innen"))
        assertThat(parameters.description).isEqualTo(Html("•\tFür Nutzer*innen"))
    }

    private fun createFactory(
        markupLanguage: MarkupLanguage = MarkupLanguage.Markdown,
    ) = SessionDetailsParameterFactory(
        repository = mock(),
        resources = FakeResources,
        markupLanguage = markupLanguage,
        sessionPropertiesFormatting = FakeSessionPropertiesFormatting(),
        contentDescriptionFormatting = EmptyContentDescriptionFormatter(),
        formattingDelegate = FakeFormattingDelegate(),
        markdownConversion = FakeMarkdownConversion(),
        sessionUrlComposition = FakeSessionUrlComposition(),
        defaultEngelsystemRoomName = "Engelshifts",
        customEngelsystemRoomName = "Trollshifts",
    )

    /**
     * Treats the epoch day of the given moment as day 1 of November 2021.
     */
    private object FakeResources : ResourceResolving {
        override fun getString(id: Int, vararg formatArgs: Any) = when (id) {
            R.string.session_details_interpreted_into -> "Interpreted into ${formatArgs.single()}"
            R.string.session_details_listen_in_language -> "Listen in ${formatArgs.single()}"
            else -> error("Unknown string id: $id")
        }

        override fun getQuantityString(id: Int, quantity: Int, vararg formatArgs: Any): Nothing = error("Unexpected quantity")
    }

    private class FakeFormattingDelegate : FormattingDelegate {

        private fun Moment.dayOfMonth() = 1 + toMilliseconds() / MILLISECONDS_OF_ONE_DAY

        override fun getFormattedTimeShort(
            useDeviceTimeZone: Boolean,
            moment: Moment,
            timeZoneOffset: ZoneOffset?,
        ) = "13:45"

        override fun getFormattedDateShort(
            useDeviceTimeZone: Boolean,
            moment: Moment,
            timeZoneOffset: ZoneOffset?,
        ) = "%02d.11.2021".format(moment.dayOfMonth())

        override fun getFormattedDateLong(
            useDeviceTimeZone: Boolean,
            moment: Moment,
            timeZoneOffset: ZoneOffset?,
        ) = throw NotImplementedError("Not needed for this test.")

        override fun getFormattedDateTimeShort(
            useDeviceTimeZone: Boolean,
            moment: Moment,
            timeZoneOffset: ZoneOffset?,
        ) = "%02d.11.2021 13:00".format(moment.dayOfMonth())

        override fun getFormattedDateTimeLong(
            useDeviceTimeZone: Boolean,
            moment: Moment,
            timeZoneOffset: ZoneOffset?,
        ) = ""
    }

    private class FakeMarkdownConversion : MarkdownConversion {
        override fun markdownLinksToHtmlLinks(markdown: String) =
            """<a href="https://www.voc.com/projects/">VOC projects</a>,<a href="https://poc.com/QXut1XBymAk">POC</a>"""

        override fun markdownLinksToPlainTextLinks(markdown: String) = ""
    }

    private class FakeSessionUrlComposition : SessionUrlComposition {
        override fun getSessionUrl(session: Session) = ""
    }

    private class FakeSessionPropertiesFormatting : SessionPropertiesFormatting {
        override fun getFormattedSessionId(sessionId: String) = "ID: 2342"
        override fun getFormattedLinks(links: String) = ""
        override fun getAudioChannelTitle(languageTag: String) = when (languageTag) {
            "en" -> "English"
            "pl" -> "Polish"
            "gsg" -> "German Sign Language"
            else -> error("Unexpected language: $languageTag")
        }
        override fun getFormattedUrl(url: String) = SAMPLE_SESSION_URL
        override fun getFormattedSpeakers(session: Session) = "Jane Doe, John Doe"
        override fun getLanguageText(session: Session) = "de, en"
        override fun getRoomName(
            roomName: String,
            defaultEngelsystemRoomName: String,
            customEngelsystemRoomName: String,
        ) = "Main hall"
        override fun getFormattedLocation(location: Location?) =
            if (location == null) "" else "Bits & Bäume habitat, Congressplatz 1"
    }

    private class EmptyContentDescriptionFormatter : ContentDescriptionFormatting {
        override fun getSessionIdContentDescription(sessionId: String) = ""
        override fun getDurationContentDescription(duration: Duration) = ""
        override fun getTitleContentDescription(title: String) = ""
        override fun getSubtitleContentDescription(subtitle: String) = ""
        override fun getRoomNameContentDescription(roomName: String) = ""
        override fun getLocationContentDescription(locationText: String) = ""
        override fun getRoomOrLocationNameContentDescription(session: Session) = ""
        override fun getSpeakersContentDescription(
            speakersCount: Int,
            formattedSpeakerNames: String,
        ) = ""

        override fun getTrackNameContentDescription(trackName: String) = ""
        override fun getLanguageContentDescription(languageCode: String) = ""
        override fun getStartTimeContentDescription(startTimeText: String) = ""
        override fun getEndTimeContentDescription(endTimeText: String) = ""
        override fun getStateContentDescription(session: Session, useDeviceTimeZone: Boolean) = ""
        override fun getDaySeparatorContentDescription(dayIndex: Int, formattedDate: String) = ""
    }

}
