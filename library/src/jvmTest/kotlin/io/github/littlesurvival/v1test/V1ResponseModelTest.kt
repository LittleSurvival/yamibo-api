package io.github.littlesurvival.v1test

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.rest.forum.misc.RatingLogResponse
import io.github.littlesurvival.rest.misc.tag.TagResponse
import io.github.littlesurvival.rest.model.BlogListResponse
import io.github.littlesurvival.rest.model.ForumIndexResponse
import io.github.littlesurvival.rest.model.ProfileResponse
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
    fun pinnedRepliesKeepTheirServerOrderEvenWithoutAFloorNumber() {
        val thread = data("viewthread")
        val first = thread.getValue("posts").jsonArray.first().jsonObject
        fun reply(pid: Int, number: Int, pinned: Boolean) = JsonObject(first + mapOf(
            "pid" to JsonPrimitive(pid),
            "first" to JsonPrimitive(false),
            "number" to JsonPrimitive(number),
            "is_stick" to JsonPrimitive(pinned),
        ))
        val posts = JsonArray(listOf(first, reply(42, 0, true), reply(27, 16, true), reply(4, 2, false)))
        val response = json.decodeFromJsonElement<ViewThreadResponse>(JsonObject(thread + ("posts" to posts)))
        val replies = response.posts.drop(1)
        assertEquals(listOf(42, 27, 4), replies.map { it.pid.value })
        assertEquals(listOf(0, 16, 2), replies.map { it.number })
        assertEquals(listOf(true, true, false), replies.map { it.isPinned })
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

    @Test
    fun capturedForumDatesDecodeAsPlainTextAlongsideNumericTimestampsAndHtml() {
        val data = data("viewthread")
        val response = json.decodeFromJsonElement<ViewThreadResponse>(data)
        val thread = response.thread
        val post = response.posts.single()
        val comment = post.comments.single()
        val attachment = post.attachments.single()
        for (date in listOf(thread.dateline, thread.lastpost, post.dateline, comment.dateline, attachment.dateline)) {
            assertTrue(absoluteDateTime.matches(date), "Expected a plain date and time, got $date")
        }
        assertTrue(thread.timestamp > 0)
        assertEquals(thread.timestamp, post.timestamp)
        assertTrue(thread.lastpostTimestamp > 0)
        assertTrue(comment.timestamp > 0)
        assertTrue(attachment.timestamp > 0)
        assertFalse(data.getValue("thread").jsonObject.getValue("timestamp").jsonPrimitive.isString)
        assertContains(post.message, "<img")

        val index = json.decodeFromJsonElement<ForumIndexResponse>(data("forum-index"))
        val lastPost = index.categories.flatMap { it.forums }.firstNotNullOf { it.lastPost }
        assertTrue(absoluteDateTime.matches(lastPost.dateline))
        val ratings = json.decodeFromJsonElement<RatingLogResponse>(data("ratings"))
        assertTrue(absoluteDateTime.matches(ratings.ratelog.single().dateline))
    }

    @Test
    fun pagedTagsUsePerPageWhileTheOverviewHasNoPagination() {
        val overview = data("tag")
        assertNull(json.decodeFromJsonElement<TagResponse>(overview).pagination)
        val pagination = json.parseToJsonElement(
            """{"page":2,"per_page":20,"total":23,"total_pages":2,"returned":3,"has_more":false}"""
        )
        val page = json.decodeFromJsonElement<TagResponse>(JsonObject(overview + ("pagination" to pagination)))
        assertEquals(20, assertNotNull(page.pagination).pageSize)
    }

    @Test
    fun calendarDatesAndDynamicProfileValuesDoNotAcquireTimezoneAssumptions() {
        val space = json.decodeFromJsonElement<SpaceThreadResponse>(data("space-thread"))
        val day = space.threads.first().dateline
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(day.datetime))
        assertEquals(0L, day.timestamp)
        val tag = json.decodeFromJsonElement<TagResponse>(data("tag"))
        assertTrue(absoluteDateTime.matches(tag.content.blogs.single().dateline))

        val fields = json.parseToJsonElement("""[
            {"id":"birthday","label":"生日","value_html":"--02-29","value_text":"--02-29"},
            {"id":"bio","label":"自我介紹","value_html":"<b>百合</b>","value_text":"百合"}
        ]""")
        val profile = json.decodeFromJsonElement<ProfileResponse>(JsonObject(data("profile") + ("profile_fields" to fields)))
        val (birthday, biography) = profile.profileFields
        assertEquals("birthday", birthday.id)
        assertEquals("--02-29", birthday.valueText)
        assertEquals("<b>百合</b>", biography.valueHtml)
    }

    @Test
    fun hotRecommendationsDecodeCalendarDaysAndOptionalEpochs() {
        val data = data("forum-index")
        val block = data.getValue("hot_recommendations").jsonObject
        val unconfigured = assertNotNull(json.decodeFromJsonElement<ForumIndexResponse>(data).hotRecommendations)
        assertNull(unconfigured.cache.updatedAt)
        assertNull(unconfigured.cache.expiresAt)
        assertTrue(unconfigured.items.isEmpty())
        val olderResponse = json.decodeFromJsonElement<ForumIndexResponse>(JsonObject(data - "hot_recommendations"))
        assertNull(olderResponse.hotRecommendations)

        val cache = JsonObject(block.getValue("cache").jsonObject + mapOf(
            "lifetime_seconds" to JsonPrimitive(60),
            "updated_at" to JsonPrimitive(4294967295L),
            "expires_at" to JsonPrimitive(4294967355L),
        ))
        val item = json.parseToJsonElement("""{
            "tid":2,"title":"推薦主題","url":null,"dateline":4294967295,"dateline_text":"2106-02-07",
            "author":"會員","author_id":5,"forum":{"fid":2,"name":"版塊","url":null},
            "replies":1,"views":2,"heats":3,"recommends":4,"source":"fixed"
        }""").jsonObject
        val undatedItem = JsonObject(item + mapOf("tid" to JsonPrimitive(3), "dateline" to JsonNull, "dateline_text" to JsonPrimitive("")))
        val configuredBlock = JsonObject(block + mapOf(
            "status" to JsonPrimitive("ready"),
            "available" to JsonPrimitive(true),
            "visible" to JsonPrimitive(true),
            "cache" to cache,
            "item_count" to JsonPrimitive(2),
            "items" to JsonArray(listOf(item, undatedItem)),
        ))
        val response = json.decodeFromJsonElement<ForumIndexResponse>(JsonObject(data + ("hot_recommendations" to configuredBlock)))
        val recommendations = assertNotNull(response.hotRecommendations)
        val (dated, undated) = recommendations.items
        assertEquals(60L, recommendations.cache.lifetimeSeconds)
        assertEquals(4294967295L, recommendations.cache.updatedAt)
        assertEquals(4294967355L, recommendations.cache.expiresAt)
        assertEquals(4294967295L, dated.dateline)
        assertEquals("2106-02-07", dated.datelineText)
        assertNull(undated.dateline)
        assertEquals("", undated.datelineText)
    }

    private val absoluteDateTime = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}""")

    private fun data(name: String): JsonObject = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json"))
        .bufferedReader().use { json.parseToJsonElement(it.readText()).jsonObject.getValue("data").jsonObject }
}
