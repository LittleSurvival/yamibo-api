package io.github.littlesurvival.rest.forum.post.edit

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.EditPostPayload
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.response.EditPostResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.editPostSerializer
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class EditPostApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "post", "action" to "edit")

    suspend fun post(query: EditPostQuery, payload: EditPostPayload): YamiboResult<EditPostResponse> =
        transport.post(endpoint, editPostSerializer, query.parameters(), Parameters.build {
            append("formhash", payload.formHash.value)
            append("editsubmit", "true")
            append("message", payload.message)
            payload.subject?.let { append("subject", it) }
        })
}
