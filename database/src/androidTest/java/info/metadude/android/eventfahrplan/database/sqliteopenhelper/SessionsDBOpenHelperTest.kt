package info.metadude.android.eventfahrplan.database.sqliteopenhelper

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.LOCATION_ID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SESSION_ID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.NAME
import info.metadude.android.eventfahrplan.database.extensions.readAudioChannels
import info.metadude.android.eventfahrplan.database.extensions.replaceAudioChannels
import org.junit.jupiter.api.Test

class SessionsDBOpenHelperTest {

    @Test
    fun upgradeFromVersion21PreservesSessionsAndLocationIds() {
        val helper = SessionsDBOpenHelper(ApplicationProvider.getApplicationContext())
        SQLiteDatabase.create(null).use { db ->
            db.execSQL("CREATE TABLE $NAME ($SESSION_ID TEXT, $LOCATION_ID INTEGER)")
            db.execSQL("INSERT INTO $NAME ($SESSION_ID, $LOCATION_ID) VALUES ('123', 42)")

            helper.onUpgrade(db, 21, 22)

            db.rawQuery("SELECT $SESSION_ID, $LOCATION_ID FROM $NAME", null).use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getString(0)).isEqualTo("123")
                assertThat(cursor.getLong(1)).isEqualTo(42L)
            }
            assertThat(db.readAudioChannels(null)).isEmpty()
            val channels = listOf(
                AudioChannel(AudioChannel.Type.AUDIO_STREAM, "https://example.org/#floor", mimeType = "text/html"),
                AudioChannel(AudioChannel.Type.INTERPRETATION, "https://example.org/#more", listOf("pt-BR", "es")),
                AudioChannel(AudioChannel.Type.INTERPRETATION, null, listOf("gsg")),
            )
            db.replaceAudioChannels("123", channels)
            assertThat(db.readAudioChannels("123")["123"]).isEqualTo(channels)
            db.replaceAudioChannels("123", emptyList())
            assertThat(db.readAudioChannels(null)).isEmpty()
        }
    }

}
