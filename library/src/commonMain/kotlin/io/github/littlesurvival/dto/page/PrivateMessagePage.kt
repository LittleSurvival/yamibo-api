package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.AnnouncementId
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
) {
    override fun toString() = "PrivateMessageListPage(count=${conversations.size})"
}

@Serializable
data class PrivateMessagePage(
    val viewer: Viewer,
    val target: User,
    /** The plugin sends the first pmid for this page as conversation_id, or 0 on an empty page. */
    @SerialName("conversation_id") val firstMessageId: PrivateMessageId?,
    @SerialName("unread_count") val unreadCount: Int?,
    val pagination: ListPagination,
    val messages: List<PrivateMessage>,
) {
    override fun toString() = "PrivateMessagePage(count=${messages.size})"
}

@Serializable
data class Conversation(
    /** Legacy list identifier, usually an alias of plid. Never use this to reply or delete a message. */
    val pmid: PrivateMessageId,
    val plid: ConversationId,
    val target: User,
    @SerialName("subject") val title: String,
    @SerialName("last_message") val lastMessage: String,
    @SerialName("last_dateline") val lastUpdate: TimeInfo,
    @SerialName("unread_count") val unreadCount: Int,
    /** 1 for a direct conversation, 2 for group history, null on older servers. */
    @SerialName("pmtype") val pmType: Int? = null,
) {
    override fun toString() = "Conversation(plid=$plid, pmType=$pmType)"
}

@Serializable
data class PrivateMessage(
    val pmid: PrivateMessageId,
    val author: User,
    @SerialName("is_self") val isSelf: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
) {
    override fun toString() = "PrivateMessage(pmid=$pmid)"
}

@Serializable
data class GroupMessagePage(
    val viewer: Viewer,
    val plid: ConversationId,
    val subject: String,
    @SerialName("conversation_id") val firstMessageId: PrivateMessageId? = null,
    @SerialName("unread_count") val unreadCount: Int? = null,
    val pagination: ListPagination,
    val messages: List<PrivateMessage>,
) {
    override fun toString() = "GroupMessagePage(plid=$plid, messages=${messages.size})"
}

@Serializable
data class AnnouncementListPage(
    val viewer: Viewer,
    @SerialName("unread_count") val unreadCount: Int,
    val pagination: ListPagination,
    val announcements: List<AnnouncementSummary>,
)

@Serializable
data class AnnouncementSummary(
    @SerialName("gpmid") val announcementId: AnnouncementId,
    val author: User?,
    @SerialName("dateline") val timeCreate: TimeInfo,
    @SerialName("is_unread") val isUnread: Boolean,
    val preview: String,
) {
    override fun toString() = "AnnouncementSummary(announcementId=$announcementId)"
}

@Serializable
data class AnnouncementPage(val viewer: Viewer, val announcement: Announcement)

@Serializable
data class Announcement(
    @SerialName("gpmid") val announcementId: AnnouncementId,
    val author: User?,
    @SerialName("dateline") val timeCreate: TimeInfo,
    @SerialName("is_unread") val isUnread: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
) {
    override fun toString() = "Announcement(announcementId=$announcementId)"
}
