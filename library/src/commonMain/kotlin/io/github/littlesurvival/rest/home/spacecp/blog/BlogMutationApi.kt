package io.github.littlesurvival.rest.home.spacecp.blog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.model.BlogClassSelection
import io.github.littlesurvival.dto.model.BlogPrivacy
import io.github.littlesurvival.dto.payload.BlogPayload
import io.github.littlesurvival.dto.payload.CreateBlogPayload
import io.github.littlesurvival.dto.payload.CreatePrivateBlogPayload
import io.github.littlesurvival.dto.payload.DeleteBlogPayload
import io.github.littlesurvival.dto.payload.SetBlogPinPayload
import io.github.littlesurvival.dto.payload.UpdateBlogPayload
import io.github.littlesurvival.dto.payload.UpdatePrivateBlogPayload
import io.github.littlesurvival.dto.query.DeleteBlogQuery
import io.github.littlesurvival.dto.query.EditBlogQuery
import io.github.littlesurvival.dto.query.SetBlogPinQuery
import io.github.littlesurvival.dto.response.BlogFormResponse
import io.github.littlesurvival.dto.response.BlogWriteResponse
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.blogPinSerializer
import io.github.littlesurvival.rest.codec.blogWriteSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.github.littlesurvival.rest.verification
import io.ktor.http.Parameters

/** Native blog writes use POST, including deletion and pin changes. */
class BlogMutationApi internal constructor(private val transport: RestTransport) {
    private val editor = route("home", "mod" to "spacecp", "ac" to "blog")

    suspend fun get(): YamiboResult<BlogFormResponse> = form(null)

    suspend fun get(query: EditBlogQuery): YamiboResult<BlogFormResponse> = form(query.blogId)

    private suspend fun form(blogId: BlogId?): YamiboResult<BlogFormResponse> =
        transport.get(editor, BlogFormResponse.serializer(), target(blogId)).flatMapSuccess { form ->
            when {
                !form.viewer.isMember -> YamiboResult.Failure("Unexpected guest blog form")
                form.blog.blogId.value != (blogId?.value ?: 0) -> YamiboResult.Failure("Unexpected blog form target")
                form.canChangePrivacy != true && !form.blog.targetNames.isNullOrEmpty() ->
                    YamiboResult.Failure("Unexpected blog audience")
                else -> YamiboResult.Success(form)
            }
        }

    suspend fun post(payload: CreateBlogPayload): YamiboResult<BlogWriteResponse> =
        submit(null, payload)

    suspend fun post(query: EditBlogQuery, payload: UpdateBlogPayload): YamiboResult<BlogWriteResponse> =
        submit(query.blogId, payload)

    /** Private synchronization always submits friend=3, even for edits. */
    suspend fun post(payload: CreatePrivateBlogPayload): YamiboResult<BlogWriteResponse> =
        post(CreateBlogPayload(payload.formHash, payload.message, BlogPrivacy.Private, payload.subject, payload.classSelection))

    suspend fun post(query: EditBlogQuery, payload: UpdatePrivateBlogPayload): YamiboResult<BlogWriteResponse> =
        post(query, UpdateBlogPayload(payload.formHash, payload.subject, payload.message, BlogPrivacy.Private, payload.classSelection))

    suspend fun post(query: DeleteBlogQuery, payload: DeleteBlogPayload): YamiboResult<BlogWriteResponse> =
        transport.post(
            route("home", "mod" to "spacecp", "ac" to "blog", "op" to "delete"),
            blogWriteSerializer,
            target(query.blogId),
            Parameters.build {
                append("formhash", payload.formHash.value)
                append("deletesubmit", "true")
            },
        ).checked(query.blogId, action = "delete")

    suspend fun post(query: SetBlogPinQuery, payload: SetBlogPinPayload): YamiboResult<BlogWriteResponse> =
        transport.post(
            route("home", "mod" to "spacecp", "ac" to "blog", "op" to "stick"),
            blogPinSerializer,
            target(query.blogId),
            signedForm(payload.formHash) {
                append("sticksubmit", "true")
                append("stickflag", if (payload.pinned) "1" else "0")
            },
        ).checked(query.blogId, action = "stick", pinned = payload.pinned)

    private fun target(blogId: BlogId?) = Parameters.build { id("blogid", blogId?.value) }

    private suspend fun submit(blogId: BlogId?, payload: BlogPayload): YamiboResult<BlogWriteResponse> =
        transport.post(editor, blogWriteSerializer, target(blogId), signedForm(payload.formHash) {
            append("blogsubmit", "true")
            payload.subject?.let { append("subject", it) }
            payload.message?.let { append("message", it) }
            payload.privacy?.let { privacy ->
                append("friend", privacy.value.toString())
                when (privacy) {
                    is BlogPrivacy.Readers -> append("target_names", privacy.targetNames)
                    is BlogPrivacy.Password -> append("password", privacy.password)
                    else -> Unit
                }
            }
            payload.classSelection?.let { selection ->
                append("classid", when (selection) {
                    is BlogClassSelection.Existing -> selection.classId.value.toString()
                    is BlogClassSelection.Create -> "new:${selection.className}"
                })
            }
            payload.categoryId?.let { append("catid", it.value.toString()) }
            payload.noReply?.let { append("noreply", if (it) "1" else "0") }
            payload.tagField?.let { append("tag", it) }
            payload.plainText?.let { append("plaintext", if (it) "1" else "0") }
            payload.makeFeed?.let { append("makefeed", if (it) "1" else "0") }
            payload.hot?.let { append("hot", it.toString()) }
            verification(payload.verification)
        }).checked(blogId)

    // Only a create can succeed without an ID. An update must never confirm a deletion.
    private fun YamiboResult<BlogWriteResponse>.checked(expected: BlogId?, action: String? = null, pinned: Boolean? = null) =
        flatMapSuccess { result ->
            if (result.operation == "blog" && result.messageCode == "do_success" && result.action == action &&
                result.isPinned == pinned && (expected == null || result.blogId == expected)) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Unexpected blog write result. Refresh the blog list.")
            }
        }
}
