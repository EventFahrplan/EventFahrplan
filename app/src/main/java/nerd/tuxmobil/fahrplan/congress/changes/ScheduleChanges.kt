package nerd.tuxmobil.fahrplan.congress.changes

import info.metadude.android.eventfahrplan.network.models.Session as SessionNetworkModel

@ConsistentCopyVisibility
data class ScheduleChanges private constructor(

        val sessionsWithChangeFlags: List<SessionNetworkModel>,
        val oldCanceledSessions: List<SessionNetworkModel>,
        val foundNoteworthyChanges: Boolean,
        val foundChanges: Boolean,

) {

    companion object {

        /**
         * Returns a pair of a new list of sessions and two boolean flags indicating whether changes
         * have been found. [foundNoteworthyChanges] indicates generic changes which are relevant
         * for the schedule changes screen. [foundChanges] is based on the comparison of all
         * session properties. Further, each session is flagged as ["new"][SessionNetworkModel.changedIsNew],
         * ["canceled"][SessionNetworkModel.changedIsCanceled] or according to the changes detected when
         * comparing it to its equivalent from the [oldSessions] list.
         *
         * This function does not modify the given lists nor any of its elements.
         */
        fun computeSessionsWithChangeFlags(

                newSessions: List<SessionNetworkModel>,
                oldSessions: List<SessionNetworkModel>

        ): ScheduleChanges {

            var foundNoteworthyChanges = false
            var foundChanges = false
            if (oldSessions.isEmpty()) {
                // Do not flag sessions as "new" when sessions are loaded for the first time.
                return ScheduleChanges(newSessions, emptyList(), foundNoteworthyChanges = false, foundChanges = false)
            }

            val oldNotCanceledSessionsById = oldSessions
                    .asSequence()
                    .filterNot { it.changedIsCanceled }
                    .groupByTo(linkedMapOf()) { it.sessionId }
                    .mapValuesTo(linkedMapOf()) { (_, sessions) -> sessions.toMutableList() }
            // Canceled sessions which reappear in the new schedule must not be deleted. Otherwise,
            // they would be removed right after being persisted again since both share the session id.
            val newSessionIds = newSessions.mapTo(hashSetOf()) { it.sessionId }
            val oldCanceledSessions = oldSessions.filter { it.changedIsCanceled && it.sessionId !in newSessionIds }
            val sessionsWithChangeFlags = mutableListOf<SessionNetworkModel>()

            var sessionIndex = 0
            while (sessionIndex < newSessions.size) {
                val newSession = newSessions[sessionIndex]
                val oldSessionsWithSameId = oldNotCanceledSessionsById[newSession.sessionId]
                val oldSession = oldSessionsWithSameId?.singleOrNull()
                if (oldSession == null) {
                    sessionsWithChangeFlags += newSession.copy(changedIsNew = true)
                    foundNoteworthyChanges = true
                    foundChanges = true
                    sessionIndex++
                    continue
                }

                if (!foundChanges && !oldSession.equalsContentWise(newSession)) {
                    foundChanges = true
                }

                if (oldSession.equalsInNoteworthyProperties(newSession)) {
                    sessionsWithChangeFlags += newSession
                    removeMatchedSession(oldNotCanceledSessionsById, oldSession)
                    sessionIndex++
                    continue
                }

                val sessionChange = SessionChange()

                if (newSession.title != oldSession.title) {
                    sessionChange.changedTitle = true
                    foundNoteworthyChanges = true
                }
                if (newSession.subtitle != oldSession.subtitle) {
                    sessionChange.changedSubtitle = true
                    foundNoteworthyChanges = true
                }
                if (newSession.speakers != oldSession.speakers) {
                    sessionChange.changedSpeakers = true
                    foundNoteworthyChanges = true
                }
                if (newSession.language != oldSession.language) {
                    sessionChange.changedLanguage = true
                    foundNoteworthyChanges = true
                }
                // The location name is shown in place of the room name for sessions without a room.
                // Any location change, e.g. of the address, is highlighted there since there is
                // no separate location column.
                if (newSession.roomName != oldSession.roomName || newSession.location != oldSession.location) {
                    sessionChange.changedRoom = true
                    foundNoteworthyChanges = true
                }
                if (newSession.track != oldSession.track) { // TODO Evaluate in schedule changes screen
                    sessionChange.changedTrack = true
                    foundNoteworthyChanges = true
                }
                if (newSession.recordingOptOut != oldSession.recordingOptOut) {
                    sessionChange.changedRecordingOptOut = true
                    foundNoteworthyChanges = true
                }
                if (newSession.dayIndex != oldSession.dayIndex) {
                    sessionChange.changedDayIndex = true
                    foundNoteworthyChanges = true
                }
                if (newSession.dateUTC != oldSession.dateUTC) {
                    sessionChange.changedDateUtc = true
                    foundNoteworthyChanges = true
                }
                if (newSession.duration != oldSession.duration) {
                    sessionChange.changedDuration = true
                    foundNoteworthyChanges = true
                }
                sessionsWithChangeFlags += newSession.copy(
                    changedTitle = sessionChange.changedTitle,
                    changedSubtitle = sessionChange.changedSubtitle,
                    changedSpeakers = sessionChange.changedSpeakers,
                    changedLanguage = sessionChange.changedLanguage,
                    changedRoomName = sessionChange.changedRoom,
                    changedTrack = sessionChange.changedTrack,
                    changedRecordingOptOut = sessionChange.changedRecordingOptOut,
                    changedDayIndex = sessionChange.changedDayIndex,
                    changedDateUtc = sessionChange.changedDateUtc,
                    changedDuration = sessionChange.changedDuration,
                )
                removeMatchedSession(oldNotCanceledSessionsById, oldSession)
                sessionIndex++
            }

            val oldNotCanceledSessions = oldNotCanceledSessionsById.values.flatten()
            if (oldNotCanceledSessions.isNotEmpty()) {
                // Flag all "old" sessions which are not present in the "new" set as canceled
                // and append them to the "new" set.
                sessionsWithChangeFlags += oldNotCanceledSessions.map { it.cancel() }
                foundNoteworthyChanges = true
            }

            return ScheduleChanges(
                sessionsWithChangeFlags = sessionsWithChangeFlags.toList(),
                oldCanceledSessions = oldCanceledSessions,
                foundNoteworthyChanges = foundNoteworthyChanges,
                foundChanges = foundChanges,
            )
        }

        private fun removeMatchedSession(
                sessionsById: MutableMap<String, MutableList<SessionNetworkModel>>,
                session: SessionNetworkModel,
        ) {
            val sessions = sessionsById[session.sessionId] ?: return
            sessions.remove(session)
            if (sessions.isEmpty()) {
                sessionsById.remove(session.sessionId)
            }
        }

        private data class SessionChange(
                var changedTitle: Boolean = false,
                var changedSubtitle: Boolean = false,
                var changedSpeakers: Boolean = false,
                var changedLanguage: Boolean = false,
                var changedRoom: Boolean = false,
                var changedDayIndex: Boolean = false,
                var changedTrack: Boolean = false,
                var changedRecordingOptOut: Boolean = false,
                var changedDateUtc: Boolean = false,
                var changedDuration: Boolean = false
        )

        private fun SessionNetworkModel.equalsInNoteworthyProperties(session: SessionNetworkModel): Boolean {
            return title == session.title &&
                    subtitle == session.subtitle &&
                    speakers == session.speakers &&
                    language == session.language &&
                    roomName == session.roomName &&
                    location == session.location &&
                    track == session.track &&
                    recordingOptOut == session.recordingOptOut &&
                    dayIndex == session.dayIndex &&
                    dateUTC == session.dateUTC &&
                    duration == session.duration
        }

        /**
         * Intentionally omit volatile properties such as [SessionNetworkModel.hasAlarm],
         * [SessionNetworkModel.isFavorite] which are only relevant for the UI layer.
         * Also omit change flags such as [SessionNetworkModel.changedIsNew].
         *
         * Once [SessionNetworkModel] is converted into a Kotlin data class and its properties
         * are separated this function can be replaced by an equals comparison.
         */
        private fun SessionNetworkModel.equalsContentWise(session: SessionNetworkModel): Boolean {
            return equalsInNoteworthyProperties(session) &&
                    url == session.url &&
                    dateText == session.dateText &&
                    dateUTC == session.dateUTC &&
                    timeZoneOffset == session.timeZoneOffset &&
                    type == session.type &&
                    slug == session.slug &&
                    abstractt == session.abstractt &&
                    description == session.description &&
                    audioChannels == session.audioChannels &&
                    links == session.links &&
                    recordingLicense == session.recordingLicense
        }

    }

}
