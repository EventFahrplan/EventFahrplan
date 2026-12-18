package nerd.tuxmobil.fahrplan.congress.search.filters

import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.models.Session
import nerd.tuxmobil.fahrplan.congress.search.SearchFilter

/**
 * Matches sessions without a room which take place at a location.
 * They are not shown in the main schedule screen.
 */
class WithoutRoomSearchFilter : SearchFilter {
    override val label = R.string.search_filter_without_room

    override fun isMatch(session: Session, query: String): Boolean {
        return session.roomName.isEmpty() && session.roomOrLocationName.isNotEmpty()
    }
}
