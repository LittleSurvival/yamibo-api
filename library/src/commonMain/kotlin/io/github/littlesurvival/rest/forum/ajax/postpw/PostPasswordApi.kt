package io.github.littlesurvival.rest.forum.ajax.postpw

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.PostPasswordPayload
import io.github.littlesurvival.dto.query.PostPasswordQuery
import io.github.littlesurvival.dto.response.PostPasswordResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.waf.DiscuzGrant
import io.ktor.http.Parameters

class PostPasswordApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "ajax", "action" to "postpw")

    /** On success, re-read the thread using this client. Never resubmit a password automatically. */
    suspend fun post(query: PostPasswordQuery, payload: PostPasswordPayload): YamiboResult<PostPasswordResponse> =
        transport.post(endpoint, PostPasswordResponse.serializer(), Parameters.build {
            id("tid", query.threadId.value)
            id("pid", query.postId.value)
        }, Parameters.build {
            append("formhash", payload.formHash.value)
            append("password", payload.password)
        }) { result ->
            require(result.operation == "postpw" && result.unlocked && result.tid == query.threadId && result.pid == query.postId)
            DiscuzGrant.post(result.tid.value, result.pid.value)
        }
}
