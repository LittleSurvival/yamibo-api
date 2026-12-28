package io.github.littlesurvival.rest.forum.image

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.ForumImageQuery
import io.github.littlesurvival.dto.query.ForumImageType
import io.github.littlesurvival.dto.response.ForumFileResponse
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ImageApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "image")

    suspend fun get(query: ForumImageQuery): YamiboResult<ForumFileResponse> =
        transport.file(endpoint, parameters(query.attachmentId, query.width, query.height, query.type, query.noCache),
            query.maxBytes, query.postId)

    /** For the app's authenticated image loader. Unused images require the uploader's session. */
    fun url(attachmentId: AttachmentId, width: Int = 300, height: Int = 300): String =
        url(attachmentId, width, height, type = null, noCache = null)

    /** Use 0x0 for the original. Omit [type] and [noCache] to use the server's thumbnail defaults. */
    fun url(
        attachmentId: AttachmentId,
        width: Int = 300,
        height: Int = 300,
        type: ForumImageType? = null,
        noCache: Boolean? = null,
    ): String = transport.url(endpoint, parameters(attachmentId, width, height, type, noCache))

    private fun parameters(
        attachmentId: AttachmentId, width: Int, height: Int, type: ForumImageType?, noCache: Boolean?,
    ): Parameters {
        require((width == 0 && height == 0) || (width in 1..4096 && height in 0..4096))
        return Parameters.build {
            id("aid", attachmentId.value)
            append("size", "${width}x$height")
            type?.let { append("type", it.value) }
            noCache?.let { append("nocache", if (it) "1" else "0") }
        }
    }
}
