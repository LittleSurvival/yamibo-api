package io.github.littlesurvival.v1test

import io.github.littlesurvival.dto.model.ContentState
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.page.FavoritePage
import io.github.littlesurvival.dto.page.SearchPage
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.page.UserSpaceBlogPage
import io.github.littlesurvival.dto.page.UserSpaceThreadPage
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.codec.favoritePageSerializer
import io.github.littlesurvival.rest.codec.forumPageSerializer
import io.github.littlesurvival.rest.codec.homePageSerializer
import io.github.littlesurvival.rest.codec.profilePageSerializer
import io.github.littlesurvival.rest.codec.ratingPageSerializer
import io.github.littlesurvival.rest.codec.tagPageSerializer
import io.github.littlesurvival.rest.codec.threadPageSerializer
import kotlin.test.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

class V1ResponseModelTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun boardAndSearchShareTheThreadButKeepBoardPagingAndNavigation() {
        val source = data("forum-display")
        val pagination = JsonObject(source.getValue("pagination").jsonObject + mapOf(
            "page_was_reset" to JsonPrimitive(true),
            "requested_page" to JsonPrimitive(5000),
        ))
        val filters = JsonObject(source.getValue("filters").jsonObject + mapOf(
            "thread_type_counts" to json.parseToJsonElement("""{"2":4,"5":0}"""),
            "thread_sort_counts" to json.parseToJsonElement("[3,0]"),
        ))
        val page = json.decodeFromJsonElement(forumPageSerializer, JsonObject(source + mapOf(
            "pagination" to pagination, "filters" to filters,
        )))
        assertTrue(page.pagination.pageWasReset)
        assertEquals(5000, page.pagination.requestedPage)
        assertEquals(1, page.pagination.page)
        assertEquals(5, page.pagination.total)
        assertEquals(6, page.pagination.returned)
        assertFalse(page.pagination.hasMore)
        assertEquals(mapOf(2 to 4, 5 to 0), page.filters.threadTypeCounts)
        assertEquals(mapOf(0 to 3, 1 to 0), page.filters.threadSortCounts)

        val row = page.threads.first()
        val search = json.decodeFromJsonElement<SearchPage>(data("search")).threads.first { it.tid == row.tid }
        assertEquals(search.title, row.title)
        assertEquals(search.author.uid, row.author.uid)
        assertEquals(search.author.name, row.author.name)
        assertEquals(search.timeCreate, row.timeCreate)
        assertEquals(search.lastUpdate, row.lastUpdate)
        assertContains(assertNotNull(row.author.avatarUrl), "size=small")
        val listing = assertNotNull(row.listing)
        assertEquals(row.tid, listing.viewTid)
        assertNull(listing.movedToTid)
        assertNull(listing.linkedGroupTid)
        assertNull(search.listing)
    }

    @Test
    fun postKeepsRestrictionsRatingsAndTagsWhenCachedAsAnAppModel() {
        val document = data("viewthread")
        val source = document.getValue("posts").jsonArray.first().jsonObject
        val changed = JsonObject(source + mapOf(
            "position" to JsonPrimitive(23),
            "number" to JsonPrimitive(2),
            "content_state" to JsonPrimitive("new_restriction"),
            "content_visible" to JsonPrimitive(false),
            "message" to JsonPrimitive("不可閱讀"),
            "comment_summary" to JsonPrimitive("<i>4.0</i>"),
            "tags" to json.parseToJsonElement("""[{"tagid":654321,"tagname":"作品"}]"""),
        ))
        val page = json.decodeFromJsonElement(threadPageSerializer, JsonObject(document + ("posts" to JsonArray(listOf(changed)))))
        val post = page.posts.single()
        assertEquals(UserId(2), post.author.uid)
        assertEquals(23, post.floor)
        assertEquals(2, post.number)
        assertFalse(post.contentVisible)
        assertEquals(ContentState("new_restriction"), post.contentState)
        assertEquals("不可閱讀", post.contentHtml)
        assertEquals("<i>4.0</i>", post.commentSummaryHtml)
        assertEquals(TagId(654321), post.tags.value.single().id)
        assertEquals("+1", post.rateBlock.totals.single().scoreText)
        assertTrue(post.permissions.canRate)
        assertEquals(page, Json.decodeFromString<ThreadPage>(Json.encodeToString(page)))
    }

    @Test
    fun nativeFavoritesKeepRecordIdSeparateFromTargetIdAndType() {
        val page = json.decodeFromJsonElement(favoritePageSerializer, data("favorite"))
        val item = page.items.single()
        assertEquals(18, item.favoriteId.value)
        assertEquals(FavoriteTarget.Thread(ThreadId(3)), item.target)
        assertNull(item.authorName)
        assertNull(item.replyCount)
        assertEquals(page, Json.decodeFromString<FavoritePage>(Json.encodeToString(page)))
    }

    @Test
    fun aHiddenFavoriteHasNoMetadataWhileAVisibleThreadCanHaveZeroReplies() {
        val source = data("favorite")
        val item = source.getValue("items").jsonArray.single().jsonObject
        val items = JsonArray(listOf(
            JsonObject(item + mapOf("author" to JsonPrimitive("小葵"), "replies" to JsonPrimitive(0))),
            JsonObject(item + mapOf("author" to JsonNull, "replies" to JsonNull, "target_id" to JsonPrimitive(4))),
        ))
        val page = json.decodeFromJsonElement(favoritePageSerializer, JsonObject(source + ("items" to items)))
        assertEquals("小葵", page.items.first().authorName)
        assertEquals(0, page.items.first().replyCount)
        assertNull(page.items.last().authorName)
        assertNull(page.items.last().replyCount)
    }

    @Test
    fun forumFavoritesDistinguishEmptyCountsFromHiddenOrMissingStatistics() {
        val source = data("favorite")
        val row = source.getValue("items").jsonArray.single().jsonObject
        fun forum(fields: String) = JsonObject(row + json.parseToJsonElement(fields).jsonObject +
            ("target_type" to JsonPrimitive("fid")))
        val items = JsonArray(listOf(
            forum("""{"threads":8,"posts":12,"today_posts":0}"""),
            forum("""{"threads":null,"posts":null,"today_posts":null}"""),
            forum("{}"),
        ))
        val page = json.decodeFromJsonElement(favoritePageSerializer, JsonObject(source + mapOf(
            "type" to JsonPrimitive("forum"), "items" to items,
        )))
        assertIs<FavoriteTarget.Forum>(page.items.first().target)
        assertEquals(8, page.items.first().threadCount)
        assertEquals(12, page.items.first().postCount)
        assertEquals(0, page.items.first().todayPostCount)
        for (item in page.items.drop(1)) {
            assertNull(item.threadCount)
            assertNull(item.postCount)
            assertNull(item.todayPostCount)
        }
    }

    @Test
    fun profilesKeepGroupTitlesIntactAndNeverInferFriendActionsFromMembership() {
        val source = data("profile")
        val user = source.getValue("user").jsonObject
        val permissions = source.getValue("permissions").jsonObject
        fun read(online: Boolean, groups: String, flags: String) = json.decodeFromJsonElement(
            profilePageSerializer, JsonObject(source + mapOf(
                "user" to JsonObject(user + mapOf(
                    "is_online" to JsonPrimitive(online),
                    "group" to JsonObject(user.getValue("group").jsonObject + ("ext_groups" to json.parseToJsonElement(groups))),
                )),
                "permissions" to JsonObject(permissions + json.parseToJsonElement(flags).jsonObject),
            )),
        )
        val old = json.decodeFromJsonElement(profilePageSerializer, source)
        assertNull(old.profile.isOnline)
        assertNull(old.profile.group.extendedGroups)
        assertNull(old.permissions.canAddFriend)
        assertNull(old.permissions.canRemoveFriend)

        val visible = read(true, """["讀者,編輯","作者"]""", """{"can_add_friend":true,"can_remove_friend":false}""")
        assertEquals(true, visible.profile.isOnline)
        assertEquals(listOf("讀者,編輯", "作者"), visible.profile.group.extendedGroups)
        assertEquals(true, visible.permissions.canAddFriend)
        assertEquals(false, visible.permissions.canRemoveFriend)
        val friend = read(false, "[]", """{"is_friend":true,"can_add_friend":false,"can_remove_friend":true}""")
        assertEquals(false, friend.profile.isOnline)
        assertEquals(emptyList(), friend.profile.group.extendedGroups)
        assertEquals(false, friend.permissions.canAddFriend)
        assertEquals(true, friend.permissions.canRemoveFriend)
        val malformed = read(true, "[]", """{"is_friend":true,"can_add_friend":"true","can_remove_friend":1}""")
        assertNull(malformed.permissions.canAddFriend)
        assertNull(malformed.permissions.canRemoveFriend)
    }

    @Test
    fun memberTopicsAndReplyGroupsKeepThreadStatusAndOnlyTopicsCarryPreviews() {
        val source = data("space-thread")
        val thread = source.getValue("threads").jsonArray.first().jsonObject
        val old = json.decodeFromJsonElement<UserSpaceThreadPage>(source).threads.first()
        assertNull(old.displayOrder)
        assertNull(old.digest)
        assertNull(old.closed)
        val style = "font-weight: bold;color: #EE1B2E"
        val url = "https://forum.example/bbs/source/plugin/yami_restful_api/v1/forum.php?mod=image&aid=22&size=300x300"
        val highlighted = JsonObject(thread + buildJsonObject {
            put("highlight_css", style)
            put("displayorder", 2)
            put("digest", 3)
            put("closed", false)
        })
        val topic = JsonObject(highlighted + ("images" to JsonArray(listOf(JsonPrimitive(url)))))
        val group = buildJsonObject {
            put("thread", JsonObject(highlighted + ("closed" to JsonPrimitive(true))))
            put("posts", JsonArray(emptyList()))
        }
        val topics = json.decodeFromJsonElement<UserSpaceThreadPage>(
            JsonObject(source + ("threads" to JsonArray(listOf(topic)))),
        )
        val replies = json.decodeFromJsonElement<UserSpaceThreadPage>(JsonObject(source + mapOf(
            "type" to JsonPrimitive("reply"), "threads" to JsonArray(emptyList()), "replies" to JsonArray(listOf(group)),
        )))
        assertEquals(listOf(url), topics.threads.single().images)
        assertEquals(2, topics.threads.single().displayOrder)
        assertEquals(false, topics.threads.single().closed)
        assertEquals(3, replies.replies.single().thread.digest)
        assertEquals(true, replies.replies.single().thread.closed)
        assertEquals(style, topics.threads.single().highlightCss)
        assertEquals(style, replies.replies.single().thread.highlightCss)
        assertNull(replies.replies.single().thread.images)
    }

    @Test
    fun anonymousEditingUsesTheServerDecisionAndFindpostRetainsItsLocation() {
        val source = data("viewthread")
        val row = source.getValue("posts").jsonArray.first().jsonObject
        val anonymous = row + mapOf(
            "authorid" to JsonPrimitive(0), "author" to JsonPrimitive("匿名"), "anonymous" to JsonPrimitive(true),
        )
        for (permission in listOf(true, false, null)) {
            val post = JsonObject(if (permission == null) anonymous else anonymous + ("can_edit" to JsonPrimitive(permission)))
            val page = json.decodeFromJsonElement(threadPageSerializer, JsonObject(source + mapOf(
                "posts" to JsonArray(listOf(post)), "located_pid" to row.getValue("pid"), "located_page" to JsonPrimitive(1),
            )))
            assertEquals(UserId(0), page.posts.single().author.uid)
            assertEquals(permission, page.posts.single().permissions.canEdit)
            assertEquals(PostId(3), page.locatedPostId)
            assertEquals(page.pagination.page, page.locatedPage)
            assertEquals(page, Json.decodeFromString<ThreadPage>(Json.encodeToString(page)))
        }
    }

    @Test
    fun aVoteCanBeRecordedOnAnUnlimitedPollWithHiddenTotals() {
        val special = json.parseToJsonElement("""{"type":"poll","poll":{
            "multiple":false,"max_choices":1,"voters_count":10,"results_visible":false,"can_vote":true,
            "expiration_timestamp":0,"has_voted":true,"is_expired":false,"overt":true,
            "options":[{"polloptionid":8,"polloption":"甲","votes":null,"percent":null,"image":null,"color":"#AB1234"}]}}""")
        val page = json.decodeFromJsonElement(threadPageSerializer, JsonObject(data("viewthread") + ("special" to special)))
        val poll = assertNotNull(page.special?.poll)
        assertEquals(0L, poll.expirationTimestamp)
        assertEquals(true, poll.hasVoted)
        assertEquals(false, poll.isExpired)
        assertEquals(true, poll.publicVoters)
        assertEquals("#AB1234", poll.options.single().color)
        assertNull(poll.options.single().votes)
    }

    @Test
    fun hiddenPollResultsAndUnloadedLaterPagesKeepTheirNativeMeaning() {
        val data = data("viewthread")
        val hiddenPoll = json.parseToJsonElement("""{
            "type":"poll","poll":{"multiple":true,"max_choices":2,"voters_count":10,"results_visible":false,"can_vote":true,"expiration_timestamp":4294967295,
            "options":[{"polloptionid":8,"polloption":"<b>選項</b>","votes":null,"percent":null,"image":null}]}}
        """)
        val response = json.decodeFromJsonElement(threadPageSerializer, JsonObject(data + ("special" to hiddenPoll)))
        val poll = assertNotNull(response.special?.poll)
        assertFalse(poll.resultsVisible)
        assertNull(poll.hasVoted)
        assertNull(poll.isExpired)
        assertNull(poll.publicVoters)
        assertNull(poll.options.single().color)
        assertEquals(4294967295L, poll.expirationTimestamp)
        assertEquals(PollOptionId(8), poll.options.single().id)
        assertNull(poll.options.single().votes)
        assertNull(poll.options.single().percent)
        assertEquals("<b>選項</b>", poll.options.single().nameHtml)
        val unloaded = json.decodeFromJsonElement(threadPageSerializer, JsonObject(data + ("special" to json.parseToJsonElement("""{"type":"poll","loaded":false}"""))))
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
        val response = json.decodeFromJsonElement(threadPageSerializer, JsonObject(thread + ("posts" to posts)))
        val replies = response.posts.drop(1)
        assertEquals(listOf(42, 27, 4), replies.map { it.pid.value })
        assertEquals(listOf(0, 16, 2), replies.map { it.number })
        assertEquals(listOf(true, true, false), replies.map { it.isPinned })
    }

    @Test
    fun attachmentIdsLargeFileSizesAndRestrictedDownloadLinksSurviveDecoding() {
        val data = data("viewthread")
        val post = data.getValue("posts").jsonArray.first().jsonObject
        val attachment = json.parseToJsonElement("""{
            "aid":654321,"filename":"測試.png","filesize":4294967296,"description":"附件","dateline":"2026-11-17","downloads":0,
            "is_image":true,"can_download":false,"download_url":"","source_url":"","thumbnail_url":"",
            "api_download_url":"/v1/forum.php?mod=attachment&aid=654321","api_source_url":"","api_thumbnail_url":""
        }""")
        val changedPost = JsonObject(post + mapOf(
            "attachments" to JsonArray(listOf(attachment)),
            "image_ids" to JsonArray(listOf(JsonPrimitive(654321))),
            "attachment_ids" to JsonArray(listOf(JsonPrimitive(654321))),
        ))
        val response = json.decodeFromJsonElement(threadPageSerializer, JsonObject(data + ("posts" to JsonArray(listOf(changedPost)))))
        val decoded = response.posts.single().attachments.single()
        assertEquals(AttachmentId(654321), decoded.aid)
        assertEquals(4294967296L, decoded.fileSize)
        assertFalse(decoded.canDownload)
        assertEquals("", decoded.downloadUrl)
        assertEquals(listOf(decoded.aid), response.posts.single().imageIds)
    }

    @Test
    fun unknownTotalsAndPublicBlogOwnerRemainNull() {
        val threads = json.decodeFromJsonElement<UserSpaceThreadPage>(data("space-thread"))
        assertNull(threads.pagination.total)
        assertNull(threads.pagination.totalPages)
        val blogs = json.decodeFromJsonElement<UserSpaceBlogPage>(JsonObject(data("blog-list") + ("user" to JsonNull)))
        assertNull(blogs.user)
    }

    @Test
    fun capturedForumDatesDecodeAsPlainTextAlongsideNumericTimestampsAndHtml() {
        val data = data("viewthread")
        val response = json.decodeFromJsonElement(threadPageSerializer, data)
        val thread = response.thread
        val post = response.posts.single()
        val comment = post.comments.single()
        val attachment = post.attachments.single()
        for (date in listOf(thread.timeCreate.text, thread.lastUpdate.text, post.timeCreate.text, comment.timeCreate.text, attachment.timeUpload.text)) {
            assertTrue(absoluteDateTime.matches(date), "Expected a plain date and time, got $date")
        }
        assertTrue(thread.timeCreate.epoch!! > 0)
        assertEquals(thread.timeCreate.epoch, post.timeCreate.epoch)
        assertTrue(thread.lastUpdate.epoch!! > 0)
        assertTrue(comment.timeCreate.epoch!! > 0)
        assertTrue(attachment.timeUpload.epoch!! > 0)
        assertFalse(data.getValue("thread").jsonObject.getValue("timestamp").jsonPrimitive.isString)
        assertContains(post.contentHtml, "<img")

        val index = json.decodeFromJsonElement(homePageSerializer, data("forum-index"))
        val lastPost = index.categories.flatMap { it.forums }.firstNotNullOf { it.lastPost }
        assertTrue(absoluteDateTime.matches(lastPost.timeCreate.text))
        val ratings = json.decodeFromJsonElement(ratingPageSerializer, data("ratings"))
        assertTrue(absoluteDateTime.matches(ratings.ratings.single().timeCreate.text))
    }

    @Test
    fun pagedTagsUsePerPageWhileTheOverviewHasNoPagination() {
        val overview = data("tag")
        assertNull(json.decodeFromJsonElement(tagPageSerializer, overview).pagination)
        val pagination = json.parseToJsonElement(
            """{"page":2,"per_page":20,"total":23,"total_pages":2,"returned":3,"has_more":false}"""
        )
        val page = json.decodeFromJsonElement(tagPageSerializer, JsonObject(overview + ("pagination" to pagination)))
        assertEquals(20, assertNotNull(page.pagination).pageSize)
    }

    @Test
    fun calendarDatesAndDynamicProfileValuesDoNotAcquireTimezoneAssumptions() {
        val space = json.decodeFromJsonElement<UserSpaceThreadPage>(data("space-thread"))
        val day = space.threads.first().timeCreate
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(day.text))
        assertEquals(0L, day.epoch)
        val tag = json.decodeFromJsonElement(tagPageSerializer, data("tag"))
        assertTrue(absoluteDateTime.matches(tag.content.blogs.single().timeCreate.text))

        val fields = json.parseToJsonElement("""[
            {"id":"birthday","label":"生日","value_html":"--02-29","value_text":"--02-29"},
            {"id":"bio","label":"自我介紹","value_html":"<b>百合</b>","value_text":"百合"}
        ]""")
        val profile = json.decodeFromJsonElement(profilePageSerializer, JsonObject(data("profile") + ("profile_fields" to fields)))
        val (birthday, biography) = profile.profileFields
        assertEquals("birthday", birthday.id)
        assertEquals("--02-29", birthday.valueText)
        assertEquals("<b>百合</b>", biography.valueHtml)
    }

    @Test
    fun hotRecommendationsDecodeCalendarDaysAndOptionalEpochs() {
        val data = data("forum-index")
        val block = data.getValue("hot_recommendations").jsonObject
        val unconfigured = assertNotNull(json.decodeFromJsonElement(homePageSerializer, data).hotRecommendations)
        assertNull(unconfigured.cache.updatedAt)
        assertNull(unconfigured.cache.expiresAt)
        assertTrue(unconfigured.items.isEmpty())
        val olderResponse = json.decodeFromJsonElement(homePageSerializer, JsonObject(data - "hot_recommendations"))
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
        val response = json.decodeFromJsonElement(homePageSerializer, JsonObject(data + ("hot_recommendations" to configuredBlock)))
        val recommendations = assertNotNull(response.hotRecommendations)
        val (dated, undated) = recommendations.items
        assertEquals(60L, recommendations.cache.lifetimeSeconds)
        assertEquals(4294967295L, recommendations.cache.updatedAt)
        assertEquals(4294967355L, recommendations.cache.expiresAt)
        assertEquals(4294967295L, dated.timeCreate.epoch)
        assertEquals("2106-02-07", dated.timeCreate.text)
        assertNull(undated.timeCreate.epoch)
        assertEquals("", undated.timeCreate.text)
    }

    private val absoluteDateTime = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}""")

    private fun data(name: String): JsonObject = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json"))
        .bufferedReader().use { json.parseToJsonElement(it.readText()).jsonObject.getValue("data").jsonObject }
}
