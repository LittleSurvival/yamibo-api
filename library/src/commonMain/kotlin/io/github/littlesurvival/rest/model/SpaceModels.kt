package io.github.littlesurvival.rest.model

import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.NoticeId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RestThreadSummary(
    val tid: ThreadId,
    val fid: ForumId,
    val subject: String,
    val url: String,
    val author: RestUser,
    val summary: String,
    val dateline: RestTime,
    val lastpost: RestTime,
    val replies: Int,
    val views: Int,
    val special: Int,
    @SerialName("forum_name") val forumName: String,
)

@Serializable
data class SpaceThreadResponse(
    val viewer: RestViewer,
    val user: RestUser,
    val type: String,
    val pagination: RestPagination,
    val threads: List<RestThreadSummary>,
    val replies: List<SpaceReplyGroup>,
)

@Serializable
data class SpaceReplyGroup(val thread: RestThreadSummary, val posts: List<SpaceReply>)
@Serializable
data class SpaceReply(
    val pid: PostId,
    val tid: ThreadId,
    val url: String,
    @SerialName("message_preview") val messagePreview: String,
    val dateline: RestTime,
)

@Serializable
data class FavoriteResponse(val viewer: RestViewer, val type: String, val pagination: RestPagination, val items: List<RestFavorite>)
@Serializable
data class RestFavorite(
    @SerialName("favorite_id") val favoriteId: FavoriteId,
    @SerialName("target_id") val targetId: Int,
    @SerialName("target_type") val targetType: String,
    val name: String,
    val url: String,
    val description: String,
    @SerialName("description_html") val descriptionHtml: String,
    val dateline: RestTime,
)

@Serializable
data class FriendResponse(val viewer: RestViewer, val type: String, val pagination: RestPagination, val users: List<RestFriend>)
@Serializable
data class RestFriend(
    val user: RestUser,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("is_online") val isOnline: Boolean,
    @SerialName("last_activity") val lastActivity: RestTime,
    val description: String,
    @SerialName("can_message") val canMessage: Boolean,
)

@Serializable
data class NoticeResponse(val viewer: RestViewer, val pagination: RestPagination, val notices: List<RestNotice>)
@Serializable
data class RestNotice(
    @SerialName("notice_id") val noticeId: NoticeId,
    val type: String,
    val category: String,
    val author: RestUser,
    val dateline: RestTime,
    @SerialName("is_new") val isNew: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
)

@Serializable
data class PrivateMessageResponse(
    val viewer: RestViewer,
    val view: String,
    val target: RestUser?,
    @SerialName("conversation_id") val conversationId: Long?,
    @SerialName("unread_count") val unreadCount: Int?,
    val pagination: RestPagination,
    val conversations: List<RestConversation>,
    val messages: List<RestPrivateMessage>,
)

@Serializable
data class RestConversation(
    val pmid: PrivateMessageId,
    val plid: Long,
    val target: RestUser,
    val subject: String,
    @SerialName("last_message") val lastMessage: String,
    @SerialName("last_dateline") val lastDateline: RestTime,
    @SerialName("unread_count") val unreadCount: Int,
)

@Serializable
data class RestPrivateMessage(
    val pmid: PrivateMessageId,
    val author: RestUser,
    @SerialName("is_self") val isSelf: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
    val dateline: RestTime,
)

@Serializable
data class ProfileResponse(
    val viewer: RestViewer,
    val user: ProfileUser,
    val stats: ProfileStats,
    val activity: ProfileActivity,
    val permissions: ProfilePermissions,
    @SerialName("profile_fields") val profileFields: List<ProfileField> = emptyList(),
)

@Serializable
data class ProfileField(
    val id: String,
    val label: String,
    @SerialName("value_html") val valueHtml: String,
    @SerialName("value_text") val valueText: String,
)

@Serializable
data class ProfileUser(
    val uid: UserId,
    val username: String,
    @SerialName("avatar_url") val avatarUrl: String,
    @SerialName("custom_title") val customTitle: String,
    @SerialName("signature_html") val signatureHtml: String,
    val credits: Int,
    val extcredits: List<ProfileCredit>,
    val group: ProfileGroup,
)

@Serializable
data class ProfileCredit(val id: Int, val title: String, val unit: String, val value: Int)
@Serializable
data class ProfileGroup(val id: Int, val title: String, @SerialName("admin_group") val adminGroup: String)
@Serializable
data class ProfileStats(val blogs: Int, val friends: Int, val posts: Int, val threads: Int, @SerialName("online_hours") val onlineHours: Int)
@Serializable
data class ProfileActivity(
    val registered: RestTime,
    @SerialName("last_activity") val lastActivity: RestTime,
    @SerialName("last_post") val lastPost: RestTime,
    @SerialName("last_visit") val lastVisit: RestTime,
)
@Serializable
data class ProfilePermissions(
    @SerialName("can_send_private_message") val canSendPrivateMessage: Boolean,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("is_self") val isSelf: Boolean,
)
