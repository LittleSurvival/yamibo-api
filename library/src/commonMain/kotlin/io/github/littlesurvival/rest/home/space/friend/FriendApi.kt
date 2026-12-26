package io.github.littlesurvival.rest.home.space.friend

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.UserSpaceFriendPage
import io.github.littlesurvival.dto.query.FriendQuery
import io.github.littlesurvival.dto.query.FriendView
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=friend endpoint. */
class FriendApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "friend")

    suspend fun get(query: FriendQuery = FriendQuery()): YamiboResult<UserSpaceFriendPage> =
        transport.get(endpoint, UserSpaceFriendPage.serializer(), Parameters.build {
            append("view", query.view.value)
            if (query.view == FriendView.Online) append("type", "member")
            page(query.page)
        })
}
