package info.metadude.android.eventfahrplan.database.repositories

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.core.content.contentValuesOf
import androidx.core.database.sqlite.transaction
import info.metadude.android.eventfahrplan.commons.logging.Logging
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.AudioChannelsTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.AudioChannelsTable.Columns
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.LocationsTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionByNotificationIdTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.ABSTRACT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_DATE_UTC
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_DAY_INDEX
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_DURATION
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_IS_CANCELED
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_IS_NEW
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_LANGUAGE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_RECORDING_OPTOUT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_ROOM_NAME
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_SPEAKERS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_SUBTITLE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_TITLE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.CHANGED_TRACK
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.DATE_TEXT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.DATE_UTC
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.DAY_INDEX
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.DESCR
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.DURATION
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.FEEDBACK_URL
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.LANG
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.LINKS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.LOCATION_ID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.REC_LICENSE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.REC_OPTOUT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.ROOM_IDENTIFIER
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.ROOM_INDEX
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.ROOM_NAME
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SESSION_GUID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SESSION_ID
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SLUG
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SPEAKERS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.START
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.SUBTITLE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.TIME_ZONE_OFFSET
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.TITLE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.TRACK
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.TYPE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Columns.URL
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.SessionsTable.Values.REC_OPT_OUT_OFF
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ABSTRACT_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ABSTRACT_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.AUDIO_CHANNELS
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.AUDIO_CHANNELS_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.AUDIO_CHANNELS_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DATE_TEXT_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DATE_TEXT_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DATE_UTC_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DATE_UTC_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DAY_INDEX_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DAY_INDEX_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DESCRIPTION_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DESCRIPTION_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DURATION_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.DURATION_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.FEEDBACK_URL_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.FEEDBACK_URL_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LANGUAGES_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LANGUAGES_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LINKS_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LOCATION_ID_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LOCATION_ID_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.LINKS_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.RECORDING_LICENSE_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.RECORDING_LICENSE_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.RECORDING_OPTOUT_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.RECORDING_OPTOUT_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_IDENTIFIER_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_IDENTIFIER_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_INDEX_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_INDEX_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_NAME_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.ROOM_NAME_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SLUG_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SLUG_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SPEAKERS_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SPEAKERS_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.START_TIME_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.START_TIME_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SUBTITLE_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.SUBTITLE_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TIME_ZONE_OFFSET_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TIME_ZONE_OFFSET_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TITLE_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TITLE_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TRACK_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TRACK_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TYPE_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.TYPE_PRESENT
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.URL_NONE
import info.metadude.android.eventfahrplan.database.contract.FahrplanContract.StatisticsView.Columns.URL_PRESENT
import info.metadude.android.eventfahrplan.database.extensions.delete
import info.metadude.android.eventfahrplan.database.extensions.getInt
import info.metadude.android.eventfahrplan.database.extensions.getIntOrNull
import info.metadude.android.eventfahrplan.database.extensions.getLong
import info.metadude.android.eventfahrplan.database.extensions.getLongOrNull
import info.metadude.android.eventfahrplan.database.extensions.toLanguages
import info.metadude.android.eventfahrplan.database.extensions.toSameAs
import info.metadude.android.eventfahrplan.database.extensions.getString
import info.metadude.android.eventfahrplan.database.extensions.getStringOrNull
import info.metadude.android.eventfahrplan.database.extensions.insert
import info.metadude.android.eventfahrplan.database.extensions.map
import info.metadude.android.eventfahrplan.database.extensions.read
import info.metadude.android.eventfahrplan.database.extensions.updateRow
import info.metadude.android.eventfahrplan.database.models.AudioChannel
import info.metadude.android.eventfahrplan.database.models.ColumnStatistic
import info.metadude.android.eventfahrplan.database.models.Location
import info.metadude.android.eventfahrplan.database.models.Session
import info.metadude.android.eventfahrplan.database.sqliteopenhelper.SessionsDBOpenHelper

internal class RealSessionsDatabaseRepository(

        private val sqLiteOpenHelper: SessionsDBOpenHelper,
        private val logging: Logging

) : SessionsDatabaseRepository {

    private companion object {
        const val LOG_TAG = "SessionsDatabaseRepository"

        /**
         * Columns which together identify a location.
         */
        val LOCATION_COLUMNS = listOf(
                LocationsTable.Columns.NAME,
                LocationsTable.Columns.ADDRESS,
                LocationsTable.Columns.GEOLOCATION,
                LocationsTable.Columns.SAME_AS,
                LocationsTable.Columns.URL,
        )
    }

    /**
     * Inserts the session ID into the [SessionByNotificationIdTable] and returns
     * the newly generated notification ID which is associated with the session ID.
     *
     * Notification IDs are incremented automatically.
     *
     * [sessionIdContentValues] is expected to be composed from
     * [SessionByNotificationIdTable.Columns.SESSION_ID] and the session ID value.
     *
     * See also: [android.database.sqlite.SQLiteDatabase.insert]
     */
    override fun insertSessionId(sessionIdContentValues: ContentValues) = with(sqLiteOpenHelper) {
        writableDatabase.insert(SessionByNotificationIdTable.NAME, sessionIdContentValues)
    }.toInt()

    /**
     * Deletes the [SessionByNotificationIdTable] row associated with the given unique [notificationId].
     * Returns the number of affected rows.
     */
    override fun deleteSessionIdByNotificationId(notificationId: Int) = with(sqLiteOpenHelper) {
        writableDatabase.delete(SessionByNotificationIdTable.NAME, SessionByNotificationIdTable.Columns._ID, "$notificationId")
    }


    /**
     * Updates or inserts sessions based on the given [contentValuesBySessionId].
     * Links each session to its location in [locationContentValuesBySessionId]. A location
     * is stored once and shared by all sessions with identical location values.
     * Sessions without an entry are unlinked from any location.
     * Writes all audio channels given in [audioChannelsContentValuesBySessionId] fresh.
     * Removes all sessions identified by their [session IDs][toBeDeletedSessionIds].
     * Removes all locations which are no longer referenced by any session.
     */
    override fun updateSessions(
            contentValuesBySessionId: List<Pair</* sessionId */ String, ContentValues>>,
            locationContentValuesBySessionId: Map</* sessionId */ String, ContentValues>,
            audioChannelsContentValuesBySessionId: Map</* sessionId */ String, List<ContentValues>>,
            toBeDeletedSessionIds: List</* sessionId */ String>,
    ) = with(sqLiteOpenHelper) {
        writableDatabase.transaction {
            val locationIds = mutableMapOf<ContentValues, Long>()
            contentValuesBySessionId.forEach { (sessionId, contentValues) ->
                val locationId = locationContentValuesBySessionId[sessionId]?.let { locationValues ->
                    locationIds.getOrPut(locationValues) { findOrInsertLocation(locationValues) }
                }
                val sessionValues = ContentValues(contentValues).apply { put(LOCATION_ID, locationId) }
                upsertSession(sessionId, sessionValues)
                replaceAudioChannels(sessionId, audioChannelsContentValuesBySessionId[sessionId].orEmpty())
            }
            toBeDeletedSessionIds.forEach { toBeDeletedSessionId ->
                replaceAudioChannels(toBeDeletedSessionId, emptyList())
                deleteSession(toBeDeletedSessionId)
            }
            deleteUnreferencedLocations()
        }
    }

    internal fun SQLiteDatabase.replaceAudioChannels(sessionId: String, audioChannels: List<ContentValues>) {
        delete(tableName = AudioChannelsTable.NAME, columnName = Columns.SESSION_ID, columnValue = sessionId)
        audioChannels.forEachIndexed { index, audioChannel ->
            val values = contentValuesOf(
                Columns.SESSION_ID to sessionId,
                Columns.POSITION to index,
            ).apply { putAll(audioChannel) }
            insert(tableName = AudioChannelsTable.NAME, values = values)
        }
    }

    /**
     * Returns the ID of the location row matching all given [locationValues].
     * Inserts a new row if there is none. `NULL` values are matched via `IS NULL`.
     *
     * This function must be called in the context of a [transaction] block.
     */
    private fun SQLiteDatabase.findOrInsertLocation(locationValues: ContentValues): Long {
        val columns = LOCATION_COLUMNS
        val selection = columns.joinToString(" AND ") { column ->
            if (locationValues.getAsString(column) == null) "$column IS NULL" else "$column=?"
        }
        val selectionArgs = columns.mapNotNull { locationValues.getAsString(it) }.toTypedArray()
        val existingId = read(
                tableName = LocationsTable.NAME,
                columns = arrayOf(LocationsTable.Columns._ID),
                selection = selection,
                selectionArgs = selectionArgs,
                limit = "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(LocationsTable.Columns._ID) else null
        }
        return existingId ?: insert(LocationsTable.NAME, locationValues)
    }

    /**
     * Deletes all locations which are not referenced by any session.
     *
     * This function must be called in the context of a [transaction] block.
     */
    private fun SQLiteDatabase.deleteUnreferencedLocations() {
        delete(
                LocationsTable.NAME,
                "${LocationsTable.Columns._ID} NOT IN " +
                        "(SELECT $LOCATION_ID FROM ${SessionsTable.NAME} WHERE $LOCATION_ID IS NOT NULL)",
                null
        )
    }

    /**
     * Updates a session with the given [contentValues]. A row is matched by its [sessionId].
     * If no row was affected by the update operation then an insert operation is performed
     * assuming that the session does not exist in the table.
     *
     * This function must be called in the context of a [transaction] block.
     */
    private fun SQLiteDatabase.upsertSession(sessionId: String, contentValues: ContentValues) {
        val affectedRowsCount = updateRow(
                tableName = SessionsTable.NAME,
                contentValues = contentValues,
                columnName = SESSION_ID,
                columnValue = sessionId
        )
        if (affectedRowsCount == 0) {
            insert(
                    tableName = SessionsTable.NAME,
                    values = contentValues
            )
        }
    }

    /**
     * Delete the session identified by the given [sessionId] from the table.
     */
    private fun SQLiteDatabase.deleteSession(sessionId: String) = delete(
            tableName = SessionsTable.NAME,
            columnName = SESSION_ID,
            columnValue = sessionId
    )

    override fun querySessionBySessionId(sessionId: String): Session {
        return try {
            query(sessionId) {
                read(SessionsTable.NAME,
                        selection = "$SESSION_ID=?",
                        selectionArgs = arrayOf(sessionId))
            }.first()
        } catch (e: NoSuchElementException) {
            logging.report(LOG_TAG, "Sessions table does not contain a session with ID '$sessionId'. ${e.message}")
            throw NoSuchSessionException(sessionId, e.message)
        }
    }

    override fun querySessionsBySlugInFeedbackUrl(slug: String): List<Session> {
        return try {
            query {
                read(SessionsTable.NAME,
                        selection = "$FEEDBACK_URL LIKE ?",
                        selectionArgs = arrayOf("%$slug%"))
            }
        } catch (e: NoSuchElementException) {
            logging.report(LOG_TAG, "Sessions table does not contain any session with slug '$slug'. ${e.message}")
            emptyList()
        }
    }

    override fun querySessionsBySlugInSlug(slug: String): List<Session> {
        return try {
            query {
                read(SessionsTable.NAME,
                        selection = "$SLUG LIKE ?",
                        selectionArgs = arrayOf("%$slug%"))
            }
        } catch (e: NoSuchElementException) {
            logging.report(LOG_TAG, "Sessions table does not contain any session with slug '$slug'. ${e.message}")
            emptyList()
        }
    }

    override fun querySessionsForDayIndexOrderedByDateUtc(dayIndex: Int) = query {
        read(SessionsTable.NAME,
                selection = "$DAY_INDEX=?",
                selectionArgs = arrayOf(String.format("%d", dayIndex)),
                orderBy = DATE_UTC)
    }

    override fun querySessionsOrderedByDateUtc() = query {
        read(SessionsTable.NAME, orderBy = DATE_UTC)
    }

    override fun querySessionsWithoutRoom(roomName: String) = query {
        read(SessionsTable.NAME,
                selection = "$ROOM_NAME!=?",
                selectionArgs = arrayOf(roomName),
                orderBy = DATE_UTC
        )
    }

    override fun querySessionsWithinRoom(roomName: String) = query {
        read(SessionsTable.NAME,
                selection = "$ROOM_NAME=?",
                selectionArgs = arrayOf(roomName),
                orderBy = DATE_UTC
        )
    }

    private fun query(sessionId: String? = null, query: SQLiteDatabase.() -> Cursor): List<Session> = with(sqLiteOpenHelper.readableDatabase) {
        val cursor = try {
            query()
        } catch (e: SQLiteException) {
            e.printStackTrace()
            return emptyList()
        }

        val audioChannelsBySessionId = queryAudioChannelsBySessionId(sessionId)
        val locationsById = queryLocationsById()

        return cursor.map {
            val recordingOptOut =
                    if (cursor.getInt(REC_OPTOUT) == REC_OPT_OUT_OFF)
                        Session.RECORDING_OPT_OUT_OFF
                    else
                        Session.RECORDING_OPT_OUT_ON

            val rowSessionId = cursor.getString(SESSION_ID)
            Session(
                    sessionId = rowSessionId,
                    sessionGuid = cursor.getStringOrNull(SESSION_GUID),
                    abstractt = cursor.getString(ABSTRACT),
                    audioChannels = audioChannelsBySessionId[rowSessionId].orEmpty(),
                    dateText = cursor.getString(DATE_TEXT),
                    dateUTC = cursor.getLong(DATE_UTC),
                    dayIndex = cursor.getInt(DAY_INDEX),
                    description = cursor.getString(DESCR),
                    duration = cursor.toDuration(DURATION),
                    feedbackUrl = cursor.getStringOrNull(FEEDBACK_URL),
                    language = cursor.getString(LANG),
                    links = cursor.getString(LINKS),
                    location = cursor.getLongOrNull(LOCATION_ID)?.let(locationsById::get),
                    recordingLicense = cursor.getString(REC_LICENSE),
                    roomName = cursor.getString(ROOM_NAME),
                    roomIdentifier = cursor.getString(ROOM_IDENTIFIER),
                    roomIndex = cursor.getInt(ROOM_INDEX),
                    slug = cursor.getString(SLUG),
                    speakers = cursor.getString(SPEAKERS),
                    subtitle = cursor.getString(SUBTITLE),
                    startTime = cursor.toDuration(START),
                    timeZoneOffset = cursor.getIntOrNull(TIME_ZONE_OFFSET),
                    title = cursor.getString(TITLE),
                    track = cursor.getString(TRACK),
                    type = cursor.getString(TYPE),
                    url = cursor.getString(URL),
                    recordingOptOut = recordingOptOut,
                    changedDayIndex = cursor.getInt(CHANGED_DAY_INDEX).isChanged,
                    changedDuration = cursor.getInt(CHANGED_DURATION).isChanged,
                    changedIsCanceled = cursor.getInt(CHANGED_IS_CANCELED).isChanged,
                    changedIsNew = cursor.getInt(CHANGED_IS_NEW).isChanged,
                    changedLanguage = cursor.getInt(CHANGED_LANGUAGE).isChanged,
                    changedRecordingOptOut = cursor.getInt(CHANGED_RECORDING_OPTOUT).isChanged,
                    changedRoomName = cursor.getInt(CHANGED_ROOM_NAME).isChanged,
                    changedSpeakers = cursor.getInt(CHANGED_SPEAKERS).isChanged,
                    changedDateUtc = cursor.getInt(CHANGED_DATE_UTC).isChanged,
                    changedSubtitle = cursor.getInt(CHANGED_SUBTITLE).isChanged,
                    changedTitle = cursor.getInt(CHANGED_TITLE).isChanged,
                    changedTrack = cursor.getInt(CHANGED_TRACK).isChanged
            )
        }
    }

    /**
     * Returns the audio channels of all sessions, or of the session with the given [sessionId]
     * only, by their session ID. Each list is ordered by position.
     * Audio channels are read for every session query because sessions read in bulk are
     * written back, e.g. when updating Engelsystem shifts, and compared on schedule updates.
     */
    private fun SQLiteDatabase.queryAudioChannelsBySessionId(sessionId: String?): Map<String, List<AudioChannel>> {
        val cursor = try {
            read(
                tableName = AudioChannelsTable.NAME,
                selection = sessionId?.let { "${Columns.SESSION_ID} = ?" },
                selectionArgs = sessionId?.let { arrayOf(it) },
                orderBy = "${Columns.SESSION_ID}, ${Columns.POSITION}",
            )
        } catch (e: SQLiteException) {
            e.printStackTrace()
            return emptyMap()
        }
        return cursor.map {
            cursor.getString(Columns.SESSION_ID) to AudioChannel(
                type = cursor.toAudioChannelType(Columns.TYPE),
                url = cursor.getStringOrNull(Columns.URL),
                languages = cursor.getString(Columns.LANGUAGES).toLanguages(),
                mimeType = cursor.getStringOrNull(Columns.MIME_TYPE),
                title = cursor.getStringOrNull(Columns.TITLE),
            )
        }.groupBy(keySelector = { it.first }, valueTransform = { it.second })
    }

    /**
     * Returns all locations by their ID. The table is small: one row per distinct location.
     */
    private fun SQLiteDatabase.queryLocationsById(): Map<Long, Location> {
        val cursor = try {
            read(LocationsTable.NAME)
        } catch (e: SQLiteException) {
            e.printStackTrace()
            return emptyMap()
        }
        return cursor.map {
            cursor.getLong(LocationsTable.Columns._ID) to Location(
                    name = cursor.getString(LocationsTable.Columns.NAME),
                    address = cursor.getStringOrNull(LocationsTable.Columns.ADDRESS),
                    geolocation = cursor.getStringOrNull(LocationsTable.Columns.GEOLOCATION),
                    sameAs = cursor.getStringOrNull(LocationsTable.Columns.SAME_AS).toSameAs(),
                    url = cursor.getStringOrNull(LocationsTable.Columns.URL),
            )
        }.toMap()
    }

    override fun queryScheduleStatistic(): List<ColumnStatistic> =
        with(sqLiteOpenHelper.readableDatabase) {
            val cursor = try {
                read(StatisticsView.NAME)
            } catch (e: SQLiteException) {
                e.printStackTrace()
                return emptyList()
            }

            val stats = cursor.use {
                if (cursor.moveToFirst()) {
                    listOf(
                        cursor.toColumnStatistic(
                            name = TITLE,
                            columnNameNone = TITLE_NONE,
                            columnNamePresent = TITLE_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = SUBTITLE,
                            columnNameNone = SUBTITLE_NONE,
                            columnNamePresent = SUBTITLE_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = DAY_INDEX,
                            columnNameNone = DAY_INDEX_NONE,
                            columnNamePresent = DAY_INDEX_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = ROOM_NAME,
                            columnNameNone = ROOM_NAME_NONE,
                            columnNamePresent = ROOM_NAME_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = START,
                            columnNameNone = START_TIME_NONE,
                            columnNamePresent = START_TIME_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = DURATION,
                            columnNameNone = DURATION_NONE,
                            columnNamePresent = DURATION_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = SPEAKERS,
                            columnNameNone = SPEAKERS_NONE,
                            columnNamePresent = SPEAKERS_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = TRACK,
                            columnNameNone = TRACK_NONE,
                            columnNamePresent = TRACK_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = TYPE,
                            columnNameNone = TYPE_NONE,
                            columnNamePresent = TYPE_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = LANG,
                            columnNameNone = LANGUAGES_NONE,
                            columnNamePresent = LANGUAGES_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = ABSTRACT,
                            columnNameNone = ABSTRACT_NONE,
                            columnNamePresent = ABSTRACT_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = DESCR,
                            columnNameNone = DESCRIPTION_NONE,
                            columnNamePresent = DESCRIPTION_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = DATE_TEXT,
                            columnNameNone = DATE_TEXT_NONE,
                            columnNamePresent = DATE_TEXT_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = LINKS,
                            columnNameNone = LINKS_NONE,
                            columnNamePresent = LINKS_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = DATE_UTC,
                            columnNameNone = DATE_UTC_NONE,
                            columnNamePresent = DATE_UTC_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = ROOM_INDEX,
                            columnNameNone = ROOM_INDEX_NONE,
                            columnNamePresent = ROOM_INDEX_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = REC_LICENSE,
                            columnNameNone = RECORDING_LICENSE_NONE,
                            columnNamePresent = RECORDING_LICENSE_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = REC_OPTOUT,
                            columnNameNone = RECORDING_OPTOUT_NONE,
                            columnNamePresent = RECORDING_OPTOUT_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = SLUG,
                            columnNameNone = SLUG_NONE,
                            columnNamePresent = SLUG_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = URL,
                            columnNameNone = URL_NONE,
                            columnNamePresent = URL_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = TIME_ZONE_OFFSET,
                            columnNameNone = TIME_ZONE_OFFSET_NONE,
                            columnNamePresent = TIME_ZONE_OFFSET_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = ROOM_IDENTIFIER,
                            columnNameNone = ROOM_IDENTIFIER_NONE,
                            columnNamePresent = ROOM_IDENTIFIER_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = FEEDBACK_URL,
                            columnNameNone = FEEDBACK_URL_NONE,
                            columnNamePresent = FEEDBACK_URL_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = LOCATION_ID,
                            columnNameNone = LOCATION_ID_NONE,
                            columnNamePresent = LOCATION_ID_PRESENT,
                        ),
                        cursor.toColumnStatistic(
                            name = AUDIO_CHANNELS,
                            columnNameNone = AUDIO_CHANNELS_NONE,
                            columnNamePresent = AUDIO_CHANNELS_PRESENT,
                        ),
                    )
                } else {
                    emptyList()
                }
            }
            return stats
        }

    private fun Cursor.toColumnStatistic(
        name: String,
        columnNameNone: String,
        columnNamePresent: String,
    ) = ColumnStatistic(
        name = name,
        countNone = getInt(columnNameNone),
        countPresent = getInt(columnNamePresent),
    )

    private fun Cursor.toDuration(columnName: String) =
        Duration.ofMinutes(getInt(columnName))

    private fun Cursor.toAudioChannelType(columnName: String) =
        AudioChannel.Type.valueOf(getString(columnName))

    private val Int.isChanged
        get() = this != 0

}

private class NoSuchSessionException(sessionId: String, exceptionMessage: String?) : IllegalArgumentException(
    """Sessions table does not contain a session with ID "$sessionId". $exceptionMessage"""
)
