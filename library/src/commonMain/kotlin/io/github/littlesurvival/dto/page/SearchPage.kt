package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.ThreadSummary
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.SearchId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchPage(
    val viewer: Viewer,
    @SerialName("search_id") val searchId: SearchId,
    val query: String,
    @SerialName("forum_id") val forumId: ForumId?,
    val pagination: ListPagination,
    val threads: List<ThreadSummary>,
) {
    override fun toString() = "SearchPage(searchId=$searchId, page=${pagination.page})"
}
