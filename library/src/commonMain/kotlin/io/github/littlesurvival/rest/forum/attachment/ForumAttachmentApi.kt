package io.github.littlesurvival.rest.forum.attachment

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.ForumAttachmentQuery
import io.github.littlesurvival.dto.response.ForumFileResponse
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ForumAttachmentApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "attachment")

    suspend fun get(query: ForumAttachmentQuery): YamiboResult<ForumFileResponse> =
        transport.file(endpoint, parameters(query.attachmentId, query.noThumb, query.noUpdate),
            query.maxBytes, query.postId, query.range)

    /**
     * Build a URL for the app's authenticated downloader. Access is checked on each request.
     * [noThumb] requests the original file. [noUpdate] skips the download counter.
     */
    fun url(attachmentId: AttachmentId, noThumb: Boolean? = null, noUpdate: Boolean? = null): String =
        transport.url(endpoint, parameters(attachmentId, noThumb, noUpdate))

    private fun parameters(attachmentId: AttachmentId, noThumb: Boolean?, noUpdate: Boolean?) =
        Parameters.build {
            id("aid", attachmentId.value)
            noThumb?.let { append("nothumb", if (it) "1" else "0") }
            noUpdate?.let { append("noupdate", if (it) "1" else "0") }
        }
}
