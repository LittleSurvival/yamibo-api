package io.github.littlesurvival.rest.forum.misc.votepoll

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.misc.*
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class VotePollApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: VotePollQuery, request: VotePollRequest): YamiboResult<MutationResponse<PostIdentifiers>> =
        transport.post(route("forum", "mod" to "misc", "action" to "votepoll"), MutationResponse.serializer(PostIdentifiers.serializer()),
            Parameters.build { id("fid", query.forumId.value); id("tid", query.threadId.value) }, Parameters.build {
                append("formhash", request.formHash.value)
                append("pollsubmit", "true")
                request.options.forEach { append("pollanswers[]", it.value.toString()) }
            })
}
