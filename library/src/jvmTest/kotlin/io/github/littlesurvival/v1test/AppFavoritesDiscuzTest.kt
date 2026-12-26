package io.github.littlesurvival.v1test

import io.github.littlesurvival.YamiboClient
import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.ShelfItem
import io.github.littlesurvival.dto.model.ShelfPlacement
import io.github.littlesurvival.dto.payload.ShelfBatch
import io.github.littlesurvival.dto.payload.ShelfCardPayload
import io.github.littlesurvival.dto.payload.ShelfMutationPayload
import io.github.littlesurvival.dto.payload.ShelfOperation
import io.github.littlesurvival.dto.payload.ShelfRefreshPayload
import io.github.littlesurvival.dto.payload.ShelfResetPayload
import io.github.littlesurvival.dto.payload.ShelfTarget
import io.github.littlesurvival.dto.payload.ShelfUpdate
import io.github.littlesurvival.dto.query.ShelfChangesQuery
import io.github.littlesurvival.dto.query.ShelfSnapshotQuery
import io.github.littlesurvival.dto.value.FavoriteIds
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import java.util.UUID
import kotlin.test.*
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * Opt in with a fresh, disposable local Discuz member. The test consumes its daily reset.
 * Supply YAMIBO_SHELF_TEST_UID, YAMIBO_SHELF_TEST_COOKIE and a readable YAMIBO_SHELF_TEST_TID.
 */
class AppFavoritesDiscuzTest {
    @Test
    fun memberRoundTrip(): Unit = runBlocking {
        val uid = System.getenv("YAMIBO_SHELF_TEST_UID")?.toLongOrNull()?.let { UserId(it) }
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
            assertEquals("0", initial.headRev, "Only run against a fresh fixture")
            val location = initial.categories.single().id
            val device = UUID.randomUUID().toString().replace("-", "")
            val term = "  AbC\t 少女　"
            val rss = FavoriteIds.rss(term, ForumId(49))
            val cover = "https://img.example/test.jpg"
            val placement = ShelfPlacement(1796000000000L, 1796000000001L, listOf(location))
            val batch = ShelfBatch(uid, initial.epoch, device, "1", "0", listOf(
                ShelfOperation.CreateItem(
                    ShelfTarget.Novel(ThreadId(tid), UserId(27), ShelfCardPayload("春日 & + =", ForumId(49), cover)),
                    placement,
                ),
                ShelfOperation.CreateItem(ShelfTarget.Search(term, ForumId(49), "搜尋"), placement),
            ))
            val raw = api.encode(batch)
            val receipt = api.mutate(ShelfMutationPayload(session.formHash, raw)).ok()
            assertEquals("1", receipt.committedRev)
            assertEquals(receipt, api.mutate(ShelfMutationPayload(session.formHash, raw)).ok())
            assertEquals("seq_reused", assertIs<YamiboResult.ApiFailure>(api.mutate(ShelfMutationPayload(session.formHash, "$raw "))).code)

            val first = api.snapshot(ShelfSnapshotQuery(limit = 1)).ok()
            val second = api.snapshot(ShelfSnapshotQuery(pageToken = assertNotNull(first.nextPageToken))).ok()
            val last = api.snapshot(ShelfSnapshotQuery(pageToken = assertNotNull(second.nextPageToken))).ok()
            assertNull(last.nextPageToken)
            val items = second.items + last.items
            assertEquals(items, api.changes(ShelfChangesQuery.Since(initial.epoch, "0")).ok().items)
            val card = assertIs<ShelfItem.Novel>(items.single { it.id == "novel/$tid/27" })
            assertEquals(ThreadId(tid), card.tid)
            assertEquals(true, card.card.nativeLinked)
            assertEquals(UserId(27), card.authorId)
            assertEquals(ForumId(49), card.card.fid)
            assertEquals("春日 & + =", card.card.name)
            assertEquals(cover, card.card.cover)
            assertEquals(term, assertIs<ShelfItem.Search>(items.single { it.id == rss }).query)
            val edit = batch.copy(seq = "2", baseRev = receipt.committedRev, ops = listOf(
                ShelfOperation.EditCard(card.id, cover = ShelfUpdate(null)),
            ))
            val updated = api.mutate(ShelfMutationPayload(session.formHash, api.encode(edit))).ok()
            val delta = api.changes(ShelfChangesQuery.Since(initial.epoch, receipt.committedRev)).ok()
            assertEquals(updated.committedRev, delta.headRev)
            assertEquals(card.copy(card = card.card.copy(cover = null)), delta.items.single())

            val refresh = api.refresh(ShelfRefreshPayload(session.formHash, uid, initial.epoch, delta.headRev)).ok()
            assertEquals(1, refresh.checked)
            assertEquals(1, refresh.updated)
            assertEquals(0, refresh.skipped)
            assertNull(refresh.nextTid)
            val refreshed = assertIs<ShelfItem.Novel>(api.changes(ShelfChangesQuery.Since(initial.epoch, delta.headRev)).ok().items.single())
            assertNotEquals(card.card.name, refreshed.card.name)
            assertEquals(card.placement.containerIds, refreshed.placement.containerIds)
            val reset = api.reset(ShelfResetPayload(session.formHash, uid, initial.epoch, refresh.committedRev)).ok()
            assertEquals(1L, reset.importedCount)
            val restored = api.snapshot().ok()
            assertEquals(setOf("thread/$tid", rss), restored.items.map { it.id }.toSet())
            assertEquals(reset.committedRev, restored.resetRev)
            assertEquals(reset.nextResetAtMs, restored.nextResetAtMs)
            val expired = api.changes(ShelfChangesQuery.Since(initial.epoch, delta.headRev))
            assertEquals("snapshot_required", assertIs<YamiboResult.ApiFailure>(expired).code)
            val limited = api.reset(ShelfResetPayload(session.formHash, uid, initial.epoch, reset.committedRev))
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
