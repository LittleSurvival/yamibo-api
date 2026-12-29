package io.github.littlesurvival.rest.misc.tag

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.TagIndexPage
import io.github.littlesurvival.dto.page.TagPage
import io.github.littlesurvival.dto.query.TagContentType
import io.github.littlesurvival.dto.query.TagNameQuery
import io.github.littlesurvival.dto.query.TagQuery
import io.github.littlesurvival.dto.response.TagCountResponse
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.tagPageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

class TagApi internal constructor(private val transport: RestTransport) {
    private val tag = route("misc", "mod" to "tag")

    suspend fun index(): YamiboResult<TagIndexPage> =
        transport.get(tag, TagIndexPage.serializer())

    suspend fun get(query: TagQuery): YamiboResult<TagPage> =
        detail(query.type, query.page) { id("id", query.tagId.value) }

    suspend fun get(query: TagNameQuery): YamiboResult<TagPage> =
        detail(query.type, query.page) { append("name", query.name) }

    suspend fun count(tagId: TagId): YamiboResult<TagCountResponse> =
        transport.get(tag, TagCountResponse.serializer(), Parameters.build {
            id("id", tagId.value)
            append("type", "countitem")
        })

    private suspend fun detail(
        type: TagContentType?,
        number: Int,
        lookup: ParametersBuilder.() -> Unit,
    ): YamiboResult<TagPage> = transport.get(tag, tagPageSerializer, Parameters.build {
        lookup()
        type?.let { append("type", it.value) }
        page(number)
    })
}
