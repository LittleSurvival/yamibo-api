package io.github.littlesurvival.rest.forum.post.edit

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.DeletePostPayload
import io.github.littlesurvival.dto.payload.EditPostPayload
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.response.EditPostComposeResponse
import io.github.littlesurvival.dto.response.EditPostResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.editPostSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.postAttachments
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm

class EditPostApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "post", "action" to "edit")

    /** Author-only. No fallback to a rendered post or the older source-only endpoint. */
    suspend fun get(query: EditPostQuery): YamiboResult<EditPostComposeResponse> =
        transport.get(endpoint, EditPostComposeResponse.serializer(), query.parameters()).flatMapSuccess { form ->
            if (form.viewer.isMember && form.thread.fid == query.forumId &&
                form.thread.tid == query.threadId && form.post.pid == query.postId) {
                YamiboResult.Success(form)
            } else {
                YamiboResult.Failure("Unexpected post edit target")
            }
        }

    suspend fun post(query: EditPostQuery, payload: EditPostPayload): YamiboResult<EditPostResponse> =
        transport.post(endpoint, editPostSerializer, query.parameters(), signedForm(payload.formHash) {
            append("editsubmit", "true")
            append("message", payload.message)
            payload.subject?.let { append("subject", it) }
            postAttachments(payload.attachments)
            payload.confirmedRemovals?.forEach { id("remove_aids[]", it.value) }
        }).checked(query, delete = false)

    /** POST to the edit endpoint. Some special posts can be deleted but have no edit form. */
    suspend fun delete(query: EditPostQuery, payload: DeletePostPayload): YamiboResult<EditPostResponse> =
        transport.post(endpoint, editPostSerializer, query.parameters(), signedForm(payload.formHash) {
            append("editsubmit", "true")
            append("delete", "1")
        }).checked(query, delete = true)

    // Both operations share a selector. An unexpected code cannot confirm either write.
    private fun YamiboResult<EditPostResponse>.checked(
        query: EditPostQuery,
        delete: Boolean,
    ): YamiboResult<EditPostResponse> = flatMapSuccess { result ->
        val confirmed = when (result.messageCode) {
            "post_edit_delete_succeed" -> delete
            "post_edit_succeed", "edit_newthread_mod_succeed", "edit_reply_mod_succeed",
            "auditstatuson_succeed", "audit_edit_succeed" -> !delete
            else -> false
        }
        if (result.operation == "post_edit" && confirmed &&
            result.forumId == query.forumId && result.threadId == query.threadId && result.postId == query.postId) {
            YamiboResult.Success(result)
        } else {
            YamiboResult.Failure("Unexpected post edit result. Refresh the thread.")
        }
    }
}
