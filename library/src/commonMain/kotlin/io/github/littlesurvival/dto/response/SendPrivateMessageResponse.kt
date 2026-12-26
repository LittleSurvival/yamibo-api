package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SendPrivateMessageResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("touid") val userId: UserId?,
    @SerialName("topmuid") val targetUserId: UserId? = null,
    /** The pmid in identifiers is a reply target. Only values.pmid identifies the newly sent message. */
    val replyTo: PrivateMessageId? = null,
    val messageId: PrivateMessageId? = null,
    val succeed: Int? = null,
    val users: String? = null,
)
