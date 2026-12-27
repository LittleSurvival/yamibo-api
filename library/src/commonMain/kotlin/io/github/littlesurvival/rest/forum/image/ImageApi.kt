package io.github.littlesurvival.rest.forum.image

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ImageApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "image")

    /** For the app's authenticated image loader. Unused images require the uploader's session. */
    fun url(attachmentId: AttachmentId, width: Int = 300, height: Int = 300): String {
        require((width == 0 && height == 0) || (width in 1..4096 && height in 0..4096))
        return transport.url(endpoint, Parameters.build {
            id("aid", attachmentId.value)
            append("size", "${width}x$height")
        })
    }
}
