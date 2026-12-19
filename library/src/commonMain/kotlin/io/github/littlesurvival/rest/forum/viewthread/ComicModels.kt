package io.github.littlesurvival.rest.forum.viewthread

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ComicPagination(
    val page: Int,
    @SerialName("page_size") val pageSize: Int,
    @SerialName("total_items") val totalItems: Int,
    @SerialName("total_pages") val totalPages: Int,
)
