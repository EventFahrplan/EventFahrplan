package nerd.tuxmobil.fahrplan.congress.utils

/**
 * Routines to convert from Markdown to HTML and vice versa.
 */
object MarkdownConverter : MarkdownConversion {

    // language=regex
    private val MARKDOWN_LINK_REGEX = """\[(.*?)\]\(([^ \)]+)[^\\)]*+\)""".toRegex()

    override fun <T> extractLinks(markdown: String, transform: (String, String) -> T): List<T> =
        MARKDOWN_LINK_REGEX.findAll(markdown).map { match ->
            val (title, url) = match.destructured
            transform(title, url)
        }.toList()

    /** Converts Markdown formatted links in the given [markdown] text into HTML links. */
    override fun markdownLinksToHtmlLinks(markdown: String): String {
        return MARKDOWN_LINK_REGEX.replace(markdown) { matchResult ->
            val title = matchResult.groupValues[1]
            val url = matchResult.groupValues[2]
            val displayText = title.ifEmpty { url }
            """<a href="$url">$displayText</a>"""
        }
    }

    /**
     * Converts Markdown formatted links in the given [markdown] text
     * into plain text links and return the text as a string.
     */
    override fun markdownLinksToPlainTextLinks(markdown: String): String {
        return MARKDOWN_LINK_REGEX.replace(markdown) { matchResult ->
            val title = matchResult.groupValues[1]
            val url = matchResult.groupValues[2]
            if (title.isEmpty()) url else "$title ($url)"
        }
    }

}

interface MarkdownConversion {

    fun <T> extractLinks(markdown: String, transform: (title: String, url: String) -> T): List<T>
    fun markdownLinksToHtmlLinks(markdown: String): String
    fun markdownLinksToPlainTextLinks(markdown: String): String

}
