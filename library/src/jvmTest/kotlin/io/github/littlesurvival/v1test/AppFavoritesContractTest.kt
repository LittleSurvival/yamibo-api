package io.github.littlesurvival.v1test

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.ShelfItem
import io.github.littlesurvival.dto.model.ShelfPlacement
import io.github.littlesurvival.dto.page.ShelfPage
import io.github.littlesurvival.dto.payload.ShelfBatch
import io.github.littlesurvival.dto.payload.ShelfCardPayload
import io.github.littlesurvival.dto.payload.ShelfContainerKind
import io.github.littlesurvival.dto.payload.ShelfMutationPayload
import io.github.littlesurvival.dto.payload.ShelfOperation
import io.github.littlesurvival.dto.payload.ShelfRefreshPayload
import io.github.littlesurvival.dto.payload.ShelfResetPayload
import io.github.littlesurvival.dto.payload.ShelfTarget
import io.github.littlesurvival.dto.payload.ShelfUpdate
import io.github.littlesurvival.dto.query.ShelfChangesQuery
import io.github.littlesurvival.dto.response.ShelfReceipt
import io.github.littlesurvival.dto.response.ShelfRefreshResponse
import io.github.littlesurvival.dto.value.FavoriteIds
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.fetch.FetchFactory
import io.github.littlesurvival.rest.codec.encodeBatch
import io.github.littlesurvival.rest.favorites.AppFavoritesApi
import io.github.littlesurvival.waf.ClientCookieStore
import io.github.littlesurvival.waf.WafRecoveryConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlin.test.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*

class AppFavoritesContractTest {
    @Test
    fun batchPreservesLargeIdsAndSeparatesItemPlacementFromEditableCardData() {
        val tid = ThreadId(4294967295L)
        val novel = ShelfTarget.Novel(tid, null, ShelfCardPayload("長篇", ForumId(49), null))
        val manga = ShelfTarget.Manga(TagId(8), "漫畫")
        val location = ShelfPlacement(1796000000000L, 1796000000010L, listOf(default))
        val batch = ShelfBatch(UserId(5), "ep", "a".repeat(32), "1", "0", listOf(
            ShelfOperation.CreateItem(novel, location),
            ShelfOperation.EditCard(novel.id, fid = ShelfUpdate(null)),
            ShelfOperation.CreateItem(manga, location),
            ShelfOperation.PlaceItem(manga.id, listOf(default), location.favoriteAtMs),
            ShelfOperation.MoveContainer("b".repeat(32), ShelfContainerKind.Collection, null),
        ))
        val ops = Json.parseToJsonElement(encodeBatch(batch)).jsonObject.getValue("ops").jsonArray
        val created = ops[0].jsonObject
        assertEquals(JsonPrimitive("novel/4294967295/0"), created["id"])
        assertEquals(JsonPrimitive(tid.value), created["tid"])
        assertEquals(JsonNull, created["author_id"])
        assertEquals(JsonPrimitive(location.createdAtMs), created["created_at_ms"])
        val edited = ops[1].jsonObject
        assertEquals(setOf("op", "id", "fid"), edited.keys)
        assertEquals(JsonNull, edited["fid"])
        assertEquals(JsonPrimitive("tag/8"), ops[2].jsonObject["id"])
        assertEquals(setOf("op", "id", "container_ids", "favorite_at_ms"), ops[3].jsonObject.keys)
        assertEquals(JsonNull, ops[4].jsonObject["before_id"])
    }

    @Test
    fun rssIdentityUsesNormalizedUtf8AndForumScope() {
        assertEquals("rss/23d3af82fb8e9b925b4346352580725ceacac6796913977486d0db9867152783",
            FavoriteIds.rss(" 少女  漫畫 ", ForumId(49)))
        val query = "\u3000AbC\t\n\u0085少女\u00a0"
        assertEquals("rss/08cdd9669e8a08a615590acb4f5985d84345da9a8d7fee08039a477a7ce00f8e",
            FavoriteIds.rss(query, null))
        assertEquals("rss/218f55430554c13d21236b8c3d5086c0e1bb1901dfd9be991350f1e861e048dd",
            FavoriteIds.rss(query, ForumId(49)))
    }

    @Test
    fun pagedChangesOnlySendTokenOnContinuationAndPreserveCardsAndTombstones() = exercise({ request ->
        val q = request.url.parameters
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("changes", q["op"])
        if (q["page_token"] == null) {
            assertEquals("ep", q["epoch"])
            assertEquals("0", q["since"])
            assertEquals("1", q["limit"])
            success(page("""{"id":"thread/812","type":"ThreadNormal","tid":812,"fid":49,"name":"春日","cover":"https://img.example/a.jpg","container_ids":["$default"],"created_at_ms":1730000000000,"favorite_at_ms":1730000000001}""", "\"a+b/=\""))
        } else {
            assertEquals(setOf("op", "page_token"), q.names())
            assertEquals("a+b/=", q["page_token"])
            success(page("""{"id":"tag/1","deleted":true}""", "null"))
        }
    }) {
        val first = assertIs<YamiboResult.Success<ShelfPage>>(changes(ShelfChangesQuery.Since("ep", "0", 1))).value
        val card = assertIs<ShelfItem.Thread>(first.items.single())
        assertEquals(ThreadId(812), card.tid)
        assertEquals(ForumId(49), card.card.fid)
        assertEquals("春日", card.card.name)
        assertEquals("https://img.example/a.jpg", card.card.cover)
        assertEquals(listOf(default), card.placement.containerIds)
        val last = assertIs<YamiboResult.Success<ShelfPage>>(changes(ShelfChangesQuery.Next(assertNotNull(first.nextPageToken)))).value
        assertEquals(ShelfItem.Deleted("tag/1"), last.items.single())
        assertNull(last.nextPageToken)
    }

    @Test
    fun retryPreservesUtf8BatchIncludingWhitespaceAndExplicitCoverRemoval() {
        val op = buildJsonObject {
            put("op", "item.edit")
            put("id", "thread/812")
            put("name", "百合 + & = 😀")
            put("cover", JsonNull)
        }
        val batch = encodeBatch(ShelfBatch(UserId(5), "ep", "a".repeat(32), "1", "0", listOf(
            ShelfOperation.EditCard("thread/812", name = "百合 + & = 😀", cover = ShelfUpdate(null)),
        ))) + "  \n"
        val document = Json.parseToJsonElement(batch).jsonObject
        assertEquals(JsonPrimitive(5), document["expected_uid"])
        assertEquals(JsonPrimitive("1"), document["seq"])
        assertEquals(JsonPrimitive("0"), document["base_rev"])
        assertEquals(op, document.getValue("ops").jsonArray.single())
        val hashes = mutableListOf<String>()
        exercise({ request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(setOf("op"), request.url.parameters.names())
            assertEquals("mutate", request.url.parameters["op"])
            val body = assertIs<OutgoingContent.ByteArrayContent>(request.body)
            assertEquals(ContentType.Application.FormUrlEncoded, body.contentType?.withoutParameters())
            val fields = parseQueryString(body.bytes().decodeToString())
            hashes.add(fields["formhash"]!!)
            assertContentEquals(batch.encodeToByteArray(), fields["batch"]!!.encodeToByteArray())
            success("""{"uid":5,"epoch":"ep","device_id":"${"a".repeat(32)}","seq":"1","committed_rev":"1"}""")
        }) {
            val first = assertIs<YamiboResult.Success<ShelfReceipt>>(mutate(ShelfMutationPayload(FormHash("old"), batch)))
            assertEquals(first, mutate(ShelfMutationPayload(FormHash("new"), batch)))
        }
        assertEquals(listOf("old", "new"), hashes)
    }

    @Test
    fun resetCooldownPreservesRetryAfterAndIsNotReplayed() {
        var attempts = 0
        exercise({ request ->
            attempts++
            assertEquals("reset", request.url.parameters["op"])
            val form = parseQueryString((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
            assertEquals("5", form["expected_uid"])
            assertEquals("ep", form["epoch"])
            assertEquals("7", form["base_rev"])
            assertEquals("hash", form["formhash"])
            HttpStatusCode.TooManyRequests to """{"success":false,"api_version":"1.0","error":{"code":"reset_rate_limited","message":"稍後重試","details":{"retry_after":17}}}"""
        }) {
            val error = assertIs<YamiboResult.ApiFailure>(reset(ShelfResetPayload(FormHash("hash"), UserId(5), "ep", "7")))
            assertEquals(429, error.statusCode)
            assertEquals("reset_rate_limited", error.code)
            assertEquals(JsonPrimitive(17), error.details?.jsonObject?.get("retry_after"))
        }
        assertEquals(1, attempts)
    }

    @Test
    fun refreshContinuesWithTheCommittedRevisionAndLastThread() = exercise({ request ->
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("refresh", request.url.parameters["op"])
        val body = assertIs<OutgoingContent.ByteArrayContent>(request.body)
        val form = parseQueryString(body.bytes().decodeToString())
        assertEquals("5", form["expected_uid"])
        assertEquals("ep", form["epoch"])
        assertEquals("hash", form["formhash"])
        if ("after_tid" !in form.names()) {
            assertEquals("7", form["base_rev"])
            success("""{"uid":5,"epoch":"ep","committed_rev":"8","checked":100,"updated":2,"skipped":1,"next_tid":812}""")
        } else {
            assertEquals("8", form["base_rev"])
            assertEquals("812", form["after_tid"])
            success("""{"uid":5,"epoch":"ep","committed_rev":"8","checked":1,"updated":0,"skipped":0,"next_tid":null}""")
        }
    }) {
        val first = assertIs<YamiboResult.Success<ShelfRefreshResponse>>(refresh(ShelfRefreshPayload(FormHash("hash"), UserId(5), "ep", "7"))).value
        assertEquals(1, first.skipped)
        val last = assertIs<YamiboResult.Success<ShelfRefreshResponse>>(
            refresh(ShelfRefreshPayload(FormHash("hash"), UserId(5), "ep", first.committedRev, first.nextTid))
        ).value
        assertNull(last.nextTid)
        assertEquals(first.committedRev, last.committedRev)
    }

    private val default = "0".repeat(32)
    private fun page(item: String, token: String) =
        """{"uid":5,"epoch":"ep","head_rev":"2","limits":{"max_categories":20,"max_category_name_length":25},"categories":[],"collections":[],"items":[$item],"next_page_token":$token}"""

    private fun success(data: String) = HttpStatusCode.OK to """{"success":true,"api_version":"1.0","data":$data}"""

    private fun exercise(handler: (HttpRequestData) -> Pair<HttpStatusCode, String>, run: suspend AppFavoritesApi.() -> Unit) = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/bbs/source/plugin/yami_app_favorites/api.php", request.url.encodedPath)
            assertEquals("auth=test", request.headers[HttpHeaders.Cookie])
            val (status, body) = handler(request)
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(HttpTimeout) }
        val fetcher = FetchFactory(2000,
            ClientCookieStore().apply { setAuthenticationCookies("auth=test") }, null, WafRecoveryConfig(enabled = false), Url("https://forum.example/"), client, client)
        try {
            val api = AppFavoritesApi(fetcher, "https://forum.example/bbs/source/plugin/yami_restful_api/v1/")
            assertEquals("https://forum.example/bbs", api.site)
            api.run()
        } finally {
            fetcher.close()
        }
    }
}
