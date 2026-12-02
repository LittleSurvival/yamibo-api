package io.github.littlesurvival.rest.forum.viewthread.comiccatalog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.viewthread.ComicOrder
import io.github.littlesurvival.rest.forum.viewthread.ComicPagination
import io.github.littlesurvival.rest.forum.viewthread.comicParameters
import io.github.littlesurvival.rest.route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** GET forum.php?mod=viewthread&action=comiccatalog. */
class ComicCatalogApi internal constructor(private val transport: RestTransport) {
    suspend fun get(
        threadId: ThreadId,
        page: Int = 1,
        order: ComicOrder = ComicOrder.Asc,
    ): YamiboResult<ComicCatalogResponse> = transport.get(
        route("forum", "mod" to "viewthread", "action" to "comiccatalog"),
        ComicCatalogResponse.serializer(),
        comicParameters(threadId, page, order),
    )
}

/** Candidate catalog inferred from same-board titles. */
@Serializable
data class ComicCatalogResponse(
    @SerialName("seed_tid") val seedTid: ThreadId,
    val fid: ForumId,
    val title: String,
    val source: String,
    @SerialName("scan_truncated") val scanTruncated: Boolean,
    val order: ComicOrder,
    val chapters: List<ComicChapter>,
    val pagination: ComicPagination,
)

/** [number] is the 1-based position in the ascending catalog, even in a descending response. */
@Serializable
data class ComicChapter(
    val tid: ThreadId,
    val title: String,
    @SerialName("chapter_number") val chapterNumber: Int?,
    val part: Int,
    val number: Int,
)
