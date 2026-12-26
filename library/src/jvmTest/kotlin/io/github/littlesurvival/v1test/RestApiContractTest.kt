package io.github.littlesurvival.v1test

import io.github.littlesurvival.rest.*
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.mapSuccess
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.value.*
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.forum.forumdisplay.ForumDisplayQuery
import io.github.littlesurvival.rest.forum.misc.*
import io.github.littlesurvival.rest.forum.post.*
import io.github.littlesurvival.rest.forum.post.newthread.*
import io.github.littlesurvival.rest.forum.post.reply.*
import io.github.littlesurvival.rest.forum.redirect.findpost.FindPostQuery
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadQuery
import io.github.littlesurvival.rest.home.space.blog.*
import io.github.littlesurvival.rest.home.space.favorite.FavoriteType
import io.github.littlesurvival.rest.home.spacecp.blog.*
import io.github.littlesurvival.rest.home.spacecp.comment.BlogCommentRequest
import io.github.littlesurvival.rest.home.spacecp.favorite.*
import io.github.littlesurvival.rest.home.spacecp.friend.AddFriendRequest
import io.github.littlesurvival.rest.home.spacecp.pm.*
import io.github.littlesurvival.rest.misc.tag.TagQuery
import io.github.littlesurvival.rest.search.forum.SearchRequest
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.*

/** Golden bodies originate from the plugin's saved local HTTP response corpus (1a77b9f). */
class RestApiContractTest {
    @Test
    fun nativeReadRoutesDecodeTheirSavedResponseContracts(): Unit = runBlocking {
        data class Case(val fixture: String, val script: String, val selectors: Map<String, String>, val call: suspend (Fixture) -> YamiboResult<*>)
        val cases = listOf(
            Case("forum-index", "forum", mapOf("mod" to "index")) { it.forum.index.get() },
            Case("forum-display", "forum", mapOf("mod" to "forumdisplay", "fid" to "1")) { it.forum.forumdisplay.get(ForumDisplayQuery(ForumId(1))) },
            Case("viewthread", "forum", mapOf("mod" to "viewthread", "tid" to "2", "authorid" to "5", "viewpid" to "3", "ordertype" to "1")) {
                it.forum.viewthread.get(ViewThreadQuery(ThreadId(2), authorId = UserId(5), postId = PostId(3), reverse = true))
            },
            Case("viewthread", "forum", mapOf("mod" to "redirect", "goto" to "findpost", "pid" to "3", "ptid" to "2")) {
                it.forum.redirect.findpost.get(FindPostQuery(PostId(3), ThreadId(2)))
            },
            Case("profile", "home", mapOf("mod" to "space", "do" to "profile", "uid" to "5")) { it.home.space.profile.get(UserId(5)) },
            Case("space-thread", "home", mapOf("do" to "thread", "type" to "thread")) { it.home.space.thread.get() },
            Case("blog-list", "home", mapOf("do" to "blog", "view" to "me", "classid" to "0")) { it.home.space.blog.get(BlogListQuery(classId = BlogClassId(0))) },
            Case("blog-detail", "home", mapOf("do" to "blog", "id" to "4")) { it.home.space.blog.get(BlogDetailQuery(BlogId(4))) },
            Case("favorite", "home", mapOf("do" to "favorite", "type" to "thread")) { it.home.space.favorite.get(FavoriteType.Thread) },
            Case("friend", "home", mapOf("do" to "friend", "view" to "me")) { it.home.space.friend.get() },
            Case("notice", "home", mapOf("do" to "notice")) { it.home.space.notice.get() },
            Case("pm", "home", mapOf("do" to "pm", "subop" to "view", "touid" to "5")) { it.home.space.pm.get(UserId(5)) },
            Case("pm-list", "home", mapOf("do" to "pm", "page" to "1")) { it.home.space.pm.get() },
            Case("search", "search", mapOf("mod" to "forum", "searchid" to "6")) { it.search.forum.get(SearchId(6)) },
            Case("tag", "misc", mapOf("mod" to "tag", "id" to "7")) { it.misc.tag.get(TagQuery(TagId(7))) },
            Case("rate", "forum", mapOf("mod" to "misc", "action" to "rate", "tid" to "2", "pid" to "3")) { it.forum.misc.rate.get(RateQuery(ThreadId(2), PostId(3))) },
            Case("ratings", "forum", mapOf("action" to "viewratings")) { it.forum.misc.viewratings.get(RateQuery(ThreadId(2), PostId(3))) },
            Case("voters", "forum", mapOf("action" to "viewvote", "polloptionid" to "8")) { it.forum.misc.viewvote.get(ThreadId(2), PollOptionId(8)) },
            Case("friend-form", "home", mapOf("mod" to "spacecp", "ac" to "friend", "op" to "add", "uid" to "5")) { it.home.spacecp.friend.get(UserId(5)) },
        )
        for (case in cases) {
            fixture { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/bbs/source/plugin/yami_restful_api/v1/${case.script}.php", request.url.encodedPath)
                case.selectors.forEach { (key, value) -> assertEquals(value, request.url.parameters[key], "${case.fixture}: $key") }
                assertNull(request.url.parameters["mobile"])
                assertEquals("auth=synthetic", request.headers[HttpHeaders.Cookie])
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
            val result = assertIs<YamiboResult.Success<NewThreadComposeResponse>>(api.forum.post.newthread.get(ForumId(2), poll = true))
            val compose = result.value
            assertTrue(compose.modes.poll.allowed)
            assertEquals(2, compose.poll.minOptions)
            assertEquals(FormHash("compose-token"), compose.formHash)
            assertFalse(compose.attachments.uploadSupported)
            assertEquals(AttachmentId(45), compose.attachments.unused.single().aid)
            assertTrue(compose.threadTypeRequired)
            assertEquals(ForumFilterTypeId(3), compose.threadTypes.single().typeId)
        }
    }

    @Test
    fun writesEncodeNativeFormsWithoutLeakingBodyFieldsIntoQuery(): Unit = runBlocking {
        data class Case(val selectors: Map<String, String>, val form: Map<String, List<String>>, val call: suspend (Fixture) -> YamiboResult<*>)
        val message = "繁體 & + = test\n第二行"
        val hash = FormHash("synthetic-token")
        fun fields(vararg fields: Pair<String, String>) = mapOf("formhash" to listOf(hash.value)) + fields.associate { it.first to listOf(it.second) }
        val cases = listOf(
            Case(mapOf("mod" to "post", "action" to "newthread", "fid" to "1", "special" to "0"),
                fields("subject" to "測試 & 題目", "message" to "$message [attach]45[/attach]", "usesig" to "0", "typeid" to "3")) {
                it.forum.post.newthread.post(ForumId(1), NewThreadRequest(hash, "測試 & 題目", "$message [attach]45[/attach]", typeId = ForumFilterTypeId(3)))
            },
            Case(mapOf("mod" to "post", "action" to "newthread", "fid" to "1", "special" to "1"),
                fields("subject" to "文字投票", "message" to "", "usesig" to "1", "readperm" to "10", "maxchoices" to "2",
                    "expiration" to "7", "visibilitypoll" to "1", "overt" to "0", "seccodehash" to "check", "seccodeverify" to "答案")
                    + ("polloption[]" to listOf("甲+乙", "丙&丁"))) {
                it.forum.post.newthread.post(ForumId(1), NewThreadRequest(hash, "文字投票", "", readPermission = 10, useSignature = true,
                    verification = PostVerification(captcha = CaptchaAnswer("check", "答案")),
                    poll = TextPoll(listOf("甲+乙", "丙&丁"), maxChoices = 2, expirationDays = 7, resultsAfterVoting = true)))
            },
            Case(mapOf("action" to "reply", "fid" to "1", "tid" to "2", "repquote" to "3"),
                fields("message" to message, "usesig" to "1", "seccodehash" to "captcha-hash", "seccodeverify" to "answer", "secqaahash" to "question-hash", "secanswer" to "答案")) {
                it.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2), PostId(3)), ReplyRequest(hash, message, true,
                    PostVerification(CaptchaAnswer("captcha-hash", "answer"), SecurityAnswer("question-hash", "答案"))))
            },
            Case(mapOf("action" to "reply", "comment" to "yes", "pid" to "3"), fields("commentsubmit" to "yes", "message" to message)) {
                it.forum.post.reply.post(PostCommentQuery(ThreadId(2), PostId(3)), PostCommentRequest(hash, message))
            },
            Case(mapOf("action" to "rate", "pid" to "3"), fields("ratesubmit" to "true", "score1" to "2", "score2" to "-1", "reason" to message, "sendreasonpm" to "0")) {
                it.forum.misc.rate.post(RateQuery(ThreadId(2), PostId(3)), RateRequest(hash, listOf(CreditScore(CreditId(1), 2), CreditScore(CreditId(2), -1)), message))
            },
            Case(mapOf("action" to "votepoll", "fid" to "1", "tid" to "2"), fields("pollsubmit" to "true") + ("pollanswers[]" to listOf("8", "9"))) {
                it.forum.misc.votepoll.post(VotePollQuery(ForumId(1), ThreadId(2)), VotePollRequest(hash, listOf(PollOptionId(8), PollOptionId(9))))
            },
            Case(mapOf("ac" to "favorite", "type" to "thread", "id" to "2"), fields("favoritesubmit" to "true", "description" to message)) {
                it.home.spacecp.favorite.post(FavoriteTarget.Thread(ThreadId(2)), AddFavoriteRequest(hash, message))
            },
            Case(mapOf("ac" to "favorite", "op" to "delete", "favid" to "10"), fields("deletesubmit" to "true")) {
                it.home.spacecp.favorite.post(DeleteFavoriteQuery(FavoriteId(10)), DeleteFavoriteRequest(hash))
            },
            Case(mapOf("ac" to "comment", "idtype" to "blogid", "id" to "4"),
                fields("id" to "4", "idtype" to "blogid", "commentsubmit" to "true", "message" to message)) {
                it.home.spacecp.comment.post(BlogId(4), BlogCommentRequest(hash, message))
            },
            Case(mapOf("ac" to "friend", "op" to "add", "uid" to "5"), fields("addsubmit" to "true", "gid" to "0", "note" to message)) {
                it.home.spacecp.friend.post(UserId(5), AddFriendRequest(hash, message))
            },
            Case(mapOf("ac" to "pm", "op" to "send", "touid" to "5", "pmid" to "6"), fields("pmsubmit" to "true", "message" to message, "touid" to "5", "topmuid" to "5")) {
                it.home.spacecp.pm.post(SendPrivateMessageQuery(UserId(5), PrivateMessageId(6)), SendPrivateMessageRequest(hash, message))
            },
            Case(mapOf("ac" to "blog"), fields("blogsubmit" to "true", "subject" to "subject", "message" to message, "friend" to "3", "classid" to "new:類別")) {
                it.home.spacecp.blog.post(CreatePrivateBlogRequest(hash, "subject", message, BlogClassSelection.Create("類別")))
            },
            Case(mapOf("ac" to "blog", "blogid" to "4"), fields("blogsubmit" to "true", "subject" to "subject", "message" to message, "friend" to "3", "classid" to "1")) {
                it.home.spacecp.blog.post(EditBlogQuery(BlogId(4)), UpdatePrivateBlogRequest(hash, "subject", message, BlogClassSelection.Existing(BlogClassId(1))))
            },
            Case(mapOf("ac" to "blog", "op" to "delete", "blogid" to "4"), fields("deletesubmit" to "true")) {
                it.home.spacecp.blog.post(DeleteBlogQuery(BlogId(4)), DeleteBlogRequest(hash))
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
                assertEquals(case.form, parseQueryString(body.bytes().decodeToString()).entries().associate { it.key to it.value })
                respond(mutationSuccess, headers = jsonHeaders)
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
        }.use { assertIs<YamiboResult.Success<*>>(it.search.forum.post(SearchRequest(hash, message, ForumId(1)))) }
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
        for (body in listOf("<html>private-token</html>", """{"success":true,"api_version":"2.0","data":{}}""", """{"success":true,"api_version":"1.0","data":null}""", """{"success":true,"api_version":"1.0","data":{"viewer":"private-token"}}""")) {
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
            assertIs<YamiboResult.WafChallenge>(it.forum.post.reply.post(ReplyQuery(ForumId(1), ThreadId(2)), ReplyRequest(FormHash("test"), "message")))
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
                CreatePrivateBlogRequest(FormHash("test"), "subject", "message", BlogClassSelection.Existing(BlogClassId(0))),
            ))
            assertNull(result.value.identifiers.blogid)
        }
    }

    @Test
    fun composeKeepsExplicitHashQuoteAndBothVerificationRequirements(): Unit = runBlocking {
        val body = """{"success":true,"api_version":"1.0","data":{
            "viewer":{"uid":5,"username":"test","groupid":10,"is_logged_in":true},
            "thread":{"fid":1,"tid":2,"subject":"test","url":"forum.php?mod=viewthread&tid=2"},
            "limits":{"min_post":1,"max_post":1000},
            "editor":{"allowbbcode":true,"allowsmilies":true,"allowimgcode":true,"allowhtml":false},
            "attachments":{"allowed":true,"files_allowed":true,"images_allowed":true,"extensions":["png"],"max_size":1024,"max_count":2,"upload_supported":false,"unused":[{"aid":4294967295,"filename":"test.png","ext":"png","filesize":100,"is_image":true}]},
            "captcha":{"seccode":true,"secqaa":true,"seccodehash":"code","secqaahash":"question","seccode_url":"misc.php?mod=seccode","secqaa_question":"1+1?"},
            "quote":{"pid":3,"bbcode":"[quote]test[/quote]","html":"<blockquote>test</blockquote>","author":"test"},
            "formhash":"explicit-hash"
        }}"""
        fixture { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("3", request.url.parameters["repquote"])
            respond(body, headers = jsonHeaders)
        }.use {
            val result = assertIs<YamiboResult.Success<ReplyComposeResponse>>(it.forum.post.reply.get(ReplyQuery(ForumId(1), ThreadId(2), PostId(3))))
            assertEquals(FormHash("explicit-hash"), result.value.formHash)
            assertEquals(PostId(3), result.value.quote?.pid)
            assertTrue(result.value.captcha.seccode && result.value.captcha.secqaa)
            assertEquals(AttachmentId(4294967295L), result.value.attachments.unused.single().aid)
        }
    }

    private fun saved(name: String) = checkNotNull(javaClass.getResourceAsStream("/v1test/$name.json")).bufferedReader().use { it.readText() }

    private fun fixture(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): Fixture {
        val client = HttpClient(MockEngine(handler)) { install(HttpTimeout); followRedirects = false }
        val fetcher = FetchFactory(2_000L,
            ClientCookieStore().also { it.setAuthenticationCookies("auth=synthetic") },
            null, WafRecoveryConfig(enabled = false), Url("https://forum.example/"), client, client)
        return Fixture(fetcher, RestTransport(fetcher, "https://forum.example/bbs/source/plugin/yami_restful_api/v1"))
    }

    private class Fixture(private val fetcher: FetchFactory, transport: RestTransport) : AutoCloseable {
        val forum = ForumApi(transport)
        val home = HomeApi(transport)
        val search = SearchApi(transport)
        val misc = MiscApi(transport)
        override fun close() = fetcher.close()
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val mutationSuccess = """{"success":true,"api_version":"1.0","data":{"operation":"test","message_code":"succeed","message":"ok","moderated":false,"fid":1,"tid":2,"pid":3,"url":"forum.php?mod=viewthread&tid=2","identifiers":{"fid":1,"tid":2,"pid":3,"uid":5,"id":4,"idtype":"blogid","blogid":4,"touid":5,"pmid":6,"favid":10}}}"""
}
