package io.github.littlesurvival.rest.home.spacecp.blog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer

/** Native blog writes are POST, including op=delete. */
class BlogMutationApi internal constructor(private val transport: RestTransport) {
    suspend fun post(request: CreatePrivateBlogRequest): YamiboResult<BlogWriteResponse> =
        submit(null, request.formHash, request.subject, request.message, request.classSelection)

    suspend fun post(query: EditBlogQuery, request: UpdatePrivateBlogRequest): YamiboResult<BlogWriteResponse> =
        submit(query.blogId, request.formHash, request.subject, request.message, request.classSelection)

    suspend fun post(query: DeleteBlogQuery, request: DeleteBlogRequest): YamiboResult<BlogWriteResponse> =
        transport.post(
            route("home", "mod" to "spacecp", "ac" to "blog", "op" to "delete"),
            BlogWriteResponse.serializer(),
            Parameters.build { append("blogid", query.blogId.value.toString()) },
            Parameters.build {
                append("formhash", request.formHash.value)
                append("deletesubmit", "true")
            },
        )

    private suspend fun submit(
        blogId: BlogId?, formHash: FormHash, subject: String, message: String, selection: BlogClassSelection,
    ): YamiboResult<BlogWriteResponse> = transport.post(
        route("home", "mod" to "spacecp", "ac" to "blog"),
        BlogWriteResponse.serializer(),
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

data class EditBlogQuery(val blogId: BlogId) { init { require(blogId.value > 0) } }
data class DeleteBlogQuery(val blogId: BlogId) { init { require(blogId.value > 0) } }

data class CreatePrivateBlogRequest(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
}

data class UpdatePrivateBlogRequest(
    val formHash: FormHash,
    val subject: String,
    val message: String,
    val classSelection: BlogClassSelection,
) {
    init { validateBlog(formHash, subject, message, classSelection) }
}

data class DeleteBlogRequest(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }

private fun validateBlog(formHash: FormHash, subject: String, message: String, selection: BlogClassSelection) {
    require(formHash.value.isNotBlank() && subject.isNotBlank() && message.isNotBlank())
    when (selection) {
        is BlogClassSelection.Existing -> require(selection.classId.value >= 0)
        is BlogClassSelection.Create -> require(selection.className.isNotBlank())
    }
}

@Serializable
data class BlogWriteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @Serializable(with = BlogIdentifiersSerializer::class) val identifiers: BlogWriteIdentifiers,
)

/** The native create response does not guarantee a newly-created blog ID. */
@Serializable
data class BlogWriteIdentifiers(val blogid: BlogId? = null, val op: String? = null)

/** PHP encodes the empty identifier array of a create response as [], not {}. */
internal object BlogIdentifiersSerializer : JsonTransformingSerializer<BlogWriteIdentifiers>(BlogWriteIdentifiers.serializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        if (element is JsonArray && element.isEmpty()) JsonObject(emptyMap()) else element
}
