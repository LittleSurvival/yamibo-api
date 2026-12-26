package io.github.littlesurvival.rest.home.space.thread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.UserSpaceThreadPage
import io.github.littlesurvival.dto.query.SpaceThreadQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=thread endpoint. */
class SpaceThreadApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "thread")

    suspend fun get(query: SpaceThreadQuery = SpaceThreadQuery()): YamiboResult<UserSpaceThreadPage> =
        transport.get(endpoint, UserSpaceThreadPage.serializer(), Parameters.build {
            id("uid", query.userId?.value)
            append("type", query.type.value)
            page(query.page)
        })
}
