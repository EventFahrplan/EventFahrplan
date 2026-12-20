package info.metadude.android.eventfahrplan.network.models

data class AudioChannel(
    val type: Type,
    val url: String?,
    val languages: List<String> = emptyList(),
    val mimeType: String? = null,
    val title: String? = null,
) {
    enum class Type {
        AUDIO_STREAM,
        INTERPRETATION,
    }
}
