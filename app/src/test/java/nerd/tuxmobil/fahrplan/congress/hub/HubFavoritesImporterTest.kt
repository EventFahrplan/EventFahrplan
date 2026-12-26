package nerd.tuxmobil.fahrplan.congress.hub

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import nerd.tuxmobil.fahrplan.congress.TestExecutionContext
import nerd.tuxmobil.fahrplan.congress.repositories.AppRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class HubFavoritesImporterTest {
    private val tokenStore = mock<HubTokenStore>()
    private val api = mock<HubFavoritesApi>()
    private val repository = mock<AppRepository>()
    private val importer = DefaultHubFavoritesImporter(tokenStore, api, repository, TestExecutionContext)

    @Test
    fun `does not fetch favorites without a token`() = runTest {
        whenever(tokenStore.read()).thenReturn(null)

        assertThat(importer.importFavorites()).isNull()
        verify(api, never()).fetch(any())
        verify(repository, never()).importHubFavorites(any())
    }

    @Test
    fun `does not import when the token changed during the request`() = runTest {
        whenever(tokenStore.read()).thenReturn("old-token")
        whenever(api.fetch("old-token")).thenReturn(setOf("event-id"))
        whenever(tokenStore.withTokenIfUnchanged(any(), any<() -> HubImportResult>())).thenReturn(null)

        assertThat(importer.importFavorites()).isNull()
        verify(repository, never()).importHubFavorites(any())
    }
}
