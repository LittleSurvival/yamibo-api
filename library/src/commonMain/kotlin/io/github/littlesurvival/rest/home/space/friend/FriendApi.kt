package io.github.littlesurvival.rest.home.space.friend

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=friend endpoint. */
class FriendApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "friend")

    suspend fun get(view: FriendView = FriendView.Friends, page: Int = 1): YamiboResult<FriendResponse> =
        transport.get(endpoint, FriendResponse.serializer(), Parameters.build {
            append("view", view.value)
            if (view == FriendView.Online) append("type", "member")
            page(page)
        })
}

enum class FriendView(internal val value: String) { Friends("me"), Online("online"), Visitors("visitor"), Visited("trace") }
