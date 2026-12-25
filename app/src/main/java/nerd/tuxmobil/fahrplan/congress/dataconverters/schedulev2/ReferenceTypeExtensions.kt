package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import info.metadude.android.eventfahrplan.network.models.AudioChannel.Type.AUDIO_STREAM
import info.metadude.android.eventfahrplan.network.models.AudioChannel.Type.INTERPRETATION
import info.metadude.kotlin.library.schedule.v2.models.ReferenceType

/**
 * Returns the matching audio channel type or `null` if this is not an audio channel reference.
 */
internal fun ReferenceType.toAudioChannelType() = when (this) {
    ReferenceType.AUDIO_STREAM -> AUDIO_STREAM
    ReferenceType.INTERPRETATION -> INTERPRETATION
    else -> null
}
