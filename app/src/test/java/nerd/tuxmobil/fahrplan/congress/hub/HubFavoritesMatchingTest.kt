package nerd.tuxmobil.fahrplan.congress.hub

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.database.models.Session
import org.junit.jupiter.api.Test

class HubFavoritesMatchingTest {
    @Test
    fun `matches guids while preserving existing and unrelated local favorites`() {
        val events = setOf("first-guid", "second-guid", "missing-guid")
        val sessions = listOf(
            Session(sessionId = "first", sessionGuid = "FIRST-GUID"),
            Session(sessionId = "second", sessionGuid = "second-guid"),
            Session(sessionId = "local-only", sessionGuid = "local-guid"),
            Session(sessionId = "no-guid"),
        )

        val result = matchHubFavorites(events, sessions, setOf("first", "local-only"))

        assertThat(result.sessionIds).containsExactly("second")
        assertThat(result.unavailable).isEqualTo(1)
    }
}
