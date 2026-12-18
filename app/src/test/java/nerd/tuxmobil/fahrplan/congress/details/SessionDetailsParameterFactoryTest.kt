package nerd.tuxmobil.fahrplan.congress.details

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import info.metadude.android.eventfahrplan.commons.temporal.Moment.Companion.MILLISECONDS_OF_ONE_DAY
import nerd.tuxmobil.fahrplan.congress.commons.FormattingDelegate
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Html
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Markdown
import nerd.tuxmobil.fahrplan.congress.models.MarkupLanguage
import nerd.tuxmobil.fahrplan.congress.models.Location
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatting
import nerd.tuxmobil.fahrplan.congress.utils.MarkdownConverter
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import nerd.tuxmobil.fahrplan.congress.utils.SessionUrlComposition
import org.junit.jupiter.api.Test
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
                links = "[VOC projects](https://www.voc.com/projects/),[POC](https://poc.com/QXut1XBymAk)",
                audioChannels = listOf(
                    AudioChannel(AudioChannel.Type.AUDIO_STREAM, "https://audio.c3lingo.org/#Saal_1_0_Floor", listOf("en")),
                    AudioChannel(AudioChannel.Type.INTERPRETATION, "https://audio.c3lingo.org/#Saal_1_2_More", listOf("pl", "en")),
                ),
                dateUTC = 100,
                duration = Duration.ofMinutes(45),
                roomName = "Main hall",
                recordingOptOut = true,
                url = """<a href="$SAMPLE_SESSION_URL">$SAMPLE_SESSION_URL</a>""",
            )
        )
        assertThat(parameters.id).isEqualTo(SessionDetailsProperty("ID: 2342", ""))
        assertThat(parameters.title).isEqualTo(SessionDetailsProperty("Session title", ""))
        assertThat(parameters.subtitle).isEqualTo(SessionDetailsProperty("Session subtitle", ""))
        assertThat(parameters.speakerNames).isEqualTo(SessionDetailsProperty("Jane Doe, John Doe", ""))
        assertThat(parameters.languages).isEqualTo(SessionDetailsProperty("de, en", ""))
        assertThat(parameters.abstract).isEqualTo(Markdown("Session abstract"))
        assertThat(parameters.description).isEqualTo(Markdown("Session description"))
        assertThat(parameters.trackName).isEqualTo("Session track")
        assertThat(parameters.audioChannels).containsExactly(
            ListeningChannel(listOf("English"), "https://audio.c3lingo.org/#Saal_1_0_Floor", AudioChannel.Type.AUDIO_STREAM),
            ListeningChannel(listOf("Polish", "English"), "https://audio.c3lingo.org/#Saal_1_2_More"),
        ).inOrder()
        assertThat(parameters.audioWindowMillis).isEqualTo(100L - 10 * 60_000 until 100L + 45 * 60_000)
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

    @Test
    fun `createSessionDetailsParameters returns formatted location`() {
        val parameters = createFactory().createSessionDetailsParameters(
            Session(
                sessionId = "S1",
                dateUTC = 100,
                location = Location(name = "Bits & Bäume habitat", address = "Congressplatz 1"),
            )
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
            )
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
            )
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
            )
        )
        assertThat(parameters.abstract).isEqualTo(Html("Für Entwickler*innen"))
        assertThat(parameters.description).isEqualTo(Html("•\tFür Nutzer*innen"))
    }

    private fun createFactory(
        markupLanguage: MarkupLanguage = MarkupLanguage.Markdown,
    ) = SessionDetailsParameterFactory(
        repository = mock(),
        markupLanguage = markupLanguage,
        sessionPropertiesFormatting = FakeSessionPropertiesFormatting(),
        contentDescriptionFormatting = EmptyContentDescriptionFormatter(),
        formattingDelegate = FakeFormattingDelegate(),
        markdownConversion = MarkdownConverter,
        sessionUrlComposition = FakeSessionUrlComposition(),
        defaultEngelsystemRoomName = "Engelshifts",
        customEngelsystemRoomName = "Trollshifts",
    )

    /**
     * Treats the epoch day of the given moment as day 1 of November 2021.
     */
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

    private class FakeSessionUrlComposition : SessionUrlComposition {
        override fun getSessionUrl(session: Session) = ""
    }

    private class FakeSessionPropertiesFormatting : SessionPropertiesFormatting {
        override fun getFormattedSessionId(sessionId: String) = "ID: 2342"
        override fun getFormattedLinks(links: String) = links
        override fun getAudioChannelTitle(languageTag: String) = if (languageTag == "en") "English" else "Polish"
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
