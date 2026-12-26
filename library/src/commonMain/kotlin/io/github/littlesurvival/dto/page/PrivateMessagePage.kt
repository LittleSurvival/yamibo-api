package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.ConversationId
import io.github.littlesurvival.dto.value.PrivateMessageId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PrivateMessageListPage(
    val viewer: Viewer,
    @SerialName("unread_count") val unreadCount: Int?,
    val pagination: ListPagination,
    val conversations: List<Conversation>,
)

@Serializable
data class PrivateMessagePage(
    val viewer: Viewer,
    val target: User,
    /** The plugin sends the first pmid for this page as conversation_id, or 0 on an empty page. */
    @SerialName("conversation_id") val firstMessageId: PrivateMessageId?,
    @SerialName("unread_count") val unreadCount: Int?,
    val pagination: ListPagination,
    val messages: List<PrivateMessage>,
)

@Serializable
data class Conversation(
    val pmid: PrivateMessageId,
    val plid: ConversationId,
    val target: User,
    @SerialName("subject") val title: String,
    @SerialName("last_message") val lastMessage: String,
    @SerialName("last_dateline") val lastUpdate: TimeInfo,
    @SerialName("unread_count") val unreadCount: Int,
)

@Serializable
data class PrivateMessage(
    val pmid: PrivateMessageId,
    val author: User,
    @SerialName("is_self") val isSelf: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
)
