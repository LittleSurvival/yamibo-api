package io.github.littlesurvival.rest.home.spacecp.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.Serializable

class SendPrivateMessageApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: SendPrivateMessageQuery, request: SendPrivateMessageRequest): YamiboResult<MutationResponse<PrivateMessageIdentifiers>> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "pm", "op" to "send"),
            MutationResponse.serializer(PrivateMessageIdentifiers.serializer()), Parameters.build {
                id("touid", query.userId.value)
                id("pmid", query.replyTo?.value)
            }, Parameters.build {
                append("formhash", request.formHash.value)
                append("pmsubmit", "true")
                append("message", request.message)
                append("touid", query.userId.value.toString())
                append("topmuid", query.userId.value.toString())
            })
}

data class SendPrivateMessageQuery(val userId: UserId, val replyTo: PrivateMessageId? = null)
data class SendPrivateMessageRequest(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
@Serializable
data class PrivateMessageIdentifiers(val pmid: PrivateMessageId? = null, val touid: UserId? = null, val topmuid: UserId? = null)
