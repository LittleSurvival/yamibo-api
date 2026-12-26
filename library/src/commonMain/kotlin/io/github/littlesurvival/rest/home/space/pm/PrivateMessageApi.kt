package io.github.littlesurvival.rest.home.space.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.PrivateMessageListPage
import io.github.littlesurvival.dto.page.PrivateMessagePage
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.dto.query.PrivateMessageQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.privateMessageListSerializer
import io.github.littlesurvival.rest.codec.privateMessageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=pm endpoint. */
class PrivateMessageApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "pm")

    suspend fun get(query: PageQuery = PageQuery()): YamiboResult<PrivateMessageListPage> =
        transport.get(endpoint, privateMessageListSerializer, Parameters.build { page(query.page) })

    suspend fun get(query: PrivateMessageQuery): YamiboResult<PrivateMessagePage> =
        transport.get(endpoint, privateMessageSerializer, Parameters.build {
            append("subop", "view")
            id("touid", query.userId.value)
            query.page?.let { page(it) }
        })
}
