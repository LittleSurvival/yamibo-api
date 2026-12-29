package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.model.BlogPrivacy
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.BlogDetailQuery
import io.github.littlesurvival.dto.query.DeleteBlogQuery
import io.github.littlesurvival.dto.query.EditBlogQuery
import io.github.littlesurvival.dto.value.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** spacecp/blog/get and space/blog/detail-and-comments-html with synthetic content. */
class BlogEditorContractTest {
    private val query = EditBlogQuery(BlogId(5))
    private val hash = testHash()
    private val editor = arrayOf("mod" to "spacecp", "ac" to "blog")
    private val submit = arrayOf("formhash" to hash.value, "blogsubmit" to "true")
    private val success = """{"api_version":"1.0","success":true,"data":{"identifiers":{"blogid":5},
        "message":"ok","message_code":"do_success","operation":"blog","values":[]}}"""

    private fun form(change: MutableMap<String, JsonElement>.() -> Unit = {}): String {
        val doc = Json.parseToJsonElement(saved("blog-editor")).jsonObject
        val data = doc.getValue("data").jsonObject.toMutableMap()
        data["formhash"] = JsonPrimitive(hash.value)
        data.change()
        return JsonObject(doc + ("data" to JsonObject(data))).toString()
    }

    @Test
    fun createAndEditFormsUseDistinctTargetsAndKeepTheUnrenderedSource(): Unit = runBlocking {
        val create = form {
            put("operation", JsonPrimitive("create"))
            put("can_delete", JsonPrimitive(false))
            put("blog", buildJsonObject {
                put("blogid", 0)
                put("subject", "")
                put("message", "")
                put("classid", 0)
                put("catid", 0)
                put("tag", "")
                put("friend", 0)
                put("noreply", false)
                put("has_password", false)
                put("target_names", "")
            })
        }
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
            val params = request.url.parameters
            when (params["blogid"]) {
                null -> {
                    params.assertFields(*editor)
                    respond(create, headers = jsonHeaders)
                }
                "5" -> {
                    params.assertFields(*editor, "blogid" to "5")
                    respond(form(), headers = jsonHeaders)
                }
                else -> respond(form(), headers = jsonHeaders)
            }
        }.use { api ->
            val blogs = api.home.spacecp.blog
            val blank = blogs.get().successValue()
            assertEquals("create", blank.operation)
            assertEquals(BlogId(0), blank.blog.blogId)
            assertEquals(false, blank.canDelete)
            assertTrue(blank.blog.tags.isEmpty())
            val result = blogs.get(query)
            val edit = result.successValue()
            assertEquals("edit", edit.operation)
            assertTrue(hash == edit.formHash)
            assertEquals(query.blogId, edit.blog.blogId)
            assertEquals("<b>Example &amp; source</b>", edit.blog.message)
            assertEquals(BlogClassId(6), edit.blog.classId)
            assertEquals("Example class", edit.classes.single().name)
            assertEquals(BlogCategoryId(3), edit.blog.categoryId)
            assertEquals(edit.blog.categoryId, edit.categories.single().categoryId)
            assertEquals(BlogCategoryId(0), edit.categories.single().parentId)
            assertEquals(true, edit.categoryEnabled)
            assertEquals(true, edit.categoryRequired)
            assertEquals(true, edit.canChangePrivacy)
            assertEquals(true, edit.canDelete)
            assertEquals(false, edit.allowHtml)
            assertEquals(80, edit.maxSubject)
            assertEquals(true, edit.verification?.requiresCaptcha)
            assertEquals(false, edit.verification?.requiresQuestion)
            assertEquals(4, edit.blog.friend)
            assertTrue(edit.blog.hasPassword && edit.blog.noReply)
            assertEquals(listOf("two words"), edit.blog.tags)
            assertEquals(emptyList(), edit.blog.readers)
            assertFalse(result.message().contains(hash.value) || result.message().contains(edit.blog.message))
            assertIs<YamiboResult.Failure>(blogs.get(EditBlogQuery(BlogId(6))))
        }
    }

    @Test
    fun omittedAudienceAndMalformedCapabilitiesDoNotGrantAccess(): Unit = runBlocking {
        val manager = form {
            put("blog", JsonObject(getValue("blog").jsonObject - "target_names"))
            put("can_change_privacy", JsonPrimitive(false))
            remove("can_delete")
            put("allowhtml", JsonNull)
        }
        fixture { respond(manager, headers = jsonHeaders) }.use { api ->
            val edit = api.home.spacecp.blog.get(query).successValue()
            assertEquals(false, edit.canChangePrivacy)
            assertNull(edit.blog.targetNames)
            assertNull(edit.blog.readers)
            assertNull(edit.canDelete)
            assertNull(edit.allowHtml)
        }
        val author = form {
            put("blog", JsonObject(getValue("blog").jsonObject + mapOf(
                "friend" to JsonPrimitive(2), "target_names" to JsonPrimitive("readerA readerB"),
                "has_password" to JsonPrimitive(false),
            )))
            put("can_delete", JsonPrimitive("true"))
        }
        fixture { respond(author, headers = jsonHeaders) }.use { api ->
            val edit = api.home.spacecp.blog.get(query).successValue()
            assertNull(edit.canDelete)
            assertEquals(listOf("readerA", "readerB"), edit.blog.readers)
            assertFalse(edit.blog.toString().contains("readerA"))
        }
    }

    @Test
    fun detailRetainsIndependentSourceAndCommentPermissionsAcrossVersions(): Unit = runBlocking {
        val detail = saved("blog-editor-detail")
        fixture { request ->
            val id = request.url.parameters["id"]
            request.url.parameters.assertFields("mod" to "space", "do" to "blog", "id" to checkNotNull(id), "page" to "1")
            respond(if (id == "1") saved("blog-detail") else detail, headers = jsonHeaders)
        }.use { api ->
            val blogs = api.home.space.blog
            val old = blogs.get(BlogDetailQuery(BlogId(1))).successValue()
            assertNull(old.blog.messageRaw)
            assertNull(old.permissions.canDelete)
            val result = blogs.get(BlogDetailQuery(BlogId(41)))
            val page = result.successValue()
            assertTrue(page.permissions.canEdit)
            assertEquals(true, page.permissions.canDelete)
            assertEquals("<b>Source</b>", page.blog.messageRaw)
            assertEquals("<b>Rendered</b>", page.blog.contentHtml)
            assertFalse(result.message().contains("Source"))
            val comment = page.comments.single()
            assertEquals(BlogCommentId(26), comment.commentId)
            assertEquals(false, comment.contentVisible)
            assertEquals("", comment.contentText)
            assertEquals("", comment.contentHtml)
            assertEquals(false, comment.canReply)
            assertEquals(false, comment.canEdit)
            assertTrue(comment.canDelete)
            assertIs<YamiboResult.Failure>(blogs.get(BlogDetailQuery(BlogId(42))))
        }
        val missing = detail.replace("\"content_visible\": false,", "")
            .replace("\"can_reply\": false", "\"can_reply\": null")
            .replace("\"can_edit\": false", "\"can_edit\": \"true\"")
        fixture { respond(missing, headers = jsonHeaders) }.use { api ->
            val comment = api.home.space.blog.get(BlogDetailQuery(BlogId(41))).successValue().comments.single()
            assertNull(comment.contentVisible)
            assertNull(comment.canEdit)
            assertNull(comment.canReply)
        }
    }

    @Test
    fun aGuestCannotUseAnAuthorsEditorOrRawSourceEvenWhenTheTargetMatches(): Unit = runBlocking {
        val guestForm = form {
            put("viewer", JsonObject(getValue("viewer").jsonObject + ("uid" to JsonPrimitive(0))))
        }
        val guestDetail = saved("blog-editor-detail").replace("\"is_logged_in\": true", "\"is_logged_in\": false")
        fixture { request ->
            respond(if (request.url.parameters["mod"] == "spacecp") guestForm else guestDetail, headers = jsonHeaders)
        }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.spacecp.blog.get(query))
            assertIs<YamiboResult.Failure>(api.home.space.blog.get(BlogDetailQuery(BlogId(41))))
        }
    }

    @Test
    fun anUnconfirmedPrivacyGrantCannotExposeTheAuthorsReaderList(): Unit = runBlocking {
        val reader = testHash().value
        for (flag in listOf(JsonPrimitive(false), JsonPrimitive("true"), JsonNull, null)) {
            val response = form {
                put("blog", JsonObject(getValue("blog").jsonObject + mapOf(
                    "friend" to JsonPrimitive(2), "target_names" to JsonPrimitive(reader),
                    "has_password" to JsonPrimitive(false),
                )))
                if (flag == null) remove("can_change_privacy") else put("can_change_privacy", flag)
            }
            fixture { respond(response, headers = jsonHeaders) }.use { api ->
                val failure = assertIs<YamiboResult.Failure>(api.home.spacecp.blog.get(query))
                assertFalse(reader in failure.message())
            }
        }
    }

    @Test
    fun nonEditorsCannotReceiveRawSourceAndHiddenCommentsCannotCarryTextOrHtml(): Unit = runBlocking {
        val detail = saved("blog-editor-detail")
        for (response in listOf(
            detail.replace("\"can_edit\": true", "\"can_edit\": false"),
            detail.replace("\"can_edit\": true", "\"can_edit\": \"true\""),
            detail.replace("\"message_text\": \"\"", "\"message_text\": \"example\""),
            detail.replace("\"message_html\": \"\"", "\"message_html\": \"<b>example</b>\""),
        )) {
            fixture { respond(response, headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.space.blog.get(BlogDetailQuery(BlogId(41))))
            }
        }
    }

    @Test
    fun allFivePrivacyModesKeepAudienceAndPasswordInTheCorrectFormOnly(): Unit = runBlocking {
        val password = testHash().value.take(6) + "+&字"
        val names = mutableListOf("readerA", "readerB")
        val choices = listOf(
            BlogPrivacy.Public, BlogPrivacy.Friends, BlogPrivacy.Readers(names), BlogPrivacy.Private,
            BlogPrivacy.Password(password),
        )
        names.clear()
        for ((friend, choice) in choices.withIndex()) {
            val extra = when (friend) {
                2 -> arrayOf("target_names" to "readerA readerB")
                4 -> arrayOf("password" to password)
                else -> emptyArray()
            }
            val message = "文字 + &"
            fixture { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
                if (request.url.parameters["blogid"] == null) {
                    request.url.parameters.assertFields(*editor)
                    request.formFields().assertFields(*submit, "message" to message, "friend" to friend.toString(), *extra)
                } else {
                    request.url.parameters.assertFields(*editor, "blogid" to "5")
                    request.formFields().assertFields(*submit, "friend" to friend.toString(), *extra)
                }
                respond(success, headers = jsonHeaders)
            }.use { api ->
                val blogs = api.home.spacecp.blog
                val create = CreateBlogPayload(hash, message, choice)
                val created = blogs.post(create).successValue()
                assertEquals(query.blogId, created.blogId)
                assertNull(created.moderated)
                val update = UpdateBlogPayload(hash, privacy = choice)
                blogs.post(query, update).successValue()
                for (item in listOf(choice, create, update)) {
                    assertFalse(item.toString().contains(password) || item.toString().contains("readerA"))
                }
            }
        }
    }

    @Test
    fun partialEditsPreserveOmittedRestrictionsAndDistinguishClearingZeroAndFalse(): Unit = runBlocking {
        val captcha = CaptchaAnswer(testHash().value, testHash().value)
        val question = SecurityAnswer(testHash().value, testHash().value)
        val tags = mutableListOf("two words")
        val body = "Line A + &\n第二行"
        val change = UpdateBlogPayload(hash, message = body, classSelection = BlogClassSelection.Create("新分類"),
            categoryId = BlogCategoryId(3), noReply = true, tags = tags, plainText = true, makeFeed = true,
            verification = PostVerification(captcha, question))
        tags.clear()
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            request.url.parameters.assertFields(*editor, "blogid" to "5")
            val fields = request.formFields()
            when (++calls) {
                1 -> fields.assertFields(*submit, "subject" to "title")
                2 -> fields.assertFields(*submit, "subject" to "", "classid" to "0", "catid" to "0", "tag" to "",
                    "noreply" to "0", "plaintext" to "0", "makefeed" to "0", "hot" to "0")
                3 -> fields.assertFields(*submit, "message" to body, "classid" to "new:新分類", "catid" to "3",
                    "tag" to "two words,", "noreply" to "1", "plaintext" to "1", "makefeed" to "1",
                    "seccodehash" to captcha.hash, "seccodeverify" to captcha.answer,
                    "secqaahash" to question.hash, "secanswer" to question.answer)
                else -> fail("Unexpected duplicate write")
            }
            respond(success.replace("\"values\":[]", "\"moderated\":true,\"values\":[]"), headers = jsonHeaders)
        }.use { api ->
            val blogs = api.home.spacecp.blog
            val first = blogs.post(query, UpdateBlogPayload(hash, subject = "title")).successValue()
            assertEquals(true, first.moderated)
            blogs.post(query, UpdateBlogPayload(hash, subject = "",
                classSelection = BlogClassSelection.Existing(BlogClassId(0)), categoryId = BlogCategoryId(0),
                tags = emptyList(), noReply = false, plainText = false, makeFeed = false, hot = 0)).successValue()
            blogs.post(query, change).successValue()
            assertEquals(3, calls)
        }
    }

    @Test
    fun deletionRequiresTheSelectedBlogAndCannotBeConfirmedByAnEdit(): Unit = runBlocking {
        val deleted = success.replace("""{"blogid":5}""", """{"blogid":5,"op":"delete"}""")
        val replies = listOf(success, deleted.replace("blogid\":5", "blogid\":6"),
            deleted.replace("do_success", "blog_nopermission"), deleted)
        var sends = 0
        fixture { request ->
            request.url.parameters.assertFields(*editor, "op" to "delete", "blogid" to "5")
            request.formFields().assertFields("formhash" to hash.value, "deletesubmit" to "true")
            respond(replies[sends++], headers = jsonHeaders)
        }.use { api ->
            for (i in replies.indices) {
                val result = api.home.spacecp.blog.post(DeleteBlogQuery(query.blogId), DeleteBlogPayload(hash))
                if (i == replies.lastIndex) assertEquals(query.blogId, result.successValue().blogId)
                else assertIs<YamiboResult.Failure>(result)
                assertEquals(i + 1, sends)
            }
        }
    }

    @Test
    fun privateSyncNeverAcceptsAnotherBlogOrConflictingIdentifiers(): Unit = runBlocking {
        val update = UpdatePrivateBlogPayload(hash, "example", testHash().value, BlogClassSelection.Existing(BlogClassId(0)))
        val wrongId = success.replace("""{"blogid":5}""", """{"blogid":6}""")
        for (reply in listOf(wrongId, wrongId.replace("[]", """{"blogid":5}"""),
            success.replace("[]", """{"blogid":6}"""), success.replace("""{"blogid":5}""", "[]"),
            success.replace("""{"blogid":5}""", """{"blogid":5,"op":"delete"}"""))) {
            var sends = 0
            fixture { request ->
                sends++
                assertEquals("3", request.formFields()["friend"])
                respond(reply, headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Failure>(api.home.spacecp.blog.post(query, update)) }
            assertEquals(1, sends)
        }
    }

    @Test
    fun rejectedPrivateUpdatesNeverBecomeCreatesOrPublicRetries(): Unit = runBlocking {
        val title = testHash().value
        val body = testHash().value
        val selection = BlogClassSelection.Existing(BlogClassId(0))
        val create = CreatePrivateBlogPayload(hash, title, body, selection)
        val update = UpdatePrivateBlogPayload(hash, title, body, selection)
        var calls = 0
        fixture { request ->
            request.formFields().assertFields(*submit, "subject" to title, "message" to body, "friend" to "3", "classid" to "0")
            request.assertAudienceRequired("blogsubmit", "friend")
            if (++calls == 1) {
                request.url.parameters.assertFields(*editor)
                respond(success, headers = jsonHeaders)
            } else {
                request.url.parameters.assertFields(*editor, "blogid" to "5")
                respond("""{"api_version":"1.0","success":false,"error":{"code":"blog_edit_conflict",
                    "message":"Existing blog settings cannot be preserved"}}""", HttpStatusCode.Conflict, jsonHeaders)
            }
        }.use { api ->
            val blogs = api.home.spacecp.blog
            blogs.post(create).successValue()
            val result = assertIs<YamiboResult.ApiFailure>(blogs.post(query, update))
            assertEquals(409, result.statusCode)
            assertEquals("blog_edit_conflict", result.code)
            assertEquals(2, calls)
            for (item in listOf(create, update)) {
                assertFalse(item.toString().contains(title) || item.toString().contains(body))
            }
        }
    }

    @Test
    fun invalidFieldsCannotChangeAnAudienceOrBecomeAnImplicitClear() {
        val secret = testHash().value.take(8)
        for (invalid in listOf("", " ", "0", " $secret", "$secret\n", secret.repeat(2), "\uD800")) {
            assertFailsWith<IllegalArgumentException> { BlogPrivacy.Password(invalid) }
        }
        BlogPrivacy.Password(secret + "🌸🌸")
        assertFailsWith<IllegalArgumentException> { BlogPrivacy.Password(secret + "🌸🌸🌸") }
        for (names in listOf(emptyList(), listOf(""), listOf("a b"), listOf("a,b"))) {
            assertFailsWith<IllegalArgumentException> { BlogPrivacy.Readers(names) }
        }
        assertFailsWith<IllegalArgumentException> { CreateBlogPayload(hash, " ", BlogPrivacy.Public) }
        assertFailsWith<IllegalArgumentException> { UpdateBlogPayload(hash, plainText = true) }
        assertFailsWith<IllegalArgumentException> { UpdateBlogPayload(hash, tags = listOf("!")) }
        assertFailsWith<IllegalArgumentException> { UpdateBlogPayload(hash, hot = 16_777_216) }
        assertFailsWith<IllegalArgumentException> { UpdateBlogPayload(hash, categoryId = BlogCategoryId(65536)) }
        assertFailsWith<IllegalArgumentException> {
            UpdateBlogPayload(hash, classSelection = BlogClassSelection.Existing(BlogClassId(65536)))
        }
    }
}
