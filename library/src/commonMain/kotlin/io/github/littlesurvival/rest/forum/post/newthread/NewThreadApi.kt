package io.github.littlesurvival.rest.forum.post.newthread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.NewThreadPayload
import io.github.littlesurvival.dto.query.NewThreadQuery
import io.github.littlesurvival.dto.response.NewThreadComposeResponse
import io.github.littlesurvival.dto.response.NewThreadResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.newThreadSerializer
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.postFormatting
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.verification
import io.ktor.http.Parameters

class NewThreadApi internal constructor(private val transport: RestTransport) {
    private val route = route("forum", "mod" to "post", "action" to "newthread")

    suspend fun get(query: NewThreadQuery): YamiboResult<NewThreadComposeResponse> =
        transport.get(route, NewThreadComposeResponse.serializer(), query.parameters())

    suspend fun post(query: NewThreadQuery, payload: NewThreadPayload): YamiboResult<NewThreadResponse> {
        require(query.poll == (payload.poll != null)) { "The compose mode and poll payload must match" }
        return transport.post(route, newThreadSerializer, query.parameters(), Parameters.build {
            append("formhash", payload.formHash.value)
            append("subject", payload.subject)
            append("message", payload.message)
            append("usesig", if (payload.useSignature) "1" else "0")
            payload.typeId?.let { append("typeid", it.value.toString()) }
            payload.readPermission?.let { append("readperm", it.toString()) }
            payload.tags?.let { append("tags", it) }
            payload.allowNoticeAuthor?.let { append("allownoticeauthor", if (it) "1" else "0") }
            postFormatting(payload.bbCodeOff, payload.smileyOff, payload.parseUrlOff)
            verification(payload.verification)
            payload.poll?.let { poll ->
                poll.options.forEach { append("polloption[]", it) }
                append("maxchoices", poll.maxChoices.toString())
                append("expiration", poll.expirationDays.toString())
                append("visibilitypoll", if (poll.resultsAfterVoting) "1" else "0")
                append("overt", if (poll.publicVoters) "1" else "0")
            }
        })
    }

    private fun NewThreadQuery.parameters() = Parameters.build {
        append("fid", forumId.value.toString())
        append("special", if (poll) "1" else "0")
    }
}
