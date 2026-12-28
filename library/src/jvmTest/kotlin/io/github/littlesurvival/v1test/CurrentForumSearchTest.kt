package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.dto.query.SearchQuery
import io.github.littlesurvival.dto.value.ForumId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

class CurrentForumSearchTest {
    private val hash = testHash()
    private val fid = ForumId(2)
    private val text = "題目 & + test"
    private val payload = SearchPayload(hash, text, fid)

    @Test
    fun startWithCurforumThenReadTheCachedSearchThroughForum(): Unit = runBlocking {
        val doc = Json.parseToJsonElement(saved("search")).jsonObject
        val data = doc.getValue("data").jsonObject
        val result = JsonObject(doc + ("data" to JsonObject(data + mapOf(
            "forum_id" to JsonPrimitive(2),
            "query" to JsonPrimitive(text),
            "threads" to JsonArray(data.getValue("threads").jsonArray.filter { it.jsonObject["fid"] == JsonPrimitive(2) }),
        ))))
        var calls = 0
        fixture { request ->
            assertTrue(request.url.encodedPath.endsWith("/search.php"))
            if (++calls == 1) {
                assertEquals(HttpMethod.Post, request.method)
                request.url.parameters.assertFields("mod" to "curforum", "page" to "1")
                request.formFields().assertFields("formhash" to hash.value, "srchtxt" to text, "srhfid" to "2")
            } else {
                assertEquals(HttpMethod.Get, request.method)
                request.url.parameters.assertFields("mod" to "forum", "page" to "2", "searchid" to "3")
            }
            respond(result.toString(), headers = jsonHeaders)
        }.use { api ->
            val page = api.search.curforum.post(payload).successValue()
            assertEquals(fid, page.forumId)
            assertTrue(page.threads.isNotEmpty() && page.threads.all { it.fid == fid })
            assertFalse(text in payload.toString() || text in page.toString())
            val later = api.search.forum.get(SearchQuery(page.searchId, page = 2)).successValue()
            assertEquals(page.searchId, later.searchId)
        }
        assertEquals(2, calls)
    }

    @Test
    fun missingScopeOrThrottlingCannotBecomeAGlobalSearchOrRetry(): Unit = runBlocking {
        var calls = 0
        fixture { request ->
            calls++
            request.url.parameters.assertFields("mod" to "curforum", "page" to "3")
            respond("""{"success":false,"api_version":"1.0","error":{"code":"search_flood","message":"wait"}}""",
                HttpStatusCode.TooManyRequests, jsonHeaders)
        }.use { api ->
            val search = api.search.curforum
            assertFailsWith<IllegalArgumentException> { search.post(payload.copy(forumId = null)) }
            assertFailsWith<IllegalArgumentException> { search.post(payload.copy(forumId = ForumId(0))) }
            assertEquals(0, calls)
            assertEquals(429, assertIs<YamiboResult.ApiFailure>(search.post(payload, PageQuery(3))).statusCode)
            assertEquals(1, calls)
        }
        fixture { respond(saved("search"), headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.search.curforum.post(payload))
        }
    }
}
