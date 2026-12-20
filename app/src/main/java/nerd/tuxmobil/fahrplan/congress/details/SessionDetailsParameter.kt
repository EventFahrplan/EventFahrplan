package nerd.tuxmobil.fahrplan.congress.details

import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAudioChannelClick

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
        val interpretation: SessionDetailsIconProperty<String>?,
        val audioChannelUiStates: List<AudioChannelUiState>,
        val links: String,
        val startsAt: SessionDetailsProperty<String>,
        val endsAt: SessionDetailsProperty<String>,
        val roomName: SessionDetailsProperty<String>,
        val location: SessionDetailsProperty<String>,
        val isRecordingOptOut: Boolean,
        val sessionLink: String,
    ) : SessionDetailsParameter
}

data class AudioChannelUiState(
    val audioChannel: SessionDetailsProperty<String>,
    val enabled: Boolean,
    val viewEvent: OnAudioChannelClick,
)
