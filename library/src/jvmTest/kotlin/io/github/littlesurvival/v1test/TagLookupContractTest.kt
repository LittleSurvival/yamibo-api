package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.TagContentType
import io.github.littlesurvival.dto.query.TagNameQuery
import io.github.littlesurvival.dto.query.TagQuery
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.waf.DiscuzGrant
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class TagLookupContractTest {
    private val name = "標籤 A-1"
    private val tag = """{"tagid":7,"tagname":"$name","status":0,"url":"https://forum.example/t/7"}"""
    private val types = """"available_types":{"thread":true,"blog":true,"article":false,"doing":false}"""

    private fun success(data: String) = """{"success":true,"api_version":"1.0","data":{
        "platform":{"discuz_version":"X3.5","family":"X3.5"},
        "viewer":{"uid":0,"username":"","groupid":7,"is_logged_in":false,"is_admin":false},$data}}"""

    @Test
    fun indexHasNoContentOrTotalsAndCountUsesOnlyTheSelectedTagId(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/misc.php", request.url.encodedPath)
            val query = request.url.parameters
            if (query["type"] == null) {
                query.assertFields("mod" to "tag")
                respond(success(""""view":"index","tag":null,$types,
                    "pagination":{"page":1,"per_page":100,"returned":1},"tags":[$tag]"""), headers = jsonHeaders)
            } else {
                query.assertFields("mod" to "tag", "type" to "countitem", "id" to "7")
                respond(success(""""view":"countitem","tag_id":7,"count":0"""), headers = jsonHeaders)
            }
        }.use { api ->
            val index = api.misc.tag.index().successValue()
            assertEquals(100, index.pagination.pageSize)
            assertEquals(1, index.pagination.returned)
            assertFalse(index.availableTypes.article)
            val item = index.tags.single()
            assertEquals(name, item.name)
            val count = api.misc.tag.count(item.id).successValue()
            assertEquals(item.id, count.tagId)
            assertEquals(0, count.count)
            assertFailsWith<IllegalArgumentException> { api.misc.tag.count(TagId(0)) }
        }
    }

    @Test
    fun nameLookupPreservesSpacesPaginationAndHiddenBlogMetadata(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/misc.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "tag", "name" to name, "type" to "blog", "page" to "2")
            respond(success(""""view":"blog","tag":$tag,$types,
                "pagination":{"page":2,"per_page":20,"returned":1,"total":23,"total_pages":2,"has_more":false},
                "content":{"threads":[],"articles":[],"doings":[],"blogs":[{
                    "blogid":19,"uid":2,"username":"","avatar":"","author_url":"","subject":"","message":"",
                    "pic":"","dateline":"","hot":2,"view_count":3,"reply_count":4,
                    "classid":0,"class_name":"","content_visible":false,"url":"https://forum.example/b/19"
                }] }"""), headers = jsonHeaders)
        }.use { api ->
            val page = api.misc.tag.get(TagNameQuery(" $name\t", TagContentType.Blogs, 2)).successValue()
            assertEquals(TagId(7), page.tag.id)
            assertEquals(20, page.pagination?.pageSize)
            assertEquals(23, page.pagination?.total)
            val blog = page.content.blogs.single()
            assertEquals(false, blog.contentVisible)
            assertEquals(4, blog.replyCount)
            assertEquals("", blog.description)
        }
    }

    @Test
    fun nameValidationCountsUtf8BytesAndNeverFallsBackToTheIndex() {
        val limit = "標".repeat(6) + "_a"
        assertEquals(limit, TagNameQuery(limit).name)
        assertEquals("標", TagNameQuery("標").name)
        for (invalid in listOf("", " \t", "$limit-1", "a&b", "a,b", "\uD800")) {
            assertFailsWith<IllegalArgumentException> { TagNameQuery(invalid) }
        }
        assertFailsWith<IllegalArgumentException> { TagNameQuery(name, page = 0) }
    }

    @Test
    fun onlyOverviewAndBlogListsReceiveBlogGrants(): Unit = runBlocking {
        val sent = mutableListOf<Boolean>()
        val grant = DiscuzGrant.blog(19)
        val expiry = System.currentTimeMillis() / 1000 + 3600
        val token = (testHash().value + testHash().value).replace("-", "")
        fixture { request ->
            sent += grant.suffix in request.headers[HttpHeaders.Cookie].orEmpty()
            respond("""{"success":false,"api_version":"1.0","error":{"code":"tag_closed","message":"Closed"}}""",
                HttpStatusCode.Forbidden, jsonHeaders)
        }.use { api ->
            assertTrue(api.cookies.receive(
                api.cookies.openSession(), Url("https://forum.example/bbs/home.php"),
                listOf("${grant.suffix}=$expiry.$token; Path=/bbs; Secure"), grant,
            ))
            api.misc.tag.index()
            api.misc.tag.count(TagId(7))
            api.misc.tag.get(TagQuery(TagId(7)))
            val denied = api.misc.tag.get(TagNameQuery(name))
            assertEquals("tag_closed", assertIs<YamiboResult.ApiFailure>(denied).code)
            api.misc.tag.get(TagNameQuery(name, TagContentType.Threads))
            api.misc.tag.get(TagNameQuery(name, TagContentType.Blogs))
        }
        assertEquals(listOf(false, false, true, true, false, true), sent)
    }
}
