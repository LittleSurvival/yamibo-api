package io.github.littlesurvival.rest.forum.viewthread.comicpages

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.viewthread.ComicPagination
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadQuery
import io.github.littlesurvival.rest.route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GET forum.php?mod=viewthread&action=comicpages. */
class ComicPagesApi internal constructor(private val transport: RestTransport) {
    suspend fun get(
        threadId: ThreadId,
        page: Int = 1,
        reverse: Boolean = false,
    ): YamiboResult<ComicPagesResponse> = transport.get(
        route("forum", "mod" to "viewthread", "action" to "comicpages"),
        ComicPagesResponse.serializer(),
        ViewThreadQuery(threadId, page, reverse = reverse).parameters(),
    )
}

@Serializable
data class ComicPagesResponse(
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
