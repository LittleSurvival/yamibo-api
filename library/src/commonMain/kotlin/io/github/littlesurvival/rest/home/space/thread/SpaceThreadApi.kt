package io.github.littlesurvival.rest.home.space.thread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=thread endpoint. */
class SpaceThreadApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "thread")

    suspend fun get(userId: UserId? = null, type: SpaceThreadType = SpaceThreadType.Thread, page: Int = 1): YamiboResult<SpaceThreadResponse> =
        transport.get(endpoint, SpaceThreadResponse.serializer(), Parameters.build {
            id("uid", userId?.value)
            append("type", type.value)
            page(page)
        })
}

enum class SpaceThreadType(internal val value: String) { Thread("thread"), Reply("reply") }
