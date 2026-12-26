package io.github.littlesurvival.fetch

import debugLog
import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.YamiboForum
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.mapSuccess
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.payload.CreditScore
import io.github.littlesurvival.dto.payload.DeleteFavoritePayload
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.payload.RatePayload
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.payload.SendPrivateMessagePayload
import io.github.littlesurvival.dto.payload.VotePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.query.BlogDetailQuery
import io.github.littlesurvival.dto.query.BlogListQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteQuery
import io.github.littlesurvival.dto.query.FavoriteQuery
import io.github.littlesurvival.dto.query.FindPostQuery
import io.github.littlesurvival.dto.query.ForumQuery
import io.github.littlesurvival.dto.query.PrivateMessageQuery
import io.github.littlesurvival.dto.query.ProfileQuery
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.dto.query.SearchQuery
import io.github.littlesurvival.dto.query.SendPrivateMessageQuery
import io.github.littlesurvival.dto.query.SpaceThreadQuery
import io.github.littlesurvival.dto.query.TagQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.dto.query.VoteQuery
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.CreditId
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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass

/** Manual REST checks that use local account fixtures and can modify the live forum. */
class FetchTest {
    companion object {
        @BeforeClass
        @JvmStatic
        fun requireLiveAccountOptIn() {
            assumeTrue(
                "These manual requests can modify the live forum.",
                System.getenv("YAMIBO_RUN_LIVE_TESTS") == "1",
            )
        }
    }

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

    @AfterTest
    fun close() = client.close()

    @Test
    fun testProfile(): Unit = runBlocking {
        val profileResult = client.home.space.profile.get(ProfileQuery(UserId(585888)))
        debugLog("home.space.profile.get", profileResult)
    }

    @Test
    fun testForum(): Unit = runBlocking {
        val forumResult = client.forum.forumdisplay.get(ForumQuery(YamiboForum.SEA.forumId))
        debugLog("forum.forumdisplay.get", forumResult)
    }

    @Test
    fun testAddForum() : Unit = runBlocking {
        val favoriteResult = client.home.spacecp.favorite.post(AddFavoriteQuery(FavoriteTarget.Forum(ForumId(16))), FavoritePayload(formHash))
        debugLog("home.spacecp.favorite.post (forum)", favoriteResult)
    }

    @Test
    fun testFavorite(): Unit = runBlocking {
        val favoriteResult = client.home.space.favorite.get(FavoriteQuery(FavoriteType.Thread, page = 1))
        debugLog("home.space.favorite.get", favoriteResult)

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
        val addFavoriteResult = client.home.spacecp.favorite.post(AddFavoriteQuery(FavoriteTarget.Thread(ThreadId(562654))), FavoritePayload(formHash))

        debugLog("home.spacecp.favorite.post (thread)", addFavoriteResult)
    }

    @Test
    fun testRemoveFavorite(): Unit = runBlocking {
        //2549313
        val removeFavorite = client.home.spacecp.favorite.post(DeleteFavoriteQuery(FavoriteId(123456)), DeleteFavoritePayload(formHash))
        debugLog("home.spacecp.favorite.post (delete)", removeFavorite)
    }

    @Test
    fun testThread(): Unit = runBlocking {
        // 568055, 535612, 564532, 565033, 557223, 535057, 568285,
        // 567394, 568356, 568493, 566241, 551879, 568644, 568760,
        // 547803, 555740, 535802, 519989, 562708, 533586, 557845,
        // 555792, 521519, 566873, 572407, 572686, 572567
        val threadResult = client.forum.viewthread.get(ThreadQuery(ThreadId(572567), page = 1))
        if (threadResult is YamiboResult.Success) {
            println("post size : ${threadResult.value.posts.size}")
        }
        debugLog("forum.viewthread.get", threadResult)
    }

    @Test
    fun testFindPost(): Unit = runBlocking {
        val findPostResult = client.forum.redirect.findpost.get(FindPostQuery(PostId(41206202)))
        debugLog("forum.redirect.findpost.get", findPostResult)
    }

    @Test
    fun testRatePost(): Unit = runBlocking {
        val ratePostResult = client.forum.misc.rate.post(RateQuery(ThreadId(564532), PostId(41404794)), RatePayload(formHash, listOf(CreditScore(CreditId(1), 5))))
        debugLog("forum.misc.rate.post", ratePostResult)
    }

    @Test
    fun testSearch() = runBlocking {
        val query = "百合"
        val result = client.search.forum.post(SearchPayload(formHash, query))
        debugLog("search.forum.post", result)
    }

    @Test
    fun testSearchById() = runBlocking {
        val id = SearchId(44662)
        val result = client.search.forum.get(SearchQuery(id, 1))
        debugLog("search.forum.get", result)
    }

    @Test
    fun testSetHomePage() = runBlocking {
        val homePage = client.forum.index.get()
        debugLog("forum.index.get", homePage)
    }

    @Test
    fun testVotePoll() = runBlocking {
        val pollResult = client.forum.misc.votepoll.post(
            VoteQuery(YamiboForum.SEA.forumId, ThreadId(559877)),
            VotePayload(formHash, listOf(PollOptionId(32952), PollOptionId(32954))),
        )
        debugLog("forum.misc.votepoll.post", pollResult)
    }

    @Test
    fun testExtractTag() = runBlocking {
        //568644, 568611
        val tagResult = client.forum.viewthread.get(ThreadQuery(ThreadId(568611))).mapSuccess { it.thread.tags }

        debugLog("forum.viewthread.get (tags)", tagResult)
    }

    @Test
    fun testTagPage() = runBlocking {
        val result = client.misc.tag.get(TagQuery(TagId(20666)))

        debugLog("misc.tag.get", result)
    }

    @Test
    fun testRatePopoutPage() = runBlocking {
        val result = client.forum.misc.rate.get(RateQuery(ThreadId(564532), PostId(41404794)))

        debugLog("forum.misc.rate.get", result)
    }

    @Test
    fun testUserSpaceThreadPage() = runBlocking {
        val result = client.home.space.thread.get(SpaceThreadQuery(userId = UserId(612748), page = 1))

        debugLog("home.space.thread.get", result)
    }

    @Test
    fun testPrivateMessagePage() = runBlocking {
        val result = client.home.space.pm.get(PrivateMessageQuery(UserId(723881)))

        debugLog("home.space.pm.get", result)
    }

    @Test
    fun testSendPrivateMessage() = runBlocking {
        val result = client.home.spacecp.pm.post(
            SendPrivateMessageQuery(UserId(723881), PrivateMessageId(747834)),
            SendPrivateMessagePayload(formHash, "test"),
        )

        debugLog("home.spacecp.pm.post", result)
    }

    @Test
    fun testUserSpaceMyBlogPage() = runBlocking {
        val result = client.home.space.blog.get(BlogListQuery(classId = BlogClassId(4571)))

        debugLog("home.space.blog.get (list)", result)
    }

    @Test
    fun testBlogPage() = runBlocking {
        val result = client.home.space.blog.get(BlogDetailQuery(BlogId(117698)))

        debugLog("home.space.blog.get (detail)", result)
    }
}
