package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.TagValue
import io.github.littlesurvival.dto.payload.SetThreadTagsPayload
import io.github.littlesurvival.dto.query.ThreadTagsQuery
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class ThreadTagsContractTest {
    private val query = ThreadTagsQuery(ThreadId(3))
    private val hash = testHash()

    @Test
    fun managementKeepsTagListsSeparateAndOnlyLiteralTrueGrantsPermission(): Unit = runBlocking {
        for ((raw, expected) in listOf("true" to true, "false" to false, null to null, "null" to null,
            "\"true\"" to null, "1" to null)) {
            val flag = raw?.let { ""","can_manage":$it""" }.orEmpty()
            fixture { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
                request.url.parameters.assertFields("mod" to "tag", "op" to "manage", "tid" to "3")
                respond("""{"api_version":"1.0","success":true,"data":{
                    "current_tags":[{"tagid":7,"tagname":"已選標籤"}],"operation":"manage",
                    "recent_tags":[{"tagid":1,"tagname":"yamiboapifixture"},{"tagid":2,"tagname":"restacceptance"}],
                    "tid":3$flag}}""", headers = jsonHeaders)
            }.use { api ->
                val data = api.forum.tag.get(query).successValue()
                assertEquals(query.threadId, data.threadId)
                assertEquals(expected, data.canManage)
                assertEquals(TagValue(TagId(7), "已選標籤"), data.currentTags.single())
                assertEquals(listOf(TagId(1), TagId(2)), data.recentTags.map { it.id })
            }
        }
    }

    @Test
    fun replacementUsesOneFieldAndReadsTheActualSavedNames(): Unit = runBlocking {
        val names = mutableListOf("原作", "two words", "原作")
        val replacement = SetThreadTagsPayload(hash, names)
        names.clear()
        var calls = 0
        fixture { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            request.url.parameters.assertFields("mod" to "tag", "op" to "set", "tid" to "3")
            val (field, saved) = when (++calls) {
                1 -> "原作,two words,原作" to """["two words","原作"]"""
                2 -> "two words," to """["two words"]"""
                3 -> "" to "[]"
                else -> fail("Unexpected extra tag update")
            }
            request.formFields().assertFields("formhash" to hash.value, "tags" to field)
            respond("""{"api_version":"1.0","success":true,"data":{
                "operation":"set","tags":$saved,"tid":3}}""", headers = jsonHeaders)
        }.use { api ->
            val tags = api.forum.tag
            val result = tags.post(query, replacement).successValue()
            assertEquals(query.threadId, result.threadId)
            assertEquals(listOf("two words", "原作"), result.tags)
            val phrase = SetThreadTagsPayload(hash, listOf("two words"))
            assertEquals(listOf("two words"), tags.post(query, phrase).successValue().tags)
            assertTrue(tags.post(query, SetThreadTagsPayload(hash, emptyList())).successValue().tags.isEmpty())
            assertEquals(3, calls)
        }
    }

    @Test
    fun unexpectedClearOrWrongTargetRequiresARefresh(): Unit = runBlocking {
        for ((tid, tags) in listOf(3 to "[]", 4 to """["SDK"]""")) {
            fixture { respond("""{"api_version":"1.0","success":true,"data":{
                "operation":"set","tags":$tags,"tid":$tid}}""", headers = jsonHeaders) }.use { api ->
                assertIs<YamiboResult.Failure>(api.forum.tag.post(query, SetThreadTagsPayload(hash, listOf("SDK"))))
            }
        }
    }

    @Test
    fun blankOrAmbiguousNamesCannotSplitOrClearTags(): Unit = runBlocking {
        for (invalid in listOf("", " ", "!", "x", "a!", " leading", "a,b", "a，b", "a\tb", "\u88ecx", "áA",
            "a".repeat(21), "書".repeat(7))) {
            assertFailsWith<IllegalArgumentException> { SetThreadTagsPayload(hash, listOf(invalid)) }
        }
        assertFailsWith<IllegalArgumentException> { SetThreadTagsPayload(hash, (1..6).map { "tag$it" }) }
        SetThreadTagsPayload(hash, listOf("書".repeat(6) + "ab"))
        var calls = 0
        fixture {
            calls++
            respond("""{"api_version":"1.0","success":false,"error":{"code":"no_privilege_managetag",
                "message":"The current viewer may not manage thread tags"}}""", HttpStatusCode.Forbidden, jsonHeaders)
        }.use { api ->
            val result = api.forum.tag.post(query, SetThreadTagsPayload(hash, listOf("原作")))
            assertEquals("no_privilege_managetag", assertIs<YamiboResult.ApiFailure>(result).code)
            assertEquals(1, calls)
        }
    }
}
