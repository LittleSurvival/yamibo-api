package io.github.littlesurvival.rest.forum.viewthread

import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ComicOrder(internal val wireValue: String) {
    @SerialName("asc")
    Asc("asc"),

    @SerialName("desc")
    Desc("desc"),
}

@Serializable
data class ComicPagination(
    val page: Int,
    @SerialName("page_size") val pageSize: Int,
    @SerialName("total_items") val totalItems: Int,
    @SerialName("total_pages") val totalPages: Int,
)

internal fun comicParameters(threadId: ThreadId, page: Int, order: ComicOrder) = Parameters.build {
    id("tid", threadId.value)
    page(page)
    append("order", order.wireValue)
}
