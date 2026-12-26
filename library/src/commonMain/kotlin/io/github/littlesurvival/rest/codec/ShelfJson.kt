package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.page.ShelfPage
import io.github.littlesurvival.dto.payload.ShelfBatch
import io.github.littlesurvival.dto.payload.ShelfCardPayload
import io.github.littlesurvival.dto.payload.ShelfOperation
import io.github.littlesurvival.dto.payload.ShelfTarget
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

internal val shelfPageSerializer = ShelfPage.serializer().mapping {
    edit {
        rows("items") {
            if (get("deleted") == JsonPrimitive(true)) {
                edit { put("type", JsonPrimitive("deleted")) }
            } else {
                val item = this
                edit {
                    put("placement", fields("created_at_ms", "favorite_at_ms", "container_ids"))
                    if (get("type")?.jsonPrimitive?.content in listOf("ThreadNormal", "ThreadNovel")) {
                        put("card", item)
                    }
                }
            }
        }
    }
}

internal fun encodeBatch(batch: ShelfBatch): String = buildJsonObject {
    put("expected_uid", batch.expectedUid.value)
    put("epoch", batch.epoch)
    put("device_id", batch.deviceId)
    put("seq", batch.seq)
    put("base_rev", batch.baseRev)
    put("ops", JsonArray(batch.ops.map { it.encode() }))
}.toString()

private fun ShelfOperation.encode() = buildJsonObject {
    put("id", id)
    when (val change = this@encode) {
        is ShelfOperation.CreateCategory -> container("create", "category", change.name)
        is ShelfOperation.EditCategory -> container("edit", "category", change.name)
        is ShelfOperation.CreateCollection -> {
            container("create", "collection", change.name)
            put("parent_id", change.parentId)
            put("color_key", change.colorKey)
        }
        is ShelfOperation.EditCollection -> {
            container("edit", "collection", change.name)
            put("color_key", change.colorKey)
        }
        is ShelfOperation.MoveContainer -> {
            container("move", change.kind.value)
            put("before_id", change.beforeId)
        }
        is ShelfOperation.DeleteCategory -> {
            container("delete", "category")
            put("move_to_default", change.moveToDefault)
        }
        is ShelfOperation.DeleteCollection -> container("delete", "collection")
        is ShelfOperation.CreateItem -> {
            put("op", "item.create")
            put("created_at_ms", change.placement.createdAtMs)
            placement(change.placement.containerIds, change.placement.favoriteAtMs)
            when (val target = change.target) {
                is ShelfTarget.Thread -> {
                    put("type", "ThreadNormal")
                    put("tid", target.tid.value)
                    card(target.card)
                }
                is ShelfTarget.Novel -> {
                    put("type", "ThreadNovel")
                    put("tid", target.tid.value)
                    put("author_id", target.authorId?.value)
                    card(target.card)
                }
                is ShelfTarget.Manga -> {
                    put("type", "TagManga")
                    put("tag_id", target.tagId.value)
                    put("title", target.title)
                }
                is ShelfTarget.Search -> {
                    put("type", "RssSearch")
                    put("query", target.query)
                    put("scope_fid", target.scopeFid?.value)
                    put("title", target.title)
                }
            }
        }
        is ShelfOperation.EditCard -> {
            put("op", "item.edit")
            change.name?.let { put("name", it) }
            change.fid?.let { put("fid", it.value?.value) }
            change.cover?.let { put("cover", it.value) }
            change.coverManual?.let { put("cover_manual", it) }
        }
        is ShelfOperation.EditTitle -> {
            put("op", "item.edit")
            put("title", change.title)
        }
        is ShelfOperation.PlaceItem -> {
            put("op", "item.place")
            placement(change.containerIds, change.favoriteAtMs)
        }
        is ShelfOperation.DeleteItem -> put("op", "item.delete")
    }
}

private fun JsonObjectBuilder.container(action: String, kind: String, name: String? = null) {
    put("op", "container.$action")
    put("kind", kind)
    name?.let { put("name", it) }
}

private fun JsonObjectBuilder.placement(ids: List<String>, time: Long) {
    put("container_ids", JsonArray(ids.map { JsonPrimitive(it) }))
    put("favorite_at_ms", time)
}

private fun JsonObjectBuilder.card(payload: ShelfCardPayload) {
    put("fid", payload.fid?.value)
    put("name", payload.name)
    put("cover", payload.cover)
    payload.coverManual?.let { put("cover_manual", it) }
}
