package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.ShelfPlacement
import io.github.littlesurvival.dto.value.FavoriteIds
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId

/** Only client-editable fields belong in a shelf write. */
sealed interface ShelfOperation {
    val id: String

    data class CreateCategory(override val id: String, val name: String) : ShelfOperation
    data class EditCategory(override val id: String, val name: String) : ShelfOperation

    data class CreateCollection(
        override val id: String,
        val parentId: String,
        val name: String,
        val colorKey: String,
    ) : ShelfOperation

    data class EditCollection(override val id: String, val name: String, val colorKey: String) : ShelfOperation

    data class MoveContainer(override val id: String, val kind: ShelfContainerKind, val beforeId: String?) : ShelfOperation
    data class DeleteCategory(override val id: String, val moveToDefault: Boolean) : ShelfOperation
    data class DeleteCollection(override val id: String) : ShelfOperation

    data class CreateItem(val target: ShelfTarget, val placement: ShelfPlacement) : ShelfOperation {
        override val id: String get() = target.id
    }

    data class EditCard(
        override val id: String,
        val name: String? = null,
        val fid: ShelfUpdate<ForumId>? = null,
        val cover: ShelfUpdate<String>? = null,
        val coverManual: Boolean? = null,
    ) : ShelfOperation {
        init { require(name != null || fid != null || cover != null || coverManual != null) }
    }

    data class EditTitle(override val id: String, val title: String) : ShelfOperation
    data class PlaceItem(override val id: String, val containerIds: List<String>, val favoriteAtMs: Long) : ShelfOperation
    data class DeleteItem(override val id: String) : ShelfOperation
}

/** Omit this object to leave the field unchanged. ShelfUpdate(null) explicitly clears it. */
data class ShelfUpdate<T>(val value: T?)

enum class ShelfContainerKind(internal val value: String) { Category("category"), Collection("collection") }

sealed interface ShelfTarget {
    val id: String

    data class Thread(val tid: ThreadId, val card: ShelfCardPayload) : ShelfTarget {
        override val id get() = "thread/${tid.value}"
    }

    data class Novel(val tid: ThreadId, val authorId: UserId?, val card: ShelfCardPayload) : ShelfTarget {
        override val id get() = "novel/${tid.value}/${authorId?.value ?: 0}"
    }

    data class Manga(val tagId: TagId, val title: String) : ShelfTarget {
        override val id get() = "tag/${tagId.value}"
    }

    data class Search(val query: String, val scopeFid: ForumId?, val title: String) : ShelfTarget {
        override val id = FavoriteIds.rss(query, scopeFid)
    }
}

data class ShelfCardPayload(val name: String, val fid: ForumId?, val cover: String?, val coverManual: Boolean? = null)
