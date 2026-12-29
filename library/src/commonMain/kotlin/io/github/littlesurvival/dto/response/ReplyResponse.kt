package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReplyResponse(
    @SerialName("fid") val forumId: ForumId,
    @SerialName("tid") val threadId: ThreadId,
    @SerialName("pid") val postId: PostId?,
    val moderated: Boolean,
    @SerialName("message_code") val messageCode: String,
    val url: String,
    val operation: String,
)

@Serializable
data class NewThreadResponse(
    @SerialName("fid") val forumId: ForumId,
    @SerialName("tid") val threadId: ThreadId?,
    @SerialName("pid") val postId: PostId?,
    val moderated: Boolean,
    @SerialName("message_code") val messageCode: String,
    val url: String,
    val operation: String,
    /** Only a literal true confirms a private draft. Older plugins omit this flag. */
    @Serializable(with = PermissionFlag::class) val draft: Boolean? = null,
)
