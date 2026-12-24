package io.github.littlesurvival.rest.home.spacecp.comment

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.Serializable

class BlogCommentApi internal constructor(private val transport: RestTransport) {
    suspend fun post(blogId: BlogId, request: BlogCommentRequest): YamiboResult<MutationResponse<BlogCommentIdentifiers>> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "comment", "idtype" to "blogid"),
            MutationResponse.serializer(BlogCommentIdentifiers.serializer()),
            Parameters.build { id("id", blogId.value) }, Parameters.build {
                append("formhash", request.formHash.value)
                // Installed Discuz versions read the target from the submitted form.
                id("id", blogId.value)
                append("idtype", "blogid")
                append("commentsubmit", "true")
                append("message", request.message)
            })
}

data class BlogCommentRequest(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
@Serializable
data class BlogCommentIdentifiers(val id: BlogId, val idtype: String, val cid: BlogCommentId? = null)
