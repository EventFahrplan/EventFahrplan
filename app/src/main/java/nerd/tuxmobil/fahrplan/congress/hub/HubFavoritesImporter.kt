package nerd.tuxmobil.fahrplan.congress.hub

import info.metadude.android.eventfahrplan.database.models.Session
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nerd.tuxmobil.fahrplan.congress.repositories.AppRepository
import nerd.tuxmobil.fahrplan.congress.repositories.ExecutionContext

interface HubFavoritesImporter {
    suspend fun importFavorites(): HubImportResult?
}

data class HubImportResult(val added: Int, val unavailable: Int)

internal data class HubFavoritesMatch(val sessionIds: List<String>, val unavailable: Int)

internal fun matchHubFavorites(events: Set<String>, sessions: List<Session>, existing: Set<String>): HubFavoritesMatch {
    val matching = sessions.filter { it.sessionGuid?.lowercase() in events }
    val matchedIds = matching.mapNotNull { it.sessionGuid?.lowercase() }.toSet()
    return HubFavoritesMatch(
        sessionIds = matching.filter { it.sessionId !in existing }.map { it.sessionId }.distinct(),
        unavailable = (events - matchedIds).size,
    )
}

internal class DefaultHubFavoritesImporter(
    private val tokenStore: HubTokenStore,
    private val api: HubFavoritesApi,
    private val repository: AppRepository,
    private val executionContext: ExecutionContext,
) : HubFavoritesImporter {
    override suspend fun importFavorites(): HubImportResult? = importMutex.withLock {
        val result = withContext(executionContext.network) {
            val token = tokenStore.read() ?: return@withContext null
            token to api.fetch(token)
        } ?: return@withLock null
        withContext(executionContext.database) {
            tokenStore.withTokenIfUnchanged(result.first) {
                repository.importHubFavorites(result.second)
            }
        }
    }

    private companion object {
        val importMutex = Mutex()
    }
}
