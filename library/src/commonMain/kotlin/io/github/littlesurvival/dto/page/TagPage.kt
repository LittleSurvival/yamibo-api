package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.BlogSummary
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.ThreadSummary
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.TagId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
