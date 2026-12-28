package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.SpaceCommentTarget
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.BlogCommentQuery
import io.github.littlesurvival.dto.query.EditBlogCommentQuery
import io.github.littlesurvival.dto.query.SpaceCommentQuery
import io.github.littlesurvival.dto.response.BlogCommentFormResponse
import io.github.littlesurvival.dto.response.SpaceCommentResponse
import io.github.littlesurvival.dto.value.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.*

/** home/spacecp/comment capture shapes, with fresh form tokens per test. */
class SpaceCommentContractTest {
    private val hash = testHash()
    private val edit = EditBlogCommentQuery(BlogId(57), BlogCommentId(39))
    private val selectors = arrayOf("mod" to "spacecp", "ac" to "comment")
    private val blog = arrayOf("idtype" to "blogid", "id" to "57")
    private val source = "[b]First & second[/b]"

    private fun form(flag: String? = "true", id: Int = 57, cid: Int = 39): String {
        val permission = flag?.let { ""","can_delete":$it""" }.orEmpty()
        return """{"success":true,"api_version":"1.0","data":{"view":"blog_comment_form","operation":"edit",
            "formhash":"${hash.value}","comment":{"idtype":"blogid","id":$id,"cid":$cid,"message":"$source"}$permission}}"""
    }

    @Test
    fun blogRepliesKeepTheQuotedAndCreatedIdsSeparateAndVerifyOnlyInTheForm(): Unit = runBlocking {
        val captcha = CaptchaAnswer(testHash().value, testHash().value)
        val question = SecurityAnswer(testHash().value, testHash().value)
        val query = BlogCommentQuery(edit.blogId, replyTo = BlogCommentId(41))
        val payload = BlogCommentPayload(hash, "回覆 & +", PostVerification(captcha, question))
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields(*selectors, *blog, "cid" to "41")
            request.formFields().assertFields(*blog, "cid" to "41", "formhash" to hash.value,
                "commentsubmit" to "true", "message" to "回覆 & +", "seccodehash" to captcha.hash,
                "seccodeverify" to captcha.answer, "secqaahash" to question.hash, "secanswer" to question.answer)
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog_comment","message_code":"do_success",
                "message":"操作成功 ","identifiers":{"id":57,"idtype":"blogid","cid":41},"values":{"cid":43},"moderated":false}}""",
                headers = jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.comment.post(query, payload).successValue()
            assertEquals(query.blogId, result.blogId)
            assertEquals(query.replyTo, result.replyTo)
            assertEquals(BlogCommentId(43), result.commentId)
            assertEquals(false, result.moderated)
            assertNull(result.action)
        }
    }

    @Test
    fun legacyRepliesWithoutAResultIdDoNotReturnTheSourceAsANewComment(): Unit = runBlocking {
        val query = BlogCommentQuery(edit.blogId, replyTo = BlogCommentId(41))
        fixture {
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog_comment","message_code":"do_success",
                "message":"ok","identifiers":{"id":57,"idtype":"blogid","cid":41},"values":[]}}""", headers = jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.comment.post(query, BlogCommentPayload(hash, "Reply")).successValue()
            assertEquals(query.replyTo, result.replyTo)
            assertNull(result.commentId)
            assertNull(result.moderated)
        }
    }

    @Test
    fun directCommentsAndQuotedRepliesUseTheTypedSourceEvenWhenAWallReplyChangesDestination(): Unit = runBlocking {
        val targets = listOf(
            "blogid" to SpaceCommentTarget.Blog(BlogId(57)),
            "picid" to SpaceCommentTarget.Photo(AlbumPictureId(57)),
            "sid" to SpaceCommentTarget.Share(ShareId(57)),
            "uid" to SpaceCommentTarget.Wall(UserId(57)),
        )
        for ((type, target) in targets) for (quote in listOf(null, BlogCommentId(41))) {
            val code = if (type == "uid" && quote != null) "note_wall_reply_success" else "do_success"
            val ids = buildList {
                add("id" to "57")
                add("idtype" to type)
                if (quote != null) add("cid" to "41")
            }.toTypedArray()
            val parent = if (quote != null) ""","cid":41""" else ""
            val moderation = if (type == "blogid") ""","moderated":true""" else ""
            fixture { request ->
                request.url.parameters.assertFields(*selectors, *ids)
                request.formFields().assertFields(*ids, "formhash" to hash.value, "commentsubmit" to "true", "message" to "Text")
                respond("""{"api_version":"1.0","success":true,"data":{"operation":"blog_comment","message_code":"$code",
                    "message":"ok","identifiers":{"idtype":"$type","id":57$parent},"values":{"cid":"43"}$moderation}}""",
                    headers = jsonHeaders)
            }.use { api ->
                val query = SpaceCommentQuery(target, quote)
                val result = api.home.spacecp.comment.post(query, BlogCommentPayload(hash, "Text")).successValue()
                assertEquals(target, result.target)
                assertEquals(code, result.messageCode)
                assertEquals(quote, result.replyTo)
                assertEquals(BlogCommentId(43), result.commentId)
                assertEquals(if (type == "blogid") true else null, result.moderated)
                assertEquals(result, Json.decodeFromString<SpaceCommentResponse>(Json.encodeToString(result)))
            }
        }
    }

    @Test
    fun authorFormPreservesNativeBbcodeAndModeratedEditAcceptsAStringCid(): Unit = runBlocking {
        fixture { request ->
            request.url.parameters.assertFields(*selectors, *blog, "op" to "edit", "cid" to "39")
            if (request.method == HttpMethod.Get) {
                respond(form(), headers = jsonHeaders)
            } else {
                request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "true", "message" to "$source + 更新")
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog_comment","message_code":"do_success",
                    "message":"操作成功 ","identifiers":{"id":57,"idtype":"blogid","cid":39,"op":"edit"},"values":{"cid":"39"},"moderated":true}}""",
                    headers = jsonHeaders)
            }
        }.use { api ->
            val comments = api.home.spacecp.comment
            val form = comments.get(edit).successValue()
            assertEquals(true, form.canDelete)
            assertTrue(form.comment.message == source)
            assertFalse(source in form.toString() || source in form.comment.toString())
            val update = EditBlogCommentPayload(form.formHash, form.comment.message + " + 更新")
            assertFalse(source in update.toString())
            val result = comments.post(edit, update).successValue()
            assertEquals("edit", result.action)
            assertEquals(edit.commentId, result.commentId)
            assertEquals(true, result.moderated)
            assertNull(result.replyTo)
        }
    }

    @Test
    fun foreignFormsAndConflictingMutationIdsCannotBeUsedForTheRequestedComment(): Unit = runBlocking {
        for (body in listOf(form(id = 56), form(cid = 40))) {
            fixture { respond(body, headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.spacecp.comment.get(edit))
            }
        }
        for (flag in listOf(null, "null", "\"true\"", "1", "false")) {
            val doc = Json.parseToJsonElement(form(flag)).jsonObject
            val decoded = Json.decodeFromJsonElement<BlogCommentFormResponse>(doc.getValue("data"))
            assertEquals(if (flag == "false") false else null, decoded.canDelete)
        }
        fixture {
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog_comment","message_code":"do_success",
                "message":"ok","identifiers":{"id":57,"idtype":"blogid","cid":40,"op":"edit"},"values":{"cid":"39"}}}""",
                headers = jsonHeaders)
        }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.comment.post(edit, EditBlogCommentPayload(hash, "Text")))
        }
    }

    @Test
    fun ownersCanDeleteASinglePendingCommentWithoutFetchingAnEditForm(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            calls++
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields(*selectors, *blog, "op" to "delete", "cid" to "41")
            request.formFields().assertFields("formhash" to hash.value, "deletesubmit" to "true")
            respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog_comment","message_code":"do_success",
                "message":"操作成功 ","identifiers":{"id":57,"idtype":"blogid","cid":41,"op":"delete"},"values":{"cid":41}}}""",
                headers = jsonHeaders)
        }.use { api ->
            val query = edit.copy(commentId = BlogCommentId(41))
            val deleted = api.home.spacecp.comment.delete(query, DeleteBlogCommentPayload(hash)).successValue()
            assertEquals(query.commentId, deleted.commentId)
            assertEquals("delete", deleted.action)
            assertNull(deleted.moderated)
        }
        assertEquals(1, calls)
    }

    @Test
    fun invisibleReplySourcesAreNeverRetriedAsStandaloneComments(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            calls++
            request.url.parameters.assertFields(*selectors, "idtype" to "picid", "id" to "6", "cid" to "8")
            respond("""{"success":false,"api_version":"1.0","error":{"code":"comment_not_found","message":"unavailable"}}""",
                HttpStatusCode.NotFound, jsonHeaders)
        }.use { api ->
            val query = SpaceCommentQuery(SpaceCommentTarget.Photo(AlbumPictureId(6)), BlogCommentId(8))
            val result = api.home.spacecp.comment.post(query, BlogCommentPayload(hash, "Reply"))
            assertEquals("comment_not_found", assertIs<YamiboResult.ApiFailure>(result).code)
        }
        assertEquals(1, calls)
    }

    @Test
    fun oversizeUtf8InputOrInvalidTargetsNeverSendAPartialWrite(): Unit = runBlocking {
        val maximum = "字".repeat(65535 / 3)
        val accepted = EditBlogCommentPayload(hash, maximum)
        assertFailsWith<IllegalArgumentException> { accepted.copy(message = maximum + "!") }
        assertFailsWith<IllegalArgumentException> { edit.copy(commentId = BlogCommentId(0)) }
        assertFailsWith<IllegalArgumentException> { BlogCommentQuery(edit.blogId, BlogCommentId(0)) }
        fixture { fail("Invalid comments should not reach the network") }.use { api ->
            val comments = api.home.spacecp.comment
            assertFailsWith<IllegalArgumentException> {
                comments.post(BlogCommentQuery(edit.blogId), BlogCommentPayload(hash, maximum + "!"))
            }
            assertFailsWith<IllegalArgumentException> {
                comments.post(SpaceCommentQuery(SpaceCommentTarget.Wall(UserId(0))), BlogCommentPayload(hash, "Text"))
            }
        }
    }
}
