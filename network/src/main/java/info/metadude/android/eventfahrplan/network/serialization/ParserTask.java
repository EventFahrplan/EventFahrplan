package info.metadude.android.eventfahrplan.network.serialization;

import static info.metadude.android.eventfahrplan.commons.contracts.Delimiters.SPEAKER_NAMES_DELIMITER;

import android.os.AsyncTask;
import android.util.Xml;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import info.metadude.android.eventfahrplan.commons.logging.Logging;
import info.metadude.android.eventfahrplan.commons.schedule.AudioChannel;
import info.metadude.android.eventfahrplan.commons.schedule.SessionLinks;
import info.metadude.android.eventfahrplan.commons.temporal.Duration;
import info.metadude.android.eventfahrplan.network.models.HttpHeader;
import info.metadude.android.eventfahrplan.network.models.Meta;
import info.metadude.android.eventfahrplan.network.models.ScheduleGenerator;
import info.metadude.android.eventfahrplan.network.models.Session;
import info.metadude.android.eventfahrplan.network.serialization.exceptions.MissingXmlAttributeException;
import info.metadude.android.eventfahrplan.network.temporal.DateParser;
import info.metadude.android.eventfahrplan.network.temporal.DurationParser;
import info.metadude.android.eventfahrplan.network.validation.DateFieldValidation;

public class ParserTask extends AsyncTask<String, Void, Boolean> {

    private static final String LOG_TAG = "ParserTask";

    @NonNull
    private final Logging logging;

    private final boolean useLegacySessionId;

    @VisibleForTesting
    @NonNull
    public List<Session> sessions;

    @VisibleForTesting
    @NonNull
    public Meta meta;

    @NonNull
    private FahrplanParser.OnParseCompleteListener listener;

    private boolean completed;

    private boolean isSuccess;

    public ParserTask(
            @NonNull Logging logging,
            boolean useLegacySessionId,
            @NonNull FahrplanParser.OnParseCompleteListener listener
    ) {
        this.logging = logging;
        this.useLegacySessionId = useLegacySessionId;
        this.listener = listener;
        this.completed = false;
    }

    public void setListener(@NonNull FahrplanParser.OnParseCompleteListener listener) {
        this.listener = listener;

        if (completed) {
            notifyActivity();
        }
    }

    @Override
    protected Boolean doInBackground(String... args) {
        boolean parsingSuccessful = parseFahrplan(args[0], args[1], args[2]);
        if (parsingSuccessful) {
            DateFieldValidation dateFieldValidation = new DateFieldValidation(logging);
            dateFieldValidation.validate(sessions);
            dateFieldValidation.printValidationErrors();
            // TODO Clear database on validation failure.
        }
        return parsingSuccessful;
    }

    private void notifyActivity() {
        if (isSuccess) {
            listener.onUpdateMeta(meta);
            listener.onUpdateSessions(sessions);
        }
        listener.onParseDone(isSuccess, meta.getVersion());
        completed = false;
    }

    protected void onPostExecute(Boolean isSuccess) {
        completed = true;
        this.isSuccess = isSuccess;
        notifyActivity();
    }

    @VisibleForTesting
    public Boolean parseFahrplan(String fahrplan, String eTag, String lastModified) {
        XmlPullParser parser = Xml.newPullParser();
        try {
            parser.setInput(new StringReader(fahrplan));
            int eventType = parser.getEventType();
            boolean done = false;
            int numdays = 0;
            String roomName = null;
            String audioBaseUrl = null;
            String roomGuid = "";
            int dayIndex = 0;
            String dateText = "";
            Set<String> uniqueDateTexts = new HashSet<>();
            int roomIndex = 0;
            int roomMapIndex = 0;
            boolean scheduleComplete = false;
            Map<String, Integer> roomIndexByRoomName = new HashMap<>();
            while (eventType != XmlPullParser.END_DOCUMENT && !done && !isCancelled()) {
                String name;
                switch (eventType) {
                    case XmlPullParser.START_DOCUMENT:
                        sessions = new ArrayList<>();
                        meta = new Meta();
                        meta.setHttpHeader(new HttpHeader(eTag, lastModified));
                        break;
                    case XmlPullParser.END_TAG:
                        name = parser.getName();
                        if (name.equals("schedule")) {
                            scheduleComplete = true;
                        }
                        break;
                    case XmlPullParser.START_TAG:
                        name = parser.getName();
                        if (name.equalsIgnoreCase("generator")) {
                            parseGenerator(parser);
                        }
                        if (name.equals("version")) {
                            parser.next();
                            meta.setVersion(XmlPullParsers.getSanitizedText(parser));
                        }
                        if (name.equals("day")) {
                            String index = parser.getAttributeValue(null, "index");
                            dayIndex = Integer.parseInt(index);
                            dateText = parser.getAttributeValue(null, "date");
                            uniqueDateTexts.add(dateText);
                            String end = parser.getAttributeValue(null, "end");
                            if (end == null) {
                                throw new MissingXmlAttributeException("day", "end");
                            }
                            if (dayIndex > numdays) {
                                numdays = dayIndex;
                            }
                        }
                        if (name.equals("room")) {
                            roomName = parser.getAttributeValue(null, "name");
                            if (roomIndexByRoomName.containsKey(roomName)) {
                                roomMapIndex = getOrDefault(roomIndexByRoomName, roomName, 0);
                            } else {
                                roomIndexByRoomName.put(roomName, roomIndex);
                                roomMapIndex = roomIndex;
                                roomIndex++;
                            }
                            roomGuid = XmlPullParsers.getSanitizedGuidAttributeNullableValue(parser, "guid");
                        }
                        if (name.equalsIgnoreCase("event")) {
                            parseEvent(parser, dayIndex, roomMapIndex, roomName, roomGuid, dateText, audioBaseUrl);
                        } else if (name.equalsIgnoreCase("conference")) {
                            audioBaseUrl = parseConference(parser);
                        }
                        break;
                }
                eventType = parser.next();
            }
            if (!scheduleComplete) {
                return false;
            }
            if (isCancelled()) {
                return false;
            }
            if (uniqueDateTexts.size() != numdays) {
                logging.e(LOG_TAG, "Count of dateTexts " + uniqueDateTexts + " and numdays " + numdays + " mismatch.");
            }
            meta.setNumDays(numdays);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void parseGenerator(XmlPullParser parser) {
        String name = XmlPullParsers.getSanitizedAttributeNullableValue(parser, "name");
        String version = XmlPullParsers.getSanitizedAttributeNullableValue(parser, "version");
        meta.setScheduleGenerator(new ScheduleGenerator(name, version));
    }

    private String parseConference(XmlPullParser parser) throws IOException, XmlPullParserException {
        String audioBaseUrl = null;
        int conferenceDepth = parser.getDepth();
        boolean inLinks = false;
        String name;
        int eventType;
        boolean confDone = false;
        eventType = parser.next();
        while (eventType != XmlPullParser.END_DOCUMENT && !confDone) {
            switch (eventType) {
                case XmlPullParser.END_TAG:
                    name = parser.getName();
                    if (name.equals("links")) {
                        inLinks = false;
                    } else if (name.equals("conference")) {
                        confDone = true;
                    }
                    break;
                case XmlPullParser.START_TAG:
                    name = parser.getName();
                    if (name.equals("subtitle")) {
                        parser.next();
                        meta.setSubtitle(XmlPullParsers.getSanitizedText(parser));
                    }
                    if (name.equals("title")) {
                        parser.next();
                        meta.setTitle(XmlPullParsers.getSanitizedText(parser));
                    }
                    if (name.equals("release")) {
                        parser.next();
                        meta.setVersion(XmlPullParsers.getSanitizedText(parser));
                    }
                    if (name.equals("links") && parser.getDepth() == conferenceDepth + 1) {
                        inLinks = true;
                    }
                    if (inLinks && name.equals("link") && parser.getDepth() == conferenceDepth + 2 && audioBaseUrl == null
                            && "interpretation".equals(parser.getAttributeValue(null, "type"))) {
                        audioBaseUrl = parser.getAttributeValue(null, "href");
                    }
                    if (name.equals("time_zone_name")) {
                        parser.next();
                        meta.setTimeZoneName(XmlPullParsers.getSanitizedText(parser));
                    }
                    break;
            }
            if (confDone) {
                break;
            }
            eventType = parser.next();
        }
        return audioBaseUrl;
    }

    private void parseEvent(
            XmlPullParser parser,
            int dayIndex,
            int roomMapIndex,
            String roomName,
            String roomGuid,
            String dateText,
            String audioBaseUrl
    ) throws IOException, XmlPullParserException {
        int eventDepth = parser.getDepth();
        boolean inAudio = false;
        List<AudioChannel> channels = new ArrayList<>();
        String name;
        int eventType;
        String id = XmlPullParsers.getSanitizedAttributeNullableValue(parser, "id");
        String guid = XmlPullParsers.getSanitizedGuidAttributeNullableValue(parser, "guid");
        String sessionId = useLegacySessionId ? id : guid;
        if (sessionId == null) {
            throw new MissingXmlAttributeException("event", useLegacySessionId ? "id" : "guid");
        }
        Session session = new Session();
        session.setSessionId(sessionId);
        session.setSessionGuid(guid);
        session.setDayIndex(dayIndex);
        session.setRoomName(roomName != null ? roomName : "");
        session.setRoomGuid(roomGuid != null ? roomGuid : "");
        session.setDateText(dateText);
        session.setRoomIndex(roomMapIndex);
        eventType = parser.next();
        boolean isSessionDone = false;
        while (eventType != XmlPullParser.END_DOCUMENT && !isSessionDone && !isCancelled()) {
            switch (eventType) {
                case XmlPullParser.END_TAG:
                    name = parser.getName();
                    if (name.equals("audio")) {
                        inAudio = false;
                    } else if (name.equals("event")) {
                        session.setAudioBaseUrl(audioBaseUrl);
                        session.setAudioChannels(channels);
                        sessions.add(session);
                        isSessionDone = true;
                    }
                    break;
                case XmlPullParser.START_TAG:
                    name = parser.getName();
                    //noinspection IfCanBeSwitch
                    if (name.equals("title")) {
                        parser.next();
                        session.setTitle(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("subtitle")) {
                        parser.next();
                        session.setSubtitle(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("slug")) {
                        parser.next();
                        session.setSlug(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("feedback_url")) {
                        parser.next();
                        session.setFeedbackUrl(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("url")) {
                        parser.next();
                        session.setUrl(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("track")) {
                        parser.next();
                        session.setTrack(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("type")) {
                        parser.next();
                        session.setType(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("language")) {
                        parser.next();
                        session.setLanguage(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("abstract")) {
                        parser.next();
                        session.setAbstractt(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("description")) {
                        parser.next();
                        session.setDescription(XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("person")) {
                        parser.next();
                        String separator = session.getSpeakers().isEmpty() ? "" : SPEAKER_NAMES_DELIMITER;
                        session.setSpeakers(session.getSpeakers() + separator + XmlPullParsers.getSanitizedText(parser));
                    } else if (name.equals("link")) {
                        String href = parser.getAttributeValue(null, "href");
                        parser.next();
                        String urlName = XmlPullParsers.getSanitizedText(parser);
                        session.setLinks(SessionLinks.appendMarkdownLink(session.getLinks(), urlName, href));
                    } else if (name.equals("start")) {
                        parser.next();
                        session.setStartTime(DateParser.getMinutes(XmlPullParsers.getSanitizedText(parser)));
                    } else if (name.equals("duration")) {
                        parser.next();
                        Duration minutes = DurationParser.getMinutes(XmlPullParsers.getSanitizedText(parser));
                        session.setDuration(minutes);
                    } else if (name.equals("date")) {
                        parser.next();
                        String sanitizedText = XmlPullParsers.getSanitizedText(parser);
                        session.setDateUTC(DateParser.getDateTime(sanitizedText));
                        session.setTimeZoneOffset(info.metadude.android.eventfahrplan.commons.temporal.DateParser.parseTimeZoneOffset(sanitizedText));
                    } else if (name.equals("audio") && parser.getDepth() == eventDepth + 1) {
                        inAudio = true;
                    } else if (inAudio && name.equals("channel") && parser.getDepth() == eventDepth + 2) {
                        String channelType = parser.getAttributeValue(null, "type");
                        String ref = parser.getAttributeValue(null, "ref");
                        String language = parser.getAttributeValue(null, "language");
                        if ("original".equals(channelType)) {
                            channels.add(new AudioChannel(AudioChannel.Type.ORIGINAL, ref, language));
                        } else if ("interpretation".equals(channelType) && ref != null && language != null) {
                            channels.add(new AudioChannel(AudioChannel.Type.INTERPRETATION, ref, language));
                        }
                    } else if (name.equals("recording")) {
                        eventType = parser.next();
                        boolean recordingDone = false;
                        while (eventType != XmlPullParser.END_DOCUMENT && !recordingDone && !isCancelled()) {
                            switch (eventType) {
                                case XmlPullParser.END_TAG:
                                    name = parser.getName();
                                    if (name.equals("recording")) {
                                        recordingDone = true;
                                    }
                                    break;
                                case XmlPullParser.START_TAG:
                                    name = parser.getName();
                                    if (name.equals("license")) {
                                        parser.next();
                                        session.setRecordingLicense(XmlPullParsers.getSanitizedText(parser));
                                    } else if (name.equals("optout")) {
                                        parser.next();
                                        session.setRecordingOptOut(Boolean.parseBoolean(XmlPullParsers.getSanitizedText(parser)));
                                    }
                                    break;
                            }
                            if (recordingDone) {
                                break;
                            }
                            eventType = parser.next();
                        }
                    }
                    break;
            }
            if (isSessionDone) {
                break;
            }
            eventType = parser.next();
        }
    }

    /**
     * @noinspection SameParameterValue
     */
    private static <K, V> V getOrDefault(
            @NonNull Map<K, V> map,
            @NonNull K key,
            @NonNull V defaultValue) {
        return map.containsKey(key) ? map.get(key) : defaultValue;
    }

}
