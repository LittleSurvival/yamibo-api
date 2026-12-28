package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.BlogSummary
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.ThreadSummary
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.TagId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Up to the first 100 open tags. The server supplies no total or further pages. */
@Serializable
data class TagIndexPage(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val view: String,
    @SerialName("available_types") val availableTypes: TagTypes,
    val pagination: TagIndexPagination,
    val tags: List<TagInfo>,
) {
    init { require(view == "index") }
}

@Serializable
data class TagIndexPagination(
    val page: Int,
    @SerialName("per_page") val pageSize: Int,
    val returned: Int,
)

@Serializable
data class TagPage(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val view: String,
    val tag: TagInfo,
    @SerialName("available_types") val availableTypes: TagTypes,
    val pagination: ListPagination?,
    val content: TagContent,
)

@Serializable
data class TagInfo(
    @SerialName("tagid") val id: TagId,
    @SerialName("tagname") val name: String,
    val status: Int,
    val url: String,
)

@Serializable
data class TagTypes(val thread: Boolean, val blog: Boolean, val article: Boolean, val doing: Boolean)

@Serializable
data class TagContent(val threads: List<ThreadSummary>, val blogs: List<BlogSummary>)
