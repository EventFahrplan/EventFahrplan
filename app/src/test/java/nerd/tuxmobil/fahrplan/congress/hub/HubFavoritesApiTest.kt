package nerd.tuxmobil.fahrplan.congress.hub

import com.google.common.truth.Truth.assertThat
import java.io.IOException
import java.util.UUID
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class HubFavoritesApiTest {
    private val requests = mutableListOf<Request>()
    private val responses = ArrayDeque<Pair<Int, String>>()
    private val client = mock<OkHttpClient>()
    private val api = HubFavoritesApi(client, "https://hub.example/events/")

    init {
        whenever(client.newCall(any())).thenAnswer { invocation ->
            val request = invocation.getArgument<Request>(0)
            requests.add(request)
            val (code, body) = responses.removeFirst()
            val call = mock<Call>()
            whenever(call.execute()).thenReturn(
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .message("test")
                    .code(code)
                    .body(body.toResponseBody())
                    .build()
            )
            call
        }
    }

    @Test
    fun `fetch reads all pages and passes token and filter`() {
        val ids = (1L..101L).map { UUID(0, it).toString() }
        responses.add(200 to page(ids.take(100), page = 1, total = 101))
        responses.add(200 to page(ids.drop(100), page = 2, total = 101))

        assertThat(api.fetch("example-token")).containsExactlyElementsIn(ids)
        assertThat(requests).hasSize(2)
        assertThat(requests[0].header("Authorization")).isEqualTo("Bearer example-token")
        assertThat(requests[0].url.queryParameter("favorited")).isEqualTo("true")
        assertThat(requests[1].url.queryParameter("page")).isEqualTo("2")
    }

    @Test
    fun `configured event endpoint is used for requests`() {
        responses.add(200 to page(emptyList(), page = 1, total = 0))
        val api = HubFavoritesApi(client, "https://hub.example/congress/2027/v2/events/")

        api.fetch("example-token")

        assertThat(requests.single().url.encodedPath).isEqualTo("/congress/2027/v2/events/")
    }

    @Test
    fun `rejects insecure or credential-bearing Hub URLs`() {
        assertThrows<IllegalArgumentException> { HubFavoritesApi(client, "http://hub.example/events/") }
        assertThrows<IllegalArgumentException> { HubFavoritesApi(client, "https://user@hub.example/events/") }
        assertThrows<IllegalArgumentException> { HubFavoritesApi(client, "https://hub.example/events/#fragment") }
    }

    @Test
    fun `fetch refuses to return partial results when a later page fails`() {
        responses.add(200 to page((1L..100L).map { UUID(0, it).toString() }, page = 1, total = 101))
        responses.add(500 to "{}")
        assertThrows<IOException> { api.fetch("example-token") }
    }

    @Test
    fun `fetch reports invalid or unauthorized token`() {
        responses.add(403 to "{}")
        assertThrows<HubAuthenticationException> { api.fetch("example-token") }
    }

    @Test
    fun `fetch accepts an empty favorites list`() {
        responses.add(200 to page(emptyList(), page = 1, total = 0))
        assertThat(api.fetch("example-token")).isEmpty()
    }

    @Test
    fun `fetch rejects a changed page size`() {
        responses.add(200 to page((1L..100L).map { UUID(0, it).toString() }, page = 1, total = 101))
        responses.add(200 to """{"data":[],"pagination":{"page_size":50,"page":2,"total":101}}""")
        assertThrows<IOException> { api.fetch("example-token") }
    }

    @Test
    fun `fetch rejects incomplete pages and malformed ids`() {
        responses.add(200 to page(emptyList(), page = 1, total = 1))
        assertThrows<IOException> { api.fetch("example-token") }
        responses.add(200 to page(listOf("not-a-uuid"), page = 1, total = 1))
        assertThrows<IOException> { api.fetch("example-token") }
    }

    private fun page(ids: List<String>, page: Int, total: Int): String {
        val data = ids.joinToString(",") { """{"id":"$it"}""" }
        return """{"data":[$data],"pagination":{"page_size":100,"page":$page,"total":$total}}"""
    }
}
