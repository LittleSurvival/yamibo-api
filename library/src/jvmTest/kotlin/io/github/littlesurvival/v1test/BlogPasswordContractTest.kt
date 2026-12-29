package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.BlogCommentPayload
import io.github.littlesurvival.dto.payload.BlogPasswordPayload
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.response.requiresBlogPassword
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.TagId
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.*

class BlogPasswordContractTest {
    private val hash = testHash()
    private val id = BlogId(58)
    private val secret = " 00" + testHash().value.take(4) + "+ 密"
    private val payload = BlogPasswordPayload(hash, id, secret)
    private val success = """{"success":true,"api_version":"1.0","data":{
        "operation":"inputpwd","blogid":58,"unlocked":true}}"""
    private val denied = """{"success":false,"api_version":"1.0","error":{"code":"resource_private",
        "message":"Private","details":{"password_required":true}}}"""

    private fun grant(seconds: Int = 3600): String {
        val expiry = System.currentTimeMillis() / 1000 + seconds
        val value = (testHash().value + testHash().value).replace("-", "")
        return "site_rest_pwd_blog_58=$expiry.$value"
    }

    @Test
    fun unlockSharesASingleArticleGrantWithListsAndCommentsButNeverAnotherLogin(): Unit = runBlocking {
        val cookie = grant()
        val auth = "site_auth=" + testHash().value
        val salt = "site_saltkey=" + testHash().value
        val sent = mutableListOf<Boolean>()
        fixture { request ->
            val header = request.headers[HttpHeaders.Cookie].orEmpty()
            assertTrue("view_pwd_blog" !in header && "ignored" !in header)
            if (request.url.parameters["ac"] == "inputpwd") {
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
                request.url.parameters.assertFields("mod" to "misc", "ac" to "inputpwd")
                request.formFields().assertFields("formhash" to hash.value, "pwdsubmit" to "1",
                    "blogid" to "58", "viewpwd" to secret)
                return@fixture respond(success, headers = Headers.build {
                    append(HttpHeaders.SetCookie, "$cookie; Path=/bbs; HttpOnly; Secure")
                    append(HttpHeaders.SetCookie, "site_view_pwd_blog_58=ignored; Path=/bbs")
                    append(HttpHeaders.SetCookie, "site_rest_pwd_blog_59=ignored; Path=/bbs")
                })
            }
            sent += cookie in header
            respond(denied, HttpStatusCode.Forbidden, jsonHeaders)
        }.use { api ->
            api.cookies.setAuthenticationCookies("$auth; $salt")
            val detail = BlogDetailQuery(id)
            val error = assertIs<YamiboResult.ApiFailure>(api.home.space.blog.get(detail))
            assertTrue(error.requiresBlogPassword)
            assertEquals(id, api.home.misc.inputpwd.post(payload).successValue().blogId)
            api.cookies.importCookies("$salt; $auth; site_mobile=1", 10L)
            api.home.space.blog.get(detail)
            api.home.space.blog.get(BlogDetailQuery(BlogId(59)))
            api.home.space.blog.get(BlogListQuery(view = BlogView.All))
            api.misc.tag.get(TagQuery(TagId(5), TagContentType.Blogs))
            api.misc.tag.get(TagQuery(TagId(5), TagContentType.Threads))
            api.home.spacecp.comment.post(BlogCommentQuery(id), BlogCommentPayload(hash, "test"))
            api.home.spacecp.comment.post(BlogCommentQuery(BlogId(59)), BlogCommentPayload(hash, "test"))
            api.home.spacecp.appsession.get()
            api.cookies.setAuthenticationCookies("site_auth=" + testHash().value + "; $salt; $cookie; site_view_pwd_blog_58=ignored")
            api.home.space.blog.get(detail)
            api.cookies.setAuthenticationCookies("$auth; $salt")
            api.home.space.blog.get(detail)
            api.home.misc.inputpwd.post(payload).successValue()
            api.cookies.clearAuthenticationCookies()
            api.cookies.setAuthenticationCookies("$auth; $salt; $cookie")
            api.home.space.blog.get(detail)
        }
        assertEquals(listOf(false, true, false, true, true, false, true, false, false, false, false, false), sent)
    }

    @Test
    fun closingTheClientDropsAnAlreadySentUnlockAndItsLateCookie(): Unit = runBlocking {
        val sent = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var attempts = 0
        val api = fixture {
            attempts++
            sent.complete(Unit)
            release.await()
            respond(success, headers = headersOf(HttpHeaders.SetCookie, grant()))
        }
        val unlock = async { api.home.misc.inputpwd.post(payload) }
        try {
            withTimeout(2_000L) { sent.await() }
        } finally {
            api.close()
            release.complete(Unit)
        }
        assertIs<YamiboResult.Failure>(withTimeout(2_000L) { unlock.await() })
        val source = Url("https://forum.example/bbs/source/plugin/yami_restful_api/v1/home.php")
        val header = api.cookies.headerFor(api.cookies.openSession(), source, setOf("blogs"))
        assertTrue(header.isNullOrEmpty())
        assertEquals(1, attempts)
    }

    @Test
    fun rejectsMalformedOrStaleGrantsAndPreservesStructuredDenials(): Unit = runBlocking {
        val attempts = listOf(
            success.replace("58", "59") to grant(),
            success.replace("\"unlocked\":true", "\"unlocked\":false") to grant(),
            success to grant(-2),
            success to grant().dropLast(1),
            success to grant().substringBefore('.') + ".invalid",
            success to grant().replaceAfter("=", testHash().value),
            success to grant().replace("_58=", "_59="),
            denied to grant(),
        )
        var count = 0
        fixture { request ->
            assertFalse("rest_pwd_blog" in request.headers[HttpHeaders.Cookie].orEmpty())
            if (request.method == HttpMethod.Get) return@fixture respond(denied, HttpStatusCode.Forbidden, jsonHeaders)
            val (body, cookie) = attempts[count++]
            val status = if (body == denied) HttpStatusCode.Forbidden else HttpStatusCode.OK
            respond(body, status, headersOf(HttpHeaders.SetCookie, cookie))
        }.use { api ->
            repeat(attempts.size) {
                val result = api.home.misc.inputpwd.post(payload)
                if (it == attempts.lastIndex) assertIs<YamiboResult.ApiFailure>(result)
                else assertIs<YamiboResult.Failure>(result)
                api.home.space.blog.get(BlogDetailQuery(id))
            }
        }
        assertEquals(attempts.size, count)
    }

    @Test
    fun promptRequiresLiteralEvidenceAndPasswordValidationCountsCodePoints() {
        val response = YamiboResult.ApiFailure(403, "resource_private", "Private")
        assertFalse(response.requiresBlogPassword)
        for (flag in listOf(JsonPrimitive(false), JsonPrimitive("true"), JsonPrimitive(1), JsonPrimitive(true))) {
            val error = response.copy(details = buildJsonObject { put("password_required", flag) })
            assertEquals(flag == JsonPrimitive(true), error.requiresBlogPassword)
            assertFalse(error.copy(code = "blog_password_invalid").requiresBlogPassword)
            assertFalse(error.copy(statusCode = 404).requiresBlogPassword)
        }
        assertFalse(secret in payload.toString() || hash.value in payload.toString())
        BlogPasswordPayload(hash, BlogId(16_777_215), "🌿".repeat(10))
        for (invalid in listOf("", "\r", "\n", "\u0000", "🌿".repeat(11), "字".repeat(11), "\uD800", "\uDC00")) {
            assertFailsWith<IllegalArgumentException> { BlogPasswordPayload(hash, id, invalid) }
        }
        for (value in listOf(0, -1, 16_777_216)) {
            assertFailsWith<IllegalArgumentException> { BlogPasswordPayload(hash, BlogId(value), secret) }
        }
    }
}
