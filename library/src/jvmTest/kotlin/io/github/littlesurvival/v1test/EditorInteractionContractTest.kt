package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.PostCommentPage
import io.github.littlesurvival.dto.payload.CaptchaAnswer
import io.github.littlesurvival.dto.payload.PostCommentPayload
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.payload.SecurityAnswer
import io.github.littlesurvival.dto.query.PostCommentListQuery
import io.github.littlesurvival.dto.query.PostCommentQuery
import io.github.littlesurvival.dto.value.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.*

/** Comment and smiley examples. Session-bound fields are generated at runtime. */
class EditorInteractionContractTest {
    private val query = PostCommentQuery(ThreadId(341), PostId(476))

    @Test
    fun smileysRetainRawDuplicateCodesAndDisplayOrderWithoutDownloadingAssets(): Unit = runBlocking {
        val url = "https://static.example/image/smiley/a%20b/one.gif"
        val catalog = """{"api_version":"1.0","success":true,"data":{"categories":[
            {"id":7,"name":"A & B","items":[
                {"id":9,"code":"[:a&b]","image_url":"$url"},
                {"id":3,"code":"[:a&b]","image_url":"https://static.example/two.gif"}]},
            {"id":1,"name":"默认","items":[{"id":1,"code":":)","image_url":"https://forum.example/smile.gif"}]}
        ]}}"""
        var calls = 0
        fixture { request ->
            calls++
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("forum.example", request.url.host)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/misc.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "smiley")
            respond(catalog, headers = jsonHeaders)
        }.use { api ->
            val categories = api.misc.smiley.get().successValue().categories
            assertEquals(listOf(SmileyCategoryId(7), SmileyCategoryId(1)), categories.map { it.id })
            assertEquals("A & B", categories.first().name)
            val items = categories.first().items
            assertEquals(listOf(SmileyId(9), SmileyId(3)), items.map { it.id })
            assertEquals(listOf("[:a&b]", "[:a&b]"), items.map { it.code })
            assertEquals(url, items.first().imageUrl)
            assertEquals(1, calls)
        }
        fixture {
            respond("""{"success":false,"api_version":"1.0","error":{"code":"login_required",
                "message":"Authentication is required"}}""", HttpStatusCode.Unauthorized, jsonHeaders)
        }.use { api ->
            assertEquals("login_required", assertIs<YamiboResult.ApiFailure>(api.misc.smiley.get()).code)
        }
    }

    @Test
    fun guestLegacyAndOnDemandCommentsHaveDistinctChallenges(): Unit = runBlocking {
        val hash = testHash()
        val code = testHash().value
        for (state in listOf("legacy", "guest", "dynamic")) {
            val member = state == "dynamic"
            val challenge = if (state == "legacy") "" else ""","captcha":{
                "seccode":false,"seccode_on_demand":$member,"seccodemodid":"forum::post",
                "seccodehash":"${if (member) code else ""}",
                "seccode_url":"${if (member) "https://forum.example/misc.php?mod=seccode&idhash=$code" else ""}",
                "secqaa":false,"secqaa_question":"","secqaahash":""}"""
            val token = if (member) "\"${hash.value}\"" else "null"
            val data = """{"api_version":"1.0","success":true,"data":{"view":"comment",
                "author":{"uid":1,"username":"admin"},"can_submit":$member,
                "comment_firstpost":true,"comment_items":[],"comment_length":200,
                "fid":2,"pid":476,"tid":341,"formhash":$token,
                "viewer":{"uid":${if (member) 2 else 0},"username":"","is_admin":false,
                    "groupid":${if (member) 12 else 7},"is_logged_in":$member}$challenge}}"""
            fixture { respond(data, headers = jsonHeaders) }.use { api ->
                val result = api.forum.misc.comment.get(query)
                val form = result.successValue()
                assertEquals(member, form.canSubmit)
                if (state == "legacy") {
                    assertNull(form.captcha)
                } else {
                    val captcha = assertNotNull(form.captcha)
                    assertEquals("forum::post", captcha.moduleId)
                    assertFalse(captcha.requiresCaptcha)
                    assertFalse(captcha.requiresQuestion)
                    assertEquals(member, captcha.onDemand)
                    assertTrue(if (member) form.formHash == hash else form.formHash == null)
                    assertTrue(if (member) captcha.captchaHash == code else captcha.captchaHash.isEmpty())
                    assertEquals(member, captcha.captchaUrl.isNotEmpty())
                    assertFalse(result.message().contains(code) || result.message().contains(hash.value))
                }
            }
            if (member) {
                val malformed = data.replace("\"can_submit\":true", "\"can_submit\":\"true\"")
                fixture { respond(malformed, headers = jsonHeaders) }.use { api ->
                    assertIs<YamiboResult.Failure>(api.forum.misc.comment.get(query))
                }
            }
        }
    }

    @Test
    fun commentVerificationUsesBothAnswersOnlyInTheSignedForm(): Unit = runBlocking {
        val hash = testHash()
        val captcha = CaptchaAnswer(testHash().value, testHash().value)
        val question = SecurityAnswer("qS" + testHash().value.replace("-", "").take(12), testHash().value)
        val cookie = "discuz_secqaa${question.hash}=${testHash().value}"
        val message = "點評 + &"
        fixture { request ->
            if (request.method == HttpMethod.Get) {
                request.url.parameters.assertFields("mod" to "misc", "action" to "comment", "tid" to "341", "pid" to "476")
                return@fixture respond("""{"api_version":"1.0","success":true,"data":{
                    "author":{"uid":1,"username":"admin"},"can_submit":true,
                    "fid":2,"pid":476,"tid":341,"formhash":"${hash.value}",
                    "viewer":{"uid":2,"username":"","groupid":12,"is_logged_in":true},
                    "captcha":{"seccode":true,"seccode_on_demand":false,"seccodemodid":"forum::post",
                        "seccodehash":"${captcha.hash}","seccode_url":"https://forum.example/misc.php?mod=seccode",
                        "secqaa":true,"secqaa_question":"Fixture question","secqaahash":"${question.hash}"}
                }}""", headers = headersOf(HttpHeaders.SetCookie, "$cookie; Path=/bbs; Secure"))
            }
            assertTrue(request.headers[HttpHeaders.Cookie].orEmpty().contains(cookie))
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "post", "action" to "reply", "comment" to "yes",
                "tid" to "341", "pid" to "476")
            request.formFields().assertFields("formhash" to hash.value, "commentsubmit" to "yes", "message" to message,
                "seccodehash" to captcha.hash, "seccodeverify" to captcha.answer,
                "secqaahash" to question.hash, "secanswer" to question.answer)
            respond("""{"api_version":"1.0","success":true,"data":{
                "identifiers":{"fid":2,"pid":476,"tid":341},"message":"帖子点评成功 ",
                "message_code":"comment_add_succeed","operation":"post_comment",
                "values":{"pid":"476","tid":"341"}}}""", headers = jsonHeaders)
        }.use { api ->
            val form = api.forum.misc.comment.get(query).successValue()
            val challenges = assertNotNull(form.captcha)
            assertTrue(challenges.requiresCaptcha && challenges.requiresQuestion)
            assertEquals("Fixture question", challenges.question)
            val verification = PostVerification(
                CaptchaAnswer(challenges.captchaHash, captcha.answer),
                SecurityAnswer(challenges.questionHash, question.answer),
            )
            val payload = PostCommentPayload(assertNotNull(form.formHash), message, verification)
            val result = api.forum.post.reply.post(query, payload).successValue()
            assertEquals(query.postId, result.postId)
            assertEquals("comment_add_succeed", result.messageCode)
        }
    }

    @Test
    fun commentPagesUseTheOriginalPostModelAndServerPagination(): Unit = runBlocking {
        val target = PostCommentListQuery(ThreadId(2), PostId(3))
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "misc", "action" to "commentmore",
                "tid" to "2", "pid" to "3", "page" to (++calls).toString())
            if (calls == 1) respond(saved("commentmore"), headers = jsonHeaders)
            else respond("""{"success":true,"api_version":"1.0","data":{"view":"commentmore","comments":[],
                "pagination":{"page":2,"page_size":10,"total_pages":1,"total":1,"returned":0,"has_more":false}}}""",
                headers = jsonHeaders)
        }.use { api ->
            val endpoint = api.forum.misc.commentmore
            val page = endpoint.get(target).successValue()
            assertEquals(1, page.pagination.total)
            assertEquals(10, page.pagination.pageSize)
            assertEquals(false, page.pagination.hasMore)
            val comment = page.comments.single()
            assertEquals(PostCommentId(1), comment.id)
            assertEquals(target.postId, comment.pid)
            assertEquals(target.threadId, comment.tid)
            assertEquals(UserId(1), comment.author.uid)
            assertEquals("REST API fixture comment.", comment.contentHtml)
            assertEquals(1788192125L, comment.timeCreate.epoch)
            assertEquals("2026-09-01 00:02:05", comment.timeCreate.text)
            assertEquals(page, Json.decodeFromString<PostCommentPage>(Json.encodeToString(page)))
            val empty = endpoint.get(target.copy(page = 2)).successValue()
            assertTrue(empty.comments.isEmpty())
            assertEquals(2, empty.pagination.page)
            assertEquals(0, empty.pagination.returned)
            assertFailsWith<IllegalArgumentException> { endpoint.get(target.copy(page = 0)) }
            assertEquals(2, calls)
        }
    }

    @Test
    fun inaccessibleOrMismatchedPostsCannotYieldCommentData(): Unit = runBlocking {
        val target = PostCommentListQuery(ThreadId(2), PostId(4))
        fixture { respond(saved("commentmore"), headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.forum.misc.commentmore.get(target))
            assertIs<YamiboResult.Failure>(api.forum.misc.commentmore.get(target.copy(postId = PostId(3), page = 2)))
        }
        fixture {
            respond("""{"success":false,"api_version":"1.0","error":{"code":"post_not_found",
                "message":"Post does not exist or is not visible"}}""", HttpStatusCode.NotFound, jsonHeaders)
        }.use { api ->
            val failure = assertIs<YamiboResult.ApiFailure>(api.forum.misc.commentmore.get(target))
            assertEquals(404, failure.statusCode)
            assertEquals("post_not_found", failure.code)
        }
    }
}
