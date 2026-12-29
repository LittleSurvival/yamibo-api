package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.payload.CaptchaAnswer
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.payload.ReplyPayload
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.ktor.client.engine.mock.respond
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class CaptchaSessionTest {
    private val base = "https://forum.example/bbs/source/plugin/yami_restful_api/v1"
    private val hash = "cS1000000000" + (testHash().value + testHash().value).replace("-", "").take(36)
    private val target = "$base/misc.php?mod=seccode&idhash=$hash&modid=forum::post"
    private val challenge = PostCaptcha(false, false, hash, "", target, "", "forum::post", true)
    private val gif = "GIF89a".encodeToByteArray() + byteArrayOf(0, 1, 2, -1)
    private val expired = """{"api_version":"1.0","success":false,"error":{
        "code":"seccode_unavailable","message":"Refresh the post form","details":{"expired":true}}}"""

    private fun cookie() = "forum_seccode$hash=${testHash().value}%2B%3D"
    private fun imageHeaders(value: String, type: String = "image/gif") = Headers.build {
        append(HttpHeaders.ContentType, type)
        append(HttpHeaders.SetCookie, "$value; Path=/bbs/; HttpOnly; Secure; Max-Age=600")
    }

    @Test
    fun onlyLastRefreshIsSentAndOnlyForTheMatchingAnswer(): Unit = runBlocking {
        val first = cookie()
        val second = cookie()
        var images = 0
        var submissions = 0
        fixture { request ->
            val header = request.headers[HttpHeaders.Cookie].orEmpty()
            assertTrue(testAuthentication in header && first !in header)
            if (request.method == HttpMethod.Get) {
                request.url.parameters.assertFields("mod" to "seccode", "modid" to "forum::post", "idhash" to hash)
                assertEquals("app", request.headers["Yamibo-Client"])
                assertEquals("android", request.headers["Yamibo-Platform"])
                assertEquals("image/*", request.headers[HttpHeaders.Accept])
                respond(gif, headers = imageHeaders(if (++images == 1) first else second))
            } else {
                submissions++
                val same = request.formFields()["seccodehash"] == hash
                assertTrue((second in header) == same)
                respond(expired, HttpStatusCode.Forbidden, jsonHeaders)
            }
        }.use { api ->
            repeat(2) {
                val result = api.misc.seccode.get(challenge).successValue()
                assertEquals("image/gif", result.contentType)
                assertContentEquals(gif, result.bytes)
            }
            assertTrue(api.cookies.currentHeader() == testAuthentication)
            for (answerHash in listOf(hash, testHash().value)) {
                val verification = PostVerification(CaptchaAnswer(answerHash, testHash().value))
                val result = api.forum.post.reply.post(ReplyQuery(ForumId(2), ThreadId(3)),
                    ReplyPayload(testHash(), "reply", verification = verification))
                assertEquals("seccode_unavailable", assertIs<YamiboResult.ApiFailure>(result).code)
            }
        }
        assertEquals(2, images)
        assertEquals(2, submissions)
    }

    @Test
    fun untrustedImageUrlsNeverReceiveARequest(): Unit = runBlocking {
        var requests = 0
        fixture { requests++; respond(gif, headers = imageHeaders(cookie())) }.use { api ->
            for (url in listOf(
                target.replace("forum.example", "not-forum.example"),
                target.replace("forum.example", "forum.example:444"),
                target.replace("https:", "http:"),
                target.replace("https:", ""),
                target.replace("/bbs/", "/"),
                target.replace("forum.example", "someone@forum.example"),
                target.replace("forum::post", "home::spacecp"),
                target.replace("misc.php", "forum.php"),
                target.replace(hash, "wrong"),
                "$target&mod=seccode", "$target&extra=1", "$target#fragment",
            )) assertIs<YamiboResult.Failure>(api.misc.seccode.get(challenge.copy(captchaUrl = url)))
            assertIs<YamiboResult.Failure>(api.misc.seccode.get(challenge.copy(moduleId = "home::spacecp")))
            assertIs<YamiboResult.Failure>(api.misc.seccode.get(challenge.copy(onDemand = null)))
            assertIs<YamiboResult.Failure>(api.misc.seccode.get(challenge.copy(captchaHash = "")))
        }
        assertEquals(0, requests)
    }

    @Test
    fun failedOrMalformedChallengesDoNotInstallCookies(): Unit = runBlocking {
        val grant = cookie()
        var calls = 0
        fixture { request ->
            assertFalse(grant in request.headers[HttpHeaders.Cookie].orEmpty())
            when (++calls) {
                1 -> respond(expired, HttpStatusCode.Forbidden, imageHeaders(grant, "application/json"))
                2 -> respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
                3 -> respond(gif, headers = imageHeaders(grant, "image/svg+xml"))
                4 -> respond("not an image", headers = imageHeaders(grant))
                5 -> respond(gif, headers = imageHeaders(grant.replace(hash, "wrong")))
                6 -> respond(gif, HttpStatusCode.Found, imageHeaders(grant))
                else -> respond(expired, HttpStatusCode.Forbidden, jsonHeaders)
            }
        }.use { api ->
            val error = assertIs<YamiboResult.ApiFailure>(api.misc.seccode.get(challenge))
            assertEquals(403, error.statusCode)
            assertEquals("seccode_unavailable", error.code)
            assertNotNull(error.details)
            assertIs<YamiboResult.WafChallenge>(api.misc.seccode.get(challenge))
            repeat(4) { assertIs<YamiboResult.Failure>(api.misc.seccode.get(challenge)) }
            api.forum.post.reply.post(ReplyQuery(ForumId(2), ThreadId(3)),
                ReplyPayload(testHash(), "reply", verification = PostVerification(CaptchaAnswer(hash, testHash().value))))
        }
        assertEquals(7, calls)
    }

    @Test
    fun lateImageCannotReplaceANewerImageOrCrossALoginChange(): Unit = runBlocking {
        for (switchAccount in listOf(false, true)) {
            val first = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val old = cookie()
            val fresh = cookie()
            fixture { request ->
                if (request.method == HttpMethod.Post) {
                    val sent = request.headers[HttpHeaders.Cookie].orEmpty()
                    assertTrue(old !in sent && fresh in sent)
                    respond(expired, HttpStatusCode.Forbidden, jsonHeaders)
                } else if (first.complete(Unit)) {
                    finish.await()
                    respond(gif, headers = imageHeaders(old))
                } else respond(gif, headers = imageHeaders(fresh))
            }.use { api ->
                val stale = async { api.misc.seccode.get(challenge) }
                first.await()
                if (switchAccount) {
                    api.cookies.setAuthenticationCookies("auth=${testHash().value}")
                    api.cookies.setAuthenticationCookies(testAuthentication)
                }
                try {
                    api.misc.seccode.get(challenge).successValue()
                } finally {
                    finish.complete(Unit)
                }
                assertIs<YamiboResult.Failure>(stale.await())
                api.forum.post.reply.post(ReplyQuery(ForumId(2), ThreadId(3)),
                    ReplyPayload(testHash(), "reply", verification = PostVerification(CaptchaAnswer(hash, testHash().value))))
            }
        }
    }
}
