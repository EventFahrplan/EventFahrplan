package info.metadude.android.eventfahrplan.commons.schedule

/** An interpretation may be announced before its playback URL is available. */
data class AudioChannel @JvmOverloads constructor(
    val type: Type,
    val url: String?,
    val language: String? = null,
    val mimeType: String? = null,
    val title: String? = null,
) {
    enum class Type {
        AUDIO_STREAM,
        INTERPRETATION,
        ORIGINAL,
    }
}
