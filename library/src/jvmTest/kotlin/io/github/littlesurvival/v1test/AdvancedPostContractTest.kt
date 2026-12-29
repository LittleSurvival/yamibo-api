package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.*
import io.github.littlesurvival.dto.query.NewThreadQuery
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.response.*
import io.github.littlesurvival.dto.value.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.test.*

/** forum/post/newthread/get/sorted with a synthetic host and no saved credentials. */
class AdvancedPostContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    private val hash = testHash()
    private val query = NewThreadQuery(ForumId(2))
    private val fields = arrayOf("formhash" to hash.value, "subject" to "Title", "message" to "Text", "usesig" to "0")

    private fun sortedForm(): String {
        val doc = Json.parseToJsonElement(saved("newthread-sorted")).jsonObject
        val data = doc.getValue("data").jsonObject + ("formhash" to JsonPrimitive(hash.value))
        return JsonObject(doc + ("data" to JsonObject(data))).toString()
    }

    private fun created(draft: JsonElement?, moderated: Boolean = false, tid: Int = 370, fid: Int = 2): String {
        val field = draft?.let { "\"draft\":$it," }.orEmpty()
        return """{"api_version":"1.0","success":true,"data":{
            ${field}"fid":$fid,"tid":$tid,"pid":511,"operation":"post_newthread","moderated":$moderated,
            "message_code":"post_newthread_succeed","url":"https://forum.example/forum.php?mod=viewthread&tid=$tid"}}"""
    }

    @Test
    fun sortedModeIsIndependentOfThreadTypeAndUnclassifiedPosting(): Unit = runBlocking {
        fixture { request ->
            request.url.parameters.assertFields("mod" to "post", "action" to "newthread", "fid" to "2", "special" to "0")
            if (request.method == HttpMethod.Get) {
                respond(sortedForm(), headers = jsonHeaders)
            } else {
                request.formFields().assertFields(*fields, "save" to "0", "isanonymous" to "1", "hiddenreplies" to "1",
                    "ordertype" to "0", "price" to "10", "sortid" to "51252", "typeoption[bookname]" to "甲 + &",
                    "typeoption[pages]" to "42", "typeoption[edition]" to "2")
                respond(created(JsonPrimitive(false)), headers = jsonHeaders)
            }
        }.use { api ->
            val endpoint = api.forum.post.newthread
            val form = endpoint.get(query).successValue()
            assertEquals(true, form.threadSortRequired)
            assertFalse(form.threadTypeRequired)
            assertFalse(form.modes.normal.allowed)
            assertEquals("structured_thread_sort_required", form.modes.normal.reason)
            assertEquals(true, form.modes.sorted?.allowed)
            assertEquals(true, form.draft?.allowSave)
            assertEquals(0, form.draft?.maxCount)
            assertEquals(true, form.editor.allowAnonymous)
            assertEquals(10, form.editor.maxPrice)
            val sort = assertNotNull(form.threadSorts).single()
            assertEquals(ThreadSortId(51252), sort.sortId)
            assertEquals(true, sort.supported)
            val (name, pages, edition) = sort.fields
            assertEquals(12, name.maxBytes)
            assertTrue(name.required)
            assertEquals(1L, pages.min)
            assertEquals(99L, pages.max)
            assertEquals(ThreadSortChoice("2", "B"), edition.choices.last())
            val selection = ThreadSortSelection(sort.sortId, listOf(ThreadSortValue(name.identifier, "甲 + &"),
                ThreadSortValue(pages.identifier, "42"), ThreadSortValue(edition.identifier, edition.choices.last().value)))
            val payload = NewThreadPayload(form.formHash, "Title", "Text", saveDraft = false, isAnonymous = true,
                hiddenReplies = true, reverseOrder = false, price = 10, threadSort = selection)
            assertEquals(false, endpoint.post(query, payload).successValue().draft)
        }
    }

    @Test
    fun diagnosticStringsKeepDraftsAndQuotesPrivate() {
        val marker = testHash().value
        val poll = TextPoll(listOf("A", marker))
        val option = ThreadSortValue("book", marker)
        val draft = NewThreadPayload(hash, marker, marker, saveDraft = true, poll = poll)
        val reply = ReplyPayload(hash, marker)
        val quote = ReplyQuote(PostId(1), marker, marker, marker)
        for (item in listOf(poll, option, draft, reply, quote)) {
            val message = YamiboResult.Success(item).message()
            assertFalse(marker in message || hash.value in message)
        }
    }

    @Test
    fun legacyAndMalformedCapabilitiesNeverGrantSavingOrClassification() {
        val legacy = Json.parseToJsonElement(saved("newthread-compose")).jsonObject.getValue("data")
        val form = json.decodeFromJsonElement<NewThreadComposeResponse>(legacy)
        assertNull(form.draft)
        assertNull(form.modes.sorted)
        assertNull(form.threadSorts)
        assertNull(form.threadSortRequired)
        for (flag in listOf(null, JsonNull, JsonPrimitive(1), JsonPrimitive("true"), JsonPrimitive(false))) {
            val expected = if (flag == JsonPrimitive(false)) false else null
            val draft = buildJsonObject { flag?.let { put("allow_save", it) } }
            val mode = buildJsonObject { put("special", 0); flag?.let { put("allowed", it) } }
            val sort = buildJsonObject {
                put("sortid", 4)
                put("name", "Books")
                putJsonArray("fields") {}
                flag?.let { put("supported", it) }
            }
            assertEquals(expected, Json.decodeFromJsonElement<DraftLimits>(draft).allowSave)
            assertEquals(expected, Json.decodeFromJsonElement<SortedThreadMode>(mode).allowed)
            assertEquals(expected, Json.decodeFromJsonElement<ComposeThreadSort>(sort).supported)
        }
        val number = Json.decodeFromString<ThreadSortField>("""{"identifier":"n","title":"Number","type":"number",
            "required":false,"max_bytes":0,"min":0,"max":4294967295,"choices":[]}""")
        assertEquals(4294967295L, number.max)
    }

    @Test
    fun zeroPriceAndSortValuesSurviveAndLegacyResultsDoNotInventDraftStatus(): Unit = runBlocking {
        fixture { request ->
            request.formFields().assertFields(*fields, "sortid" to "1", "typeoption[Count_1]" to "0",
                "typeoption[note]" to "", "price" to "0", "isanonymous" to "0")
            respond(created(null), headers = jsonHeaders)
        }.use { api ->
            val sort = ThreadSortSelection(ThreadSortId(1), listOf(ThreadSortValue("Count_1", "0"), ThreadSortValue("note", "")))
            val payload = NewThreadPayload(hash, "Title", "Text", isAnonymous = false, price = 0, threadSort = sort)
            assertNull(api.forum.post.newthread.post(query, payload).successValue().draft)
        }
    }

    @Test
    fun aPrivateTextPollRetainsItsOptionsAndNeedsPositiveDraftConfirmation(): Unit = runBlocking {
        fixture { request ->
            request.url.parameters.assertFields("mod" to "post", "action" to "newthread", "fid" to "2", "special" to "1")
            request.formFields().assertFields(*fields, "save" to "1", "hiddenreplies" to "0", "ordertype" to "1",
                "polloption[]" to "A", "polloption[]" to "B", "maxchoices" to "1", "expiration" to "0",
                "visibilitypoll" to "0", "overt" to "0")
            respond(created(JsonPrimitive(true)), headers = jsonHeaders)
        }.use { api ->
            val payload = NewThreadPayload(hash, "Title", "Text", poll = TextPoll(listOf("A", "B")),
                saveDraft = true, hiddenReplies = false, reverseOrder = true)
            val result = api.forum.post.newthread.post(query.copy(poll = true), payload).successValue()
            assertEquals(true, result.draft)
            assertFalse(result.moderated)
            assertEquals(ThreadId(370), result.threadId)
            assertEquals(PostId(511), result.postId)
        }
    }

    @Test
    fun draftRejectionsAndUnconfirmedResponsesNeverFallBackToPublishing(): Unit = runBlocking {
        val yes = JsonPrimitive(true)
        val payload = NewThreadPayload(hash, "Title", "Text", saveDraft = true)
        for (body in listOf(created(null), created(JsonNull), created(JsonPrimitive("true")), created(JsonPrimitive(false)),
            created(yes, moderated = true), created(yes, tid = 0), created(yes, fid = 3), null)) {
            var attempts = 0
            fixture { request ->
                attempts++
                request.formFields().assertFields(*fields, "save" to "1")
                if (body == null) {
                    respond("""{"api_version":"1.0","success":false,"error":{"code":"draft_requires_moderation","message":"rejected"}}""",
                        HttpStatusCode.BadRequest, jsonHeaders)
                } else {
                    respond(body, headers = jsonHeaders)
                }
            }.use { api ->
                val result = api.forum.post.newthread.post(query, payload)
                if (body == null) {
                    assertEquals("draft_requires_moderation", assertIs<YamiboResult.ApiFailure>(result).code)
                } else {
                    assertIs<YamiboResult.Failure>(result)
                }
            }
            assertEquals(1, attempts)
        }
    }

    @Test
    fun invalidPricesPollCombinationsAndNonScalarSortKeysAreRejectedLocally() {
        val plain = NewThreadPayload(hash, "Title", "Text")
        val poll = plain.copy(poll = TextPoll(listOf("A", "B")))
        assertFailsWith<IllegalArgumentException> { plain.copy(price = -1) }
        assertFailsWith<IllegalArgumentException> { plain.copy(price = 32768) }
        assertFailsWith<IllegalArgumentException> { poll.copy(price = 1) }
        assertFailsWith<IllegalArgumentException> { poll.copy(threadSort = ThreadSortSelection(ThreadSortId(7))) }
        for (key in listOf("Tid", "fid", "expiration", "dateline", "a][b", "3", "a.b", "")) {
            assertFailsWith<IllegalArgumentException> { ThreadSortValue(key, "0") }
        }
        assertFailsWith<IllegalArgumentException> { ThreadSortSelection(ThreadSortId(65536)) }
        assertFailsWith<IllegalArgumentException> {
            ThreadSortSelection(ThreadSortId(1), listOf(ThreadSortValue("Field", "A"), ThreadSortValue("field", "B")))
        }
    }

    @Test
    fun quotedReplyOnlyAddsAnonymityToTheNormalReplyForm(): Unit = runBlocking {
        val target = ReplyQuery(ForumId(2), ThreadId(374), PostId(515))
        fixture { request ->
            request.url.parameters.assertFields("mod" to "post", "action" to "reply", "fid" to "2", "tid" to "374", "repquote" to "515")
            request.formFields().assertFields("formhash" to hash.value, "message" to "Text", "usesig" to "0", "isanonymous" to "1")
            respond("""{"api_version":"1.0","success":true,"data":{"fid":2,"tid":374,"pid":516,
                "message_code":"post_reply_succeed","moderated":false,"operation":"post_reply","url":"forum.php"}}""",
                headers = jsonHeaders)
        }.use { api ->
            val result = api.forum.post.reply.post(target, ReplyPayload(hash, "Text", isAnonymous = true)).successValue()
            assertEquals(PostId(516), result.postId)
        }
    }
}
