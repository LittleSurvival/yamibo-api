package io.github.littlesurvival.v1test

import io.github.littlesurvival.YamiboClient.AppPlatform
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.ForumAttachmentUploadPayload
import io.github.littlesurvival.dto.payload.UploadFile
import io.github.littlesurvival.dto.query.ForumAttachmentUploadQuery
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.MiscApi
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.waf.*
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.*

class V1TransportBoundaryTest {
    private val endpoint = route("forum", "mod" to "index")
    private val success = """{"success":true,"api_version":"1.0","data":"value","future_field":1}"""

    @Test
    fun baseUrlMustBeAbsoluteAndCannotSmuggleCredentialsOrSelectors(): Unit = runBlocking {
        fixture { error("No request should be sent") }.use { fixture ->
            for (url in listOf("relative/path", "/api/v1", "//example.test/api", "ftp://example.test/api", "https://user:pass@example.test/api", "https://example.test/api?mod=post", "https://example.test/api#fragment")) {
                assertFailsWith<IllegalArgumentException>(url) { RestTransport(fixture.fetcher, url) }
            }
        }
    }

    @Test
    fun sharedCookieStoreRejectsOtherOriginsBeforeSending(): Unit = runBlocking {
        fixture { fail("Request must not leave the configured origin") }.use { fixture ->
            for (url in listOf("http://bbs.yamibo.com/", "https://bbs.yamibo.com:8443/", "https://other.example/")) {
                assertFailsWith<IllegalArgumentException> {
                    fixture.fetcher.performBuffered(HttpMethod.Get, url)
                }
            }
        }
    }

    @Test
    fun fixedRouteSelectorsCannotBeOverridden(): Unit = runBlocking {
        fixture { error("No request should be sent") }.use {
            assertFailsWith<IllegalArgumentException> {
                it.transport.get(endpoint, String.serializer(), parametersOf("mod", "post"))
            }
        }
    }

    @Test
    fun httpFailureCannotMasqueradeAsSuccessfulEnvelope(): Unit = runBlocking {
        for (status in listOf(302, 400, 401, 403, 429, 500, 503)) {
            fixture { respond(success, HttpStatusCode.fromValue(status)) }.use {
                assertIs<YamiboResult.Failure>(it.transport.get(endpoint, String.serializer()), "HTTP $status")
            }
        }
    }

    @Test
    fun envelopeRequiresBooleanVersionDataAndErrorShape(): Unit = runBlocking {
        val malformed = listOf(
            "{}", "[]", "null",
            """{"success":"true","api_version":"1.0","data":"value"}""",
            """{"success":true,"data":"value"}""",
            """{"success":true,"api_version":1.0,"data":"value"}""",
            """{"success":true,"api_version":"1.0"}""",
            """{"success":false,"api_version":"1.0","data":"value"}""",
            """{"success":false,"api_version":"1.0","error":{"message":"bad"}}""",
            """{"success":false,"api_version":"1.0","error":{"code":400,"message":"bad"}}""",
            """{"success":true,"api_version":"1.0","data":"value","error":{"code":"bad","message":"bad"}}""",
        )
        for (body in malformed) {
            fixture { respond(body) }.use { assertIs<YamiboResult.Failure>(it.transport.get(endpoint, String.serializer()), body) }
        }
    }

    @Test
    fun unknownFieldsAreToleratedAndFalseEnvelopeAtHttp200IsStillAnError(): Unit = runBlocking {
        fixture { respond(success) }.use {
            assertEquals("value", assertIs<YamiboResult.Success<String>>(it.transport.get(endpoint, String.serializer())).value)
        }
        fixture { respond("""{"success":false,"api_version":"1.0","error":{"code":"new_error_code","message":"denied"}}""") }.use {
            val error = assertIs<YamiboResult.ApiFailure>(it.transport.get(endpoint, String.serializer()))
            assertEquals("new_error_code", error.code)
            assertEquals(200, error.statusCode)
        }
    }

    @Test
    fun changingLoginDuringDecodingDiscardsAnOtherwiseSuccessfulPage(): Unit = runBlocking {
        fixture { respond(success) }.use { f ->
            val serializer = object : KSerializer<String> by String.serializer() {
                override fun deserialize(decoder: Decoder): String {
                    val text = decoder.decodeString()
                    f.fetcher.cookieStore.clearAuthenticationCookies()
                    return text
                }
            }
            assertIs<YamiboResult.Failure>(f.transport.get(endpoint, serializer))
        }
    }

    @Test
    fun failedReplayCannotEraseClearanceImportedDuringTheRequest(): Unit = runBlocking {
        val first = testHash().value
        val fresh = testHash().value
        var attempts = 0
        lateinit var cookies: ClientCookieStore
        fixture(recovery = true) { request ->
            when (++attempts) {
                2 -> {
                    assertTrue(first in request.headers[HttpHeaders.Cookie].orEmpty())
                    assertFalse(first in cookies.currentHeader().orEmpty())
                    return@fixture respond("ok")
                }
                3 -> cookies.importCookies("auth=synthetic; nox_jst_v1=$fresh", currentEpochMillis())
            }
            respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
        }.use { f ->
            cookies = f.fetcher.cookieStore
            val page = async { f.transport.get(endpoint, String.serializer()) }
            val state = withTimeout(2_000L) { f.coordinator.hostState.filterIsInstance<WafHostState.Verifying>().first() }
            f.coordinator.submitCookie(state.request.id, "nox_jst_v1=$first")
            assertIs<YamiboResult.WafChallenge>(page.await())
            assertEquals(3, attempts)
            assertTrue(fresh in cookies.currentHeader().orEmpty())
        }
    }

    @Test
    fun diagnosticsOmitChallengeUrlsResponseDetailsAndTransportExceptions() {
        val marker = testHash().value
        val url = "https://bbs.yamibo.com/?idhash=$marker"
        val browser = WafBrowserRequest(1, WafProvider.BAIDU_NOX, 405, url, marker)
        val failures = listOf(YamiboResult.WafChallenge(405, url),
            YamiboResult.Failure("failed", IllegalStateException(marker)),
            YamiboResult.ApiFailure(400, "invalid", "denied", JsonPrimitive(marker)))
        assertFalse(marker in browser.toString())
        for (result in failures) assertFalse(marker in result.toString())
    }

    @Test
    fun failedAndCancelledPostsAreNeverRetried(): Unit = runBlocking {
        var attempts = 0
        fixture { attempts++; throw java.io.IOException("connection lost after send") }.use {
            assertIs<YamiboResult.Failure>(it.transport.post(endpoint, String.serializer(), Parameters.Empty, parametersOf("message", "private")))
        }
        assertEquals(1, attempts)
        attempts = 0
        fixture { attempts++; throw CancellationException("cancelled") }.use {
            assertFailsWith<CancellationException> {
                it.transport.post(endpoint, String.serializer(), Parameters.Empty, Parameters.Empty)
            }
        }
        assertEquals(1, attempts)
    }

    @Test
    fun verifiedWafRecoveryReplaysGetButNeverPost(): Unit = runBlocking {
        for (write in listOf(false, true)) {
            val requests = mutableListOf<HttpRequestData>()
            fixture(recovery = true) { request ->
                requests += request
                when (requests.size) {
                    1 -> respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
                    2 -> respond("probe-ok")
                    else -> respond(success)
                }
            }.use { fixture ->
                val result = async {
                    if (write) fixture.transport.post(endpoint, String.serializer(), Parameters.Empty, parametersOf("message", "only-once"))
                    else fixture.transport.get(endpoint, String.serializer())
                }
                val challenge = withTimeout(2_000L) { fixture.coordinator.hostState.filterIsInstance<WafHostState.Verifying>().first() }
                assertEquals("https://bbs.yamibo.com/", challenge.request.url)
                fixture.coordinator.submitCookie(challenge.request.id, "nox_jst_v1=synthetic-clearance")
                if (write) {
                    assertEquals(WafRecoveryDisposition.REPLAY_NOT_ALLOWED, assertIs<YamiboResult.WafChallenge>(result.await()).recoveryDisposition)
                    assertEquals(listOf(HttpMethod.Post, HttpMethod.Get), requests.map { it.method })
                } else {
                    assertIs<YamiboResult.Success<String>>(result.await())
                    assertEquals(3, requests.size)
                    assertEquals(requests.first().url, requests.last().url)
                    assertTrue(requests.last().headers[HttpHeaders.Cookie].orEmpty().contains("nox_jst_v1=synthetic-clearance"))
                }
                assertEquals("https://bbs.yamibo.com/", requests[1].url.toString())
                assertTrue("auth=synthetic" in requests[1].headers[HttpHeaders.Cookie].orEmpty())
                for ((index, request) in requests.withIndex()) {
                    // The WAF probe is a regular website GET. Only the REST calls identify the app.
                    assertEquals(if (index == 1) null else "app", request.headers["Yamibo-Client"])
                    assertEquals(if (index == 1) null else "android", request.headers["Yamibo-Platform"])
                }
            }
        }
    }

    @Test
    fun aVerifiedChallengeNeverReplaysAnUploadOrCopiesItsBodyToTheProbe(): Unit = runBlocking {
        var attempts = 0
        val hash = testHash()
        val payload = ForumAttachmentUploadPayload(hash, UploadFile("sample.png", byteArrayOf(1, 2, 3)))
        fixture(recovery = true) { request ->
            when (++attempts) {
                1 -> {
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals(ContentType.MultiPart.FormData, request.body.contentType?.withoutParameters())
                    respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
                }
                2 -> {
                    assertEquals(HttpMethod.Get, request.method)
                    assertTrue(request.url.toString() == "https://bbs.yamibo.com/")
                    assertIs<OutgoingContent.NoContent>(request.body)
                    assertNull(request.headers["Yamibo-Client"])
                    respond("verified")
                }
                else -> fail("Upload repeated")
            }
        }.use { f ->
            val result = async { MiscApi(f.transport).swfupload.post(ForumAttachmentUploadQuery(ForumId(2)), payload) }
            val challenge = withTimeout(2_000L) { f.coordinator.hostState.filterIsInstance<WafHostState.Verifying>().first() }
            f.coordinator.submitCookie(challenge.request.id, "nox_jst_v1=${testHash().value}")
            val outcome = assertIs<YamiboResult.WafChallenge>(result.await())
            assertEquals(WafRecoveryDisposition.REPLAY_NOT_ALLOWED, outcome.recoveryDisposition)
        }
        assertEquals(2, attempts)
    }

    @Test
    fun changingLoginInsideTheProbeCannotRetryAProtectedGetWithTheNewAccount(): Unit = runBlocking {
        val candidate = testHash().value
        val newLogin = "auth=${testHash().value}"
        val grant = "site_postpw_42=" + testHash().value.replace("-", "")
        lateinit var store: ClientCookieStore
        var attempts = 0
        fixture(recovery = true) { request ->
            val header = request.headers[HttpHeaders.Cookie].orEmpty()
            when (++attempts) {
                1 -> {
                    assertTrue(grant in header && candidate !in header)
                    respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
                }
                2 -> {
                    assertTrue(candidate in header && grant !in header)
                    store.setAuthenticationCookies(newLogin)
                    respond("verified")
                }
                else -> fail("Old request repeated under a new account")
            }
        }.use { f ->
            store = f.fetcher.cookieStore
            assertTrue(store.receive(store.openSession(), Url("https://bbs.yamibo.com/forum.php"),
                listOf("$grant; Path=/"), DiscuzGrant.post(6, 42)))
            val result = async {
                f.transport.get(route("forum", "mod" to "viewthread"), String.serializer(), parametersOf("tid", "6"))
            }
            val challenge = withTimeout(2_000L) { f.coordinator.hostState.filterIsInstance<WafHostState.Verifying>().first() }
            f.coordinator.submitCookie(challenge.request.id, "nox_jst_v1=$candidate")
            assertIs<YamiboResult.Failure>(result.await())
            assertTrue(store.currentHeader() == newLogin)
        }
        assertEquals(2, attempts)
    }

    @Test
    fun repeatedChallengeStopsAfterOneGetReplay(): Unit = runBlocking {
        var attempts = 0
        fixture(recovery = true) {
            if (++attempts == 2) respond("probe-ok")
            else respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
        }.use { fixture ->
            val result = async { fixture.transport.get(endpoint, String.serializer()) }
            val challenge = withTimeout(2_000L) {
                fixture.coordinator.hostState.filterIsInstance<WafHostState.Verifying>().first()
            }
            fixture.coordinator.submitCookie(challenge.request.id, "nox_jst_v1=synthetic-clearance")
            val rejected = assertIs<YamiboResult.WafChallenge>(result.await())
            assertEquals(WafRecoveryDisposition.VERIFICATION_FAILED, rejected.recoveryDisposition)
            assertEquals(3, attempts)
        }
    }

    @Test
    fun plain405RemainsAnOrdinaryFailure(): Unit = runBlocking {
        var attempts = 0
        fixture(recovery = true) {
            attempts++
            respond("Method Not Allowed", HttpStatusCode.MethodNotAllowed)
        }.use { fixture ->
            assertIs<YamiboResult.Failure>(fixture.transport.get(endpoint, String.serializer()))
            assertIs<WafHostState.Idle>(fixture.coordinator.hostState.value)
            assertEquals(1, attempts)
        }
    }

    private fun fixture(
        recovery: Boolean = false,
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): Fixture {
        val config = WafRecoveryConfig(enabled = recovery, challengeTimeoutMillis = 3_000L)
        val store = ClientCookieStore().also { it.setAuthenticationCookies("auth=synthetic") }
        val coordinator = WafChallengeCoordinator(config, store).also { it.setHostAvailability(mounted = true, isForeground = true) }
        val client = HttpClient(MockEngine(handler)) { install(HttpTimeout); followRedirects = false }
        val fetcher = FetchFactory(2_000L, store, coordinator, config, Url("https://bbs.yamibo.com/"), client, client)
        return Fixture(fetcher, coordinator)
    }

    private class Fixture(val fetcher: FetchFactory, val coordinator: WafChallengeCoordinator) : AutoCloseable {
        val transport = RestTransport(fetcher, "https://bbs.yamibo.com/source/plugin/yami_restful_api/v1/", AppPlatform.ANDROID)
        override fun close() { coordinator.close(); fetcher.close() }
    }
}
