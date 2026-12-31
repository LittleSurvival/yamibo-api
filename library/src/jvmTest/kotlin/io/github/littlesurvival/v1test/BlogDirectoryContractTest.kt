package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.SetBlogPinPayload
import io.github.littlesurvival.dto.query.*
import io.github.littlesurvival.dto.value.BlogCategoryId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

class BlogDirectoryContractTest {
    private val category = BlogCategoryId(65535)
    private val all = BlogListQuery(view = BlogView.All, categoryId = category)
    private val detail = BlogDetailQuery(BlogId(1))

    private fun document(name: String, update: MutableMap<String, JsonElement>.() -> Unit): String {
        val root = Json.parseToJsonElement(saved(name)).jsonObject
        val data = root.getValue("data").jsonObject.toMutableMap().apply(update)
        return JsonObject(root + ("data" to JsonObject(data))).toString()
    }

    private fun directory(id: Int = category.value, includeName: Boolean = true) = document("blog-list") {
        put("scope", JsonPrimitive("all"))
        put("categories", Json.parseToJsonElement("""[{"catid":65535,"name":"旅行"}]"""))
        val row = getValue("blogs").jsonArray.single().jsonObject
        put("blogs", JsonArray(listOf(JsonObject(row + buildJsonObject {
            put("catid", id)
            if (includeName) put("catname", "旅行")
            put("is_pinned", true)
            put("can_edit", false)
            put("can_delete", true)
            put("can_stick", false)
        }))))
    }

    @Test
    fun directoryUsesSystemCategoriesAndKeepsPinStateSeparateFromActions(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            request.url.parameters.assertFields("mod" to "space", "do" to "blog", "view" to "all",
                "order" to "dateline", "page" to "1", "catid" to "65535")
            respond(directory(), headers = jsonHeaders)
        }.use { api ->
            val page = api.home.space.blog.get(all).successValue()
            val option = assertNotNull(page.categories).single()
            assertEquals(category, option.categoryId)
            val row = page.blogs.single()
            assertEquals(category, row.categoryId)
            assertEquals(0, row.classId.value)
            assertEquals("旅行", option.name)
            assertEquals(option.name, row.categoryName)
            assertEquals(true, row.isPinned)
            assertEquals(false, row.canEdit)
            assertEquals(true, row.canDelete)
            assertEquals(false, row.canStick)
        }
    }

    @Test
    fun categoryFiltersAcceptOlderRowsWithoutNamesAndEmptyPages(): Unit = runBlocking {
        val empty = document("blog-list") {
            put("scope", JsonPrimitive("all"))
            put("categories", JsonArray(emptyList()))
            put("blogs", JsonArray(emptyList()))
            put("pagination", JsonObject(getValue("pagination").jsonObject + buildJsonObject {
                put("total", 0)
                put("returned", 0)
                put("total_pages", 0)
            }))
        }
        fixture { request ->
            respond(if (request.url.parameters["catid"] == "1") empty else directory(includeName = false), headers = jsonHeaders)
        }.use { api ->
            val blogs = api.home.space.blog
            val row = blogs.get(all).successValue().blogs.single()
            assertEquals(category, row.categoryId)
            assertNull(row.categoryName)
            assertEquals(true, row.isPinned)
            val page = blogs.get(all.copy(categoryId = BlogCategoryId(1))).successValue()
            assertEquals(0, page.pagination.total)
            assertTrue(page.blogs.isEmpty())
        }
    }

    @Test
    fun detailKeepsDeletedCategoryIdsAndRejectsCoercedPermissions(): Unit = runBlocking {
        val reply = document("blog-detail") {
            put("blog", JsonObject(getValue("blog").jsonObject + buildJsonObject {
                put("catid", 23)
                put("catname", "")
                put("is_pinned", false)
            }))
            put("permissions", JsonObject(getValue("permissions").jsonObject + ("can_stick" to JsonPrimitive("true"))))
        }
        fixture { respond(reply, headers = jsonHeaders) }.use { api ->
            val page = api.home.space.blog.get(detail).successValue()
            assertEquals(BlogCategoryId(23), page.blog.categoryId)
            assertEquals("", page.blog.categoryName)
            assertEquals(false, page.blog.isPinned)
            assertNull(page.permissions.canStick)
        }
    }

    @Test
    fun olderServersRemainReadableButCannotConfirmAFilterTheyIgnored(): Unit = runBlocking {
        fixture { request ->
            val params = request.url.parameters
            assertNull(params["catid"])
            respond(saved(if (params["id"] == null) "blog-list" else "blog-detail"), headers = jsonHeaders)
        }.use { api ->
            val blogs = api.home.space.blog
            val list = blogs.get().successValue()
            assertNull(list.categories)
            val row = list.blogs.single()
            assertNull(row.categoryId)
            assertNull(row.categoryName)
            assertNull(row.isPinned)
            assertNull(row.canEdit)
            assertNull(row.canDelete)
            assertNull(row.canStick)
            val page = blogs.get(detail).successValue()
            assertNull(page.blog.categoryId)
            assertNull(page.blog.categoryName)
            assertNull(page.blog.isPinned)
            assertNull(page.permissions.canStick)
        }
        for (reply in listOf(document("blog-list") { put("scope", JsonPrimitive("all")) }, directory(2))) {
            fixture { respond(reply, headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.home.space.blog.get(all))
            }
        }
    }

    @Test
    fun onlyPositiveCategoriesRequireThePublicDirectory() {
        for (view in listOf(BlogView.Mine, BlogView.Friends)) {
            BlogListQuery(view = view, categoryId = BlogCategoryId(0))
            assertFailsWith<IllegalArgumentException> { all.copy(view = view) }
        }
        for (invalid in listOf(-1, 65536)) {
            assertFailsWith<IllegalArgumentException> { all.copy(categoryId = BlogCategoryId(invalid)) }
        }
    }

    private val target = SetBlogPinQuery(BlogId(5))
    private val hash = testHash()
    private fun confirmation(pinned: Boolean) = """{"api_version":"1.0","success":true,"data":{
        "operation":"blog","message_code":"do_success","message":"ok","identifiers":{"blogid":5,"op":"stick"},
        "is_pinned":$pinned,"values":[]}}"""

    @Test
    fun pinAndUnpinSendOnlyTheExplicitStateToTheSelectedBlog(): Unit = runBlocking {
        assertFailsWith<IllegalArgumentException> { SetBlogPinQuery(BlogId(0)) }
        assertFailsWith<IllegalArgumentException> { SetBlogPinPayload(FormHash(" "), false) }
        for (pinned in listOf(true, false)) {
            val body = SetBlogPinPayload(hash, pinned)
            assertFalse(body.toString().contains(hash.value))
            fixture { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
                request.url.parameters.assertFields("mod" to "spacecp", "ac" to "blog", "op" to "stick", "blogid" to "5")
                request.formFields().assertFields("formhash" to hash.value, "sticksubmit" to "true",
                    "stickflag" to if (pinned) "1" else "0")
                respond(confirmation(pinned), headers = jsonHeaders)
            }.use { api ->
                val result = api.home.spacecp.blog.post(target, body).successValue()
                assertEquals(target.blogId, result.blogId)
                assertEquals("stick", result.action)
                assertEquals(pinned, result.isPinned)
            }
        }
    }

    @Test
    fun unconfirmedPinsAndConflictsNeverRetryOrFallBackToAnEdit(): Unit = runBlocking {
        val ok = confirmation(true)
        val replies = listOf(
            confirmation(false),
            ok.replace(""""is_pinned":true,""", ""),
            ok.replace(""""is_pinned":true""", """"is_pinned":"true""""),
            ok.replace("stick", "delete"),
            ok.replace(""""blogid":5""", """"blogid":6"""),
            ok.replace("[]", """{"blogid":6}"""),
            ok.replace(""""blogid":5,""", "").replace("[]", """{"blogid":5}"""),
        )
        var calls = 0
        fixture {
            val index = calls++
            if (index < replies.size) respond(replies[index], headers = jsonHeaders)
            else respond("""{"api_version":"1.0","success":false,"error":{"code":"blog_edit_conflict","message":"conflict"}}""",
                HttpStatusCode.Conflict, jsonHeaders)
        }.use { api ->
            val pin = SetBlogPinPayload(hash, true)
            repeat(replies.size) { assertIs<YamiboResult.Failure>(api.home.spacecp.blog.post(target, pin)) }
            val failure = assertIs<YamiboResult.ApiFailure>(api.home.spacecp.blog.post(target, pin))
            assertEquals(409, failure.statusCode)
            assertEquals("blog_edit_conflict", failure.code)
            assertEquals(replies.size + 1, calls)
        }
    }
}
