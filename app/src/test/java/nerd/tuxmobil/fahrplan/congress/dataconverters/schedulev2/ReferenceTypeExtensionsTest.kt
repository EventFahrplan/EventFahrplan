package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.kotlin.library.schedule.v2.models.ReferenceType
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ReferenceTypeExtensionsTest {

    @Test
    fun `toAudioChannelType maps audio stream`() {
        assertThat(ReferenceType.AUDIO_STREAM.toAudioChannelType()).isEqualTo(AudioChannel.Type.AUDIO_STREAM)
    }

    @Test
    fun `toAudioChannelType maps interpretation`() {
        assertThat(ReferenceType.INTERPRETATION.toAudioChannelType()).isEqualTo(AudioChannel.Type.INTERPRETATION)
    }

    @ParameterizedTest
    @EnumSource(ReferenceType::class, names = ["AUDIO_STREAM", "INTERPRETATION"], mode = EnumSource.Mode.EXCLUDE)
    fun `toAudioChannelType returns null for other types`(type: ReferenceType) {
        assertThat(type.toAudioChannelType()).isNull()
    }

}
