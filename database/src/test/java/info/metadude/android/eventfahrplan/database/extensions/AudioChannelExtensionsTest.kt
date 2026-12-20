package info.metadude.android.eventfahrplan.database.extensions

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AudioChannelExtensionsTest {

    @Test
    fun `toLanguages returns an empty list for an empty column value`() {
        assertThat("".toLanguages()).isEmpty()
    }

    @Test
    fun `toLanguages returns a single language`() {
        assertThat("de".toLanguages()).containsExactly("de")
    }

    @Test
    fun `toLanguages returns languages in order`() {
        assertThat("pt-BR,es".toLanguages()).containsExactly("pt-BR", "es").inOrder()
    }

    @Test
    fun `toLanguagesColumnValue drops empty languages`() {
        assertThat(listOf("pt-BR", "", "es").toLanguagesColumnValue()).isEqualTo("pt-BR,es")
    }

    @Test
    fun `toLanguagesColumnValue returns an empty string for no languages`() {
        assertThat(emptyList<String>().toLanguagesColumnValue()).isEmpty()
    }

    @Test
    fun `toLanguages restores what toLanguagesColumnValue stored`() {
        val languages = listOf("en", "fr")
        assertThat(languages.toLanguagesColumnValue().toLanguages()).isEqualTo(languages)
    }

}
