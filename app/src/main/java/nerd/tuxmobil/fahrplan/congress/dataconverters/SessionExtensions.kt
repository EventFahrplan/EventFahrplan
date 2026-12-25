@file:JvmName("SessionExtensions")

package nerd.tuxmobil.fahrplan.congress.dataconverters

import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.SPEAKER_NAMES_DELIMITER
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import nerd.tuxmobil.fahrplan.congress.models.DateInfo
import nerd.tuxmobil.fahrplan.congress.models.Room
import nerd.tuxmobil.fahrplan.congress.schedule.TrackBackgrounds
import org.threeten.bp.ZoneOffset
import info.metadude.android.eventfahrplan.database.models.Favorite as FavoriteDatabaseModel
import info.metadude.android.eventfahrplan.database.models.Session as SessionDatabaseModel
import info.metadude.android.eventfahrplan.network.models.Session as SessionNetworkModel
import nerd.tuxmobil.fahrplan.congress.models.Session as SessionAppModel

fun SessionNetworkModel.shiftRoomIndexOnDays(dayIndices: Set<Int>) =
    if (dayIndex in dayIndices) {
        copy(roomIndex = roomIndex + 1)
    } else {
        this
    }

fun SessionAppModel.toRoom() = Room(identifier = roomIdentifier, name = roomName)

fun SessionDatabaseModel.toDateInfo(): DateInfo = DateInfo(dayIndex, Moment.parseDate(dateText))

fun SessionAppModel.toFavoriteDatabaseModel() = FavoriteDatabaseModel(
        sessionId = sessionId,
        isFavorite = isFavorite
)

fun SessionDatabaseModel.toSessionAppModel(): SessionAppModel {
    return SessionAppModel(
        sessionId = sessionId,
        abstractt = abstractt,
        audioChannels = audioChannels.map { it.toAudioChannelAppModel() },
        dateText = dateText,
        dateUTC = dateUTC,
        dayIndex = dayIndex,
        description = description,
        duration = duration, // minutes
        feedbackUrl = feedbackUrl,
        hasAlarm = hasAlarm,
        language = language,
        links = links,
        location = location?.toLocationAppModel(),
        isFavorite = isFavorite,
        recordingLicense = recordingLicense,
        recordingOptOut = recordingOptOut,
        roomName = roomName,
        roomIdentifier = roomIdentifier,
        roomIndex = roomIndex,
        slug = slug,
        speakers = createSpeakersList(speakers),
        startTime = startTime, // minutes since day start
        subtitle = subtitle,
        timeZoneOffset = timeZoneOffset?.let { ZoneOffset.ofTotalSeconds(it) },
        title = title,
        track = track,
        type = type,
        url = url,

        changedDayIndex = changedDayIndex,
        changedDuration = changedDuration,
        changedIsCanceled = changedIsCanceled,
        changedIsNew = changedIsNew,
        changedLanguage = changedLanguage,
        changedRecordingOptOut = changedRecordingOptOut,
        changedRoomName = changedRoomName,
        changedSpeakers = changedSpeakers,
        changedDateUtc = changedDateUtc,
        changedSubtitle = changedSubtitle,
        changedTitle = changedTitle,
        changedTrack = changedTrack,
    )
}

fun SessionDatabaseModel.toSessionNetworkModel(): SessionNetworkModel {
    return SessionNetworkModel(
        sessionId = sessionId,
        sessionGuid = sessionGuid,
        abstractt = abstractt,
        audioChannels = audioChannels.map { it.toAudioChannelNetworkModel() },
        dateText = dateText,
        dateUTC = dateUTC,
        dayIndex = dayIndex,
        description = description,
        duration = duration, // minutes
        feedbackUrl = feedbackUrl,
        hasAlarm = hasAlarm,
        language = language,
        links = links,
        location = location?.toLocationNetworkModel(),
        isFavorite = isFavorite,
        recordingLicense = recordingLicense,
        recordingOptOut = recordingOptOut,
        roomName = roomName,
        roomGuid = roomIdentifier,
        roomIndex = roomIndex,
        slug = slug,
        speakers = speakers,
        startTime = startTime, // minutes since day start
        subtitle = subtitle,
        timeZoneOffset = timeZoneOffset,
        title = title,
        track = track,
        type = type,
        url = url,

        changedDayIndex = changedDayIndex,
        changedDuration = changedDuration,
        changedIsCanceled = changedIsCanceled,
        changedIsNew = changedIsNew,
        changedLanguage = changedLanguage,
        changedRecordingOptOut = changedRecordingOptOut,
        changedRoomName = changedRoomName,
        changedSpeakers = changedSpeakers,
        changedDateUtc = changedDateUtc,
        changedSubtitle = changedSubtitle,
        changedTitle = changedTitle,
        changedTrack = changedTrack,
    )
}

fun SessionNetworkModel.toSessionDatabaseModel(): SessionDatabaseModel {
    return SessionDatabaseModel(
        sessionId = sessionId,
        sessionGuid = sessionGuid,
        abstractt = abstractt,
        audioChannels = audioChannels.map { it.toAudioChannelDatabaseModel() },
        dateText = dateText,
        dateUTC = dateUTC,
        dayIndex = dayIndex,
        description = description,
        duration = duration, // minutes
        feedbackUrl = feedbackUrl,
        hasAlarm = hasAlarm,
        language = language,
        links = links,
        location = location?.toLocationDatabaseModel(),
        isFavorite = isFavorite,
        recordingLicense = recordingLicense,
        recordingOptOut = recordingOptOut,
        roomName = roomName,
        roomIdentifier = roomGuid,
        roomIndex = roomIndex,
        slug = slug,
        speakers = speakers,
        startTime = startTime, // minutes since day start
        subtitle = subtitle,
        timeZoneOffset = timeZoneOffset,
        title = title,
        track = track,
        type = type,
        url = url,

        changedDayIndex = changedDayIndex,
        changedDuration = changedDuration,
        changedIsCanceled = changedIsCanceled,
        changedIsNew = changedIsNew,
        changedLanguage = changedLanguage,
        changedRecordingOptOut = changedRecordingOptOut,
        changedRoomName = changedRoomName,
        changedSpeakers = changedSpeakers,
        changedDateUtc = changedDateUtc,
        changedSubtitle = changedSubtitle,
        changedTitle = changedTitle,
        changedTrack = changedTrack,
    )
}

/**
 * Rewrites certain properties of a session to make its rendering more pleasant and to reduce
 * visual clutter. This is accomplished by removing duplicate information, moving content to more
 * appropriate properties, and normalizing properties. To visually guide users, a common color
 * scheme is used for similar sessions. This is achieved by customizing related track names. Colors
 * are derived from track names, see [TrackBackgrounds].
 */
fun SessionNetworkModel.sanitize(): SessionNetworkModel {
    var tempTitle = title
    var tempSubtitle = subtitle
    var tempAbstract = abstractt
    var tempDescription = description
    var tempTrack = track
    var tempLanguage = language
    if (tempTitle.isEmpty() && tempSubtitle.isNotEmpty()) {
        tempTitle = tempSubtitle
        tempSubtitle = ""
    }
    if (tempTitle == tempSubtitle) {
        tempSubtitle = ""
    }
    if (tempAbstract == tempTitle) {
        tempAbstract = ""
    }
    if (tempAbstract == tempDescription) {
        tempAbstract = ""
    }
    if (tempDescription.startsWith(tempAbstract)) {
        tempDescription = tempDescription
            .substring(tempAbstract.length)
    }
    if (tempDescription.startsWith("**$tempAbstract**")) {
        tempDescription = tempDescription
            .substring("**$tempAbstract**".length)
    }
    if (tempDescription.startsWith("**$tempTitle**")) {
        tempDescription = tempDescription
            .substring("**$tempTitle**".length)
    }
    if (speakers == tempSubtitle) {
        tempSubtitle = ""
    }
    if (tempDescription.isEmpty()) {
        tempDescription = tempAbstract
        tempAbstract = ""
    }
    if (tempLanguage.isNotEmpty()) {
        tempLanguage = tempLanguage.lowercase()
    }
    if (("Sendezentrum-Bühne" == tempTrack || "Sendezentrum Bühne" == tempTrack || "xHain Berlin" == tempTrack) && type.isNotEmpty()) {
        tempTrack = type
    }
    if ("classics" == roomName && "Other" == type && tempTrack.isEmpty()) {
        tempTrack = "Classics"
    }
    if ("rC3 Lounge" == roomName) {
        tempTrack = "Music"
    }
    if (tempTrack.isEmpty() && type.isNotEmpty()) {
        tempTrack = type
    }
    return this.copy(
        title = tempTitle.trim(),
        subtitle = tempSubtitle.trim(),
        abstractt = tempAbstract.trim(),
        description = tempDescription.trim(),
        track = tempTrack.trim(),
        language = tempLanguage.trim(),
    )
}

private fun createSpeakersList(speakers: String): List<String> {
    return if (speakers.isEmpty()) emptyList() else speakers.split(SPEAKER_NAMES_DELIMITER).map { it.trim() }
}
