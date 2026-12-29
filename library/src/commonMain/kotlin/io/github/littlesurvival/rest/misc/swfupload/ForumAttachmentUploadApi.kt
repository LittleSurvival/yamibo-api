package io.github.littlesurvival.rest.misc.swfupload

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.ForumAttachmentUploadPayload
import io.github.littlesurvival.dto.query.ForumAttachmentUploadQuery
import io.github.littlesurvival.dto.response.ForumAttachmentUploadResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.uploadMultipart

class ForumAttachmentUploadApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("misc", "mod" to "swfupload", "action" to "swfupload", "operation" to "upload")

    suspend fun post(
        query: ForumAttachmentUploadQuery,
        payload: ForumAttachmentUploadPayload,
    ): YamiboResult<ForumAttachmentUploadResponse> = transport.postMultipart(
        endpoint,
        ForumAttachmentUploadResponse.serializer(),
        uploadMultipart(payload.file, payload.formHash),
        query.parameters(),
    )
}
