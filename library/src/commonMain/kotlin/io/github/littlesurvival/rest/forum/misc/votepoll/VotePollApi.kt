package io.github.littlesurvival.rest.forum.misc.votepoll

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.VotePayload
import io.github.littlesurvival.dto.query.VoteQuery
import io.github.littlesurvival.dto.response.VoteResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.voteSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.ktor.http.Parameters

class VotePollApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: VoteQuery, payload: VotePayload): YamiboResult<VoteResponse> =
        transport.post(route("forum", "mod" to "misc", "action" to "votepoll"), voteSerializer,
            Parameters.build {
                id("fid", query.forumId.value)
                id("tid", query.threadId.value)
            }, signedForm(payload.formHash) {
                append("pollsubmit", "true")
                payload.options.forEach { append("pollanswers[]", it.value.toString()) }
            })
}
