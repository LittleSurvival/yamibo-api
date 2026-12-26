package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Deleted records contain only the identifier and a deletion flag. */
@Serializable
data class ShelfCategory(
    val id: String,
    val deleted: Boolean = false,
    val name: String? = null,
    @SerialName("sort_order") val sortOrder: Int? = null,
)

@Serializable
data class ShelfCollection(
    val id: String,
    val deleted: Boolean = false,
    @SerialName("parent_id") val parentId: String? = null,
    val name: String? = null,
    @SerialName("color_key") val colorKey: String? = null,
    @SerialName("sort_order") val sortOrder: Int? = null,
)

@Serializable
sealed interface ShelfItem {
    val id: String

    @Serializable
    @SerialName("deleted")
    data class Deleted(override val id: String) : ShelfItem

    @Serializable
    @SerialName("ThreadNormal")
    data class Thread(
        override val id: String,
        val tid: ThreadId,
        val card: ShelfCard,
        val placement: ShelfPlacement,
    ) : ShelfItem

    @Serializable
    @SerialName("ThreadNovel")
    data class Novel(
        override val id: String,
        val tid: ThreadId,
        @SerialName("author_id") val authorId: UserId?,
        val card: ShelfCard,
        val placement: ShelfPlacement,
    ) : ShelfItem

    @Serializable
    @SerialName("TagManga")
    data class Manga(
        override val id: String,
        @SerialName("tag_id") val tagId: TagId,
        val title: String,
        val placement: ShelfPlacement,
    ) : ShelfItem

    @Serializable
    @SerialName("RssSearch")
    data class Search(
        override val id: String,
        val query: String,
        @SerialName("scope_fid") val scopeFid: ForumId?,
        val title: String,
        val placement: ShelfPlacement,
    ) : ShelfItem
}

@Serializable
data class ShelfCard(
    val fid: ForumId?,
    val name: String,
    val cover: String?,
    @SerialName("serial_status") val serialStatus: String? = null,
    @SerialName("cover_manual") val coverManual: Boolean? = null,
    @SerialName("native_linked") val nativeLinked: Boolean? = null,
)

@Serializable
data class ShelfPlacement(
    @SerialName("created_at_ms") val createdAtMs: Long,
    @SerialName("favorite_at_ms") val favoriteAtMs: Long,
    @SerialName("container_ids") val containerIds: List<String>,
)
