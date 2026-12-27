package io.github.littlesurvival.rest.home.spacecp.friend

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.payload.AddFriendPayload
import io.github.littlesurvival.dto.query.AddFriendQuery
import io.github.littlesurvival.dto.response.AddFriendResponse
import io.github.littlesurvival.dto.response.FriendResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.friendSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class AddFriendApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "friend", "op" to "add")
    suspend fun get(query: AddFriendQuery): YamiboResult<AddFriendResponse> =
        transport.get(endpoint, AddFriendResponse.serializer(), Parameters.build { id("uid", query.userId.value) })

    suspend fun post(query: AddFriendQuery, payload: AddFriendPayload): YamiboResult<FriendResponse> =
        transport.post(endpoint, friendSerializer,
            Parameters.build { id("uid", query.userId.value) }, Parameters.build {
                append("formhash", payload.formHash.value)
                append("gid", payload.groupId.toString())
                when (payload.submitField) {
                    FriendSubmitField.Request -> {
                        append("addsubmit", "true")
                        append("note", payload.note)
                    }
                    FriendSubmitField.Accept -> append("add2submit", "true")
                }
            })
}
