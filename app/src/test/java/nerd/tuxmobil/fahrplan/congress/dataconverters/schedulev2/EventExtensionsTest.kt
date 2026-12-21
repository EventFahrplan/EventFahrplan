package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.android.eventfahrplan.network.models.Session
import info.metadude.kotlin.library.schedule.v2.models.Day
import info.metadude.kotlin.library.schedule.v2.models.EventFlag
import info.metadude.kotlin.library.schedule.v2.models.EventFlag.DO_NOT_RECORD
import info.metadude.kotlin.library.schedule.v2.models.EventFlag.RECORDED
import info.metadude.kotlin.library.schedule.v2.models.EventState
import info.metadude.kotlin.library.schedule.v2.models.Image
import info.metadude.kotlin.library.schedule.v2.models.LocalizableString
import info.metadude.kotlin.library.schedule.v2.models.Location
import info.metadude.kotlin.library.schedule.v2.models.MetaEvent
import info.metadude.kotlin.library.schedule.v2.models.MetaEventType
import info.metadude.kotlin.library.schedule.v2.models.Participant
import info.metadude.kotlin.library.schedule.v2.models.ParticipantRole
import info.metadude.kotlin.library.schedule.v2.models.RecordingMode
import info.metadude.kotlin.library.schedule.v2.models.Reference
import info.metadude.kotlin.library.schedule.v2.models.ReferenceService
import info.metadude.kotlin.library.schedule.v2.models.ReferenceType
import info.metadude.kotlin.library.schedule.v2.models.Room
import info.metadude.kotlin.library.schedule.v2.models.RoomFeatures
import info.metadude.kotlin.library.schedule.v2.models.RoomReference
import info.metadude.kotlin.library.schedule.v2.models.ScheduledEvent
import info.metadude.kotlin.library.schedule.v2.models.ScheduledEventType
import info.metadude.kotlin.library.schedule.v2.models.TrackReference
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.threeten.bp.OffsetDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.uuid.Uuid
import info.metadude.android.eventfahrplan.network.models.Location as LocationNetworkModel

class EventExtensionsTest {

    private companion object {
        @JvmStatic
        fun audioStreamLanguageScenarios() = listOf(ReferenceType.AUDIO_STREAM, ReferenceType.LIVESTREAM).flatMap { type ->
            listOf(
                of(type, listOf("de", "en"), null, emptyList<String>()),
                of(type, listOf("de", "en"), listOf("en"), listOf("en")),
                of(type, listOf("de"), null, listOf("de")),
                of(type, listOf("de"), listOf("en", "pl"), listOf("en", "pl")),
            )
        }
    }

    private val startsAt = OffsetDateTime.parse("2025-12-27T10:00:00+01:00")

    private val day = Day(
        index = 1,
        date = startsAt.toLocalDate(),
        start = startsAt.minusHours(1),
        end = startsAt.plusHours(12),
    )

    private val room = Room(
        guid = Uuid.parse("00000000-0000-0000-0000-000000000001"),
        name = "Hall A",
    )

    private val breakEvent = MetaEvent(
        end = startsAt.plusMinutes(15),
        guid = Uuid.parse("00000000-0000-0000-0000-000000000003"),
        room = RoomReference(room.guid),
        start = startsAt,
        subtitle = "Tea and Coffee",
        title = "Break",
        type = MetaEventType.BREAK,
    )

    private val talkEvent = ScheduledEvent(
        abstractText = LocalizableString.Text("Lorem ipsum dolor"),
        attachments = listOf(
            Reference(
                url = "https://example.com/attachment.pdf",
                title = "Attachment",
                service = ReferenceService.UNKNOWN,
                type = ReferenceType.SLIDES,
            )
        ),
        code = "c0815",
        description = LocalizableString.Text("Lorem ipsum dolor sit amet"),
        end = startsAt.plusHours(1),
        guid = Uuid.parse("00000000-0000-0000-0000-000000000004"),
        image = Image(url = "https://example.com/image.png"),
        languages = listOf("en"),
        links = listOf(
            Reference(
                url = "https://gitlab.com",
                title = "GitLab",
                service = ReferenceService.GITLAB,
                type = ReferenceType.ORIGIN,
            ),
            Reference(
                url = "https://pretalx.org/event/feedback",
                title = "Feedback",
                service = ReferenceService.UNKNOWN,
                type = ReferenceType.FEEDBACK,
            )
        ),
        location = Location(name = "Conference Center"),
        participants = listOf(
            Participant(
                guid = Uuid.parse("00000000-0000-0000-0000-000000000005"),
                name = "John Doe",
                role = ParticipantRole.SPEAKER,
            ),
        ),
        room = RoomReference(room.guid, name = "Outdated room name"),
        slug = "talk",
        start = startsAt,
        state = EventState.CONFIRMED,
        subtitle = "Lorem ipsum",
        title = "Talk",
        track = TrackReference("talk-c0815"),
        type = ScheduledEventType.TALK,
        url = "https://example.com/talk",
    )

    @Test
    fun `toSessionNetworkModel returns Session created from MetaEvent`() {
        val actual = breakEvent.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        )
        val expected = Session(
            sessionId = "00000000-0000-0000-0000-000000000003",
            sessionGuid = "00000000-0000-0000-0000-000000000003",
        )
        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun `toSessionNetworkModel returns Session created from ScheduledEvent`() {
        val actual = talkEvent.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        )
        val startsAt = OffsetDateTime.parse("2025-12-27T10:00:00+01:00")
        val expected = Session(
            sessionId = "00000000-0000-0000-0000-000000000004",
            sessionGuid = "00000000-0000-0000-0000-000000000004",
            abstractt = "Lorem ipsum dolor",
            dayIndex = 1,
            dateText = "2025-12-27",
            dateUTC = startsAt.toInstant().toEpochMilli(),
            description = "Lorem ipsum dolor sit amet",
            duration = Duration.ofHours(1),
            feedbackUrl = "https://pretalx.org/event/feedback",
            hasAlarm = false,
            isFavorite = false,
            language = "en",
            links = "[Attachment](https://example.com/attachment.pdf),[GitLab](https://gitlab.com)",
            location = LocationNetworkModel(name = "Conference Center"),
            recordingLicense = "",
            recordingOptOut = !Session.RECORDING_OPT_OUT_OFF,
            roomName = "Hall A",
            roomGuid = "00000000-0000-0000-0000-000000000001",
            roomIndex = 0,
            speakers = "John Doe",
            startTime = Duration.ofHours(10),
            slug = "talk",
            subtitle = "Lorem ipsum",
            timeZoneOffset = startsAt.offset.totalSeconds,
            title = "Talk",
            type = "TALK",
            url = "https://example.com/talk",
        )
        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun `toSessionNetworkModel returns Session without room values if room is null`() {
        val actual = talkEvent.toSessionNetworkModel(
            day = day,
            room = null,
            roomIndex = 0,
            trackName = "",
        )
        assertThat(actual.roomGuid).isEmpty()
        assertThat(actual.roomName).isEmpty()
        assertThat(actual.roomIndex).isEqualTo(0)
        assertThat(actual.recordingOptOut).isTrue()
        assertThat(actual.location).isEqualTo(LocationNetworkModel(name = "Conference Center"))
    }

    @Test
    fun `toSessionNetworkModel returns Session with all location values`() {
        val location = Location(
            name = " Congress Center Hamburg ",
            address = "Congressplatz 1, 20355 Hamburg",
            geolocation = Json.parseToJsonElement("""{"type":"Point","coordinates":[9.9856,53.5575]}""").jsonObject,
            sameAs = listOf(
                "https://www.openstreetmap.org/relation/2554571#v6",
                " https://www.wikidata.org/wiki/Q896114 ",
                "",
                "https://example.com/invalid uri",
            ),
            url = "https://example.com/cch",
        )
        val actual = talkEvent.copy(location = location).toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).location
        val expected = LocationNetworkModel(
            name = "Congress Center Hamburg",
            address = "Congressplatz 1, 20355 Hamburg",
            geolocation = """{"type":"Point","coordinates":[9.9856,53.5575]}""",
            sameAs = listOf(
                "https://www.openstreetmap.org/relation/2554571#v6",
                "https://www.wikidata.org/wiki/Q896114",
            ),
            url = "https://example.com/cch",
        )
        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun `toSessionNetworkModel returns Session without location if location is absent or has a blank name`() {
        listOf(null, Location(name = " ")).forEach { location ->
            val actual = talkEvent.copy(location = location).toSessionNetworkModel(
                day = day,
                room = room,
                roomIndex = 0,
                trackName = "",
            ).location
            assertThat(actual).isNull()
        }
    }

    @Test
    fun `toSessionNetworkModel returns Session with location with blank optional values as null`() {
        val location = Location(name = "Conference Center", address = " ", url = "")
        val actual = talkEvent.copy(location = location).toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).location
        assertThat(actual).isEqualTo(LocationNetworkModel(name = "Conference Center"))
    }

    @Test
    fun `toSessionNetworkModel sets recordingOptOut unless recording is by default and no DO_NOT_RECORD flag is set`() {
        val expected = mapOf(
            RecordingMode.RECORD_BY_DEFAULT to false,
            RecordingMode.NOT_RECORDED_BY_DEFAULT to true,
            RecordingMode.UNKNOWN to true,
            RecordingMode.RECORDING_FORBIDDEN to true,
            RecordingMode.RECORDING_NOT_POSSIBLE to true,
        )
        val actual = RecordingMode.entries.associateWith { mode ->
            talkEvent.toSessionNetworkModel(
                day = day,
                room = room.copy(features = RoomFeatures(recording = mode)),
                roomIndex = 0,
                trackName = "",
            ).recordingOptOut
        }
        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun `toSessionNetworkModel sets recordingOptOut if DO_NOT_RECORD flag is set`() {
        val actual = talkEvent.copy(flags = setOf(DO_NOT_RECORD)).toSessionNetworkModel(
            day = day,
            room = room.copy(features = RoomFeatures(recording = RecordingMode.RECORD_BY_DEFAULT)),
            roomIndex = 0,
            trackName = "",
        )
        assertThat(actual.recordingOptOut).isTrue()
    }

    @Test
    fun `toSessionNetworkModel does not set recordingOptOut if RECORDED flag is set`() {
        val actual = talkEvent.copy(flags = setOf(RECORDED)).toSessionNetworkModel(
            day = day,
            room = room.copy(features = RoomFeatures(recording = RecordingMode.NOT_RECORDED_BY_DEFAULT)),
            roomIndex = 0,
            trackName = "",
        )
        assertThat(actual.recordingOptOut).isFalse()
    }

    @ParameterizedTest(name = "{arguments}")
    @CsvSource(
        useHeadersInDisplayName = true,
        delimiter = '|',
        nullValues = ["null"],
        textBlock = """
            flag          | recordingMode           | optOut
            null          | RECORD_BY_DEFAULT       | false
            UNKNOWN       | RECORD_BY_DEFAULT       | false
            RECORDED      | RECORD_BY_DEFAULT       | false
            DO_NOT_RECORD | RECORD_BY_DEFAULT       | true
            null          | NOT_RECORDED_BY_DEFAULT | true
            UNKNOWN       | NOT_RECORDED_BY_DEFAULT | true
            RECORDED      | NOT_RECORDED_BY_DEFAULT | false
            DO_NOT_RECORD | NOT_RECORDED_BY_DEFAULT | true
            null          | RECORDING_FORBIDDEN     | true
            RECORDED      | RECORDING_FORBIDDEN     | true
            DO_NOT_RECORD | RECORDING_FORBIDDEN     | true
            null          | RECORDING_NOT_POSSIBLE  | true
            RECORDED      | RECORDING_NOT_POSSIBLE  | false
            null          | UNKNOWN                 | true
            RECORDED      | UNKNOWN                 | false
            null          | null                    | true
            RECORDED      | null                    | false
            DO_NOT_RECORD | null                    | true""",
    )
    fun `isRecordingOptOut derives the effective recording from flags and recording mode`(
        flag: EventFlag?,
        recordingMode: RecordingMode?,
        optOut: Boolean,
    ) {
        val actual = isRecordingOptOut(eventFlags = setOfNotNull(flag), recordingMode = recordingMode)
        assertThat(actual).isEqualTo(optOut)
    }

    @Test
    fun `toSessionNetworkModel joins different description translations`() {
        val event = talkEvent.copy(
            description = LocalizableString.Translations(
                mapOf(
                    "en" to "Hello world",
                    "de" to "Hallo Welt",
                )
            )
        )
        val actual = event.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).description
        assertThat(actual).isEqualTo("Hello world\n\nHallo Welt")
    }

    @Test
    fun `toSessionNetworkModel shows identical description translations once`() {
        val event = talkEvent.copy(
            description = LocalizableString.Translations(
                mapOf(
                    "en" to "Hallo Welt\n",
                    "de" to "Hallo Welt",
                )
            )
        )
        val actual = event.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).description
        assertThat(actual).isEqualTo("Hallo Welt")
    }

    @Test
    fun `toSessionNetworkModel shows translations differing only in line endings once`() {
        val event = talkEvent.copy(
            description = LocalizableString.Translations(
                mapOf(
                    "en" to "Line 1\r\nLine 2",
                    "de" to "Line 1\nLine 2",
                )
            )
        )
        val actual = event.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).description
        assertThat(actual).isEqualTo("Line 1\nLine 2")
    }

    @Test
    fun `toSessionNetworkModel skips blank description translations`() {
        val event = talkEvent.copy(
            description = LocalizableString.Translations(
                mapOf(
                    "en" to "Hello world ",
                    "fr" to " ",
                    "es" to "",
                    "de" to "Hallo Welt",
                )
            )
        )
        val actual = event.toSessionNetworkModel(
            day = day,
            room = room,
            roomIndex = 0,
            trackName = "",
        ).description
        assertThat(actual).isEqualTo("Hello world\n\nHallo Welt")
    }

    @Test
    fun `audio links use explicit languages and keep unlinked interpretations separate`() {
        val event = talkEvent.copy(
            attachments = emptyList(),
            languages = listOf("en"),
            interpretations = listOf("gsg", "pt-BR", "de", "es"),
            links = listOf(
                Reference(type = ReferenceType.INTERPRETATION, url = "https://example.org/#(2)", languages = listOf("pt-BR", "es")),
                Reference(type = ReferenceType.LIVESTREAM, url = "https://audio.c3lingo.org/#Saal_1", languages = listOf("en")),
                Reference(type = ReferenceType.AUDIO_STREAM, url = "https://example.org/floor.mp3", mimeType = "audio/mpeg"),
                Reference(type = ReferenceType.INTERPRETATION, url = "file:///local", languages = listOf("gsg")),
                Reference(type = ReferenceType.INTERPRETATION, url = "#relative", languages = listOf("de")),
                Reference(type = ReferenceType.WEB, url = "https://example.org/notes", title = "Notes"),
            ),
        )
        val session = event.toSessionNetworkModel(day, room, 0, "")
        assertThat(session.language).isEqualTo("en")
        assertThat(session.links).isEqualTo("[Notes](https://example.org/notes)")
        assertThat(session.audioChannels).containsExactly(
            AudioChannel(AudioChannel.Type.AUDIO_STREAM, "https://audio.c3lingo.org/#Saal_1", listOf("en")),
            AudioChannel(AudioChannel.Type.AUDIO_STREAM, "https://example.org/floor.mp3", listOf("en"), mimeType = "audio/mpeg"),
            AudioChannel(AudioChannel.Type.INTERPRETATION, "https://example.org/#(2)", listOf("pt-BR", "es")),
            AudioChannel(AudioChannel.Type.INTERPRETATION, null, listOf("gsg")),
            AudioChannel(AudioChannel.Type.INTERPRETATION, null, listOf("de")),
        ).inOrder()
    }

    @ParameterizedTest(name = "{index}: {0}, spoken = {1}, link = {2} -> {3}")
    @MethodSource("audioStreamLanguageScenarios")
    fun `audio stream language is derived from the link or a single spoken language`(
        type: ReferenceType,
        spokenLanguages: List<String>,
        linkLanguages: List<String>?,
        expected: List<String>,
    ) {
        val link = Reference(
            type = type,
            url = "https://example.org/stream",
            mimeType = if (type == ReferenceType.AUDIO_STREAM) "audio/mpeg" else null,
            languages = linkLanguages,
        )
        val actual = requireNotNull(link.toAudioChannel(spokenLanguages))
        assertThat(actual.languages).containsExactlyElementsIn(expected).inOrder()
    }

    @Test
    fun `an interpretation link without a language never matches by title or position`() {
        val event = talkEvent.copy(
            interpretations = listOf("de"),
            links = listOf(Reference(type = ReferenceType.INTERPRETATION, url = "https://example.org/live", title = "Audio (de)")),
        )
        assertThat(event.getAudioChannels()).containsExactly(
            AudioChannel(AudioChannel.Type.INTERPRETATION, "https://example.org/live", title = "Audio (de)"),
            AudioChannel(AudioChannel.Type.INTERPRETATION, null, listOf("de")),
        ).inOrder()
    }

}
