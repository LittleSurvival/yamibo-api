package io.github.littlesurvival.rest.forum.misc.rate

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.misc.*
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class RateApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "misc", "action" to "rate")
    suspend fun get(query: RateQuery): YamiboResult<RateForm> =
        transport.get(endpoint, RateForm.serializer(), query.parameters())

    suspend fun post(query: RateQuery, request: RateRequest): YamiboResult<MutationResponse<PostIdentifiers>> =
        transport.post(endpoint, MutationResponse.serializer(PostIdentifiers.serializer()), query.parameters(), Parameters.build {
            append("formhash", request.formHash.value)
            append("ratesubmit", "true")
            request.scores.forEach { append("score${it.creditId.value}", it.score.toString()) }
            append("reason", request.reason)
            append("sendreasonpm", if (request.notifyAuthor) "1" else "0")
        })
}

internal fun RateQuery.parameters() = Parameters.build { id("tid", threadId.value); id("pid", postId.value) }
