package nerd.tuxmobil.fahrplan.congress.dataconverters.schedulev2

import androidx.annotation.VisibleForTesting
import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.LANGUAGE_DELIMITER
import info.metadude.android.eventfahrplan.commons.contracts.Delimiters.TRANSLATIONS_DELIMITER
import info.metadude.android.eventfahrplan.commons.extensions.sanitize
import info.metadude.android.eventfahrplan.commons.temporal.Duration
import info.metadude.android.eventfahrplan.commons.temporal.Moment
import info.metadude.android.eventfahrplan.network.models.AudioChannel
import info.metadude.android.eventfahrplan.network.models.AudioChannel.Type.AUDIO_STREAM
import info.metadude.android.eventfahrplan.network.models.AudioChannel.Type.INTERPRETATION
import info.metadude.kotlin.library.schedule.v2.models.Day
import info.metadude.kotlin.library.schedule.v2.models.Event
import info.metadude.kotlin.library.schedule.v2.models.EventFlag
import info.metadude.kotlin.library.schedule.v2.models.EventFlag.DO_NOT_RECORD
import info.metadude.kotlin.library.schedule.v2.models.EventFlag.RECORDED
import info.metadude.kotlin.library.schedule.v2.models.LocalizableString
import info.metadude.kotlin.library.schedule.v2.models.LocalizableString.Text
import info.metadude.kotlin.library.schedule.v2.models.LocalizableString.Translations
import info.metadude.kotlin.library.schedule.v2.models.Location
import info.metadude.kotlin.library.schedule.v2.models.MetaEvent
import info.metadude.kotlin.library.schedule.v2.models.PlannedEvent
import info.metadude.kotlin.library.schedule.v2.models.RecordingMode
import info.metadude.kotlin.library.schedule.v2.models.RecordingMode.RECORD_BY_DEFAULT
import info.metadude.kotlin.library.schedule.v2.models.RecordingMode.RECORDING_FORBIDDEN
import info.metadude.kotlin.library.schedule.v2.models.Reference
import info.metadude.kotlin.library.schedule.v2.models.ReferenceType
import info.metadude.kotlin.library.schedule.v2.models.Room
import info.metadude.kotlin.library.schedule.v2.models.ScheduledEvent
import org.threeten.bp.OffsetDateTime
import org.threeten.bp.temporal.ChronoField
import java.net.URI
import info.metadude.android.eventfahrplan.network.models.Location as LocationNetworkModel
import info.metadude.android.eventfahrplan.network.models.Session as SessionNetworkModel

internal fun Event.toSessionNetworkModel(
    day: Day,
    room: Room?,
    roomIndex: Int,
    trackName: String,
): SessionNetworkModel = when (this) {
    is MetaEvent -> toSessionNetworkModel()
    is PlannedEvent -> toSessionNetworkModel()
    is ScheduledEvent -> toSessionNetworkModel(
        day = day,
        room = room,
        roomIndex = roomIndex,
        trackName = trackName,
    )
}

private fun Event.toSessionNetworkModel() = SessionNetworkModel(
    sessionId = guid.toString(),
    sessionGuid = guid.toString(),
)

private fun ScheduledEvent.toSessionNetworkModel(
    day: Day,
    room: Room?,
    roomIndex: Int,
    trackName: String,
) = SessionNetworkModel(
    sessionId = guid.toString(),
    sessionGuid = guid.toString(),
    abstractt = abstractText?.value.sanitize(),
    audioChannels = getAudioChannels(),
    dateText = day.date.toString(),
    dateUTC = start.toInstant().toEpochMilli(),
    dayIndex = day.index,
    description = description?.value.sanitize(),
    duration = getDuration(),
    feedbackUrl = getFeedbackUrl(),
    language = getLanguagesText(),
    links = getLinks(),
    location = location?.toLocationNetworkModel(),
    recordingOptOut = isRecordingOptOut(flags, room?.features?.recording),
    roomGuid = room?.guid?.toString().orEmpty(),
    roomIndex = roomIndex,
    roomName = room?.name.sanitize(),
    slug = slug.sanitize(),
    speakers = participants.toDelimitedSpeakersString(),
    startTime = start.getMinutesOfDay(),
    subtitle = subtitle.sanitize(),
    timeZoneOffset = start.offset.totalSeconds,
    title = title.sanitize(),
    track = trackName.sanitize(),
    type = type.toString().sanitize(),
    url = url.sanitize(),
)

private val LocalizableString.value
    get() = when (this) {
        is Text -> value
        // Translations with identical text, e.g. untranslated fallbacks, are shown once.
        // Blank translations are skipped to avoid empty paragraphs.
        is Translations -> values.values
            .map { it.sanitize() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(TRANSLATIONS_DELIMITER)
    }

private fun ScheduledEvent.getDuration(): Duration {
    val startsAt = Moment.ofEpochMilli(start.toInstant().toEpochMilli())
    val endsAt = Moment.ofEpochMilli(end.toInstant().toEpochMilli())
    return startsAt.durationUntil(endsAt)
}

private fun ScheduledEvent.getFeedbackUrl(): String? =
    links.firstOrNull { it.type == ReferenceType.FEEDBACK }?.url

private fun ScheduledEvent.getLanguagesText() = languages
    ?.map { it.sanitize() }
    ?.filter { it.isNotEmpty() }
    ?.joinToString(LANGUAGE_DELIMITER)
    .orEmpty()

private fun ReferenceType.audioType() = when (this) {
    ReferenceType.AUDIO_STREAM, ReferenceType.LIVESTREAM -> AUDIO_STREAM
    ReferenceType.INTERPRETATION -> INTERPRETATION
    else -> null
}

internal fun ScheduledEvent.getAudioChannels(): List<AudioChannel> {
    val channels = links.mapNotNull { it.toAudioChannel(languages.orEmpty()) }
        .distinct()
        .sortedBy { it.type == INTERPRETATION }
    val linkedLanguages = channels.filter { it.type == INTERPRETATION }.flatMap { it.languages }
    val announcements = interpretations.orEmpty().mapNotNull { it.languageTag() }
        .distinctBy { it.lowercase() }
        .filterNot { tag -> linkedLanguages.any { it.equals(tag, ignoreCase = true) } }
        .map { AudioChannel(INTERPRETATION, url = null, languages = listOf(it)) }
    return channels + announcements
}

internal fun Reference.toAudioChannel(spokenLanguages: List<String>): AudioChannel? {
    val channelType = type.audioType() ?: return null
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    if (uri.host == null || uri.scheme?.lowercase() !in listOf("http", "https")) return null
    val tags = if (channelType == AUDIO_STREAM && languages.isNullOrEmpty()) {
        listOfNotNull(spokenLanguages.singleOrNull()?.languageTag())
    } else {
        languages.orEmpty().mapNotNull { it.languageTag() }.distinctBy { it.lowercase() }
    }
    return AudioChannel(channelType, uri.toString(), tags, mimeType, title.sanitize().ifEmpty { null })
}

private fun String.languageTag() = trim().takeIf { tag ->
    tag.isNotEmpty() && tag.all { it.isLetterOrDigit() || it == '-' }
}

private fun ScheduledEvent.getLinks(): String {
    val references = attachments + links.filter { it.type.audioType() == null }
    return references.filter { it.type != ReferenceType.FEEDBACK }.toMarkdownLinks()
}

/**
 * Returns `null` if the location has no name. Blank optional values are dropped.
 * The [Location.sameAs] URIs are stored space-separated, therefore URIs
 * containing whitespace, which is invalid as per RFC 3986, are dropped.
 */
private fun Location.toLocationNetworkModel(): LocationNetworkModel? {
    val locationName = name.sanitize()
    if (locationName.isEmpty()) {
        return null
    }
    return LocationNetworkModel(
        name = locationName,
        address = address.sanitize().ifEmpty { null },
        geolocation = geolocation?.toString(),
        sameAs = sameAs.map { it.trim() }.filter { it.isNotEmpty() && it.none(Char::isWhitespace) },
        url = url.sanitize().ifEmpty { null },
    )
}

/**
 * Returns `true` if the event is not recorded, derived from the [eventFlags] and the [recordingMode] of the room:
 * - [DO_NOT_RECORD] (the speakers opted out) and [RECORDING_FORBIDDEN] always mean not recorded.
 * - [RECORDED] (e.g. speakers brought their own recording equipment) means recorded.
 * - Otherwise, the event is only recorded if the [recordingMode] is [RECORD_BY_DEFAULT].
 *   A `null` [recordingMode], e.g. for an event without a room, is treated as not recorded.
 *
 * See https://github.com/EventFahrplan/schedule/pull/12
 */
@VisibleForTesting
internal fun isRecordingOptOut(eventFlags: Set<EventFlag>, recordingMode: RecordingMode?) = when {
    DO_NOT_RECORD in eventFlags -> true
    recordingMode == RECORDING_FORBIDDEN -> true
    RECORDED in eventFlags -> false
    else -> recordingMode != RECORD_BY_DEFAULT
}

private fun OffsetDateTime.getMinutesOfDay() =
    Duration.ofMinutes(getLong(ChronoField.MINUTE_OF_DAY))
