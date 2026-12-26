package io.github.littlesurvival.rest.forum.misc.rate

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.RatePayload
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.dto.response.RateFormResponse
import io.github.littlesurvival.dto.response.RateResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.rateSerializer
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class RateApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "misc", "action" to "rate")
    suspend fun get(query: RateQuery): YamiboResult<RateFormResponse> =
        transport.get(endpoint, RateFormResponse.serializer(), query.parameters())

    suspend fun post(query: RateQuery, payload: RatePayload): YamiboResult<RateResponse> =
        transport.post(endpoint, rateSerializer, query.parameters(), Parameters.build {
            append("formhash", payload.formHash.value)
            append("ratesubmit", "true")
            payload.scores.forEach { append("score${it.creditId.value}", it.score.toString()) }
            append("reason", payload.reason)
            append("sendreasonpm", if (payload.notifyAuthor) "1" else "0")
        })
}
