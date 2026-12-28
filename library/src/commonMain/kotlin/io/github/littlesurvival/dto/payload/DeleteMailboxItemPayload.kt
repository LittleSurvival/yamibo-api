package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.AnnouncementId
import io.github.littlesurvival.dto.value.ConversationId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId

/** Each request removes one item from the signed-in member's mailbox only. */
sealed interface DeleteMailboxItemPayload {
    val formHash: FormHash
}

/** Supply plid from the direct conversation list and pmid from its messages, never the list pmid. */
data class DeletePrivateMessagePayload(
    override val formHash: FormHash,
    val plid: ConversationId,
    val messageId: PrivateMessageId,
) : DeleteMailboxItemPayload {
    init { require(formHash.value.isNotBlank() && plid.value > 0 && messageId.value > 0) }
}

/** Removes the entire direct conversation for this member. Group deletion is not supported. */
data class DeleteConversationPayload(
    override val formHash: FormHash,
    val plid: ConversationId,
    val userId: UserId,
) : DeleteMailboxItemPayload {
    init { require(formHash.value.isNotBlank() && plid.value > 0 && userId.value > 0) }
}

data class DeleteAnnouncementPayload(
    override val formHash: FormHash,
    val announcementId: AnnouncementId,
) : DeleteMailboxItemPayload {
    init { require(formHash.value.isNotBlank() && announcementId.value > 0) }
}
