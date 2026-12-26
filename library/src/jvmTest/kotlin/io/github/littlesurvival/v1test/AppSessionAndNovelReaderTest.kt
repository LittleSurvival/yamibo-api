package io.github.littlesurvival.v1test

import com.sun.net.httpserver.HttpServer
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.ContentState
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.response.SessionResponse
import io.github.littlesurvival.dto.response.UnreadFlags
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.ktor.http.parseQueryString
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Guest and novel fixtures are local plugin HTTP captures. The member token is synthetic. */
class AppSessionAndNovelReaderTest {
    @Test
    fun sessionUsesCookiesAndDecodesOnlyTheCurrentAccount(): Unit = runBlocking {
        withServer({ request -> saved(if (request.cookie == null) "app-session-guest" else "app-session-member") }) { client, requests ->
            val guest = assertIs<YamiboResult.Success<SessionResponse>>(client.home.spacecp.appsession.get()).value
            assertEquals(SessionResponse(null, null, UnreadFlags(pm = false, notice = false)), guest)
            val path = "/v1/home.php"
            val parameters = mapOf("mod" to listOf("spacecp"), "ac" to listOf("appsession"))
            assertEquals(Request("GET", path, parameters, null, ""), requests.remove())

            client.setCookie("auth=synthetic")
            val member = assertIs<YamiboResult.Success<SessionResponse>>(client.home.spacecp.appsession.get()).value
            assertEquals(User(UserId(42), "小說讀者"), member.user)
            assertEquals(FormHash("a1b2c3d4"), member.formHash)
            assertEquals(UnreadFlags(pm = true, notice = false), member.unread)
            assertEquals(Request("GET", path, parameters, "auth=synthetic", ""), requests.remove())
        }
    }

    @Test
    fun readerUsesServerAuthorSelectionAndDecodesNativeHtmlPage(): Unit = runBlocking {
        withServer({ saved("viewthread-read-html") }) { client, requests ->
            val threadId = ThreadId(184)
            val result = assertIs<YamiboResult.Success<ThreadPage>>(client.forum.viewthread.read(ReaderQuery(threadId))).value
            val parameters = mapOf(
                "mod" to listOf("viewthread"), "mode" to listOf("read"), "tid" to listOf("184"),
                "page" to listOf("1"), "ordertype" to listOf("0"),
            )
            assertEquals(Request("GET", "/v1/forum.php", parameters, null, ""), requests.remove())
            assertEquals(threadId, result.thread.tid)
            assertEquals(result.thread.author.uid, result.pagination.authorId)
            assertEquals(0, result.pagination.orderType)
            assertEquals(2, result.pagination.totalPages)
            assertEquals(listOf(1, 2, 3), result.posts.map { it.number })
            assertEquals(listOf(1, 3, 4), result.posts.map { it.floor })
            assertEquals(result.thread.author.uid, result.posts[1].author.uid)
            assertNull(result.pagination.postId)
            assertNull(result.posts.last().rateBlock.score)
            assertFalse(result.posts.last().permissions.canReply)
            assertEquals("READ_OWNER_FIRST <strong>formatted</strong>", result.posts.first().contentHtml)
            assertEquals("2026-12-02 20:09:30", result.posts.first().timeCreate.text)
            assertEquals(1796213370L, result.posts.first().timeCreate.epoch)
            assertFalse(result.posts.last().contentVisible)
            assertEquals(ContentState.PasswordLocked, result.posts.last().contentState)

            assertFailsWith<IllegalArgumentException> { client.forum.viewthread.read(ReaderQuery(ThreadId(0))) }
            assertFailsWith<IllegalArgumentException> { client.forum.viewthread.read(ReaderQuery(threadId, page = 0)) }
            assertEquals(0, requests.size)
        }
    }

    @Test
    fun reverseReaderKeepsTheOpeningPostAndServerReplyOrder(): Unit = runBlocking {
        val envelope = Json.parseToJsonElement(saved("viewthread-read-html")).jsonObject
        val data = envelope.getValue("data").jsonObject
        val posts = data.getValue("posts").jsonArray
        // In reverse mode the first post is extra. These two replies fill a single page.
        val pagination = JsonObject(data.getValue("pagination").jsonObject + mapOf(
            "order_type" to JsonPrimitive(1), "page_size" to JsonPrimitive(2),
            "total_posts" to JsonPrimitive(3), "total_pages" to JsonPrimitive(1),
        ))
        val reversed = JsonObject(data + mapOf(
            "pagination" to pagination,
            "posts" to JsonArray(listOf(posts.first()) + posts.drop(1).reversed()),
        ))
        val body = JsonObject(envelope + ("data" to reversed)).toString()
        withServer({ body }) { client, requests ->
            val result = assertIs<YamiboResult.Success<ThreadPage>>(
                client.forum.viewthread.read(ReaderQuery(ThreadId(184), reverse = true)),
            ).value
            val parameters = mapOf(
                "mod" to listOf("viewthread"), "mode" to listOf("read"), "tid" to listOf("184"),
                "page" to listOf("1"), "ordertype" to listOf("1"),
            )
            assertEquals(Request("GET", "/v1/forum.php", parameters, null, ""), requests.remove())
            assertEquals(1, result.pagination.orderType)
            assertEquals(2, result.pagination.pageSize)
            assertEquals(3, result.pagination.totalPosts)
            assertEquals(1, result.pagination.totalPages)
            assertEquals(listOf(1, 3, 2), result.posts.map { it.number })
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
