package io.github.littlesurvival.rest.forum.viewthread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.viewthread.comiccatalog.ComicCatalogApi
import io.github.littlesurvival.rest.forum.viewthread.comicpages.ComicPagesApi
import io.github.littlesurvival.rest.model.ViewThreadResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** GET forum.php?mod=viewthread, including the server's author-only reading mode. */
class ViewThreadApi internal constructor(private val transport: RestTransport) {
    val comiccatalog = ComicCatalogApi(transport)
    val comicpages = ComicPagesApi(transport)

    suspend fun get(query: ViewThreadQuery): YamiboResult<ViewThreadResponse> =
        transport.get(route("forum", "mod" to "viewthread"), ViewThreadResponse.serializer(), query.parameters())

    /** Returns the thread author's visible posts with their ordinary HTML bodies. */
    suspend fun read(threadId: ThreadId, page: Int = 1): YamiboResult<ViewThreadResponse> {
        require(threadId.value > 0)
        require(page > 0)
        val query = Parameters.build {
            append("tid", threadId.value.toString())
            append("page", page.toString())
        }
        val endpoint = route("forum", "mod" to "viewthread", "mode" to "read")
        return transport.get(endpoint, ViewThreadResponse.serializer(), query)
    }
}

data class ViewThreadQuery(
    val threadId: ThreadId,
    val page: Int = 1,
    val authorId: UserId? = null,
    val postId: PostId? = null,
    val reverse: Boolean = false,
) {
    init {
        require(threadId.value > 0)
        require(page > 0)
        require(authorId == null || authorId.value > 0)
        require(postId == null || postId.value > 0)
    }

    internal fun parameters() = Parameters.build {
        append("tid", threadId.value.toString())
        append("page", page.toString())
        append("ordertype", if (reverse) "1" else "0")
        authorId?.let { append("authorid", it.value.toString()) }
        postId?.let { append("viewpid", it.value.toString()) }
    }
}
