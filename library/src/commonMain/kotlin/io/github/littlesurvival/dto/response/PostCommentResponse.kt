package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostCommentResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("tid") val threadId: ThreadId,
    @SerialName("pid") val postId: PostId,
    @SerialName("fid") val forumId: ForumId? = null,
)
