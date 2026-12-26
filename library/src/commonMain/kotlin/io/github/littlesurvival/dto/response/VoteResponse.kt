package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VoteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("fid") val forumId: ForumId,
    @SerialName("tid") val threadId: ThreadId,
)
