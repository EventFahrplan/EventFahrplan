package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.kotlin.library.schedule.v2.models.Reference
import info.metadude.kotlin.library.schedule.v2.models.ReferenceType
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource

class ReferenceExtensionsTest {

    private companion object {
        @JvmStatic
        fun audioStreamLanguageScenarios() = listOf(
            of(listOf("de", "en"), null, emptyList<String>()),
            of(listOf("de", "en"), listOf("en"), listOf("en")),
            of(listOf("de"), null, listOf("de")),
            of(listOf("de"), listOf("en", "pl"), listOf("en", "pl")),
        )
    }

    @ParameterizedTest(name = "{index}: spoken = {0}, link = {1} -> {2}")
    @MethodSource("audioStreamLanguageScenarios")
    fun `audio stream language is derived from the link or a single spoken language`(
        spokenLanguages: List<String>,
        linkLanguages: List<String>?,
        expected: List<String>,
    ) {
        val link = Reference(
            type = ReferenceType.AUDIO_STREAM,
            url = "https://example.org/#main",
            mimeType = "text/html",
            languages = linkLanguages,
        )
        val actual = requireNotNull(link.toAudioChannel(spokenLanguages))
        assertThat(actual.languages).containsExactlyElementsIn(expected).inOrder()
    }

    @ParameterizedTest
    @ValueSource(strings = ["file:///local", "#relative", "ftp://example.org/audio", "https://exa mple.org"])
    fun `toAudioChannel returns null for unsupported urls`(url: String) {
        val link = Reference(type = ReferenceType.INTERPRETATION, url = url, languages = listOf("de"))
        assertThat(link.toAudioChannel(emptyList())).isNull()
    }

    @Test
    fun `toAudioChannel returns null for non audio references`() {
        val link = Reference(type = ReferenceType.WEB, url = "https://example.org")
        assertThat(link.toAudioChannel(emptyList())).isNull()
    }

    @Test
    fun `toAudioChannel drops invalid and duplicate language tags`() {
        val link = Reference(
            type = ReferenceType.INTERPRETATION,
            url = " https://example.org/live ",
            title = " Live ",
            languages = listOf("pt-BR", "PT-br", " ", "d e"),
        )
        assertThat(link.toAudioChannel(emptyList())).isEqualTo(
            AudioChannel(AudioChannel.Type.INTERPRETATION, "https://example.org/live", listOf("pt-BR"), title = "Live"),
        )
    }

}
