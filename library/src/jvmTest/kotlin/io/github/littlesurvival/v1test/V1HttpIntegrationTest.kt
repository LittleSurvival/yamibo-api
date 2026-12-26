package io.github.littlesurvival.v1test

import com.sun.net.httpserver.HttpServer
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.ReplyPayload
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.ktor.http.parseQueryString
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlinx.coroutines.runBlocking

/** Exercises the public client and real CIO HTTP transport against a loopback server only. */
class V1HttpIntegrationTest {
    @Test
    fun appHeadersApplyOnlyToRestAndJvmDoesNotGuessAPlatform(): Unit = runBlocking {
        val received = LinkedBlockingQueue<Map<String, List<String>>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            received.add(exchange.requestHeaders.entries
                .filter { it.key.startsWith("Yamibo-", ignoreCase = true) }
                .associate { it.key.lowercase() to it.value })
            val body = if (exchange.requestURI.path.endsWith("/yami_app_favorites/api.php")) {
                """{"success":true,"api_version":"1.0","data":{"uid":1,"formhash":"synthetic"}}"""
            } else saved("app-session-guest")
            val bytes = body.encodeToByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
            exchange.close()
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/bbs/source/plugin/yami_restful_api/v1/"
            for ((platform, name) in listOf(null to null, YamiboClient.AppPlatform.ANDROID to "android", YamiboClient.AppPlatform.IOS to "ios")) {
                val client = YamiboClient(apiBaseUrl = baseUrl, appPlatform = platform)
                try {
                    assertIs<YamiboResult.Success<*>>(client.home.spacecp.appsession.get())
                    val expected = if (name == null) emptyMap() else
                        mapOf("yamibo-client" to listOf("app"), "yamibo-platform" to listOf(name))
                    assertEquals(expected, received.remove())
                    assertIs<YamiboResult.Success<*>>(client.appFavorites.session())
                    assertEquals(emptyMap(), received.remove())
                } finally { client.close() }
            }
        } finally { server.stop(0) }
    }

    @Test
    fun publicClientSharesCookiesAndSendsUtf8NativeFormBodies(): Unit = runBlocking {
        val requests = LinkedBlockingQueue<Request>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requests.add(Request(exchange.requestMethod, exchange.requestURI.toString(), exchange.requestHeaders.getFirst("Cookie"), exchange.requestHeaders.getFirst("Content-Type"), exchange.requestBody.readBytes().decodeToString()))
            val body = if (exchange.requestMethod == "GET") saved("forum-index") else
                """{"success":true,"api_version":"1.0","data":{"operation":"post_reply","message_code":"post_reply_succeed","moderated":false,"fid":1,"tid":2,"pid":3,"url":"forum.php?mod=viewthread&tid=2"}}"""
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
            exchange.close()
        }
        server.start()
        val client = YamiboClient(apiBaseUrl = "http://127.0.0.1:${server.address.port}/bbs/source/plugin/yami_restful_api/v1/", timeoutMillis = 5_000L)
        try {
            client.setCookie("auth=first")
            assertIs<YamiboResult.Success<*>>(client.forum.index.get())
            assertEquals("auth=first", checkNotNull(requests.poll(5, TimeUnit.SECONDS)).cookie)
            client.setCookie("auth=second")
            val message = "百合 & + =\n😀"
            assertIs<YamiboResult.Success<*>>(client.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2)), ReplyPayload(FormHash("synthetic"), message)))
            val post = checkNotNull(requests.poll(5, TimeUnit.SECONDS))
            assertEquals("POST", post.method)
            assertEquals("auth=second", post.cookie)
            assertTrue(post.uri.startsWith("/bbs/source/plugin/yami_restful_api/v1/forum.php?"))
            assertFalse(post.uri.contains("formhash"))
            assertTrue(post.contentType.orEmpty().startsWith("application/x-www-form-urlencoded"))
            assertEquals(message, parseQueryString(post.body)["message"])
            assertEquals("synthetic", parseQueryString(post.body)["formhash"])
            client.clearCookies()
            assertIs<YamiboResult.Success<*>>(client.forum.index.get())
            assertNull(checkNotNull(requests.poll(5, TimeUnit.SECONDS)).cookie)
        } finally { client.close(); server.stop(0) }
    }

    @Test
    fun htmlInsteadOfJsonFailsWithoutFollowingAnyWebsiteRoute(): Unit = runBlocking {
        val paths = LinkedBlockingQueue<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            paths.add(exchange.requestURI.path)
            val page = "<html><body><a href='/forum.php'>Forum</a></body></html>".encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(200, page.size.toLong())
            exchange.responseBody.use { it.write(page) }
            exchange.close()
        }
        server.start()
        val client = YamiboClient(
            apiBaseUrl = "http://127.0.0.1:${server.address.port}/bbs/source/plugin/yami_restful_api/v1/",
            appPlatform = YamiboClient.AppPlatform.ANDROID,
        )
        try {
            val failure = assertIs<YamiboResult.Failure>(client.forum.index.get())
            assertFalse(failure.reason.contains("<html>"))
            assertEquals(listOf("/bbs/source/plugin/yami_restful_api/v1/forum.php"), paths.toList())
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun realGetAndPostDoNotFollowRedirects(): Unit = runBlocking {
        val redirected = AtomicInteger()
        val attempts = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            attempts.incrementAndGet()
            exchange.requestBody.close()
            if (exchange.requestURI.path == "/unexpected") {
                redirected.incrementAndGet()
                exchange.sendResponseHeaders(200, -1)
            } else {
                exchange.responseHeaders.add("Location", "/unexpected")
                exchange.sendResponseHeaders(302, -1)
            }
            exchange.close()
        }
        server.start()
        val client = YamiboClient(apiBaseUrl = "http://127.0.0.1:${server.address.port}/v1/", timeoutMillis = 5_000L)
        try {
            assertIs<YamiboResult.Failure>(client.forum.index.get())
            assertIs<YamiboResult.Failure>(client.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2)), ReplyPayload(FormHash("test"), "test")))
            assertEquals(0, redirected.get())
            assertEquals(2, attempts.get())
        } finally { client.close(); server.stop(0) }
    }

    private fun saved(name: String) = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json")).bufferedReader().use { it.readText() }
    private data class Request(val method: String, val uri: String, val cookie: String?, val contentType: String?, val body: String)
}
