package nerd.tuxmobil.fahrplan.congress.favorites

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.testing.MainDispatcherTestExtension
import info.metadude.android.eventfahrplan.commons.testing.verifyInvokedOnce
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nerd.tuxmobil.fahrplan.congress.TestExecutionContext
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesDestination.ConfirmDeleteAll
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.NavigateTo
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.NavigateToSession
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.ShareJson
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.ShareSimple
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesUiState.Loading
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesUiState.Success
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.Multiselect.OnDeleteSelectedClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.Multiselect.OnItemLongClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.Multiselect.OnSelectionModeDismiss
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnDeleteAllClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnDeleteAllWithConfirmationClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnItemClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnShareClick
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnShareToChaosflixClick
import nerd.tuxmobil.fahrplan.congress.hub.HubAuthenticationException
import nerd.tuxmobil.fahrplan.congress.hub.HubFavoritesImporter
import nerd.tuxmobil.fahrplan.congress.hub.HubImportResult
import nerd.tuxmobil.fahrplan.congress.models.Meta
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.repositories.AppRepository
import nerd.tuxmobil.fahrplan.congress.search.SearchResultParameter.SearchResult
import nerd.tuxmobil.fahrplan.congress.search.SearchResultParameterFactory
import nerd.tuxmobil.fahrplan.congress.search.SearchResultProperty
import nerd.tuxmobil.fahrplan.congress.sharing.JsonSessionFormat
import nerd.tuxmobil.fahrplan.congress.sharing.SimpleSessionFormat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.io.IOException

@ExtendWith(MainDispatcherTestExtension::class)
class FavoritesViewModelTest {

    private val simpleSessionFormat = mock<SimpleSessionFormat>()
    private val jsonSessionFormat = mock<JsonSessionFormat>()

    @Nested
    inner class HubImport {
        @Test
        fun `reports imported and unavailable favorites`() = runTest {
            val result = HubImportResult(added = 2, unavailable = 1)
            val viewModel = createViewModel(createRepository(), hubFavoritesImporter = importer { result })
            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(FavoritesEffect.HubImported(result))
            }
        }

        @Test
        fun `reports authentication failure`() = runTest {
            val viewModel = createViewModel(createRepository(), hubFavoritesImporter = importer {
                throw HubAuthenticationException()
            })
            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(FavoritesEffect.HubAuthenticationFailed)
            }
        }

        @Test
        fun `reports network failure`() = runTest {
            val viewModel = createViewModel(createRepository(), hubFavoritesImporter = importer {
                throw IOException()
            })
            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(FavoritesEffect.HubImportFailed)
            }
        }

        private fun importer(action: suspend () -> HubImportResult?) = object : HubFavoritesImporter {
            override suspend fun importFavorites() = action()
        }
    }

    @Nested
    inner class UiState {

        @Test
        fun `uiState emits Loading`() = runTest {
            val repository = createRepository(sessions = emptyFlow())
            val viewModel = createViewModel(repository)
            viewModel.uiState.test {
                assertThat(awaitItem()).isEqualTo(Loading)
            }
            verifyInvokedOnce(repository).readUseDeviceTimeZoneEnabled()
        }

        @Test
        fun `uiState emits Success with zero sessions`() = runTest {
            val repository = createRepository(sessions = flowOf(emptyList()))
            val viewModel = createViewModel(repository)
            viewModel.uiState.test {
                assertThat(awaitItem()).isEqualTo(Success(emptyList()))
            }
            verifyInvokedOnce(repository).readUseDeviceTimeZoneEnabled()
        }

        @Test
        fun `uiState emits Success with single session`() = runTest {
            val repository = createRepository(
                sessions = flowOf(listOf(Session("23"))),
                meta = Meta(numDays = 2),
                useDeviceTimeZoneEnabled = true,
            )
            val viewModel = createViewModel(repository)
            val expected = SearchResult(
                id = "23",
                title = SearchResultProperty("", ""),
                speakerNames = SearchResultProperty("", ""),
                languages = SearchResultProperty("", ""),
                roomName = SearchResultProperty("", ""),
                startsAt = SearchResultProperty("0", "0"),
                endsAt = SearchResultProperty("", ""),
                recordingOptOut = null,
            )
            viewModel.uiState.test {
                assertThat(awaitItem()).isEqualTo(Success(listOf(expected)))
            }
            verifyInvokedOnce(repository).readUseDeviceTimeZoneEnabled()
        }

    }

    @Nested
    inner class SelectedIds {

        @Test
        fun `selectedIds emits empty set`() = runTest {
            val repository = createRepository(sessions = emptyFlow())
            val viewModel = createViewModel(repository)
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEmpty()
            }
        }

        @Test
        fun `selectedIds emits empty set when sessions are empty`() = runTest {
            val repository = createRepository(sessions = flowOf(emptyList()))
            val viewModel = createViewModel(repository)
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEmpty()
            }
        }

        @Test
        fun `selectedIds emits set with single sessionId`() = runTest {
            val repository = createRepository(
                sessions = flowOf(listOf(Session("23"))),
                meta = Meta(numDays = 2),
                useDeviceTimeZoneEnabled = true,
            )
            val viewModel = createViewModel(repository)
            viewModel.onViewEvent(OnItemLongClick("23"))
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEqualTo(setOf("23"))
            }
        }

    }

    @Nested
    inner class OnViewEvent {

        @Test
        fun `OnItemClick emits NavigateToSession effect`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.effects.test {
                viewModel.onViewEvent(OnItemClick("42"))
                assertThat(awaitItem()).isEqualTo(NavigateToSession("42"))
            }
        }

        @Test
        fun `OnDeleteAllWithConfirmationClick emits ConfirmDeleteAll effect`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.effects.test {
                viewModel.onViewEvent(OnDeleteAllWithConfirmationClick)
                assertThat(awaitItem()).isEqualTo(NavigateTo(ConfirmDeleteAll))
            }
        }

        @Test
        fun `OnDeleteAllClick invokes deleteAllFavorites`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.onViewEvent(OnDeleteAllClick)
            verifyInvokedOnce(repository).deleteAllFavorites()
        }

        @Test
        fun `OnItemLongClick toggles selection`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEmpty()

                viewModel.onViewEvent(OnItemLongClick("1"))
                assertThat(awaitItem()).containsExactly("1")

                viewModel.onViewEvent(OnItemLongClick("1"))
                assertThat(awaitItem()).isEmpty()
            }
        }

        @Test
        fun `OnSelectionModeDismiss clears selection`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.onViewEvent(OnItemLongClick("1"))
            viewModel.onViewEvent(OnItemLongClick("2"))
            viewModel.onViewEvent(OnSelectionModeDismiss)
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEmpty()
            }
        }

        @Test
        fun `OnDeleteSelectedClick unfavors selected sessions and clears selection`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.onViewEvent(OnItemLongClick("1"))
            viewModel.onViewEvent(OnItemLongClick("2"))
            viewModel.onViewEvent(OnDeleteSelectedClick)
            viewModel.selectedIds.test {
                assertThat(awaitItem()).isEmpty()
            }
            verifyInvokedOnce(repository).deleteFavorites("1", "2")
        }

        @Test
        fun `initialization does not emit ShareSimple effect`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.effects.test {
                expectNoEvents()
            }
        }

        @Test
        fun `OnShareClick emits ShareSimple effect when session is present`() = runTest {
            val repository = createRepository(
                sessions = flowOf(listOf(Session("23"))),
                meta = Meta(numDays = 0, timeZoneId = null),
            )
            val fakeSessionFormat = mock<SimpleSessionFormat> {
                on { format(any<List<Session>>(), anyOrNull()) } doReturn "session-23"
            }
            val viewModel = createViewModel(repository, simpleSessionFormat = fakeSessionFormat)
            viewModel.effects.test {
                viewModel.onViewEvent(OnShareClick)
                assertThat(awaitItem()).isEqualTo(ShareSimple("session-23"))
            }
        }

        @Test
        fun `OnShareClick never emits ShareSimple effect when sessions is empty`() = runTest {
            val repository = createRepository(
                sessions = flowOf(emptyList()),
                meta = Meta(numDays = 0, timeZoneId = null),
            )
            val fakeSessionFormat = mock<SimpleSessionFormat> {
                on { format(any<List<Session>>(), anyOrNull()) } doReturn null // simulating empty list
            }
            val viewModel = createViewModel(repository, simpleSessionFormat = fakeSessionFormat)
            viewModel.onViewEvent(OnShareClick)
            viewModel.effects.test {
                expectNoEvents()
            }
        }

        @Test
        fun `initialization does not emit ShareJson effect`() = runTest {
            val repository = createRepository()
            val viewModel = createViewModel(repository)
            viewModel.effects.test {
                expectNoEvents()
            }
        }

        @Test
        fun `OnShareToChaosflixClick emits ShareJson effect when session is present`() = runTest {
            val repository = createRepository(sessions = flowOf(listOf(Session("17"))))
            val fakeSessionFormat = mock<JsonSessionFormat> {
                on { format(any<List<Session>>()) } doReturn "session-17"
            }
            val viewModel = createViewModel(repository, jsonSessionFormat = fakeSessionFormat)
            viewModel.effects.test {
                viewModel.onViewEvent(OnShareToChaosflixClick)
                assertThat(awaitItem()).isEqualTo(ShareJson("session-17"))
            }
        }

        @Test
        fun `OnShareToChaosflixClick never emits ShareJson effect when sessions is empty`() =
            runTest {
                val repository = createRepository(sessions = flowOf(emptyList()))
                val fakeSessionFormat = mock<JsonSessionFormat> {
                    on { format(any<List<Session>>()) } doReturn null // simulating empty list
                }
                val viewModel = createViewModel(repository, jsonSessionFormat = fakeSessionFormat)
                viewModel.onViewEvent(OnShareToChaosflixClick)
                viewModel.effects.test {
                    expectNoEvents()
                }
            }

    }

    private fun createRepository(
        sessions: Flow<List<Session>> = flowOf(emptyList()),
        meta: Meta = Meta(numDays = 0),
        useDeviceTimeZoneEnabled: Boolean = false
    ) = mock<AppRepository> {
        on { favoriteSessions } doReturn sessions
        on { readMeta() } doReturn meta
        on { readUseDeviceTimeZoneEnabled() } doReturn useDeviceTimeZoneEnabled
    }

    private fun createViewModel(
        repository: AppRepository,
        simpleSessionFormat: SimpleSessionFormat = this.simpleSessionFormat,
        jsonSessionFormat: JsonSessionFormat = this.jsonSessionFormat,
        searchResultParameterFactory: SearchResultParameterFactory = FakeSearchResultParameterFactory(),
        hubFavoritesImporter: HubFavoritesImporter? = null,
    ) = FavoritesViewModel(
        repository,
        TestExecutionContext,
        simpleSessionFormat,
        jsonSessionFormat,
        searchResultParameterFactory,
        hubFavoritesImporter,
    )

}

private class FakeSearchResultParameterFactory : SearchResultParameterFactory {

    override fun createSearchResults(
        sessions: List<Session>,
        useDeviceTimeZone: Boolean
    ) = sessions.map { session ->
        val speakerNames = session.speakers.joinToString()
        val startTime = session.startTime.toWholeMinutes().toString()
        SearchResult(
            id = session.sessionId,
            title = SearchResultProperty(session.title, session.title),
            speakerNames = SearchResultProperty(speakerNames, speakerNames),
            languages = SearchResultProperty("", ""),
            roomName = SearchResultProperty("", ""),
            startsAt = SearchResultProperty(startTime, startTime),
            endsAt = SearchResultProperty("", ""),
            recordingOptOut = null,
        )
    }

}
