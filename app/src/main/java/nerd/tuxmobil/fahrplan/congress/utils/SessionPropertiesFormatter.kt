package nerd.tuxmobil.fahrplan.congress.utils

import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.MARKDOWN_LINKS_DELIMITER
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolving
import nerd.tuxmobil.fahrplan.congress.models.Location
import nerd.tuxmobil.fahrplan.congress.models.Session
import java.util.Locale

class SessionPropertiesFormatter(
    private val resourceResolving: ResourceResolving,
) : SessionPropertiesFormatting {

    /**
     * Returns the formatted session [sessionId].
     * An empty string is returned if the [sessionId] is empty itself.
     */
    override fun getFormattedSessionId(sessionId: String) = when (sessionId.isEmpty()) {
        true -> ""
        false -> resourceResolving.getString(R.string.session_details_session_id, sessionId)
    }

    /**
     * Returns the given [links] separated by HTML `br` entities.
     * The original string is returned if no link separator is detected.
     */
    override fun getFormattedLinks(links: String): String {
        // language=regex
        return links.replace("\\)${Regex.escape(MARKDOWN_LINKS_DELIMITER)}".toRegex(), ")<br>")
    }

    // Android has no display names for these sign languages.
    private val signLanguageNameByAbbreviation = mapOf(
        "asq" to R.string.sign_language_asq,
        "gsg" to R.string.sign_language_gsg,
        "ils" to R.string.sign_language_ils,
        "sgg" to R.string.sign_language_sgg,
    )

    override fun getAudioChannelTitle(languageTag: String): String {
        val locale = Locale.forLanguageTag(languageTag)
        val nameResource = signLanguageNameByAbbreviation[locale.language]
        return if (nameResource == null) {
            locale.displayName.ifEmpty { languageTag }
        } else {
            resourceResolving.getString(nameResource)
        }
    }

    /**
     * Returns the given [url] formatted as an HTML weblink.
     * An empty string is returned if the [url] is empty itself.
     */
    override fun getFormattedUrl(url: String): String {
        return if (url.isEmpty()) "" else "<a href=\"$url\">$url</a>"
    }

    override fun getFormattedSpeakers(session: Session) =
        if (session.speakers.isEmpty()) "" else session.speakers.joinToString(", ")

    override fun getLanguageText(session: Session) =
        if (session.language.isEmpty()) {
            ""
        } else {
            session.language
                .replace("-formal", "")
                .replace("German", "de")
                .replace("german", "de")
                .replace("Deutsch", "de")
                .replace("deutsch", "de")
                .replace("English", "en")
                .replace("english", "en")
                .replace("Englisch", "en")
                .replace("englisch", "en")
        }

    override fun getRoomName(
        roomName: String,
        defaultEngelsystemRoomName: String,
        customEngelsystemRoomName: String,
    ) = when (roomName == defaultEngelsystemRoomName) {
        true -> customEngelsystemRoomName
        false -> roomName
    }

    /**
     * Returns the [location] name followed by its address, if any, separated by a comma.
     * An empty string is returned if there is no [location].
     */
    override fun getFormattedLocation(location: Location?): String {
        if (location == null) {
            return ""
        }
        return listOfNotNull(location.name, location.address)
            .filter { it.isNotEmpty() }
            .joinToString(", ")
    }

}
