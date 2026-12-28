package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.query.DebateStand
import io.github.littlesurvival.dto.query.FindPostQuery
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

class ThreadInteractionContractTest {
    private val thread = ThreadQuery(ThreadId(3))
    private val token = testHash()
    private val form = buildJsonObject {
        put("formhash", token.value)
        put("postappendsubmit", 1)
        put("postappendmessage", "")
    }

    private fun document(
        name: String = "viewthread",
        update: MutableMap<String, JsonElement>.() -> Unit,
    ): String {
        val root = Json.parseToJsonElement(saved(name)).jsonObject
        val page = root.getValue("data").jsonObject.toMutableMap().apply(update)
        return JsonObject(root + ("data" to JsonObject(page))).toString()
    }

    private fun MutableMap<String, JsonElement>.extend(key: String, block: JsonObjectBuilder.() -> Unit) {
        this[key] = JsonObject(getValue(key).jsonObject + buildJsonObject(block))
    }

    private fun MutableMap<String, JsonElement>.postFields(block: JsonObjectBuilder.() -> Unit) {
        this["posts"] = JsonArray(getValue("posts").jsonArray.map { JsonObject(it.jsonObject + buildJsonObject(block)) })
    }

    @Test
    fun weightCountsAndOwnerPreferenceStayIndependentAndAppendCredentialsAreLiveOnly(): Unit = runBlocking {
        val json = document {
            extend("thread") {
                put("recommends", -4)
                put("recommend_add", 0)
                put("recommend_sub", 2)
                put("replynotice", false)
            }
            extend("permissions") {
                put("can_recommend", false)
                put("can_set_replynotice", true)
            }
            postFields {
                put("can_append", true)
                put("can_postreview", false)
                put("can_select_bestanswer", JsonNull)
            }
            put("postappend_form", form)
        }
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            respond(json, headers = jsonHeaders)
        }.use { api ->
            val page = api.forum.viewthread.get(thread).successValue()
            assertEquals(-4, page.thread.recommends)
            assertEquals(0, page.thread.recommendAdd)
            assertEquals(2, page.thread.recommendSub)
            assertEquals(false, page.thread.replyNotice)
            assertEquals(false, page.permissions.canRecommend)
            assertEquals(true, page.permissions.canSetReplyNotice)
            val floor = page.posts.single().permissions
            assertEquals(true, floor.canAppend)
            assertEquals(false, floor.canPostReview)
            assertNull(floor.canSelectBestAnswer)
            val append = assertNotNull(page.postAppendForm)
            assertTrue(token == append.formHash && append.submit == 1 && append.message == "")
            val encoded = Json.encodeToString(page)
            assertFalse(token.value in encoded || token.value in page.toString() || token.value in append.toString())
            val restored = Json.decodeFromString<ThreadPage>(encoded)
            assertEquals(page, restored)
            assertNull(restored.postAppendForm)
            assertNull(page.copy().postAppendForm)
        }
    }

    @Test
    fun readingModeUsesOnlyThisPagesServerFlagsAndOldLocationsStayUnknown(): Unit = runBlocking {
        val json = document("viewthread-read-html") {
            extend("thread") { put("replynotice", JsonNull); put("recommends", 0) }
            extend("permissions") { put("can_recommend", true); put("can_set_replynotice", false) }
            postFields { put("can_append", false); put("can_postreview", true); put("can_select_bestanswer", true) }
            put("postappend_form", JsonNull)
        }
        fixture { request ->
            val text = if (request.url.parameters["mode"] == "read") json else saved("viewthread")
            respond(text, headers = jsonHeaders)
        }.use { api ->
            val page = api.forum.viewthread.read(ReaderQuery(ThreadId(184))).successValue()
            assertEquals(true, page.permissions.canRecommend)
            assertNull(page.thread.replyNotice)
            assertEquals(0, page.thread.recommends)
            assertNull(page.postAppendForm)
            assertTrue(page.posts.isNotEmpty() && page.posts.all {
                it.permissions.canAppend == false && it.permissions.canPostReview == true &&
                    it.permissions.canSelectBestAnswer == true
            })
            val located = api.forum.redirect.findpost.get(FindPostQuery(PostId(3))).successValue()
            assertNull(located.permissions.canSetReplyNotice)
            assertNull(located.permissions.canRecommend)
            assertNull(located.thread.recommends)
            assertNull(located.postAppendForm)
            assertNull(located.posts.single().permissions.canAppend)
        }
    }

    @Test
    fun aMalformedOrUnsolicitedFormDoesNotGrantAppendOrExposeASecret(): Unit = runBlocking {
        val cases = listOf(
            JsonPrimitive("true") to form,
            JsonNull to form,
            JsonPrimitive(false) to form,
            JsonPrimitive(true) to JsonObject(form + ("postappendsubmit" to JsonPrimitive("1"))),
            JsonPrimitive(true) to JsonObject(form + ("postappendmessage" to JsonPrimitive("unexpected"))),
            JsonPrimitive(true) to JsonObject(form - "formhash"),
        )
        for ((allow, value) in cases) {
            val json = document {
                extend("permissions") { put("can_recommend", "true"); put("can_set_replynotice", 1) }
                postFields { put("can_append", allow) }
                put("postappend_form", value)
            }
            fixture { respond(json, headers = jsonHeaders) }.use { api ->
                val page = api.forum.viewthread.get(thread).successValue()
                assertNull(page.postAppendForm)
                assertNull(page.permissions.canRecommend)
                assertNull(page.permissions.canSetReplyNotice)
                if (allow != JsonPrimitive(true)) assertNotEquals(true, page.posts.single().permissions.canAppend)
            }
        }
        val malformed = document { postFields { put("can_rate", "true") } }
        fixture { respond(malformed, headers = jsonHeaders) }.use { api ->
            assertIs<YamiboResult.Failure>(api.forum.viewthread.get(thread))
        }
    }

    @Test
    fun personalVoteIsNeitherTheQueryFilterNorTheStanceOfAReply(): Unit = runBlocking {
        for (vote in listOf(null, 0, 1, 2)) {
            val json = document {
                postFields { put("debate", buildJsonObject { put("stand", 1); put("voters", 3) }) }
                put("special", buildJsonObject {
                    put("type", "debate")
                    put("debate", buildJsonObject {
                        if (vote != null) put("my_stand", vote)
                        put("bestdebateruid", "9")
                        put("bestdebaterstand", "2")
                        put("bestdebatervoters", "0")
                        put("bestdebaterreplies", "3")
                        put("endtime", 0)
                        put("affirm_members", buildJsonArray { addJsonObject {
                            put("uid", 7); put("username", "example"); put("avatar", "https://forum.example/image")
                        } })
                        put("negative_members", JsonArray(emptyList()))
                    })
                })
            }
            fixture { respond(json, headers = jsonHeaders) }.use { api ->
                val page = api.forum.viewthread.get(thread.copy(stand = DebateStand.Negative)).successValue()
                val debate = assertNotNull(page.special?.debate)
                assertEquals(vote, debate.myStand)
                assertEquals(1, page.posts.single().debate.stand)
                assertEquals("0", debate.endTime)
                assertEquals(UserId(9), debate.bestDebaterId)
                assertEquals(0, debate.bestDebaterVoters)
                assertEquals(3, debate.bestDebaterReplies)
                assertEquals("https://forum.example/image", debate.affirmativeMembers?.single()?.avatarUrl)
                assertTrue(debate.negativeMembers?.isEmpty() == true)
            }
        }
        val later = document { put("special", buildJsonObject { put("type", "debate"); put("loaded", false) }) }
        fixture { respond(later, headers = jsonHeaders) }.use { api ->
            val special = assertNotNull(api.forum.viewthread.get(thread.copy(page = 2)).successValue().special)
            assertEquals(false, special.loaded)
            assertNull(special.debate)
        }
    }
}
