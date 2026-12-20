package nerd.tuxmobil.fahrplan.congress.details

data class ListeningChannel(
    val title: String,
    val contentDescription: String,
    val url: String,
)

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
        val interpretationText: String,
        val isC3lingo: Boolean,
        val listeningChannels: List<ListeningChannel>,
        val isListeningEnabled: Boolean = false,
        val links: String,
        val startsAt: SessionDetailsProperty<String>,
        val endsAt: SessionDetailsProperty<String>,
        val roomName: SessionDetailsProperty<String>,
        val location: SessionDetailsProperty<String>,
        val isRecordingOptOut: Boolean,
        val sessionLink: String,
    ) : SessionDetailsParameter
}
