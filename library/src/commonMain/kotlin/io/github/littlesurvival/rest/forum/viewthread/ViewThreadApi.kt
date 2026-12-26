package io.github.littlesurvival.rest.forum.viewthread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.dto.query.ThreadQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.threadPageSerializer
import io.github.littlesurvival.rest.forum.viewthread.comiccatalog.ComicCatalogApi
import io.github.littlesurvival.rest.forum.viewthread.comicpages.ComicPagesApi
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

/** GET forum.php?mod=viewthread, including the server's author-only reading mode. */
class ViewThreadApi internal constructor(private val transport: RestTransport) {
    val comiccatalog = ComicCatalogApi(transport)
    val comicpages = ComicPagesApi(transport)

    suspend fun get(query: ThreadQuery): YamiboResult<ThreadPage> =
        transport.get(route("forum", "mod" to "viewthread"), threadPageSerializer, query.parameters())

    /** Returns the thread author's visible posts with their ordinary HTML bodies. */
    suspend fun read(query: ReaderQuery): YamiboResult<ThreadPage> = transport.get(
        route("forum", "mod" to "viewthread", "mode" to "read"),
        threadPageSerializer,
        query.parameters(),
    )
}
