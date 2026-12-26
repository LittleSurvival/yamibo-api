package io.github.littlesurvival.fetch

import debugLog
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.YamiboForum
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.home.space.favorite.FavoriteType
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.SearchId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.core.mapSuccess
import io.github.littlesurvival.dto.value.CreditId
import io.github.littlesurvival.rest.forum.forumdisplay.ForumDisplayQuery
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadQuery
import io.github.littlesurvival.rest.forum.redirect.findpost.FindPostQuery
import io.github.littlesurvival.rest.forum.misc.*
import io.github.littlesurvival.rest.home.space.blog.*
import io.github.littlesurvival.rest.home.spacecp.favorite.*
import io.github.littlesurvival.rest.home.spacecp.pm.*
import io.github.littlesurvival.rest.search.forum.SearchRequest
import io.github.littlesurvival.rest.misc.tag.TagQuery
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

class FetchTest {

    private fun loadAsset(name: String): String =
        this::class.java.classLoader!!.getResourceAsStream("assets/$name")!!
            .bufferedReader()
            .readText()
            .replace("\n", "")
            .trim()
    private val client = YamiboClient(timeoutMillis = 60_000L, appPlatform = YamiboClient.AppPlatform.ANDROID).also {
        it.setCookie(loadAsset("secret/cookie"))
    }
    private val formHash = FormHash(loadAsset("secret/formhash"))

    @Test
    fun testProfile(): Unit = runBlocking {
        val profileResult = client.home.space.profile.get(userId = UserId(585888))
        debugLog("fetchProfileInfo", profileResult)
    }

    @Test
    fun testForum(): Unit = runBlocking {
        val forumResult = client.forum.forumdisplay.get(ForumDisplayQuery(YamiboForum.SEA.forumId))
        debugLog("fetchForumById", forumResult)
    }

    @Test
    fun testAddForum() : Unit = runBlocking {
        val favoriteResult = client.home.spacecp.favorite.post(FavoriteTarget.Forum(ForumId(16)), AddFavoriteRequest(formHash))
        debugLog("fetchAddFavorite", favoriteResult)
    }

    @Test
    fun testFavorite(): Unit = runBlocking {
        val favoriteResult = client.home.space.favorite.get(type = FavoriteType.Thread, page = 1)
        debugLog("fetchFavorite", favoriteResult)

        if (favoriteResult is YamiboResult.Success) {
            val ids = favoriteResult.value.items.map { it.favoriteId.also { id -> println(id) } }
            var isSort = true
            for (i in ids.indices) {
                if (i == ids.size - 1) break
                if (ids[i].value < ids[i + 1].value) isSort = false
            }
            println("isSort : $isSort")
        }
    }

    @Test
    fun testAddFavorite(): Unit = runBlocking {
        val addFavoriteResult = client.home.spacecp.favorite.post(FavoriteTarget.Thread(ThreadId(562654)), AddFavoriteRequest(formHash))

        debugLog("fetchAddFavorite", addFavoriteResult)
    }

    @Test
    fun testRemoveFavorite(): Unit = runBlocking {
        //2549313
        val removeFavorite = client.home.spacecp.favorite.post(DeleteFavoriteQuery(FavoriteId(123456)), DeleteFavoriteRequest(formHash))
        debugLog("fetchRemoveFavorite", removeFavorite)
    }

    @Test
    fun testThread(): Unit = runBlocking {
        // 568055, 535612, 564532, 565033, 557223, 535057, 568285,
        // 567394, 568356, 568493, 566241, 551879, 568644, 568760,
        // 547803, 555740, 535802, 519989, 562708, 533586, 557845,
        // 555792, 521519, 566873, 572407, 572686, 572567
        val threadResult = client.forum.viewthread.get(ViewThreadQuery(ThreadId(572567), page = 1))
        if (threadResult is YamiboResult.Success) {
            println("post size : ${threadResult.value.posts.size}")
        }
        debugLog("fetchThreadById", threadResult)
    }

    @Test
    fun testFindPost(): Unit = runBlocking {
        val findPostResult = client.forum.redirect.findpost.get(FindPostQuery(PostId(41206202)))
        debugLog("fetchFindPost", findPostResult)
    }

    @Test
    fun testRatePost(): Unit = runBlocking {
        val ratePostResult = client.forum.misc.rate.post(RateQuery(ThreadId(564532), PostId(41404794)), RateRequest(formHash, listOf(CreditScore(CreditId(1), 5))))
        debugLog("fetchRatePost", ratePostResult)
    }

    @Test
    fun testSearch() = runBlocking {
        val query = "百合"
        val result = client.search.forum.post(SearchRequest(formHash, query))
        debugLog("fetchSearch(\"$query\")", result)
    }

    @Test
    fun testSearchById() = runBlocking {
        val id = SearchId(44662)
        val result = client.search.forum.get(id, 1)
        debugLog("fetchSearchById(\"\", $id, 1)", result)
    }

    @Test
    fun testSetHomePage() = runBlocking {
        val homePage = client.forum.index.get()
        debugLog("fetchHomePage", homePage)
    }

    @Test
    fun testVotePoll() = runBlocking {
        val pollResult = client.forum.misc.votepoll.post(
            VotePollQuery(YamiboForum.SEA.forumId, ThreadId(559877)),
            VotePollRequest(formHash, listOf(PollOptionId(32952), PollOptionId(32954))),
        )
        debugLog("votePoll", pollResult)
    }

    @Test
    fun testExtractTag() = runBlocking {
        //568644, 568611
        val tagResult = client.forum.viewthread.get(ViewThreadQuery(ThreadId(568611))).mapSuccess { it.thread.tags }

        debugLog("Tags", tagResult)
    }

    @Test
    fun testTagPage() = runBlocking {
        val result = client.misc.tag.get(TagQuery(TagId(20666)))

        debugLog("TagPage", result)
    }

    @Test
    fun testRatePopoutPage() = runBlocking {
        val result = client.forum.misc.rate.get(RateQuery(ThreadId(564532), PostId(41404794)))

        debugLog("RatePopoutPage", result)
    }

    @Test
    fun testUserSpaceThreadPage() = runBlocking {
        val result = client.home.space.thread.get(userId = UserId(612748), page = 1)

        debugLog("UserSpaceThreadPage", result)
    }

    @Test
    fun testPrivateMessagePage() = runBlocking {
        val result = client.home.space.pm.get(UserId(723881))

        debugLog("PrivateMessagePage", result)
    }

    @Test
    fun testSendPrivateMessage() = runBlocking {
        val result = client.home.spacecp.pm.post(
            SendPrivateMessageQuery(UserId(723881), PrivateMessageId(747834)),
            SendPrivateMessageRequest(formHash, "test"),
        )

        debugLog("SendPrivateMessage", result)
    }

    @Test
    fun testUserSpaceMyBlogPage() = runBlocking {
        val result = client.home.space.blog.get(BlogListQuery(classId = BlogClassId(4571)))

        debugLog("fetchUserSpaceMyBlogs", result)
    }

    @Test
    fun testBlogPage() = runBlocking {
        val result = client.home.space.blog.get(BlogDetailQuery(BlogId(117698)))

        debugLog("fetchBlogPage", result)
    }
}
