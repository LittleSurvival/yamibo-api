package io.github.littlesurvival.rest.forum.index

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.HomePage
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.homePageSerializer
import io.github.littlesurvival.rest.route

class ForumIndexApi internal constructor(private val transport: RestTransport) {
    suspend fun get(): YamiboResult<HomePage> =
        transport.get(route("forum", "mod" to "index"), homePageSerializer)
}
