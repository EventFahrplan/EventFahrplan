package nerd.tuxmobil.fahrplan.congress.favorites

import nerd.tuxmobil.fahrplan.congress.hub.HubImportResult

sealed interface FavoritesEffect {
    data class NavigateTo(val destination: FavoritesDestination): FavoritesEffect
    data class NavigateToSession(val sessionId: String): FavoritesEffect
    data class ShareSimple(val formattedSessions: String) : FavoritesEffect
    data class ShareJson(val formattedSessions: String) : FavoritesEffect
    data object HubAuthenticationFailed : FavoritesEffect
    data object HubImportFailed : FavoritesEffect
    data class HubImported(val result: HubImportResult) : FavoritesEffect
}
