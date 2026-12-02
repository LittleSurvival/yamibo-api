package io.github.littlesurvival.v1test

import com.sun.net.httpserver.HttpServer
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.home.spacecp.appsession.AppSessionResponse
import io.github.littlesurvival.rest.home.spacecp.appsession.AppSessionUnread
import io.github.littlesurvival.rest.home.spacecp.appsession.AppSessionUser
import io.github.littlesurvival.rest.model.ViewThreadResponse
import io.ktor.http.parseQueryString
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** Guest and novel fixtures are local plugin HTTP captures. The member token is synthetic. */
class AppSessionAndNovelReaderTest {
    @Test
    fun sessionUsesCookiesAndDecodesOnlyTheCurrentAccount(): Unit = runBlocking {
        withServer({ request -> saved(if (request.cookie == null) "app-session-guest" else "app-session-member") }) { client, requests ->
            val guest = assertIs<YamiboResult.Success<AppSessionResponse>>(client.home.spacecp.appsession.get()).value
            assertEquals(AppSessionResponse(null, null, AppSessionUnread(pm = false, notice = false)), guest)
            val path = "/v1/home.php"
            val parameters = mapOf("mod" to listOf("spacecp"), "ac" to listOf("appsession"))
            assertEquals(Request("GET", path, parameters, null, ""), requests.remove())

            client.setCookie("auth=synthetic")
            val member = assertIs<YamiboResult.Success<AppSessionResponse>>(client.home.spacecp.appsession.get()).value
            assertEquals(AppSessionUser(UserId(42), "小說讀者"), member.user)
            assertEquals(FormHash("a1b2c3d4"), member.formHash)
            assertEquals(AppSessionUnread(pm = true, notice = false), member.unread)
            assertEquals(Request("GET", path, parameters, "auth=synthetic", ""), requests.remove())
        }
    }

    @Test
    fun readerUsesServerAuthorSelectionAndDecodesNativeHtmlPage(): Unit = runBlocking {
        withServer({ saved("viewthread-read-html") }) { client, requests ->
            val threadId = ThreadId(184)
            val result = assertIs<YamiboResult.Success<ViewThreadResponse>>(client.forum.viewthread.read(threadId)).value
            val parameters = mapOf("mod" to listOf("viewthread"), "mode" to listOf("read"), "tid" to listOf("184"), "page" to listOf("1"))
            assertEquals(Request("GET", "/v1/forum.php", parameters, null, ""), requests.remove())
            assertEquals(threadId, result.thread.tid)
            assertEquals(result.thread.authorid, result.pagination.authorid)
            assertEquals(2, result.pagination.totalPages)
            assertEquals(listOf(1, 2, 3), result.posts.map { it.number })
            assertEquals("READ_OWNER_FIRST <strong>formatted</strong>", result.posts.first().message)
            assertEquals("2026-12-02 20:09:30", result.posts.first().dateline)
            assertEquals(1796213370L, result.posts.first().timestamp)
            assertFalse(result.posts.last().contentVisible)
            assertEquals("password_locked", result.posts.last().contentState)

            assertFailsWith<IllegalArgumentException> { client.forum.viewthread.read(ThreadId(0)) }
            assertFailsWith<IllegalArgumentException> { client.forum.viewthread.read(threadId, page = 0) }
            assertEquals(0, requests.size)
        }
    }

    private suspend fun withServer(
        response: (Request) -> String,
        block: suspend (YamiboClient, LinkedBlockingQueue<Request>) -> Unit,
    ) {
        val requests = LinkedBlockingQueue<Request>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val request = Request(
                exchange.requestMethod,
                exchange.requestURI.path,
                parseQueryString(exchange.requestURI.rawQuery.orEmpty()).entries().associate { it.key to it.value },
                exchange.requestHeaders.getFirst("Cookie"),
                exchange.requestBody.use { it.readBytes().decodeToString() },
            )
            requests.add(request)
            val bytes = response(request).encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
            exchange.close()
        }
        server.start()
        val client = YamiboClient(apiBaseUrl = "http://127.0.0.1:${server.address.port}/v1/", timeoutMillis = 5_000L)
        try {
            block(client, requests)
        } finally {
            client.close()
            server.stop(0)
        }
    }

    private fun saved(name: String) = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json"))
        .bufferedReader().use { it.readText() }

    private data class Request(
        val method: String,
        val path: String,
        val parameters: Map<String, List<String>>,
        val cookie: String?,
        val body: String,
    )
}
