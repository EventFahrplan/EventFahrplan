package nerd.tuxmobil.fahrplan.congress.details

data class ListeningChannel(val title: String, val url: String, val isOriginal: Boolean = false)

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
