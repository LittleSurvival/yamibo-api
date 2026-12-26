package io.github.littlesurvival.rest.forum.index

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.model.ForumIndexResponse
import io.github.littlesurvival.rest.route

class ForumIndexApi internal constructor(private val transport: RestTransport) {
    suspend fun get(): YamiboResult<ForumIndexResponse> =
        transport.get(route("forum", "mod" to "index"), ForumIndexResponse.serializer())
}
