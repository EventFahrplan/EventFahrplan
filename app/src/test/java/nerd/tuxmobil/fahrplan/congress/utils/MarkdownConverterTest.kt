package nerd.tuxmobil.fahrplan.congress.utils

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class MarkdownConverterTest {

    @Test
    fun `extractLinks formats titles and preserves the order and complete URLs`() {
        val markdown = "[de](https://audio.example/#Room_1),[pt-BR](https://audio.example/?a=1&b=2#Room_2)"
        val links = MarkdownConverter.extractLinks(markdown) { tag, url -> tag.uppercase() to url }
        assertThat(links).containsExactly(
            "DE" to "https://audio.example/#Room_1",
            "PT-BR" to "https://audio.example/?a=1&b=2#Room_2",
        ).inOrder()
    }

    @Test
    fun `markdownLinksToHtmlLinks returns a single Markdown link as HTML`() {
        val markdown = "[Chaos Computer Club](https://www.ccc.de)"
        val htmlLink = """<a href="https://www.ccc.de">Chaos Computer Club</a>"""
        assertThat(MarkdownConverter.markdownLinksToHtmlLinks(markdown)).isEqualTo(htmlLink)
    }

    @Test
    fun `markdownLinksToHtmlLinks returns multiple Markdown links as HTML`() {
        val markdown = "[Chaos Computer Club](https://www.ccc.de)<br>" +
                "[Bundestag](https://www.bundestag.de)"
        val htmlLink = """<a href="https://www.ccc.de">Chaos Computer Club</a><br>""" +
                """<a href="https://www.bundestag.de">Bundestag</a>"""
        assertThat(MarkdownConverter.markdownLinksToHtmlLinks(markdown)).isEqualTo(htmlLink)
    }

    @Test
    fun `markdownLinksToHtmlLinks returns a untitled Markdown link as a valid HTML link`() {
        val markdown = "[](https://www.ccc.de)"
        val htmlLink = """<a href="https://www.ccc.de">https://www.ccc.de</a>"""
        assertThat(MarkdownConverter.markdownLinksToHtmlLinks(markdown)).isEqualTo(htmlLink)
    }

    @Test
    fun `markdownLinksToPlainTextLinks returns a single Markdown link as plain text`() {
        val markdown = "Lorem ipsum [Chaos Computer Club](https://www.ccc.de) dolor sit amet"
        val htmlLink = "Lorem ipsum Chaos Computer Club (https://www.ccc.de) dolor sit amet"
        assertThat(MarkdownConverter.markdownLinksToPlainTextLinks(markdown)).isEqualTo(htmlLink)
    }

    @Test
    fun `markdownLinksToPlainTextLinks returns multiple Markdown links as plain text`() {
        val markdown = "Lorem ipsum [Chaos Computer Club](https://www.ccc.de) dolor<br>" +
                "sit amet [Bundestag](https://www.bundestag.de) consectetur adipiscing elit"
        val htmlLink = "Lorem ipsum Chaos Computer Club (https://www.ccc.de) dolor<br>" +
                "sit amet Bundestag (https://www.bundestag.de) consectetur adipiscing elit"
        assertThat(MarkdownConverter.markdownLinksToPlainTextLinks(markdown)).isEqualTo(htmlLink)
    }

    @Test
    fun `markdownLinksToPlainTextLinks returns a untitled Markdown link as a plain link`() {
        val markdown = "Lorem ipsum [](https://www.ccc.de) dolor sit amet"
        val htmlLink = "Lorem ipsum https://www.ccc.de dolor sit amet"
        assertThat(MarkdownConverter.markdownLinksToPlainTextLinks(markdown)).isEqualTo(htmlLink)
    }

}
