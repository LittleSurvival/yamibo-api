package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Author-only source text including BBCode and attachment references. */
@Serializable
data class EditablePostResponse(
    val operation: String,
    val tid: ThreadId,
    val pid: PostId,
    val subject: String,
    val message: String,
) {
    override fun toString(): String = "EditablePostResponse(****)"
}

@Serializable
data class EditPostResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("fid") val forumId: ForumId,
    @SerialName("tid") val threadId: ThreadId,
    @SerialName("pid") val postId: PostId,
)
