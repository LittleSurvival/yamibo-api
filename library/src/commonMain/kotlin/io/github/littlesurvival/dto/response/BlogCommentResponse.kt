package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogCommentResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("id") val blogId: BlogId,
    @SerialName("idtype") val targetType: String,
    @SerialName("cid") val commentId: BlogCommentId? = null,
)
