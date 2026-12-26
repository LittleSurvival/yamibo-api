package io.github.littlesurvival.rest.home.space.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=pm endpoint. */
class PrivateMessageApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "pm")

    suspend fun get(page: Int = 1): YamiboResult<PrivateMessageResponse> =
        transport.get(endpoint, PrivateMessageResponse.serializer(), Parameters.build { page(page) })

    suspend fun get(userId: UserId, page: Int? = null): YamiboResult<PrivateMessageResponse> =
        transport.get(endpoint, PrivateMessageResponse.serializer(), Parameters.build {
            append("subop", "view")
            id("touid", userId.value)
            page?.let { page(it) }
        })
}
