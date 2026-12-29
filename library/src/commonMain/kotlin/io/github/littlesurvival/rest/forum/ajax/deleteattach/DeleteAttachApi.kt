package io.github.littlesurvival.rest.forum.ajax.deleteattach

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.ForumAttachmentDeletePayload
import io.github.littlesurvival.dto.query.ForumAttachmentDeleteQuery
import io.github.littlesurvival.dto.response.ForumAttachmentDeleteResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.ktor.http.Parameters

class DeleteAttachApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "ajax", "action" to "deleteattach")

    suspend fun post(
        query: ForumAttachmentDeleteQuery,
        payload: ForumAttachmentDeletePayload,
    ): YamiboResult<ForumAttachmentDeleteResponse> = transport.post(
        endpoint,
        ForumAttachmentDeleteResponse.serializer(),
        Parameters.build {
            id("fid", query.forumId?.value)
            id("pid", query.postId?.value)
        },
        signedForm(payload.formHash) {
            payload.confirmedAids.forEach { id("aids[]", it.value) }
        },
    ).flatMapSuccess { result ->
        // The plugin reports the actual number removed, including partial completion.
        if (result.operation == "deleteattach" && result.deleted in 0..payload.confirmedAids.distinct().size) {
            YamiboResult.Success(result)
        } else {
            YamiboResult.Failure("Unexpected attachment deletion result. Refresh the attachments.")
        }
    }
}
