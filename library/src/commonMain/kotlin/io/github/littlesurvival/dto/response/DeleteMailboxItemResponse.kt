package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.AnnouncementId
import io.github.littlesurvival.dto.value.ConversationId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeleteMailboxItemResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    val plid: ConversationId? = null,
    @SerialName("pmid") val messageId: PrivateMessageId? = null,
    @SerialName("touid") val userId: UserId? = null,
    @SerialName("gpmid") val announcementId: AnnouncementId? = null,
)
