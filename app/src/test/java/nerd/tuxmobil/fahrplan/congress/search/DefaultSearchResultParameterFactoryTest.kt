package nerd.tuxmobil.fahrplan.congress.search

import com.google.common.truth.Truth.assertThat
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.DaySeparatorFactory
import nerd.tuxmobil.fahrplan.congress.commons.DaySeparatorProperty
import nerd.tuxmobil.fahrplan.congress.commons.FormattingDelegate
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolving
import nerd.tuxmobil.fahrplan.congress.models.Location
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.search.TenseType.FUTURE
import nerd.tuxmobil.fahrplan.congress.search.TenseType.PAST
import nerd.tuxmobil.fahrplan.congress.utils.ContentDescriptionFormatter
import nerd.tuxmobil.fahrplan.congress.utils.SessionPropertiesFormatting
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

private const val SOME_TIME = "5:15 PM"
private const val SOME_DAY_SEPARATOR_TEXT = "Day 1 - 8/13/2015"

class DefaultSearchResultParameterFactoryTest {

    @Test
    fun `createSearchResults returns empty list when sessions is empty`() {
        val factory = createFactory()
        val sessions = emptyList<Session>()
        val results = factory.createSearchResults(sessions, useDeviceTimeZone = false)
        assertThat(results).isEmpty()
    }

    @Test
    fun `createSearchResults returns separators and sessions when sessions is not empty`() {
        val factory = createFactory()
        val sessions = listOf(
            Session(
                sessionId = "123",
                title = "Session 123",
                speakers = listOf("Jane Doe", "John Doe"),
                dateText = "2015-08-13",
                dayIndex = 1,
                dateUTC = 1683981000000,
                language = "en",
                roomName = "Hall 1",
                recordingOptOut = true,
            ),
            Session(
                sessionId = "456",
                title = "Session 456",
                speakers = listOf("Jane Doe", "John Doe"),
                dateText = "2015-08-14",
                dayIndex = 2,
                dateUTC = 1684067400000,
                language = "de",
                roomName = "Hall 1",
                recordingOptOut = false,
            )
        )
        val results = factory.createSearchResults(sessions, useDeviceTimeZone = false)
        assertThat(results).isEqualTo(
            listOf(
                SearchResultParameter.Separator(
                    DaySeparatorProperty(
                        value = SOME_DAY_SEPARATOR_TEXT,
                        contentDescription = "",
                    )
                ),
                SearchResultParameter.SearchResult(
                    id = "123",
                    title = SearchResultProperty(value = "Session 123", contentDescription = "Title: Session 123"),
                    speakerNames = SearchResultProperty(value = "Jane Doe; John Doe", contentDescription = "Speakers: Jane Doe; John Doe"),
                    languages = SearchResultProperty(value = "EN", contentDescription = "Language: English"),
                    roomName = SearchResultProperty(value = "Hall 1", contentDescription = "Room: Hall 1"),
                    startsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "Start time: $SOME_TIME"),
                    endsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "End time: $SOME_TIME"),
                    recordingOptOut = SearchResultProperty(value = true, contentDescription = "No video", tenseType = FUTURE),
                ),
                SearchResultParameter.Separator(
                    DaySeparatorProperty(
                        value = SOME_DAY_SEPARATOR_TEXT,
                        contentDescription = "",
                    )
                ),
                SearchResultParameter.SearchResult(
                    id = "456",
                    title = SearchResultProperty(value = "Session 456", contentDescription = "Title: Session 456"),
                    speakerNames = SearchResultProperty(value = "Jane Doe; John Doe", contentDescription = "Speakers: Jane Doe; John Doe"),
                    languages = SearchResultProperty(value = "DE", contentDescription = "Language: German"),
                    roomName = SearchResultProperty(value = "Hall 1", contentDescription = "Room: Hall 1"),
                    startsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "Start time: $SOME_TIME"),
                    endsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "End time: $SOME_TIME"),
                    recordingOptOut = SearchResultProperty(value = false, contentDescription = "No video", tenseType = FUTURE),
                ),
            )
        )
    }

    @Test
    fun `createSearchResults returns location name as room name for session without room`() {
        val factory = createFactory()
        val session = Session(
            sessionId = "789",
            title = "Meetup",
            dateUTC = 1683981000000,
            dayIndex = 1,
            language = "en",
            roomName = "",
            location = Location(name = "xHain Assembly"),
        )
        val result = factory.createSearchResults(listOf(session), useDeviceTimeZone = false)
            .filterIsInstance<SearchResultParameter.SearchResult>()
            .single()
        assertThat(result.roomName).isEqualTo(
            SearchResultProperty(value = "xHain Assembly", contentDescription = "Location: xHain Assembly")
        )
    }

    @Test
    fun `createSearchResults returns room name for session with room and location`() {
        val factory = createFactory()
        val session = Session(
            sessionId = "789",
            title = "Meetup",
            dateUTC = 1683981000000,
            dayIndex = 1,
            language = "en",
            roomName = "Hall 1",
            location = Location(name = "xHain Assembly"),
        )
        val result = factory.createSearchResults(listOf(session), useDeviceTimeZone = false)
            .filterIsInstance<SearchResultParameter.SearchResult>()
            .single()
        assertThat(result.roomName).isEqualTo(
            SearchResultProperty(value = "Hall 1", contentDescription = "Room: Hall 1")
        )
    }

    @Test
    fun `createSearchResults returns separators and sessions with dashes when sessions is not empty and contains empty properties`() {
        val factory = createFactory()
        val sessions = listOf(
            Session(
                sessionId = "123",
                title = "",
                speakers = emptyList(),
                dateUTC = 1683981000000,
                dayIndex = 1,
                language = "en",
                roomName = "Hall 1",
            )
        )
        val results = factory.createSearchResults(sessions, useDeviceTimeZone = false)
        assertThat(results).isEqualTo(
            listOf(
                SearchResultParameter.Separator(
                    DaySeparatorProperty(
                        value = SOME_DAY_SEPARATOR_TEXT,
                        contentDescription = "",
                    )
                ),
                SearchResultParameter.SearchResult(
                    id = "123",
                    title = SearchResultProperty(value = "-", contentDescription = ""),
                    speakerNames = SearchResultProperty(value = "-", contentDescription = "No speakers"),
                    languages = SearchResultProperty(value = "EN", contentDescription = "Language: English"),
                    roomName = SearchResultProperty(value = "Hall 1", contentDescription = "Room: Hall 1"),
                    startsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "Start time: $SOME_TIME"),
                    endsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "End time: $SOME_TIME"),
                    recordingOptOut = SearchResultProperty(value = false, contentDescription = "No video", tenseType = FUTURE),
                )
            )
        )
    }

    @Test
    fun `createSearchResults returns sessions with all properties marked as PAST for past sessions`() {
        val factory = createFactory(tenseTypeProvision = PastTenseProvider)
        val sessions = listOf(
            Session(
                sessionId = "123",
                title = "Session 123",
                speakers = listOf("Jane Doe", "John Doe"),
                dateUTC = 1683981000000,
                dayIndex = 1,
                language = "en",
                roomName = "Hall 1",
                recordingOptOut = true,
            )
        )
        val results = factory.createSearchResults(sessions, useDeviceTimeZone = false)
        assertThat(results).isEqualTo(
            listOf(
                SearchResultParameter.Separator(
                    DaySeparatorProperty(
                        value = SOME_DAY_SEPARATOR_TEXT,
                        contentDescription = "",
                    )
                ),
                SearchResultParameter.SearchResult(
                    id = "123",
                    title = SearchResultProperty(value = "Session 123", contentDescription = "Title: Session 123", tenseType = PAST),
                    speakerNames = SearchResultProperty(value = "Jane Doe; John Doe", contentDescription = "Speakers: Jane Doe; John Doe", tenseType = PAST),
                    languages = SearchResultProperty(value = "EN", contentDescription = "Language: English", tenseType = PAST),
                    roomName = SearchResultProperty(value = "Hall 1", contentDescription = "Room: Hall 1", tenseType = PAST),
                    startsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "Start time: $SOME_TIME", tenseType = PAST),
                    endsAt = SearchResultProperty(value = SOME_TIME, contentDescription = "End time: $SOME_TIME", tenseType = PAST),
                    recordingOptOut = SearchResultProperty(value = true, contentDescription = "No video", tenseType = PAST),
                )
            )
        )
    }

    private fun createFactory(
        tenseTypeProvision: TenseTypeProvision = FutureTenseProvider,
    ): SearchResultParameterFactory {
        return DefaultSearchResultParameterFactory(
            resourceResolving = CompleteResourceResolver,
            sessionPropertiesFormatting = sessionPropertiesFormatting,
            contentDescriptionFormatting = ContentDescriptionFormatter(CompleteResourceResolver),
            daySeparatorFactory = daySeparatorFactory,
            formattingDelegate = formattingDelegate,
            tenseTypeProvision = tenseTypeProvision,
        )
    }

    private val sessionPropertiesFormatting = mock<SessionPropertiesFormatting> {
        on { getFormattedSpeakers(anyOrNull()) } doReturn "Jane Doe; John Doe"
        on { getLanguageText(any()) } doAnswer { invocation ->
            val session = invocation.getArgument<Session>(0)
            when (session.language) {
                "de" -> "DE"
                else -> "EN"
            }
        }
    }

    private val daySeparatorFactory = mock<DaySeparatorFactory> {
        on { createDaySeparatorText(anyOrNull(), anyOrNull(), anyOrNull()) } doReturn SOME_DAY_SEPARATOR_TEXT
        on { createDaySeparatorContentDescription(anyOrNull(), anyOrNull(), anyOrNull()) } doReturn ""
    }

    private val formattingDelegate = mock<FormattingDelegate> {
        on { getFormattedTimeShort(anyOrNull(), anyOrNull(), anyOrNull()) } doReturn SOME_TIME
    }
}

private object CompleteResourceResolver : ResourceResolving {
    override fun getString(id: Int, vararg formatArgs: Any) = when (id) {
        R.string.dash -> "-"
        R.string.session_list_item_title_content_description -> "Title: ${formatArgs.first()}"
        R.string.session_list_item_start_time_content_description -> "Start time: $SOME_TIME"
        R.string.session_list_item_end_time_content_description -> "End time: $SOME_TIME"
        R.string.session_list_item_zero_speakers_content_description -> "No speakers"
        R.string.session_list_item_language_unknown_content_description -> "Language unknown"
        R.string.session_list_item_language_english_content_description -> "English"
        R.string.session_list_item_language_german_content_description -> "German"
        R.string.session_list_item_language_portuguese_content_description -> "Portuguese"
        R.string.session_list_item_language_content_description -> "Language: ${formatArgs.firstOrNull() ?: "English"}"
        R.plurals.session_list_item_speakers_content_description -> "Speakers: Jane Doe; John Doe"
        R.string.session_list_item_room_content_description -> "Room: Hall 1"
        R.string.session_details_location_content_description -> "Location: ${formatArgs.first()}"
        R.string.session_item_no_video_content_description -> "No video"
        R.string.day_separator -> "Day ${formatArgs.first()} - ${formatArgs.last()}"
        else -> fail("Unknown string id : $id")
    }

    override fun getQuantityString(id: Int, quantity: Int, vararg formatArgs: Any): String =
        when (id) {
            R.plurals.session_list_item_speakers_content_description ->
                when (quantity) {
                    0 -> "No speakers"
                    else -> "Speakers: Jane Doe; John Doe"
                }

            else -> fail("Unknown quantity string id : $id")
        }
}

private object FutureTenseProvider : TenseTypeProvision {
    override fun getTenseType(session: Session) = FUTURE
}

private object PastTenseProvider : TenseTypeProvision {
    override fun getTenseType(session: Session) = PAST
}
