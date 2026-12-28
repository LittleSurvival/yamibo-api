package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.payload.DeletePostPayload
import io.github.littlesurvival.dto.payload.EditPostPayload
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.value.*
import io.github.littlesurvival.rest.codec.threadPageSerializer
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** forum/post/edit captures with credentials removed and a synthetic origin. */
class PostEditContractTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val hash = testHash()
    private val query = EditPostQuery(ForumId(2), ThreadId(252), PostId(332))

    private fun form(name: String): String {
        val doc = Json.parseToJsonElement(saved(name)).jsonObject
        val data = doc.getValue("data").jsonObject + ("formhash" to JsonPrimitive(hash.value))
        return JsonObject(doc + ("data" to JsonObject(data))).toString()
    }

    @Test
    fun moderatorAuthorAndSpecialPostDecisionsSurviveWireMappingAndCache() {
        val page = Json.parseToJsonElement(saved("viewthread")).jsonObject.getValue("data").jsonObject
        val keys = listOf("can_edit", "can_get_edit_form", "can_delete", "can_append", "can_postreview", "can_select_bestanswer")
        val source = page.getValue("posts").jsonArray.first().jsonObject - keys
        fun decode(vararg flags: JsonElement) = json.decodeFromJsonElement(threadPageSerializer, JsonObject(
            page + ("posts" to JsonArray(listOf(JsonObject(source + keys.zip(flags.toList())))))
        ))
        val yes = JsonPrimitive(true)
        val no = JsonPrimitive(false)
        val moderator = decode(yes, no, yes, no, yes, no)
        val permission = moderator.posts.single().permissions
        assertEquals(true, permission.canEdit)
        assertEquals(false, permission.canGetEditForm)
        assertEquals(true, permission.canDelete)
        assertEquals(false, permission.canAppend)
        assertEquals(true, permission.canPostReview)
        assertEquals(false, permission.canSelectBestAnswer)
        assertEquals(moderator, Json.decodeFromString<ThreadPage>(Json.encodeToString(moderator)))
        val author = decode(yes, yes, no, yes, no, yes).posts.single().permissions
        assertEquals(true, author.canGetEditForm)
        assertEquals(false, author.canDelete)
        val special = decode(no, no, yes).posts.single().permissions
        assertEquals(false, special.canEdit)
        assertEquals(true, special.canDelete)
        val malformed = listOf(JsonNull, JsonPrimitive("true"), JsonPrimitive(1), JsonArray(emptyList()), JsonObject(emptyMap()))
        for (legacy in listOf(decode()) + malformed.map { value -> decode(*Array(keys.size) { value }) }) {
            with(legacy.posts.single().permissions) {
                assertTrue(listOf(canEdit, canGetEditForm, canDelete, canAppend, canPostReview, canSelectBestAnswer).all { it == null })
            }
        }
    }

    @Test
    fun authorGetsSourceRatherThanDisplayHtmlAndSeparateFileDecisions(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "post", "action" to "edit", "fid" to "2", "tid" to "252", "pid" to "332")
            respond(form("edit-form"), headers = jsonHeaders)
        }.use { api ->
            val result = api.forum.post.edit.get(query)
            val data = result.successValue()
            assertEquals(hash, data.formHash)
            assertEquals(query.postId, data.post.pid)
            assertEquals("[test] A & B", data.post.subject)
            assertEquals("[test] A &amp; B", data.thread.subject)
            assertEquals("First line <page> & [b]text[/b]\nSecond line [groupid=10]name[/groupid]", data.post.message)
            assertTrue(data.post.useSignature && data.post.parseUrlOff && !data.post.bbCodeOff)
            assertTrue(data.thread.hiddenReplies && data.thread.allowNoticeAuthor)
            assertEquals(1, data.thread.orderType)
            assertEquals(10, data.thread.readPermission)
            assertTrue(data.canDelete == true)
            assertNull(data.poll)
            assertEquals(10, data.limits.minPost)
            assertEquals(false, data.editor.allowSetAttachmentPermission)
            assertNull(data.attachments.remainingBytes)
            assertEquals(AttachmentId(84), data.attachments.unused.single().aid)
            val files = assertNotNull(data.attachments.used)
            assertEquals(listOf(true, false), files.map { it.canDelete })
            assertEquals(AttachmentId(92), files.first().aid)
            assertEquals(3, files.first().price)
            assertEquals(10, files.first().readPermission)
            assertFalse(result.message().contains(data.post.message))
        }
    }

    @Test
    fun aGuestCannotReceiveAuthorSourceEvenWhenAllPostIdsMatch(): Unit = runBlocking {
        val guest = form("edit-form").replace("\"is_logged_in\":true", "\"is_logged_in\":false")
        fixture { respond(guest, headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.forum.post.edit.get(query))
        }
    }

    @Test
    fun replyUsesItsOwnSourceAndRejectsForeignFormsAndNonBooleanGrants(): Unit = runBlocking {
        val doc = Json.parseToJsonElement(form("edit-form")).jsonObject
        val data = doc.getValue("data").jsonObject
        val source = data.getValue("post").jsonObject
        val malformed = JsonPrimitive("true")
        val attachments = data.getValue("attachments").jsonObject
        val file = attachments.getValue("used").jsonArray.first().jsonObject
        val reply = JsonObject(data + mapOf(
            "post" to JsonObject(source + mapOf("first" to JsonPrimitive(false), "subject" to JsonPrimitive(""))),
            "can_delete" to malformed,
            "editor" to JsonObject(data.getValue("editor").jsonObject + ("allowanonymous" to malformed)),
            "attachments" to JsonObject(attachments + ("used" to JsonArray(listOf(JsonObject(file + ("can_delete" to malformed)))))),
        ))
        fixture { request ->
            if (request.method == HttpMethod.Get) {
                respond(JsonObject(doc + ("data" to reply)).toString(), headers = jsonHeaders)
            } else {
                request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "true",
                    "message" to source.getValue("message").jsonPrimitive.content)
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit","message_code":"post_edit_succeed",
                    "message":"ok","identifiers":{"fid":2,"tid":252,"pid":332}}}""", headers = jsonHeaders)
            }
        }.use { api ->
            val edit = api.forum.post.edit
            for (foreign in listOf(query.copy(forumId = ForumId(3)), query.copy(threadId = ThreadId(253)),
                query.copy(postId = PostId(333)))) {
                assertIs<YamiboResult.Failure>(edit.get(foreign))
            }
            val form = edit.get(query).successValue()
            assertFalse(form.post.isFirst)
            assertEquals("", form.post.subject)
            assertNull(form.poll)
            assertNull(form.canDelete)
            assertNull(form.editor.allowAnonymous)
            assertNull(form.attachments.used?.single()?.canDelete)
            edit.post(query, EditPostPayload(form.formHash, form.post.message)).successValue()
        }
    }

    @Test
    fun pollOptionsRemainReadOnlyAndEmptyFieldsAreNeverInferred(): Unit = runBlocking {
        val pollQuery = EditPostQuery(ForumId(2), ThreadId(5), PostId(6))
        var writes = 0
        fixture { request ->
            request.url.parameters.assertFields("mod" to "post", "action" to "edit", "fid" to "2", "tid" to "5", "pid" to "6")
            if (request.method == HttpMethod.Get) {
                respond(form("edit-poll"), headers = jsonHeaders)
            } else {
                val fields = request.formFields()
                val fixed = arrayOf("formhash" to hash.value, "editsubmit" to "true")
                when (++writes) {
                    1 -> fields.assertFields(*fixed, "message" to "更新 & +")
                    2 -> fields.assertFields(*fixed, "message" to "", "subject" to "標題")
                    3 -> fields.assertFields(*fixed, "message" to "原文", "subject" to "")
                    else -> fail("Unexpected retry")
                }
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit","message_code":"post_edit_succeed",
                    "message":"ok","identifiers":{"fid":2,"tid":5,"pid":6},"values":[]}}""", headers = jsonHeaders)
            }
        }.use { api ->
            val edit = api.forum.post.edit
            val data = edit.get(pollQuery).successValue()
            val poll = assertNotNull(data.poll)
            assertTrue(poll.visible && poll.publicVoters && !poll.multiple)
            assertEquals(1, poll.maxChoices)
            assertEquals(0L, poll.expiration)
            assertEquals(listOf(1, 2), poll.options.map { it.displayOrder })
            assertEquals(PollOptionId(2), poll.options.last().id)
            assertEquals("Fixture option A", poll.options.first().text)
            edit.post(pollQuery, EditPostPayload(data.formHash, "更新 & +")).successValue()
            edit.post(pollQuery, EditPostPayload(data.formHash, "", "標題")).successValue()
            edit.post(pollQuery, EditPostPayload(data.formHash, "原文", "")).successValue()
        }
        assertEquals(3, writes)
    }

    @Test
    fun anEditAndADeletionCannotConfirmEachOtherOrAnotherTarget(): Unit = runBlocking {
        val target = EditPostQuery(ForumId(2), ThreadId(257), PostId(339))
        val deleted = saved("edit-deleted")
        val rejected = listOf(
            target to deleted.replace("post_edit_delete_succeed", "post_edit_succeed"),
            target to deleted.replace("\"post_edit\"", "\"post_reply\""),
            target.copy(forumId = ForumId(3)) to deleted,
            target.copy(threadId = ThreadId(258)) to deleted,
            target.copy(postId = PostId(340)) to deleted,
        )
        var response = deleted
        var calls = 0
        fixture {
            calls++
            respond(response, headers = jsonHeaders)
        }.use { api ->
            val edit = api.forum.post.edit
            assertIs<YamiboResult.Failure>(edit.post(target, EditPostPayload(hash, "修訂")))
            for ((requested, body) in rejected) {
                response = body
                assertIs<YamiboResult.Failure>(edit.delete(requested, DeletePostPayload(hash)))
            }
        }
        assertEquals(1 + rejected.size, calls)
    }

    @Test
    fun nativeValuesCannotContradictTheRequestedDeletionEvenWhenIdentifiersMatch(): Unit = runBlocking {
        val target = EditPostQuery(ForumId(2), ThreadId(257), PostId(339))
        val doc = Json.parseToJsonElement(saved("edit-deleted")).jsonObject
        val data = doc.getValue("data").jsonObject
        val values = data.getValue("values").jsonObject
        for ((key, other) in mapOf("fid" to JsonPrimitive("3"), "tid" to JsonPrimitive("258"), "pid" to JsonPrimitive(340))) {
            val conflicting = JsonObject(values + (key to other))
            val reply = JsonObject(doc + ("data" to JsonObject(data + ("values" to conflicting))))
            var sends = 0
            fixture {
                sends++
                respond(reply.toString(), headers = jsonHeaders)
            }.use { api ->
                assertIs<YamiboResult.Failure>(api.forum.post.edit.delete(target, DeletePostPayload(hash)), key)
            }
            assertEquals(1, sends)
        }
    }

    @Test
    fun anEditKeepsModerationCodesButCannotAcceptAPermissionDenialAsConfirmation(): Unit = runBlocking {
        val denied = "post_edit_nopermission"
        val moderation = listOf("edit_newthread_mod_succeed", "edit_reply_mod_succeed", "auditstatuson_succeed", "audit_edit_succeed")
        for (code in moderation + denied) {
            var sends = 0
            fixture {
                sends++
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit","message_code":"$code",
                    "message":"example","identifiers":{"fid":2,"tid":252,"pid":332}}}""", headers = jsonHeaders)
            }.use { api ->
                val result = api.forum.post.edit.post(query, EditPostPayload(hash, "修訂"))
                if (code == denied) assertIs<YamiboResult.Failure>(result)
                else assertEquals(code, result.successValue().messageCode)
            }
            assertEquals(1, sends)
        }
    }

    @Test
    fun wholePostDeletionRequiresNeitherSourceNorAnAuthorForm(): Unit = runBlocking {
        val target = EditPostQuery(ForumId(2), ThreadId(257), PostId(339))
        var calls = 0
        fixture { request ->
            calls++
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields("mod" to "post", "action" to "edit", "fid" to "2", "tid" to "257", "pid" to "339")
            request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "true", "delete" to "1")
            respond(saved("edit-deleted"), headers = jsonHeaders)
        }.use { api ->
            val deleted = api.forum.post.edit.delete(target, DeletePostPayload(hash)).successValue()
            assertEquals("post_edit_delete_succeed", deleted.messageCode)
            assertEquals(target.postId, deleted.postId)
        }
        assertEquals(1, calls)
    }

    @Test
    fun rejectedDraftScheduledAndSpecialEditsNeverFallBackToPublishingOrReplaying(): Unit = runBlocking {
        for ((status, code) in listOf(409 to "post_edit_conflict", 400 to "unsupported_post_special", 403 to "post_edit_nopermission")) {
            var attempts = 0
            fixture { request ->
                attempts++
                request.formFields().assertFields("formhash" to hash.value, "editsubmit" to "true", "message" to "修訂")
                respond("""{"success":false,"api_version":"1.0","error":{"code":"$code","message":"rejected"}}""",
                    HttpStatusCode.fromValue(status), jsonHeaders)
            }.use { api ->
                val rejected = assertIs<YamiboResult.ApiFailure>(api.forum.post.edit.post(query, EditPostPayload(hash, "修訂")))
                assertEquals(status, rejected.statusCode)
                assertEquals(code, rejected.code)
            }
            assertEquals(1, attempts)
        }
    }
}
