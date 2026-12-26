package io.github.littlesurvival.rest.forum.viewthread.comicpages

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ComicPagesPage
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

/** GET forum.php?mod=viewthread&action=comicpages. */
class ComicPagesApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: ReaderQuery): YamiboResult<ComicPagesPage> = transport.get(
        route("forum", "mod" to "viewthread", "action" to "comicpages"),
        ComicPagesPage.serializer(),
        query.parameters(),
    )
}
