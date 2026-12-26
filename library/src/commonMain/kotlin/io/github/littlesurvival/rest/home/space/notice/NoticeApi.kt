package io.github.littlesurvival.rest.home.space.notice

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.UserSpaceNoticePage
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=notice endpoint. */
class NoticeApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "notice")

    suspend fun get(query: PageQuery = PageQuery()): YamiboResult<UserSpaceNoticePage> =
        transport.get(endpoint, UserSpaceNoticePage.serializer(), Parameters.build { page(query.page) })
}
