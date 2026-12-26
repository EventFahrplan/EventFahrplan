package nerd.tuxmobil.fahrplan.congress.hub

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import java.io.IOException
import java.util.UUID
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

internal class HubFavoritesApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build(),
    url: String = BuildConfig.HUB_FAVORITES_API_URL,
) {
    private val url = requireHubHttpsUrl(url)
    private val adapter = Moshi.Builder().build().adapter(HubEventsPage::class.java)

    fun fetch(token: String): Set<String> {
        val eventIds = mutableSetOf<String>()
        var pageNumber = 1
        var expectedTotal: Int? = null
        var expectedPageSize: Int? = null
        while (true) {
            val pageUrl = url.newBuilder()
                .addQueryParameter("favorited", "true")
                .addQueryParameter("pageSize", "100")
                .addQueryParameter("page", pageNumber.toString())
                .build()
            val request = Request.Builder()
                .url(pageUrl)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .build()
            val page = client.newCall(request).execute().use { response ->
                if (response.code == 401 || response.code == 403) throw HubAuthenticationException()
                if (!response.isSuccessful) throw IOException("Hub request failed: HTTP ${response.code}")
                val body = response.body
                try {
                    adapter.fromJson(body.source()) ?: throw IOException("Empty Hub response")
                } catch (exception: JsonDataException) {
                    throw IOException("Invalid Hub response", exception)
                }
            }
            val pagination = page.pagination
            if (pagination.page != pageNumber || pagination.pageSize !in 1..100 || pagination.total < 0 ||
                (expectedTotal != null && expectedTotal != pagination.total) ||
                (expectedPageSize != null && expectedPageSize != pagination.pageSize)
            ) {
                throw IOException("Invalid Hub pagination")
            }
            expectedTotal = pagination.total
            expectedPageSize = pagination.pageSize
            val offset = (pageNumber.toLong() - 1) * pagination.pageSize
            val expectedCount = (pagination.total.toLong() - offset).coerceIn(0, pagination.pageSize.toLong()).toInt()
            if (page.data.size != expectedCount) throw IOException("Incomplete Hub favorites page")
            for (event in page.data) {
                val id = try {
                    UUID.fromString(event.id).toString()
                } catch (exception: IllegalArgumentException) {
                    throw IOException("Invalid Hub event ID", exception)
                }
                if (!id.equals(event.id, ignoreCase = true)) throw IOException("Invalid Hub event ID")
                if (!eventIds.add(id)) throw IOException("Duplicate Hub event ID")
            }
            if (offset + page.data.size >= pagination.total) return eventIds
            pageNumber++
        }
    }
}

internal fun requireHubHttpsUrl(value: String): HttpUrl = value.toHttpUrl().also { url ->
    require(url.isHttps && url.username.isEmpty() && url.password.isEmpty() && url.fragment == null) {
        "Hub URL must use HTTPS and must not contain credentials or a fragment"
    }
}

internal class HubAuthenticationException : IOException("Hub authentication failed")

@JsonClass(generateAdapter = true)
internal data class HubEventsPage(val data: List<HubEvent>, val pagination: HubPagination)

@JsonClass(generateAdapter = true)
internal data class HubEvent(val id: String)

@JsonClass(generateAdapter = true)
internal data class HubPagination(
    @param:Json(name = "page_size") val pageSize: Int,
    val page: Int,
    val total: Int,
)
