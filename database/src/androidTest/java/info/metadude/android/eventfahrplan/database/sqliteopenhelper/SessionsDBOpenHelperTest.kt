package info.metadude.android.eventfahrplan.database.sqliteopenhelper

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.AUDIO_CHANNELS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SESSION_ID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.NAME
import org.junit.jupiter.api.Test

class SessionsDBOpenHelperTest {

    @Test
    fun upgradeFromVersion20PreservesSessionsWithoutAudioChannels() {
        val helper = SessionsDBOpenHelper(ApplicationProvider.getApplicationContext())
        SQLiteDatabase.create(null).use { db ->
            db.execSQL("CREATE TABLE $NAME ($SESSION_ID TEXT)")
            db.execSQL("INSERT INTO $NAME ($SESSION_ID) VALUES ('123')")

            helper.onUpgrade(db, 20, 21)

            db.rawQuery("SELECT $SESSION_ID, $AUDIO_CHANNELS FROM $NAME", null).use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getString(0)).isEqualTo("123")
                assertThat(cursor.getString(1)).isEmpty()
            }
        }
    }

}
