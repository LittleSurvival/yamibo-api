package io.github.littlesurvival.rest.home.spacecp.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.SendPrivateMessagePayload
import io.github.littlesurvival.dto.query.SendPrivateMessageQuery
import io.github.littlesurvival.dto.response.SendPrivateMessageResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.sendPrivateMessageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class SendPrivateMessageApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: SendPrivateMessageQuery, payload: SendPrivateMessagePayload): YamiboResult<SendPrivateMessageResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "pm", "op" to "send"),
            sendPrivateMessageSerializer, Parameters.build {
                id("touid", query.userId.value)
                id("pmid", query.replyTo?.value)
            }, Parameters.build {
                append("formhash", payload.formHash.value)
                append("pmsubmit", "true")
                append("message", payload.message)
                append("touid", query.userId.value.toString())
                append("topmuid", query.userId.value.toString())
            })
}
