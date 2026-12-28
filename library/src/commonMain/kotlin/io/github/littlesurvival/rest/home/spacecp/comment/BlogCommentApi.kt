package io.github.littlesurvival.rest.home.spacecp.comment

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.model.SpaceCommentTarget
import io.github.littlesurvival.dto.payload.BlogCommentPayload
import io.github.littlesurvival.dto.payload.DeleteBlogCommentPayload
import io.github.littlesurvival.dto.payload.EditBlogCommentPayload
import io.github.littlesurvival.dto.payload.validateBlogCommentSize
import io.github.littlesurvival.dto.query.BlogCommentQuery
import io.github.littlesurvival.dto.query.EditBlogCommentQuery
import io.github.littlesurvival.dto.query.SpaceCommentQuery
import io.github.littlesurvival.dto.response.BlogCommentFormResponse
import io.github.littlesurvival.dto.response.BlogCommentResponse
import io.github.littlesurvival.dto.response.SpaceCommentResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.blogCommentSerializer
import io.github.littlesurvival.rest.codec.spaceCommentSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.verification
import io.ktor.http.Parameters
import kotlinx.serialization.KSerializer

class BlogCommentApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "comment")

    suspend fun post(query: BlogCommentQuery, payload: BlogCommentPayload): YamiboResult<BlogCommentResponse> =
        create(SpaceCommentQuery(SpaceCommentTarget.Blog(query.blogId), query.replyTo), payload, blogCommentSerializer)
            .flatMapSuccess { result ->
                if (result.operation == "blog_comment" && result.action == null && result.targetType == "blogid" &&
                    result.blogId == query.blogId && result.replyTo == query.replyTo) {
                    YamiboResult.Success(result)
                } else {
                    YamiboResult.Failure("Unexpected blog comment target")
                }
            }

    suspend fun post(query: SpaceCommentQuery, payload: BlogCommentPayload): YamiboResult<SpaceCommentResponse> =
        create(query, payload, spaceCommentSerializer).flatMapSuccess { result ->
            if (result.operation == "blog_comment" && result.target == query.target && result.replyTo == query.replyTo) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Unexpected space comment target")
            }
        }

    private suspend fun <T : Any> create(
        query: SpaceCommentQuery,
        payload: BlogCommentPayload,
        serializer: KSerializer<T>,
    ): YamiboResult<T> {
        if (query.target is SpaceCommentTarget.Blog) validateBlogCommentSize(payload.message)
        val (type, value) = when (val target = query.target) {
            is SpaceCommentTarget.Blog -> "blogid" to target.id.value
            is SpaceCommentTarget.Photo -> "picid" to target.id.value
            is SpaceCommentTarget.Share -> "sid" to target.id.value
            is SpaceCommentTarget.Wall -> "uid" to target.id.value
        }
        val destination = Parameters.build {
            append("idtype", type)
            id("id", value)
            id("cid", query.replyTo?.value)
        }
        return transport.post(endpoint, serializer, destination, Parameters.build {
            append("formhash", payload.formHash.value)
            // Older plugins require the same target in the form as in the URL.
            appendAll(destination)
            append("commentsubmit", "true")
            append("message", payload.message)
            verification(payload.verification)
        })
    }

    suspend fun get(query: EditBlogCommentQuery): YamiboResult<BlogCommentFormResponse> =
        transport.get(endpoint, BlogCommentFormResponse.serializer(), query.parameters("edit")).flatMapSuccess { form ->
            if (form.comment.blogId == query.blogId && form.comment.commentId == query.commentId) {
                YamiboResult.Success(form)
            } else {
                YamiboResult.Failure("Unexpected blog comment form target")
            }
        }

    suspend fun post(query: EditBlogCommentQuery, payload: EditBlogCommentPayload): YamiboResult<BlogCommentResponse> =
        transport.post(endpoint, blogCommentSerializer, query.parameters("edit"), Parameters.build {
            append("formhash", payload.formHash.value)
            append("editsubmit", "true")
            append("message", payload.message)
        }).checkAction(query, "edit")

    /** A blog owner can be allowed to delete a comment without permission to read its edit form. */
    suspend fun delete(query: EditBlogCommentQuery, payload: DeleteBlogCommentPayload): YamiboResult<BlogCommentResponse> =
        transport.post(endpoint, blogCommentSerializer, query.parameters("delete"), Parameters.build {
            append("formhash", payload.formHash.value)
            append("deletesubmit", "true")
        }).checkAction(query, "delete")

    private fun EditBlogCommentQuery.parameters(action: String) = Parameters.build {
        append("op", action)
        append("idtype", "blogid")
        id("id", blogId.value)
        id("cid", commentId.value)
    }

    private fun YamiboResult<BlogCommentResponse>.checkAction(query: EditBlogCommentQuery, action: String) =
        flatMapSuccess { result ->
            if (result.operation == "blog_comment" && result.action == action && result.targetType == "blogid" &&
                result.blogId == query.blogId && result.commentId == query.commentId) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Unexpected blog comment result")
            }
        }
}
