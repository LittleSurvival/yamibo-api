package io.github.littlesurvival.rest.home.space.notice

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=notice endpoint. */
class NoticeApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "notice")

    suspend fun get(page: Int = 1): YamiboResult<NoticeResponse> =
        transport.get(endpoint, NoticeResponse.serializer(), Parameters.build { page(page) })
}
