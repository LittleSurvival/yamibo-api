package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Use the server's page counts. A page can contain extra pinned posts or have an unknown total. */
sealed interface Pagination {
    val page: Int
    val pageSize: Int
    val totalPages: Int?
    val hasMore: Boolean?
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ListPagination(
    override val page: Int,
    @SerialName("page_size") @JsonNames("per_page") override val pageSize: Int,
    @SerialName("total_pages") override val totalPages: Int?,
    val total: Int? = null,
    val returned: Int? = null,
    @SerialName("has_more") override val hasMore: Boolean? = null,
) : Pagination

@Serializable
data class ForumPagination(
    override val page: Int,
    @SerialName("requested_page") val requestedPage: Int,
    @SerialName("page_size") override val pageSize: Int,
    val total: Int,
    @SerialName("total_pages") override val totalPages: Int,
    @SerialName("accessible_pages") val accessiblePages: Int,
    @SerialName("page_cap") val pageCap: Int,
    @SerialName("is_page_capped") val isPageCapped: Boolean,
    val returned: Int,
    @SerialName("returned_sticky") val returnedSticky: Int,
    @SerialName("returned_normal") val returnedNormal: Int,
    @SerialName("has_more") override val hasMore: Boolean,
    @SerialName("page_was_reset") val pageWasReset: Boolean,
    @SerialName("cross_forum_sticky_may_be_extra") val crossForumStickyMayBeExtra: Boolean,
) : Pagination

@Serializable
data class ThreadPagination(
    override val page: Int,
    @SerialName("page_size") override val pageSize: Int,
    @SerialName("total_posts") val totalPosts: Int,
    @SerialName("total_pages") override val totalPages: Int,
    @SerialName("order_type") val orderType: Int,
    @SerialName("authorid") val authorId: UserId?,
    @SerialName("viewpid") val postId: PostId?,
    @SerialName("is_single_post") val isSinglePost: Boolean,
) : Pagination {
    override val hasMore: Boolean get() = page < totalPages
}

@Serializable
data class ComicPagination(
    override val page: Int,
    @SerialName("page_size") override val pageSize: Int,
    @SerialName("total_items") val totalItems: Int,
    @SerialName("total_pages") override val totalPages: Int,
) : Pagination {
    override val hasMore: Boolean get() = page < totalPages
}
