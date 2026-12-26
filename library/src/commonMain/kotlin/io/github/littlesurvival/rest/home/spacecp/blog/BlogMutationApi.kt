package io.github.littlesurvival.rest.home.spacecp.blog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.payload.CreatePrivateBlogPayload
import io.github.littlesurvival.dto.payload.DeleteBlogPayload
import io.github.littlesurvival.dto.payload.UpdatePrivateBlogPayload
import io.github.littlesurvival.dto.query.DeleteBlogQuery
import io.github.littlesurvival.dto.query.EditBlogQuery
import io.github.littlesurvival.dto.response.BlogWriteResponse
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.blogWriteSerializer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native blog writes are POST, including op=delete. */
class BlogMutationApi internal constructor(private val transport: RestTransport) {
    suspend fun post(payload: CreatePrivateBlogPayload): YamiboResult<BlogWriteResponse> =
        submit(null, payload.formHash, payload.subject, payload.message, payload.classSelection)

    suspend fun post(query: EditBlogQuery, payload: UpdatePrivateBlogPayload): YamiboResult<BlogWriteResponse> =
        submit(query.blogId, payload.formHash, payload.subject, payload.message, payload.classSelection)

    suspend fun post(query: DeleteBlogQuery, payload: DeleteBlogPayload): YamiboResult<BlogWriteResponse> =
        transport.post(
            route("home", "mod" to "spacecp", "ac" to "blog", "op" to "delete"),
            blogWriteSerializer,
            Parameters.build { append("blogid", query.blogId.value.toString()) },
            Parameters.build {
                append("formhash", payload.formHash.value)
                append("deletesubmit", "true")
            },
        )

    private suspend fun submit(
        blogId: BlogId?, formHash: FormHash, subject: String, message: String, selection: BlogClassSelection,
    ): YamiboResult<BlogWriteResponse> = transport.post(
        route("home", "mod" to "spacecp", "ac" to "blog"),
        blogWriteSerializer,
        Parameters.build { blogId?.let { append("blogid", it.value.toString()) } },
        Parameters.build {
            append("formhash", formHash.value)
            append("blogsubmit", "true")
            append("subject", subject)
            append("message", message)
            append("friend", "3")
            append("classid", when (selection) {
                is BlogClassSelection.Existing -> selection.classId.value.toString()
                is BlogClassSelection.Create -> "new:${selection.className}"
            })
        },
    )
}
