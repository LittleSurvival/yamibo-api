package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ComicPagination
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ComicPagesPage(
    val tid: ThreadId,
    val fid: ForumId,
    val title: String,
    @SerialName("ordertype") val orderType: Int,
    val images: List<ComicImage>,
    val pagination: ComicPagination,
)

/**
 * [occurrence] is the zero-based occurrence of this URL within [pid].
 * [number] is the 1-based image position in ascending order.
 */
@Serializable
data class ComicImage(
    val pid: PostId,
    val url: String,
    val occurrence: Int,
    val number: Int,
)
