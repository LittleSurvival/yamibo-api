package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.core.mapSuccess
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.page.ForumPage
import io.github.littlesurvival.dto.payload.AddFriendPayload
import io.github.littlesurvival.dto.payload.BlogCommentPayload
import io.github.littlesurvival.dto.payload.CaptchaAnswer
import io.github.littlesurvival.dto.payload.CreatePrivateBlogPayload
import io.github.littlesurvival.dto.payload.CreditScore
import io.github.littlesurvival.dto.payload.DeleteBlogPayload
import io.github.littlesurvival.dto.payload.DeleteFavoritePayload
import io.github.littlesurvival.dto.payload.EditPostPayload
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.payload.NewThreadPayload
import io.github.littlesurvival.dto.payload.PostCommentPayload
import io.github.littlesurvival.dto.payload.PostVerification
import io.github.littlesurvival.dto.payload.RatePayload
import io.github.littlesurvival.dto.payload.ReplyPayload
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.payload.SecurityAnswer
import io.github.littlesurvival.dto.payload.SendPrivateMessagePayload
import io.github.littlesurvival.dto.payload.TextPoll
import io.github.littlesurvival.dto.payload.UpdatePrivateBlogPayload
import io.github.littlesurvival.dto.payload.VotePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.query.AddFriendQuery
import io.github.littlesurvival.dto.query.BlogCommentQuery
import io.github.littlesurvival.dto.query.BlogDetailQuery
import io.github.littlesurvival.dto.query.BlogListQuery
import io.github.littlesurvival.dto.query.ContentPage
import io.github.littlesurvival.dto.query.DebateStand
import io.github.littlesurvival.dto.query.DeleteBlogQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteQuery
import io.github.littlesurvival.dto.query.EditBlogQuery
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.query.FavoriteQuery
import io.github.littlesurvival.dto.query.FindPostQuery
import io.github.littlesurvival.dto.query.ForumQuery
import io.github.littlesurvival.dto.query.NewThreadQuery
import io.github.littlesurvival.dto.query.PostCommentQuery
import io.github.littlesurvival.dto.query.PrivateMessageQuery
import io.github.littlesurvival.dto.query.ProfileQuery
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.query.SearchQuery
import io.github.littlesurvival.dto.query.SendPrivateMessageQuery
import io.github.littlesurvival.dto.query.TagQuery
import io.github.littlesurvival.dto.query.ThreadOrder
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.query.VoteQuery
import io.github.littlesurvival.dto.query.VotersQuery
import io.github.littlesurvival.dto.response.AddFriendResponse
import io.github.littlesurvival.dto.response.BlogWriteResponse
import io.github.littlesurvival.dto.response.EditPostResponse
import io.github.littlesurvival.dto.response.EditablePostResponse
import io.github.littlesurvival.dto.response.FavoriteResponse
import io.github.littlesurvival.dto.response.FriendResponse
import io.github.littlesurvival.dto.response.NewThreadComposeResponse
import io.github.littlesurvival.dto.response.NewThreadResponse
import io.github.littlesurvival.dto.response.PostCommentFormResponse
import io.github.littlesurvival.dto.response.RateFormResponse
import io.github.littlesurvival.dto.response.ReplyComposeResponse
import io.github.littlesurvival.dto.response.ReplyResponse
import io.github.littlesurvival.dto.response.SendPrivateMessageResponse
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.CreditId
import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.SearchId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlin.test.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** Golden bodies originate from the plugin's saved local HTTP response corpus (1a77b9f). */
class RestApiContractTest {
    @Test
    fun compactBoardPreservesNavigationWithoutInventingPermissions(): Unit = runBlocking {
        val savedPage = Json.parseToJsonElement(saved("forum-display")).jsonObject
        val savedData = savedPage.getValue("data").jsonObject
        val cover = "https://forum.example/data/attachment/forum/threadcover/c9/f0/8.jpg"
        val rows = savedData.getValue("threads").jsonArray.toMutableList()
        rows[0] = JsonObject(rows.first().jsonObject + ("cover" to JsonPrimitive(cover)))
        val data = JsonObject(savedData + ("threads" to JsonArray(rows)))
        val full = JsonObject(savedPage + ("data" to data))
        val fields = setOf(
            "tid", "view_tid", "fid", "subject", "authorid", "author", "anonymous", "author_avatar",
            "dateline", "dateline_timestamp", "lastpost", "lastpost_timestamp", "lastposter", "views", "replies",
            "threadtype_name", "special", "is_sticky", "is_new", "moved", "linked_group", "source_forum", "cover", "url",
        )
        val threads = JsonArray(data.getValue("threads").jsonArray.map { row ->
            JsonObject(row.jsonObject.filterKeys { it in fields })
        })
        val compact = JsonObject(full + ("data" to JsonObject(data + ("threads" to threads))))
        val requests = mutableListOf<String?>()
        fixture { request ->
            val flag = request.url.parameters["compact"]
            requests += flag
            respond((if (flag == "1") compact else full).toString(), headers = jsonHeaders)
        }.use { api ->
            val query = ForumQuery(ForumId(1))
            val board = api.forum.forumdisplay
            val small = assertIs<YamiboResult.Success<ForumPage>>(board.get(query)).value
            val large = assertIs<YamiboResult.Success<ForumPage>>(board.get(query.copy(compact = false))).value
            assertEquals(listOf("1", null), requests)
            assertEquals(cover, small.threads.first().listing?.cover)
            assertEquals("", small.threads[1].listing?.cover)
            assertEquals(large.pagination, small.pagination)
            assertEquals(large.threads.map { it.tid }, small.threads.map { it.tid })
            for ((expected, actual) in large.threads.zip(small.threads)) {
                assertEquals(expected.author.copy(profileUrl = null), actual.author)
                val listing = assertNotNull(actual.listing)
                val fullListing = assertNotNull(expected.listing)
                assertEquals(fullListing.viewTid, listing.viewTid)
                assertEquals(fullListing.sourceForum, listing.sourceForum)
                assertEquals(fullListing.isSticky, listing.isSticky)
                assertEquals(fullListing.cover, listing.cover)
                assertNotNull(fullListing.canModerate)
                assertNull(listing.canModerate)
            }
        }
    }

    @Test
    fun fullThreadFiltersAndBoardDigestStayInTheirOwnQueries(): Unit = runBlocking {
        fixture { request ->
            val params = request.url.parameters
            if (params["mod"] == "forumdisplay") {
                assertEquals("digest", params["filter"])
                assertEquals("1", params["digest"])
                assertEquals("1", params["compact"])
                // Older plugins ignore the compact flag and still return the full row.
                respond(saved("forum-display"), headers = jsonHeaders)
            } else {
                assertEquals("2", params["stand"])
                assertEquals("0", params["checkrush"])
                assertEquals("4", params["archiveid"])
                assertEquals("all", params["cp"])
                assertEquals("1", params["ordertype"])
                respond(saved("viewthread"), headers = jsonHeaders)
            }
        }.use { api ->
            assertIs<YamiboResult.Success<*>>(api.forum.forumdisplay.get(ForumQuery(ForumId(2), digest = true)))
            val query = ThreadQuery(ThreadId(3), reverse = true, stand = DebateStand.Negative,
                checkRush = false, archiveId = 4, contentPage = ContentPage.All)
            assertIs<YamiboResult.Success<*>>(api.forum.viewthread.get(query))
        }
    }

    @Test
    fun ordinaryViewthreadDistinguishesOmittedOrderFromBothAscendingValues(): Unit = runBlocking {
        val tid = ThreadId(3)
        val cases = listOf(
            ThreadQuery(tid) to "0",
            ThreadQuery(tid, orderType = ThreadOrder.Inherit) to null,
            ThreadQuery(tid, orderType = ThreadOrder.Ascending) to "0",
            ThreadQuery(tid, orderType = ThreadOrder.NativeAscending) to "2",
            ThreadQuery(tid, orderType = ThreadOrder.Descending) to "1",
        )
        for ((query, expected) in cases) {
            fixture { request ->
                assertEquals(expected?.let { listOf(it) }, request.url.parameters.getAll("ordertype"))
                respond(saved("viewthread"), headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Success<*>>(api.forum.viewthread.get(query)) }
        }
        assertFailsWith<IllegalArgumentException> { ThreadQuery(tid, reverse = true, orderType = ThreadOrder.NativeAscending) }
    }

    @Test
    fun mutationValuesIdentifyCreatedResourcesSeparatelyFromRequestIds(): Unit = runBlocking {
        val hash = FormHash("test")
        fixture { request ->
            val data = when (request.url.parameters["ac"]) {
                "pm" -> """{"operation":"send_private_message","message_code":"do_success",
                    "identifiers":{"touid":5,"pmid":6},"values":{"pmid":"654321","succeed":1}}"""
                else -> if (request.url.parameters["op"] == "delete") {
                    """{"operation":"favorite","identifiers":{"favid":18,"type":"all"},"values":{"id":"3"}}"""
                } else {
                    """{"operation":"favorite","identifiers":{"type":"thread","id":3},"values":{"favid":"18"}}"""
                }
            }
            val result = buildJsonObject {
                put("message_code", "ok")
                put("message", "ok")
                Json.parseToJsonElement(data).jsonObject.forEach { (key, value) -> put(key, value) }
            }
            respond("""{"success":true,"api_version":"1.0","data":$result}""", headers = jsonHeaders)
        }.use { api ->
            val cp = api.home.spacecp
            val sent = assertIs<YamiboResult.Success<SendPrivateMessageResponse>>(cp.pm.post(
                SendPrivateMessageQuery(UserId(5), PrivateMessageId(6)), SendPrivateMessagePayload(hash, "hello"),
            )).value
            assertEquals(PrivateMessageId(6), sent.replyTo)
            assertEquals(PrivateMessageId(654321), sent.messageId)
            val target = FavoriteTarget.Thread(ThreadId(3))
            val added = assertIs<YamiboResult.Success<FavoriteResponse>>(
                cp.favorite.post(AddFavoriteQuery(target), FavoritePayload(hash))
            ).value
            assertEquals(target, added.target)
            assertEquals(FavoriteId(18), added.favoriteId)
            val deleted = assertIs<YamiboResult.Success<FavoriteResponse>>(
                cp.favorite.post(DeleteFavoriteQuery(assertNotNull(added.favoriteId)), DeleteFavoritePayload(hash))
            ).value
            assertEquals(added.favoriteId, deleted.favoriteId)
            assertNull(deleted.target)
        }
    }

    @Test
    fun pollModeMustMatchItsPayloadAndModeratedPostsMayHaveNoIds(): Unit = runBlocking {
        var sent = 0
        fixture {
            sent++
            respond("""{"success":true,"api_version":"1.0","data":{
                "operation":"post_newthread","fid":2,"tid":0,"pid":0,"url":"","moderated":true,"message_code":"pending"
            }}""", headers = jsonHeaders)
        }.use { api ->
            val endpoint = api.forum.post.newthread
            val query = NewThreadQuery(ForumId(2))
            val payload = NewThreadPayload(FormHash("test"), "title", "message")
            assertFailsWith<IllegalArgumentException> { endpoint.post(query.copy(poll = true), payload) }
            assertFailsWith<IllegalArgumentException> {
                endpoint.post(query, payload.copy(poll = TextPoll(listOf("a", "b"))))
            }
            val response = assertIs<YamiboResult.Success<NewThreadResponse>>(endpoint.post(query, payload)).value
            assertTrue(response.moderated)
            assertNull(response.threadId)
            assertNull(response.postId)
            assertEquals(1, sent)
        }
    }

    @Test
    fun aMessageListCannotBeDecodedAsAConversationOrTheReverse(): Unit = runBlocking {
        fixture { request ->
            respond(saved(if (request.url.parameters["subop"] == "view") "pm-list" else "pm"), headers = jsonHeaders)
        }.use { api ->
            assertIs<YamiboResult.Failure>(api.home.space.pm.get())
            assertIs<YamiboResult.Failure>(api.home.space.pm.get(PrivateMessageQuery(UserId(5))))
        }
    }

    @Test
    fun nativeReadRoutesDecodeTheirSavedResponseContracts(): Unit = runBlocking {
        data class Case(val fixture: String, val script: String, val selectors: Map<String, String>, val call: suspend (RestFixture) -> YamiboResult<*>)
        val cases = listOf(
            Case("forum-index", "forum", mapOf("mod" to "index")) { it.forum.index.get() },
            Case("forum-display", "forum", mapOf("mod" to "forumdisplay", "fid" to "1")) { it.forum.forumdisplay.get(ForumQuery(ForumId(1))) },
            Case("viewthread", "forum", mapOf("mod" to "viewthread", "tid" to "2", "authorid" to "5", "viewpid" to "3", "ordertype" to "1")) {
                it.forum.viewthread.get(ThreadQuery(ThreadId(2), authorId = UserId(5), postId = PostId(3), reverse = true))
            },
            Case("viewthread", "forum", mapOf("mod" to "redirect", "goto" to "findpost", "pid" to "3", "ptid" to "2")) {
                it.forum.redirect.findpost.get(FindPostQuery(PostId(3), ThreadId(2)))
            },
            Case("profile", "home", mapOf("mod" to "space", "do" to "profile", "uid" to "5")) { it.home.space.profile.get(ProfileQuery(UserId(5))) },
            Case("space-thread", "home", mapOf("do" to "thread", "type" to "thread")) { it.home.space.thread.get() },
            Case("blog-list", "home", mapOf("do" to "blog", "view" to "me", "classid" to "0")) { it.home.space.blog.get(BlogListQuery(classId = BlogClassId(0))) },
            Case("blog-detail", "home", mapOf("do" to "blog", "id" to "1")) { it.home.space.blog.get(BlogDetailQuery(BlogId(1))) },
            Case("favorite", "home", mapOf("do" to "favorite", "type" to "thread")) { it.home.space.favorite.get(FavoriteQuery(FavoriteType.Thread)) },
            Case("friend", "home", mapOf("do" to "friend", "view" to "me")) { it.home.space.friend.get() },
            Case("notice", "home", mapOf("do" to "notice")) { it.home.space.notice.get() },
            Case("pm", "home", mapOf("do" to "pm", "subop" to "view", "touid" to "1")) { it.home.space.pm.get(PrivateMessageQuery(UserId(1))) },
            Case("pm-list", "home", mapOf("do" to "pm", "page" to "1")) { it.home.space.pm.get() },
            Case("search", "search", mapOf("mod" to "forum", "searchid" to "6")) { it.search.forum.get(SearchQuery(SearchId(6))) },
            Case("tag", "misc", mapOf("mod" to "tag", "id" to "7")) { it.misc.tag.get(TagQuery(TagId(7))) },
            Case("rate", "forum", mapOf("mod" to "misc", "action" to "rate", "tid" to "2", "pid" to "3")) { it.forum.misc.rate.get(RateQuery(ThreadId(2), PostId(3))) },
            Case("ratings", "forum", mapOf("action" to "viewratings")) { it.forum.misc.viewratings.get(RateQuery(ThreadId(2), PostId(3))) },
            Case("voters", "forum", mapOf("action" to "viewvote", "polloptionid" to "8")) { it.forum.misc.viewvote.get(VotersQuery(ThreadId(2), PollOptionId(8))) },
            Case("friend-form", "home", mapOf("mod" to "spacecp", "ac" to "friend", "op" to "add", "uid" to "3")) { it.home.spacecp.friend.get(AddFriendQuery(UserId(3))) },
        )
        for (case in cases) {
            fixture { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/${case.script}.php", request.url.encodedPath)
                case.selectors.forEach { (key, value) -> assertEquals(value, request.url.parameters[key], "${case.fixture}: $key") }
                assertNull(request.url.parameters["mobile"])
                assertTrue(request.headers[HttpHeaders.Cookie] == testAuthentication)
                respond(saved(case.fixture), headers = jsonHeaders)
            }.use { api ->
                val result = case.call(api)
                assertIs<YamiboResult.Success<*>>(result, "${case.fixture}: $result")
            }
        }
    }

    @Test
    fun newThreadComposeExposesForumRulesAndUnusedAttachments(): Unit = runBlocking {
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", request.url.encodedPath)
            assertEquals("post", request.url.parameters["mod"])
            assertEquals("newthread", request.url.parameters["action"])
            assertEquals("2", request.url.parameters["fid"])
            assertEquals("1", request.url.parameters["special"])
            respond(saved("newthread-compose"), headers = jsonHeaders)
        }.use { api ->
            val result = assertIs<YamiboResult.Success<NewThreadComposeResponse>>(api.forum.post.newthread.get(NewThreadQuery(ForumId(2), poll = true)))
            val compose = result.value
            assertTrue(compose.modes.poll.allowed)
            assertEquals(2, compose.poll.minOptions)
            assertEquals(FormHash("compose-token"), compose.formHash)
            assertFalse(compose.attachments.uploadSupported)
            assertEquals(AttachmentId(45), compose.attachments.unused.single().aid)
            assertNull(compose.allowPostTag)
            assertTrue(compose.threadTypeRequired)
            assertEquals(ForumFilterTypeId(3), compose.threadTypes.single().typeId)
        }
    }

    @Test
    fun editReadsAuthorSourceAndSubmitsTheUnrenderedReplyToTheSamePost(): Unit = runBlocking {
        val query = EditPostQuery(ForumId(2), ThreadId(12), PostId(18))
        val source = "[b]甲 & 乙[/b] [attach]7[/attach]"
        fixture { request ->
            val parameters = request.url.parameters
            assertEquals("2", parameters["fid"])
            assertEquals("12", parameters["tid"])
            assertEquals("18", parameters["pid"])
            assertNull(parameters["formhash"])
            assertNull(parameters["message"])
            if (request.method == HttpMethod.Get) {
                assertEquals("ajax", parameters["mod"])
                assertEquals("getpost", parameters["action"])
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"getpost",
                    "tid":12,"pid":18,"subject":"","message":"$source"}}""", headers = jsonHeaders)
            } else {
                assertEquals("post", parameters["mod"])
                assertEquals("edit", parameters["action"])
                val body = parseQueryString(assertIs<OutgoingContent.ByteArrayContent>(request.body).bytes().decodeToString())
                assertEquals(setOf("editsubmit", "message", "formhash"), body.names())
                assertEquals("true", body["editsubmit"])
                assertEquals("$source 追加", body["message"])
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"post_edit",
                    "message_code":"post_edit_succeed","message":"ok","identifiers":{"tid":12,"pid":18,"fid":2}}}""",
                    headers = jsonHeaders)
            }
        }.use { api ->
            val post = assertIs<YamiboResult.Success<EditablePostResponse>>(api.forum.ajax.getpost.get(query)).value
            assertEquals(query.postId, post.pid)
            assertEquals(source, post.message)
            val updated = api.forum.post.edit.post(query, EditPostPayload(FormHash("test"), "${post.message} 追加"))
            val response = assertIs<YamiboResult.Success<EditPostResponse>>(updated).value
            assertEquals(query.postId, response.postId)
            assertEquals(query.threadId, response.threadId)
            assertEquals(query.forumId, response.forumId)
        }
    }

    @Test
    fun incomingFriendRequestsUseTheApprovalFormWithoutSendingANewRequest(): Unit = runBlocking {
        val query = AddFriendQuery(UserId(3))
        val hash = FormHash("approval-token")
        val form = withFields("friend-form", """{
            "has_incoming_request":true,"has_outgoing_request":false,"submit_field":"add2submit","formhash":"approval-token"
        }""")
        fixture { request ->
            assertEquals("friend", request.url.parameters["ac"])
            assertEquals("add", request.url.parameters["op"])
            assertEquals("3", request.url.parameters["uid"])
            if (request.method == HttpMethod.Get) {
                respond(form, headers = jsonHeaders)
            } else {
                assertEquals(HttpMethod.Post, request.method)
                assertNull(request.url.parameters["formhash"])
                val body = parseQueryString(assertIs<OutgoingContent.ByteArrayContent>(request.body).bytes().decodeToString())
                assertEquals(setOf("add2submit", "formhash", "gid"), body.names())
                assertEquals("true", body["add2submit"])
                assertEquals(hash.value, body["formhash"])
                assertEquals("2", body["gid"])
                respond("""{"success":true,"api_version":"1.0","data":{"operation":"add_friend",
                    "message_code":"friends_add","message":"ok","identifiers":{"uid":3,"gid":2},"values":[]}}""", headers = jsonHeaders)
            }
        }.use { api ->
            val friend = api.home.spacecp.friend
            val response = assertIs<YamiboResult.Success<AddFriendResponse>>(friend.get(query)).value
            assertTrue(response.canSubmit)
            assertEquals(true, response.hasIncomingRequest)
            assertEquals(false, response.hasOutgoingRequest)
            assertEquals(FriendSubmitField.Accept, response.submitField)
            assertEquals(hash, response.formHash)
            val payload = AddFriendPayload(assertNotNull(response.formHash), "ignored", 2, assertNotNull(response.submitField))
            val accepted = assertIs<YamiboResult.Success<FriendResponse>>(friend.post(query, payload))
            assertEquals("friends_add", accepted.value.messageCode)
        }
    }

    @Test
    fun outgoingAndLegacyFriendFormsDoNotLookLikeIncomingRequests(): Unit = runBlocking {
        val outgoing = withFields("friend-form", """{
            "has_incoming_request":false,"has_outgoing_request":true,"submit_field":"addsubmit","can_submit":false
        }""")
        for (body in listOf(saved("friend-form"), outgoing)) {
            fixture { respond(body, headers = jsonHeaders) }.use { api ->
                val result = api.home.spacecp.friend.get(AddFriendQuery(UserId(3)))
                val form = assertIs<YamiboResult.Success<AddFriendResponse>>(result).value
                if (body == outgoing) {
                    assertFalse(form.canSubmit)
                    assertEquals(true, form.hasOutgoingRequest)
                    assertEquals(FriendSubmitField.Request, form.submitField)
                } else {
                    assertNull(form.hasIncomingRequest)
                    assertNull(form.hasOutgoingRequest)
                    assertNull(form.submitField)
                    assertNull(form.formHash)
                }
            }
        }
    }

    @Test
    fun commentFormUsesTheReadRouteAndKeepsGuestAndMemberPermissionsSeparate(): Unit = runBlocking {
        val query = PostCommentQuery(ThreadId(2), PostId(3), ForumId(1))
        for (member in listOf(false, true)) {
            val hash = if (member) JsonPrimitive("comment-token") else null
            val body = """{"success":true,"api_version":"1.0","data":{
                "view":"comment","viewer":{"uid":${if (member) 5 else 0},"username":"","groupid":10,"is_logged_in":$member},
                "fid":1,"tid":2,"pid":3,"author":{"uid":0,"username":"匿名","profile_url":""},
                "can_submit":$member,"comment_length":200,"comment_items":["內容","文筆"],"comment_firstpost":false,
                "formhash":$hash}}"""
            fixture { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals(setOf("mod", "action", "tid", "pid"), request.url.parameters.names())
                assertEquals("misc", request.url.parameters["mod"])
                assertEquals("comment", request.url.parameters["action"])
                assertEquals("2", request.url.parameters["tid"])
                assertEquals("3", request.url.parameters["pid"])
                respond(body, headers = jsonHeaders)
            }.use { api ->
                val result = api.forum.misc.comment.get(query)
                val form = assertIs<YamiboResult.Success<PostCommentFormResponse>>(result).value
                assertEquals(ForumId(1), form.fid)
                assertEquals(UserId(0), form.author.uid)
                assertEquals(200, form.commentLength)
                assertEquals(listOf("內容", "文筆"), form.commentItems)
                assertEquals(false, form.commentFirstPost)
                assertEquals(member, form.canSubmit)
                assertEquals(hash?.content, form.formHash?.value)
            }
        }
    }

    @Test
    fun legacyCommentFormsDoNotInventAForumTokenOrLimits(): Unit = runBlocking {
        val body = """{"success":true,"api_version":"1.0","data":{"view":"comment",
            "viewer":{"uid":0,"username":"","groupid":7,"is_logged_in":false},
            "tid":3,"pid":3,"author":{"uid":2,"username":"api_fixture"},"can_submit":false}}"""
        fixture { respond(body, headers = jsonHeaders) }.use { api ->
            val result = api.forum.misc.comment.get(PostCommentQuery(ThreadId(3), PostId(3)))
            val form = assertIs<YamiboResult.Success<PostCommentFormResponse>>(result).value
            assertFalse(form.canSubmit)
            assertNull(form.fid)
            assertNull(form.formHash)
            assertNull(form.commentLength)
            assertNull(form.commentItems)
            assertNull(form.commentFirstPost)
        }
    }

    @Test
    fun ratingAndPostingRulesAreReadFromTheForm(): Unit = runBlocking {
        val rate = withFields("rate", """{"notice_author_required":true,"reason_required":true,
            "can_submit":false,"available_scores":[],"formhash":"rating-token"}""")
        val compose = withFields("newthread-compose", """{"allow_post_tag":true}""")
        fixture { request ->
            respond(if (request.url.parameters["action"] == "rate") rate else compose, headers = jsonHeaders)
        }.use { api ->
            val result = api.forum.misc.rate.get(RateQuery(ThreadId(4), PostId(4)))
            val form = assertIs<YamiboResult.Success<RateFormResponse>>(result).value
            assertTrue(form.availableScores.isEmpty())
            assertFalse(form.canSubmit)
            assertEquals(true, form.noticeAuthorRequired)
            assertEquals(true, form.reasonRequired)
            assertEquals(FormHash("rating-token"), form.formHash)
            val post = api.forum.post.newthread.get(NewThreadQuery(ForumId(2)))
            assertEquals(true, assertIs<YamiboResult.Success<NewThreadComposeResponse>>(post).value.allowPostTag)
        }
    }

    @Test
    fun writesEncodeNativeFormsWithoutLeakingBodyFieldsIntoQuery(): Unit = runBlocking {
        data class Case(val selectors: Map<String, String>, val form: Map<String, List<String>>, val call: suspend (RestFixture) -> YamiboResult<*>)
        val message = "繁體 & + = test\n第二行"
        val hash = FormHash("synthetic-token")
        fun fields(vararg fields: Pair<String, String>) = mapOf("formhash" to listOf(hash.value)) + fields.associate { it.first to listOf(it.second) }
        val cases = listOf(
            Case(mapOf("mod" to "post", "action" to "newthread", "fid" to "1", "special" to "0"),
                fields("subject" to "測試 & 題目", "message" to "$message [attach]45[/attach]", "usesig" to "0", "typeid" to "3")) {
                it.forum.post.newthread.post(NewThreadQuery(ForumId(1)), NewThreadPayload(hash, "測試 & 題目", "$message [attach]45[/attach]", typeId = ForumFilterTypeId(3)))
            },
            Case(mapOf("mod" to "post", "action" to "newthread", "fid" to "1", "special" to "1"),
                fields("subject" to "文字投票", "message" to "", "usesig" to "1", "readperm" to "10", "maxchoices" to "2",
                    "expiration" to "7", "visibilitypoll" to "1", "overt" to "0", "seccodehash" to "check", "seccodeverify" to "答案")
                    + ("polloption[]" to listOf("甲+乙", "丙&丁"))) {
                it.forum.post.newthread.post(NewThreadQuery(ForumId(1), poll = true), NewThreadPayload(hash, "文字投票", "", readPermission = 10, useSignature = true,
                    verification = PostVerification(captcha = CaptchaAnswer("check", "答案")),
                    poll = TextPoll(listOf("甲+乙", "丙&丁"), maxChoices = 2, expirationDays = 7, resultsAfterVoting = true)))
            },
            Case(mapOf("action" to "newthread", "fid" to "1"),
                fields("subject" to "標題", "message" to message, "usesig" to "0", "tags" to "標籤,甲&乙",
                    "allownoticeauthor" to "0", "bbcodeoff" to "1", "smileyoff" to "0", "parseurloff" to "1")) {
                it.forum.post.newthread.post(NewThreadQuery(ForumId(1)), NewThreadPayload(hash, "標題", message,
                    tags = "標籤,甲&乙", allowNoticeAuthor = false, bbCodeOff = true, smileyOff = false, parseUrlOff = true))
            },
            Case(mapOf("action" to "reply", "fid" to "1", "tid" to "2"),
                fields("message" to message, "usesig" to "0", "bbcodeoff" to "0", "smileyoff" to "1", "parseurloff" to "0")) {
                it.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2)),
                    ReplyPayload(hash, message, bbCodeOff = false, smileyOff = true, parseUrlOff = false))
            },
            Case(mapOf("action" to "edit", "mod" to "post", "fid" to "1", "tid" to "2", "pid" to "3"),
                fields("editsubmit" to "true", "message" to message, "subject" to "修訂")) {
                it.forum.post.edit.post(EditPostQuery(ForumId(1), ThreadId(2), PostId(3)), EditPostPayload(hash, message, "修訂"))
            },
            Case(mapOf("action" to "reply", "fid" to "1", "tid" to "2", "repquote" to "3"),
                fields("message" to message, "usesig" to "1", "seccodehash" to "captcha-hash", "seccodeverify" to "answer", "secqaahash" to "question-hash", "secanswer" to "答案")) {
                it.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2), PostId(3)), ReplyPayload(hash, message, true,
                    PostVerification(CaptchaAnswer("captcha-hash", "answer"), SecurityAnswer("question-hash", "答案"))))
            },
            Case(mapOf("action" to "reply", "comment" to "yes", "pid" to "3"), fields("commentsubmit" to "yes", "message" to message)) {
                it.forum.post.reply.post(PostCommentQuery(ThreadId(2), PostId(3)), PostCommentPayload(hash, message))
            },
            Case(mapOf("action" to "rate", "pid" to "3"), fields("ratesubmit" to "true", "score1" to "2", "score2" to "-1", "reason" to message, "sendreasonpm" to "0")) {
                it.forum.misc.rate.post(RateQuery(ThreadId(2), PostId(3)), RatePayload(hash, listOf(CreditScore(CreditId(1), 2), CreditScore(CreditId(2), -1)), message))
            },
            Case(mapOf("action" to "votepoll", "fid" to "1", "tid" to "2"), fields("pollsubmit" to "true") + ("pollanswers[]" to listOf("8", "9"))) {
                it.forum.misc.votepoll.post(VoteQuery(ForumId(1), ThreadId(2)), VotePayload(hash, listOf(PollOptionId(8), PollOptionId(9))))
            },
            Case(mapOf("ac" to "favorite", "type" to "thread", "id" to "2"), fields("favoritesubmit" to "true", "description" to message)) {
                it.home.spacecp.favorite.post(AddFavoriteQuery(FavoriteTarget.Thread(ThreadId(2))), FavoritePayload(hash, message))
            },
            Case(mapOf("ac" to "favorite", "op" to "delete", "favid" to "10"), fields("deletesubmit" to "true")) {
                it.home.spacecp.favorite.post(DeleteFavoriteQuery(FavoriteId(10)), DeleteFavoritePayload(hash))
            },
            Case(mapOf("ac" to "comment", "idtype" to "blogid", "id" to "4"),
                fields("id" to "4", "idtype" to "blogid", "commentsubmit" to "true", "message" to message)) {
                it.home.spacecp.comment.post(BlogCommentQuery(BlogId(4)), BlogCommentPayload(hash, message))
            },
            Case(mapOf("ac" to "friend", "op" to "add", "uid" to "5"), fields("addsubmit" to "true", "gid" to "0", "note" to message)) {
                it.home.spacecp.friend.post(AddFriendQuery(UserId(5)), AddFriendPayload(hash, message))
            },
            Case(mapOf("ac" to "pm", "op" to "send", "touid" to "5", "pmid" to "6"), fields("pmsubmit" to "true", "message" to message, "touid" to "5", "topmuid" to "5")) {
                it.home.spacecp.pm.post(SendPrivateMessageQuery(UserId(5), PrivateMessageId(6)), SendPrivateMessagePayload(hash, message))
            },
            Case(mapOf("ac" to "blog"), fields("blogsubmit" to "true", "subject" to "subject", "message" to message, "friend" to "3", "classid" to "new:類別")) {
                it.home.spacecp.blog.post(CreatePrivateBlogPayload(hash, "subject", message, BlogClassSelection.Create("類別")))
            },
            Case(mapOf("ac" to "blog", "blogid" to "4"), fields("blogsubmit" to "true", "subject" to "subject", "message" to message, "friend" to "3", "classid" to "1")) {
                it.home.spacecp.blog.post(EditBlogQuery(BlogId(4)), UpdatePrivateBlogPayload(hash, "subject", message, BlogClassSelection.Existing(BlogClassId(1))))
            },
            Case(mapOf("ac" to "blog", "op" to "delete", "blogid" to "4"), fields("deletesubmit" to "true")) {
                it.home.spacecp.blog.post(DeleteBlogQuery(BlogId(4)), DeleteBlogPayload(hash))
            },
        )
        for (case in cases) {
            var calls = 0
            fixture { request ->
                calls++
                assertEquals(HttpMethod.Post, request.method)
                case.selectors.forEach { (key, value) -> assertEquals(value, request.url.parameters[key]) }
                assertNull(request.url.parameters["formhash"])
                assertNull(request.url.parameters["message"])
                val body = assertIs<OutgoingContent.ByteArrayContent>(request.body)
                assertEquals(ContentType.Application.FormUrlEncoded, body.contentType?.withoutParameters())
                val actual = parseQueryString(body.bytes().decodeToString()).entries().associate { it.key to it.value }
                assertEquals(case.form.keys, actual.keys)
                assertTrue(case.form == actual, "Unexpected form fields for ${case.selectors.keys}")
                val success = when (case.selectors["ac"]) {
                    "pm" -> """{"success":true,"api_version":"1.0","data":{"operation":"send_private_message",
                        "message_code":"do_success","message":"ok","identifiers":{"touid":5,"pmid":6},"values":[]}}"""
                    "blog" -> {
                        val ids = if (case.selectors["op"] == "delete") """{"blogid":4,"op":"delete"}""" else """{"blogid":4}"""
                        """{"success":true,"api_version":"1.0","data":{"operation":"blog",
                            "message_code":"do_success","message":"ok","identifiers":$ids,"values":[]}}"""
                    }
                    "favorite" -> {
                        val ids = if (case.selectors["op"] == "delete") """{"favid":10}""" else """{"type":"thread","id":2}"""
                        """{"success":true,"api_version":"1.0","data":{"operation":"favorite",
                            "message_code":"do_success","message":"ok","identifiers":$ids,"values":[]}}"""
                    }
                    "comment" -> mutationSuccess.replace("\"operation\":\"test\"", "\"operation\":\"blog_comment\"")
                    "friend" -> """{"success":true,"api_version":"1.0","data":{"operation":"add_friend",
                        "message_code":"request_has_been_sent","message":"ok","identifiers":{"uid":5,"gid":0}}}"""
                    else -> if (case.selectors["action"] == "edit") {
                        """{"success":true,"api_version":"1.0","data":{"operation":"post_edit",
                            "message_code":"post_edit_succeed","message":"ok","identifiers":{"fid":1,"tid":2,"pid":3}}}"""
                    } else mutationSuccess
                }
                respond(success, headers = jsonHeaders)
            }.use { api -> assertIs<YamiboResult.Success<*>>(case.call(api)) }
            assertEquals(1, calls)
        }
        fixture { request ->
            assertEquals("forum", request.url.parameters["mod"])
            assertNull(request.url.parameters["srchtxt"])
            val body = parseQueryString((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
            assertEquals(message, body["srchtxt"])
            assertEquals("1", body["srhfid"])
            respond(saved("search"), headers = jsonHeaders)
        }.use { assertIs<YamiboResult.Success<*>>(it.search.forum.post(SearchPayload(hash, message, ForumId(1)))) }
    }

    @Test
    fun structuredErrorsPreserveCodeStatusAndDetailsWithoutBecomingMaintenance(): Unit = runBlocking {
        for (status in listOf(400, 401, 403, 404, 409, 429, 501, 503)) {
            fixture { respond("""{"success":false,"api_version":"1.0","error":{"code":"native_rejection","message":"拒絕","details":{"field":"message"}}}""", HttpStatusCode.fromValue(status), jsonHeaders) }.use {
                val error = assertIs<YamiboResult.ApiFailure>(it.forum.index.get())
                assertEquals(status, error.statusCode)
                assertEquals("native_rejection", error.code)
                assertEquals("拒絕", error.message())
                assertEquals(Json.parseToJsonElement("""{"field":"message"}"""), error.details)
                assertSame(error, error.mapSuccess { "unused" })
            }
        }
    }

    @Test
    fun malformedBodiesAndUnknownVersionsNeverBecomeSuccessOrExposeBodyText(): Unit = runBlocking {
        for (body in listOf(
            """{"success":true,"api_version":"1.0","data":{"categories":["private-token"]}}""",
            "<html>private-token</html>", """{"success":true,"api_version":"2.0","data":{}}""", """{"success":true,"api_version":"1.0","data":null}""", """{"success":true,"api_version":"1.0","data":{"viewer":"private-token"}}""")) {
            fixture { respond(body, headers = jsonHeaders) }.use {
                val result = assertIs<YamiboResult.Failure>(it.forum.index.get())
                assertFalse(result.toString().contains("private-token"))
                assertNull(result.exception)
            }
        }
    }

    @Test
    fun wafIsRecognizedBeforeJsonAndWritesAreNotRepeated(): Unit = runBlocking {
        var calls = 0
        fixture {
            calls++
            respond("<script>window.__noxExpire=30</script>", HttpStatusCode.MethodNotAllowed)
        }.use {
            assertIs<YamiboResult.WafChallenge>(it.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2)), ReplyPayload(FormHash("test"), "message")))
        }
        assertEquals(1, calls)
        fixture { respond("Method Not Allowed", HttpStatusCode.MethodNotAllowed) }.use {
            assertIs<YamiboResult.Failure>(it.forum.index.get())
        }
    }

    @Test
    fun cancellationIsNotConvertedIntoAnApiFailure(): Unit = runBlocking {
        fixture { throw CancellationException("cancelled") }.use { api ->
            assertFailsWith<CancellationException> { api.forum.index.get() }
        }
    }

    @Test
    fun blogCreateAcceptsNativeEmptyIdentifierArrayWithoutInventingAnId(): Unit = runBlocking {
        fixture { respond("""{"success":true,"api_version":"1.0","data":{"operation":"blog","message_code":"do_success","message":"ok","identifiers":[],"values":[]}}""", headers = jsonHeaders) }.use {
            val result = assertIs<YamiboResult.Success<BlogWriteResponse>>(it.home.spacecp.blog.post(
                CreatePrivateBlogPayload(FormHash("test"), "subject", "message", BlogClassSelection.Existing(BlogClassId(0))),
            ))
            assertNull(result.value.blogId)
        }
    }

    @Test
    fun composeKeepsExplicitHashQuoteAndBothVerificationRequirements(): Unit = runBlocking {
        val body = """{"success":true,"api_version":"1.0","data":{
            "viewer":{"uid":5,"username":"test","groupid":10,"is_logged_in":true},
            "thread":{"fid":1,"tid":2,"subject":"test","url":"forum.php?mod=viewthread&tid=2"},
            "limits":{"min_post":1,"max_post":1000},
            "editor":{"allowbbcode":true,"allowsmilies":true,"allowimgcode":true,"allowhtml":false},
            "attachments":{"allowed":true,"files_allowed":true,"images_allowed":true,"extensions":["png"],"max_size":1024,"max_count":2,"upload_supported":false,"unused":[{"aid":654321,"filename":"test.png","ext":"png","filesize":100,"is_image":true}]},
            "captcha":{"seccode":true,"secqaa":true,"seccodehash":"code","secqaahash":"question","seccode_url":"misc.php?mod=seccode","secqaa_question":"1+1?"},
            "quote":{"pid":3,"bbcode":"[quote]test[/quote]","html":"<blockquote>test</blockquote>","author":"test"},
            "formhash":"explicit-hash"
        }}"""
        fixture { request ->
            assertEquals("3", request.url.parameters["repquote"])
            if (request.method == HttpMethod.Get) {
                respond(body, headers = jsonHeaders)
            } else {
                val form = parseQueryString((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
                assertEquals("explicit-hash", form["formhash"])
                assertEquals("reply", form["message"])
                respond("""{"success":true,"api_version":"1.0","data":{
                    "operation":"post_reply","fid":1,"tid":2,"pid":0,"moderated":true,"message_code":"pending","url":""
                }}""", headers = jsonHeaders)
            }
        }.use { api ->
            val query = ReplyQuery(ForumId(1), ThreadId(2), PostId(3))
            val endpoint = api.forum.post.reply
            val result = assertIs<YamiboResult.Success<ReplyComposeResponse>>(endpoint.get(query))
            assertEquals(FormHash("explicit-hash"), result.value.formHash)
            assertEquals(PostId(3), result.value.quote?.pid)
            assertTrue(result.value.captcha.requiresCaptcha && result.value.captcha.requiresQuestion)
            val image = result.value.attachments.unused.single()
            assertTrue(image.isImage)
            assertEquals(AttachmentId(654321), image.aid)
            val preview = Url(api.forum.image.url(image.aid))
            assertEquals("forum.example", preview.host)
            assertEquals("/bbs/source/plugin/yami_restful_api/v1/forum.php", preview.encodedPath)
            assertEquals(setOf("mod", "aid", "size"), preview.parameters.names())
            assertEquals("image", preview.parameters["mod"])
            assertEquals("654321", preview.parameters["aid"])
            assertEquals("300x300", preview.parameters["size"])
            assertEquals("0x0", Url(api.forum.image.url(image.aid, 0, 0)).parameters["size"])
            assertFailsWith<IllegalArgumentException> { api.forum.image.url(image.aid, 0, 300) }
            val posted = result.flatMapSuccess { compose -> endpoint.post(query, ReplyPayload(compose.formHash, "reply")) }
            val response = assertIs<YamiboResult.Success<ReplyResponse>>(posted).value
            assertEquals(query.threadId, response.threadId)
            assertTrue(response.moderated)
            assertNull(response.postId)
        }
    }

    private fun withFields(name: String, fields: String): String {
        val envelope = Json.parseToJsonElement(saved(name)).jsonObject
        val data = JsonObject(envelope.getValue("data").jsonObject + Json.parseToJsonElement(fields).jsonObject)
        return JsonObject(envelope + ("data" to data)).toString()
    }

    private val mutationSuccess = """{"success":true,"api_version":"1.0","data":{"operation":"test","message_code":"succeed","message":"ok","moderated":false,"fid":1,"tid":2,"pid":3,"url":"forum.php?mod=viewthread&tid=2","identifiers":{"fid":1,"tid":2,"pid":3,"uid":5,"id":4,"idtype":"blogid","blogid":4,"touid":5,"pmid":6,"favid":10}}}"""
}
