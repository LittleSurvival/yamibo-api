package io.github.littlesurvival.rest.forum.viewthread.comiccatalog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ComicCatalogPage
import io.github.littlesurvival.dto.query.ReaderQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

/** GET forum.php?mod=viewthread&action=comiccatalog. */
class ComicCatalogApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: ReaderQuery): YamiboResult<ComicCatalogPage> = transport.get(
        route("forum", "mod" to "viewthread", "action" to "comiccatalog"),
        ComicCatalogPage.serializer(),
        query.parameters(),
    )
}
