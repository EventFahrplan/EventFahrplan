package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class LanguageTagExtensionsTest {

    @ParameterizedTest
    @CsvSource("de, de", "' pt-BR ', pt-BR", "gsg, gsg")
    fun `languageTag returns the trimmed tag`(input: String, expected: String) {
        assertThat(input.languageTag()).isEqualTo(expected)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "d e", "de_DE", "en;"])
    fun `languageTag returns null for invalid tags`(input: String) {
        assertThat(input.languageTag()).isNull()
    }

    @Test
    fun `toDistinctLanguageTags drops invalid tags and keeps the first spelling of duplicates`() {
        assertThat(listOf("pt-BR", " ", "de", "PT-br", "d e").toDistinctLanguageTags())
            .containsExactly("pt-BR", "de").inOrder()
    }

    @Test
    fun `containsLanguageTag ignores case`() {
        assertThat(listOf("pt-BR").containsLanguageTag("PT-br")).isTrue()
        assertThat(listOf("pt-BR").containsLanguageTag("pt")).isFalse()
    }

}
