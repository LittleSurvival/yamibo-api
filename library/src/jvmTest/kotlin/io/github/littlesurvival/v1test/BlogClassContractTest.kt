package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.BlogClassPayload
import io.github.littlesurvival.dto.payload.DeleteBlogClassPayload
import io.github.littlesurvival.dto.query.BlogClassQuery
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** home/spacecp/class GET tool and independent add/edit/delete forms. */
class BlogClassContractTest {
    private val hash = testHash()
    private val query = BlogClassQuery(BlogClassId(42))
    private val selectors = arrayOf("mod" to "spacecp", "ac" to "class")

    @Test
    fun ownerListReadsNestedRowsWithDatabaseStringsAndKeepsAnExplicitEmptyList(): Unit = runBlocking {
        for (rows in listOf("[]", """[{"classid":"65536","classname":"閱讀","dateline":"1798476363"}]""")) {
            fixture { request ->
                assertEquals(HttpMethod.Get, request.method)
                request.url.parameters.assertFields(*selectors)
                respond("""{"api_version":"1.0","data":{"ac":"class","data":{"classes":$rows},
                    "viewer":{"groupid":12,"is_admin":false,"is_logged_in":true,"uid":2,"username":"fixture"}},"success":true}""",
                    headers = jsonHeaders)
            }.use { api ->
                val result = api.home.spacecp.blogClass.get().successValue()
                assertEquals(UserId(2), result.viewer.uid)
                if (rows == "[]") {
                    assertTrue(result.classes.isEmpty())
                } else {
                    val row = result.classes.single()
                    assertEquals(BlogClassId(65536), row.classId)
                    assertEquals("閱讀", row.name)
                    assertEquals(1798476363L, row.dateline)
                }
            }
        }
    }

    @Test
    fun separateWriteFormsKeepTheTargetInTheUrlAndExposeReclassificationCount(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/home.php", request.url.encodedPath)
            val body = request.formFields()
            val form = "formhash" to hash.value
            val data = when (++calls) {
                1 -> {
                    request.url.parameters.assertFields(*selectors, "op" to "add")
                    body.assertFields(form, "addsubmit" to "true", "classname" to "閱讀 + &")
                    """{"operation":"add","classid":42,"classname":"閱讀 + &amp;","dateline":1798476363}"""
                }
                2 -> {
                    request.url.parameters.assertFields(*selectors, "op" to "edit", "classid" to "42")
                    body.assertFields(form, "editsubmit" to "true", "classname" to "筆記")
                    """{"operation":"edit","classid":42,"classname":"筆記","dateline":1798476363}"""
                }
                3 -> {
                    request.url.parameters.assertFields(*selectors, "op" to "delete", "classid" to "42")
                    body.assertFields(form, "deletesubmit" to "true")
                    """{"operation":"delete","classid":42,"unclassified_count":3}"""
                }
                else -> fail("Unexpected write")
            }
            respond("""{"success":true,"api_version":"1.0","data":$data}""", headers = jsonHeaders)
        }.use { api ->
            val classes = api.home.spacecp.blogClass
            val added = classes.add(BlogClassPayload(hash, "閱讀 + &")).successValue()
            assertEquals(query.classId, added.classId)
            assertEquals("閱讀 + &amp;", added.className)
            val renamed = classes.edit(query, BlogClassPayload(hash, "筆記")).successValue()
            assertEquals(added.dateline, renamed.dateline)
            assertEquals(added.classId, renamed.classId)
            val removed = classes.delete(query, DeleteBlogClassPayload(hash)).successValue()
            assertEquals(added.classId, removed.classId)
            assertEquals(3, removed.unclassifiedCount)
        }
        assertEquals(3, calls)
    }

    @Test
    fun conflictsNeverFallBackToInlineClassCreationOrReplay(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            calls++
            request.url.parameters.assertFields(*selectors, "op" to "add")
            respond("""{"success":false,"api_version":"1.0","error":{"code":"blog_class_exists","message":"Another blog class has this name"}}""",
                HttpStatusCode.Conflict, jsonHeaders)
        }.use { api ->
            val result = api.home.spacecp.blogClass.add(BlogClassPayload(hash, "閱讀"))
            assertEquals("blog_class_exists", assertIs<YamiboResult.ApiFailure>(result).code)
        }
        assertEquals(1, calls)
    }

    @Test
    fun classNamesCountCharactersAndExistingClassIdsCanExceedTheBlogColumnLimit() {
        val name = "📚".repeat(40)
        assertEquals(name, BlogClassPayload(hash, name).className)
        for (bad in listOf(" ", "a\nb", "a\u007fb", name + "x")) {
            assertFailsWith<IllegalArgumentException> { BlogClassPayload(hash, bad) }
        }
        assertEquals(65536, BlogClassQuery(BlogClassId(65536)).classId.value)
        assertFailsWith<IllegalArgumentException> { BlogClassQuery(BlogClassId(0)) }
        assertFailsWith<IllegalArgumentException> { BlogClassQuery(BlogClassId(16_777_216)) }
    }
}
