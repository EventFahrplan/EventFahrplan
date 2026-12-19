package info.metadude.android.eventfahrplan.database.extensions

import android.database.sqlite.SQLiteDatabase
import androidx.core.content.contentValuesOf
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel

private const val TABLE = "session_audio_channels"

internal fun SQLiteDatabase.createAudioChannelsTable() = execSQL(
    """CREATE TABLE IF NOT EXISTS $TABLE (
        session_id TEXT NOT NULL,
        position INTEGER NOT NULL,
        type TEXT NOT NULL,
        url TEXT,
        languages TEXT NOT NULL,
        mime_type TEXT,
        title TEXT,
        PRIMARY KEY (session_id, position)
    )"""
)

internal fun SQLiteDatabase.replaceAudioChannels(sessionId: String, channels: List<AudioChannel>) {
    delete(TABLE, "session_id = ?", arrayOf(sessionId))
    channels.forEachIndexed { index, channel ->
        val values = contentValuesOf(
            "session_id" to sessionId,
            "position" to index,
            "type" to channel.type.name,
            "url" to channel.url,
            "languages" to channel.languages.joinToString(","),
            "mime_type" to channel.mimeType,
            "title" to channel.title,
        )
        insertOrThrow(TABLE, null, values)
    }
}

internal fun SQLiteDatabase.readAudioChannels(sessionId: String?): Map<String, List<AudioChannel>> {
    val selection = if (sessionId == null) null else "session_id = ?"
    val arguments = sessionId?.let { arrayOf(it) }
    val result = mutableMapOf<String, MutableList<AudioChannel>>()
    query(TABLE, null, selection, arguments, null, null, "session_id, position").use { cursor ->
        while (cursor.moveToNext()) {
            val channel = AudioChannel(
                type = AudioChannel.Type.valueOf(cursor.getString("type")),
                url = cursor.getStringOrNull("url"),
                languages = cursor.getString("languages").split(',').filter { it.isNotEmpty() },
                mimeType = cursor.getStringOrNull("mime_type"),
                title = cursor.getStringOrNull("title"),
            )
            result.getOrPut(cursor.getString("session_id")) { mutableListOf() }.add(channel)
        }
    }
    return result
}
