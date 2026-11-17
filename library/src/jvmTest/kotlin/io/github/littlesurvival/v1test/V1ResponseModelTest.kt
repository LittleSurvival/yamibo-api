package io.github.littlesurvival.v1test

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.rest.model.BlogListResponse
import io.github.littlesurvival.rest.model.SpaceThreadResponse
import io.github.littlesurvival.rest.model.ViewThreadResponse
import kotlinx.serialization.json.*
import kotlin.test.*

class V1ResponseModelTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun hiddenPollResultsAndUnloadedLaterPagesKeepTheirNativeMeaning() {
        val data = data("viewthread")
        val hiddenPoll = json.parseToJsonElement("""{
            "type":"poll","poll":{"multiple":true,"max_choices":2,"voters_count":10,"results_visible":false,"can_vote":true,"expiration_timestamp":4294967295,
            "options":[{"polloptionid":8,"polloption":"<b>選項</b>","votes":null,"percent":null,"image":null}]}}
        """)
        val response = json.decodeFromJsonElement<ViewThreadResponse>(JsonObject(data + ("special" to hiddenPoll)))
        val poll = assertNotNull(response.special?.poll)
        assertFalse(poll.resultsVisible)
        assertEquals(4294967295L, poll.expirationTimestamp)
        assertEquals(PollOptionId(8), poll.options.single().polloptionid)
        assertNull(poll.options.single().votes)
        assertNull(poll.options.single().percent)
        assertEquals("<b>選項</b>", poll.options.single().polloption)
        val unloaded = json.decodeFromJsonElement<ViewThreadResponse>(JsonObject(data + ("special" to json.parseToJsonElement("""{"type":"poll","loaded":false}"""))))
        assertEquals(false, unloaded.special?.loaded)
        assertNull(unloaded.special?.poll)
    }

    @Test
    fun unsignedAttachmentIdsAndRestrictedDownloadLinksSurviveDecoding() {
        val data = data("viewthread")
        val post = data.getValue("posts").jsonArray.first().jsonObject
        val attachment = json.parseToJsonElement("""{
            "aid":4294967295,"filename":"測試.png","filesize":4294967296,"description":"附件","dateline":"2026-11-17","downloads":0,
            "is_image":true,"can_download":false,"download_url":"","source_url":"","thumbnail_url":"",
            "api_download_url":"/v1/forum.php?mod=attachment&aid=4294967295","api_source_url":"","api_thumbnail_url":""
        }""")
        val changedPost = JsonObject(post + mapOf(
            "attachments" to JsonArray(listOf(attachment)),
            "image_ids" to JsonArray(listOf(JsonPrimitive(4294967295L))),
            "attachment_ids" to JsonArray(listOf(JsonPrimitive(4294967295L))),
        ))
        val response = json.decodeFromJsonElement<ViewThreadResponse>(JsonObject(data + ("posts" to JsonArray(listOf(changedPost)))))
        val decoded = response.posts.single().attachments.single()
        assertEquals(AttachmentId(4294967295L), decoded.aid)
        assertEquals(4294967296L, decoded.filesize)
        assertFalse(decoded.canDownload)
        assertEquals("", decoded.downloadUrl)
        assertEquals(listOf(decoded.aid), response.posts.single().imageIds)
    }

    @Test
    fun unknownTotalsAndPublicBlogOwnerRemainNull() {
        val threads = json.decodeFromJsonElement<SpaceThreadResponse>(data("space-thread"))
        assertNull(threads.pagination.total)
        assertNull(threads.pagination.totalPages)
        val blogs = json.decodeFromJsonElement<BlogListResponse>(JsonObject(data("blog-list") + ("user" to JsonNull)))
        assertNull(blogs.user)
    }

    private fun data(name: String): JsonObject = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json"))
        .bufferedReader().use { json.parseToJsonElement(it.readText()).jsonObject.getValue("data").jsonObject }
}
