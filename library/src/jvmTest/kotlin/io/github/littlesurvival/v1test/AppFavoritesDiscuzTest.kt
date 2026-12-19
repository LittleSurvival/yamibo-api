package io.github.littlesurvival.v1test

import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.favorites.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assume.assumeTrue
import java.util.UUID
import kotlin.test.*

/**
 * Opt in with a fresh, disposable local Discuz member. The test consumes its daily reset.
 * Supply YAMIBO_SHELF_TEST_UID, YAMIBO_SHELF_TEST_COOKIE and a readable YAMIBO_SHELF_TEST_TID.
 */
class AppFavoritesDiscuzTest {
    @Test
    fun memberRoundTrip(): Unit = runBlocking {
        val uid = System.getenv("YAMIBO_SHELF_TEST_UID")?.toLongOrNull()
        val cookie = System.getenv("YAMIBO_SHELF_TEST_COOKIE")
        val tid = System.getenv("YAMIBO_SHELF_TEST_TID")?.toLongOrNull()
        val port = System.getenv("YAMIBO_SHELF_TEST_PORT")?.toIntOrNull() ?: 8188
        assumeTrue("Requires a disposable Discuz fixture", uid != null && tid != null && !cookie.isNullOrBlank())
        requireNotNull(uid)
        requireNotNull(tid)
        val client = YamiboClient(
            apiBaseUrl = "http://127.0.0.1:$port/source/plugin/yami_restful_api/v1/",
            timeoutMillis = 5000,
        )
        try {
            val api = client.appFavorites
            assertEquals("http://127.0.0.1:$port", api.site)
            assertEquals(401, assertIs<YamiboResult.ApiFailure>(api.session()).statusCode)
            client.setCookie(requireNotNull(cookie))
            val session = api.session().ok()
            assertEquals(uid, session.uid)
            val initial = api.snapshot().ok()
            assertEquals(uid, initial.uid)
            assertEquals("0", initial.head_rev, "Only run against a fresh fixture")
            val location = initial.categories.single().id
            val device = UUID.randomUUID().toString().replace("-", "")
            val term = "  AbC\t 少女　"
            val rss = FavoriteIds.rss(term, 49)
            val cover = "https://img.example/test.jpg"
            fun create(id: String, type: String, fields: JsonObjectBuilder.() -> Unit) = buildJsonObject {
                put("op", "item.create")
                put("id", id)
                put("type", type)
                put("created_at_ms", 1796000000000)
                put("favorite_at_ms", 1796000000001)
                putJsonArray("container_ids") { add(location) }
                fields()
            }
            val batch = FavoriteBatch(uid, initial.epoch, device, "1", "0", listOf(
                create("novel/$tid/27", "ThreadNovel") {
                    put("tid", tid)
                    put("author_id", 27)
                    put("fid", 49)
                    put("name", "春日 & + =")
                    put("cover", cover)
                },
                create(rss, "RssSearch") {
                    put("query", term)
                    put("title", "搜尋")
                    put("scope_fid", 49)
                },
            ))
            val raw = batch.encode()
            val receipt = api.mutate(session.formhash, raw).ok()
            assertEquals("1", receipt.committed_rev)
            assertEquals(receipt, api.mutate(session.formhash, raw).ok())
            assertEquals("seq_reused", assertIs<YamiboResult.ApiFailure>(api.mutate(session.formhash, "$raw ")).code)

            val first = api.snapshot(limit = 1).ok()
            val second = api.snapshot(pageToken = assertNotNull(first.next_page_token)).ok()
            val last = api.snapshot(pageToken = assertNotNull(second.next_page_token)).ok()
            assertNull(last.next_page_token)
            val items = second.items + last.items
            assertEquals(items, api.changes(initial.epoch, "0").ok().items)
            val card = items.single { it.id == "novel/$tid/27" }
            assertEquals(tid, card.tid)
            assertTrue(card.native_linked)
            assertEquals(27L, card.author_id)
            assertEquals(49L, card.fid)
            assertEquals("春日 & + =", card.name)
            assertEquals(cover, card.cover)
            assertEquals(term, items.single { it.id == rss }.query)
            val edit = batch.copy(seq = "2", base_rev = receipt.committed_rev, ops = listOf(buildJsonObject {
                put("op", "item.edit")
                put("id", card.id)
                put("cover", JsonNull)
            }))
            val updated = api.mutate(session.formhash, edit.encode()).ok()
            val delta = api.changes(initial.epoch, receipt.committed_rev).ok()
            assertEquals(updated.committed_rev, delta.head_rev)
            assertEquals(card.copy(cover = null), delta.items.single())

            val refresh = api.refresh(session.formhash, uid, initial.epoch, delta.head_rev).ok()
            assertEquals(1, refresh.checked)
            assertEquals(1, refresh.updated)
            assertEquals(0, refresh.skipped)
            assertNull(refresh.next_tid)
            val refreshed = api.changes(initial.epoch, delta.head_rev).ok().items.single()
            assertNotEquals(card.name, refreshed.name)
            assertEquals(card.container_ids, refreshed.container_ids)
            val reset = api.reset(session.formhash, uid, initial.epoch, refresh.committed_rev).ok()
            assertEquals(1L, reset.imported_count)
            val restored = api.snapshot().ok()
            assertEquals(setOf("thread/$tid", rss), restored.items.map { it.id }.toSet())
            assertEquals(reset.committed_rev, restored.reset_rev)
            assertEquals(reset.next_reset_at_ms, restored.next_reset_at_ms)
            val expired = api.changes(initial.epoch, delta.head_rev)
            assertEquals("snapshot_required", assertIs<YamiboResult.ApiFailure>(expired).code)
            val limited = api.reset(session.formhash, uid, initial.epoch, reset.committed_rev)
            assertEquals(429, assertIs<YamiboResult.ApiFailure>(limited).statusCode)
        } finally {
            client.close()
        }
    }

    private fun <T> YamiboResult<T>.ok(): T {
        if (this is YamiboResult.Success) return value
        fail(message())
    }
}
