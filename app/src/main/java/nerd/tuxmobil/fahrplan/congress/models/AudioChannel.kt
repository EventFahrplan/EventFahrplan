package nerd.tuxmobil.fahrplan.congress.models

/** An interpretation can be announced without a playback URL. */
data class AudioChannel(
    val isInterpretation: Boolean,
    val languages: List<String>,
    val url: String?,
    val title: String? = null,
)
