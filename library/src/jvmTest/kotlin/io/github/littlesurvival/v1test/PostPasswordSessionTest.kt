package io.github.littlesurvival.v1test

import com.sun.net.httpserver.HttpServer
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.PostPasswordPayload
import io.github.littlesurvival.dto.payload.PostCommentPayload
import io.github.littlesurvival.dto.query.FindPostQuery
import io.github.littlesurvival.dto.query.PostCommentListQuery
import io.github.littlesurvival.dto.query.PostCommentQuery
import io.github.littlesurvival.dto.query.PostPasswordQuery
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.fetch.ProbeOriginGuard
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.*
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class PostPasswordSessionTest {
    private val thread = ThreadId(3)
    private val target = PostPasswordQuery(thread, PostId(8))
    private val token = testHash()
    private val password = "  +密碼&=${testHash().value} "
    private val payload = PostPasswordPayload(token, password)
    private val grant = "site_postpw_8=${testHash().value.replace("-", "")}"
    private val unlocked = """{"api_version":"1.0","success":true,"data":{
        "operation":"postpw","tid":3,"pid":8,"unlocked":true}}"""

    @Test
    fun realHttpKeepsOnlyTheGrantForThisLoginAndThread(): Unit = runBlocking {
        val auth = "site_auth=${testHash().value}"
        val salt = "site_saltkey=${testHash().value}"
        val nox = "nox_jst_v1=${testHash().value}"
        val stale = "site_postpw_8=${testHash().value}"
        val cookies = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/bbs/") { exchange ->
            cookies.add(exchange.requestHeaders.getFirst(HttpHeaders.Cookie).orEmpty())
            exchange.requestBody.use { it.readBytes() }
            val body = if (exchange.requestMethod == "POST") {
                for (value in listOf(grant, "site_auth=ignored", "nox_jst_v1=ignored", "site_postpw_9=ignored")) {
                    exchange.responseHeaders.add(HttpHeaders.SetCookie, "$value; Path=/bbs/; HttpOnly")
                }
                unlocked
            } else saved("viewthread")
            val bytes = body.encodeToByteArray()
            exchange.responseHeaders.set(HttpHeaders.ContentType, "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        val client = YamiboClient(apiBaseUrl = "http://127.0.0.1:${server.address.port}/bbs/api/",
            appPlatform = YamiboClient.AppPlatform.ANDROID)
        try {
            client.setCookie("$auth; $salt; $nox", importNox = true)
            client.forum.ajax.postpw.post(target, payload).successValue()
            client.setCookie("$salt; $auth; site_mobile=1; $stale")
            client.forum.viewthread.get(ThreadQuery(thread)).successValue()
            client.setCookie("$auth; $salt; $nox", importNox = true)
            client.forum.viewthread.read(ReaderQuery(thread)).successValue()
            client.forum.viewthread.get(ThreadQuery(ThreadId(12)))
            client.setCookie("$auth; site_saltkey=${testHash().value}")
            client.forum.viewthread.get(ThreadQuery(thread))
            client.forum.ajax.postpw.post(target, payload).successValue()
            client.setCookie("site_auth=${testHash().value}; $salt; $stale")
            client.forum.viewthread.get(ThreadQuery(thread))
            client.setCookie("$auth; $salt")
            client.forum.ajax.postpw.post(target, payload).successValue()
            client.clearCookies()
            client.setCookie("$auth; $salt")
            client.forum.viewthread.get(ThreadQuery(thread))
            client.clearCookies(clearNox = true)
            client.forum.viewthread.get(ThreadQuery(thread))
            assertEquals(10, cookies.size)
            cookies.forEachIndexed { index, header ->
                assertTrue((grant in header) == (index in 1..2))
                assertTrue(stale !in header && "ignored" !in header)
                assertTrue((nox in header) == (index != 9))
            }
            assertTrue(cookies.last().isEmpty())
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun findPostAppliesGrantsForTheRequestedFloorOrAnExplicitThread(): Unit = runBlocking {
        var visits = 0
        fixture { request ->
            if (request.method == HttpMethod.Post) {
                return@fixture respond(unlocked, headers = headersOf(HttpHeaders.SetCookie, "$grant; Path=/"))
            }
            val allowed = ++visits <= 2
            assertTrue((grant in request.headers[HttpHeaders.Cookie].orEmpty()) == allowed)
            respond(saved("viewthread"), headers = jsonHeaders)
        }.use { api ->
            api.forum.ajax.postpw.post(target, payload).successValue()
            val find = api.forum.redirect.findpost
            find.get(FindPostQuery(PostId(8))).successValue()
            find.get(FindPostQuery(PostId(9), thread)).successValue()
            find.get(FindPostQuery(PostId(9))).successValue()
            find.get(FindPostQuery(PostId(9), ThreadId(4))).successValue()
        }
        assertEquals(4, visits)
    }

    @Test
    fun lockedCommentReadsAndWritesUseOnlyTheirOwnPostGrant(): Unit = runBlocking {
        var seen = 0
        fixture { request ->
            if (request.url.parameters["action"] == "postpw") {
                // Some engines combine multiple Set-Cookie values, including commas in Expires.
                val combined = "unrelated=ignored; Expires=Wed, 21 Oct 2015 07:28:00 GMT, $grant; Path=/"
                return@fixture respond(unlocked, headers = headersOf(HttpHeaders.SetCookie, combined))
            }
            val cookie = request.headers[HttpHeaders.Cookie].orEmpty()
            val allowed = request.url.parameters["pid"] == "8" && seen < 6
            assertTrue((grant in cookie) == allowed)
            seen++
            respond("""{"api_version":"1.0","success":false,
                "error":{"code":"post_not_found","message":"Unavailable"}}""", HttpStatusCode.NotFound, jsonHeaders)
        }.use { api ->
            api.forum.ajax.postpw.post(target, payload).successValue()
            for (post in listOf(PostId(8), PostId(9), PostId(8))) {
                if (seen == 6) api.cookies.clearAuthenticationCookies()
                val query = PostCommentQuery(thread, post)
                api.forum.misc.comment.get(query)
                api.forum.misc.commentmore.get(PostCommentListQuery(thread, post))
                api.forum.post.reply.post(query, PostCommentPayload(token, "test"))
            }
        }
        assertEquals(9, seen)
    }

    @Test
    fun passwordStaysInTheFormAndBadResponsesNeverAuthorizeReading(): Unit = runBlocking {
        assertFalse(password in payload.toString() || token.value in payload.toString())
        val cases = listOf(
            unlocked.replace("\"pid\":8", "\"pid\":9") to grant,
            unlocked.replace("\"unlocked\":true", "\"unlocked\":\"true\"") to grant,
            unlocked.replace("\"unlocked\":true", "\"unlocked\":false") to grant,
            unlocked to "$grant; Max-Age=0",
            unlocked to "$grant; Expires=Wed, 21 Oct 2015 07:28:00 GMT",
            unlocked to "$grant; Path=/other",
            unlocked to "$grant; Domain=outside.example",
            unlocked to "site_postpw_8=${testHash().value}",
            unlocked to "site_postpw_9=${testHash().value}",
        )
        var calls = 0
        fixture { request ->
            if (request.method == HttpMethod.Get) {
                assertTrue(request.headers[HttpHeaders.Cookie] == testAuthentication)
                return@fixture respond(saved("viewthread"), headers = jsonHeaders)
            }
            request.url.parameters.assertFields("mod" to "ajax", "action" to "postpw", "tid" to "3", "pid" to "8")
            request.formFields().assertFields("formhash" to token.value, "password" to password)
            val (body, value) = cases[calls++]
            respond(body, headers = headersOf(HttpHeaders.SetCookie, value))
        }.use { api ->
            repeat(cases.size) {
                assertIs<YamiboResult.Failure>(api.forum.ajax.postpw.post(target, payload))
                api.forum.viewthread.get(ThreadQuery(thread)).successValue()
            }
        }
        assertEquals(cases.size, calls)
    }

    @Test
    fun wafProbesMayFollowSameOriginRedirectsOnly(): Unit = runBlocking {
        val visited = mutableListOf<String>()
        val engine = MockEngine { request ->
            visited += request.url.encodedPath
            val location = if (visited.size == 1) "/same" else "https://external.example/outside"
            respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, location))
        }
        HttpClient(engine) { install(ProbeOriginGuard) }.use { client ->
            assertFails { client.get("https://bbs.yamibo.com/") }
        }
        assertEquals(listOf("/", "/same"), visited)
    }
}
