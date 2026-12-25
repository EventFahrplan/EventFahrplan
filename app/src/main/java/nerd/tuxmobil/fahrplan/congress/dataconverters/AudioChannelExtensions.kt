package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.database.models.AudioChannel as AudioChannelDatabaseModel
import info.metadude.android.eventfahrplan.network.models.AudioChannel as AudioChannelNetworkModel
import nerd.tuxmobil.fahrplan.congress.models.AudioChannel as AudioChannelAppModel

internal fun AudioChannelDatabaseModel.toAudioChannelAppModel() = AudioChannelAppModel(
    isInterpretation = type == AudioChannelDatabaseModel.Type.INTERPRETATION,
    languages = languages,
    url = url,
    title = title,
)

internal fun AudioChannelDatabaseModel.toAudioChannelNetworkModel() = AudioChannelNetworkModel(
    type = when (type) {
        AudioChannelDatabaseModel.Type.AUDIO_STREAM -> AudioChannelNetworkModel.Type.AUDIO_STREAM
        AudioChannelDatabaseModel.Type.INTERPRETATION -> AudioChannelNetworkModel.Type.INTERPRETATION
    },
    url = url,
    languages = languages,
    mimeType = mimeType,
    title = title,
)

internal fun AudioChannelNetworkModel.toAudioChannelDatabaseModel() = AudioChannelDatabaseModel(
    type = when (type) {
        AudioChannelNetworkModel.Type.AUDIO_STREAM -> AudioChannelDatabaseModel.Type.AUDIO_STREAM
        AudioChannelNetworkModel.Type.INTERPRETATION -> AudioChannelDatabaseModel.Type.INTERPRETATION
    },
    url = url,
    languages = languages,
    mimeType = mimeType,
    title = title,
)
