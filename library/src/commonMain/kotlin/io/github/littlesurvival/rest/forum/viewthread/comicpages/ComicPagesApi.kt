package io.github.littlesurvival.rest.forum.viewthread.comicpages

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.viewthread.ComicOrder
import io.github.littlesurvival.rest.forum.viewthread.ComicPagination
import io.github.littlesurvival.rest.forum.viewthread.comicParameters
import io.github.littlesurvival.rest.route
import kotlinx.serialization.Serializable

/** GET forum.php?mod=viewthread&action=comicpages. */
class ComicPagesApi internal constructor(private val transport: RestTransport) {
    suspend fun get(
        threadId: ThreadId,
        page: Int = 1,
        order: ComicOrder = ComicOrder.Asc,
    ): YamiboResult<ComicPagesResponse> = transport.get(
        route("forum", "mod" to "viewthread", "action" to "comicpages"),
        ComicPagesResponse.serializer(),
        comicParameters(threadId, page, order),
    )
}

@Serializable
data class ComicPagesResponse(
    val tid: ThreadId,
    val fid: ForumId,
    val title: String,
    val order: ComicOrder,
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
