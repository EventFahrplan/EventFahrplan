package nerd.tuxmobil.fahrplan.congress.hub

import android.content.Context
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class HubTokenStoreTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `keeps the existing 40C3 token separate from another event`() {
        val context = mock<Context>()
        whenever(context.applicationContext).thenReturn(context)
        whenever(context.noBackupFilesDir).thenReturn(directory)
        File(directory, "hub-token").writeText("test data")

        val oldEvent = HubTokenStore(context)
        val newEvent = HubTokenStore(context, "https://api.events.ccc.de/congress/2027/events/")

        assertThat(oldEvent.isConfigured()).isTrue()
        assertThat(newEvent.isConfigured()).isFalse()
    }

    @Test
    fun `different Hub URLs use separate token files`() {
        val first = hubTokenFile(directory, "https://hub.example/congress/2027/events/")
        val second = hubTokenFile(directory, "https://hub.example/congress/2028/events/")
        first.writeText("test data")

        assertThat(first).isNotEqualTo(second)
        assertThat(second.exists()).isFalse()
        assertThat(hubTokenFile(directory, "https://hub.example/congress/2027/events/")).isEqualTo(first)
    }
}
