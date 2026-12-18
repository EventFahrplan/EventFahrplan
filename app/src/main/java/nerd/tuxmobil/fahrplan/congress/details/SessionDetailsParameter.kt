package nerd.tuxmobil.fahrplan.congress.details

import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel

data class ListeningChannel(
    val languages: List<String>,
    val url: String?,
    val type: AudioChannel.Type = AudioChannel.Type.INTERPRETATION,
    val fallbackTitle: String? = null,
) {
    val title = if (languages.isEmpty()) fallbackTitle.orEmpty() else languages.joinToString(", ")
}

sealed interface SessionDetailsParameter {
    data class SessionDetails(
        val id: SessionDetailsProperty<String>,
        val title: SessionDetailsProperty<String>,
        val subtitle: SessionDetailsProperty<String>,
        val speakerNames: SessionDetailsProperty<String>,
        val speakerCount: Int,
        val languages: SessionDetailsProperty<String>,
        val abstract: SessionDetailsProperty.MarkupLanguage,
        val description: SessionDetailsProperty.MarkupLanguage,
        val trackName: String,
        val audioChannels: List<ListeningChannel>,
        val audioWindowMillis: LongRange,
        val links: String,
        val startsAt: SessionDetailsProperty<String>,
        val endsAt: SessionDetailsProperty<String>,
        val roomName: SessionDetailsProperty<String>,
        val location: SessionDetailsProperty<String>,
        val isRecordingOptOut: Boolean,
        val sessionLink: String,
    ) : SessionDetailsParameter
}
