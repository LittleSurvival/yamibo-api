package io.github.littlesurvival.rest.home.spacecp.comment

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.BlogCommentPayload
import io.github.littlesurvival.dto.query.BlogCommentQuery
import io.github.littlesurvival.dto.response.BlogCommentResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.blogCommentSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class BlogCommentApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: BlogCommentQuery, payload: BlogCommentPayload): YamiboResult<BlogCommentResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "comment", "idtype" to "blogid"),
            blogCommentSerializer,
            Parameters.build { id("id", query.blogId.value) }, Parameters.build {
                append("formhash", payload.formHash.value)
                // Installed Discuz versions read the target from the submitted form.
                id("id", query.blogId.value)
                append("idtype", "blogid")
                append("commentsubmit", "true")
                append("message", payload.message)
            })
}
