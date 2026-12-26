package io.github.littlesurvival.rest.misc.tag

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.TagPage
import io.github.littlesurvival.dto.query.TagQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.tagPageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class TagApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: TagQuery): YamiboResult<TagPage> =
        transport.get(route("misc", "mod" to "tag"), tagPageSerializer, Parameters.build {
            id("id", query.tagId.value)
            query.type?.let { append("type", it.value) }
            page(query.page)
        })
}
