package nerd.tuxmobil.fahrplan.congress.commons

import nerd.tuxmobil.fahrplan.congress.utils.ScheduleFileFormat
import nerd.tuxmobil.fahrplan.congress.utils.ServerBackendType

interface BuildConfigProvision {
    val packageName: String
    val versionName: String
    val versionCode: Int
    val eventPostalAddress: String
    val eventWebsiteUrl: String
    val showAppDisclaimer: Boolean
    val translationPlatformUrl: String
    val sourceCodeUrl: String
    val issuesUrl: String
    val fDroidUrl: String
    val googlePlayUrl: String
    val dataPrivacyStatementDeUrl: String
    val enableFosdemRoomStates: Boolean
    val fosdemRoomStatesUrl: String
    val scheduleUrl: String
    val scheduleFileFormat: ScheduleFileFormat
    val serverBackendType: ServerBackendType
    val enableEngelsystemShifts: Boolean
    val enableChaosflixExport: Boolean
    val useLegacySessionIdInsteadOfGuid: Boolean
}
