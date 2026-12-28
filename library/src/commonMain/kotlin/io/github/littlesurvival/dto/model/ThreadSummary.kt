package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.ThreadSortId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Shared by boards, searches, tags and member spaces. Only board rows have [listing]. */
@Serializable
data class ThreadSummary(
    val tid: ThreadId,
    val fid: ForumId,
    @SerialName("subject") val title: String,
    val url: String,
    val author: User,
    val special: Int,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
    @SerialName("dateline") val timeCreate: TimeInfo,
    @SerialName("lastpost") val lastUpdate: TimeInfo,
    @SerialName("lastposter") val lastPoster: String,
    @SerialName("summary") val description: String? = null,
    @SerialName("forum_name") val forumName: String? = null,
    @SerialName("forum_url") val forumUrl: String? = null,
    @SerialName("is_poll") val hasPoll: Boolean = special == 1,
    @SerialName("lastpost_url") val lastPostUrl: String? = null,
    @SerialName("readperm") val readPermission: Int? = null,
    val price: Int? = null,
    val attachment: Int? = null,
    val digest: Int? = null,
    @SerialName("displayorder") val displayOrder: Int? = null,
    val closed: Boolean? = null,
    val folder: String? = null,
    @SerialName("is_new") val isNew: Boolean? = null,
    @SerialName("highlight_css") val highlightCss: String? = null,
    val listing: ThreadListing? = null,
    /** Member topic previews are REST image URLs. A reply group omits this field. */
    val images: List<String>? = null,
)

/**
 * [viewTid] is the navigation target and can differ from the row ID.
 * Full-only display and permission fields are null when omitted in compact rows.
 */
@Serializable
data class ThreadListing(
    @SerialName("view_tid") val viewTid: ThreadId,
    @SerialName("source_forum") val sourceForum: ForumSummary,
    @SerialName("author_group_color") val authorGroupColor: String? = null,
    @SerialName("author_verifications") val authorVerifications: List<AuthorVerification>? = null,
    @SerialName("comments") val commentCount: Int? = null,
    @SerialName("all_replies") val allReplies: Int? = null,
    @SerialName("typeid") val typeId: ForumFilterTypeId? = null,
    @SerialName("threadtype_name") val threadTypeName: String,
    @SerialName("sortid") val sortId: ThreadSortId? = null,
    @SerialName("threadsort_name") val threadSortName: String? = null,
    @SerialName("is_sticky") val isSticky: Boolean,
    @SerialName("sticky_scope") val stickyScope: String? = null,
    @SerialName("is_forum_sticky") val isForumSticky: Boolean? = null,
    @SerialName("is_today") val isToday: Boolean? = null,
    @SerialName("is_week_new") val isWeekNew: Boolean? = null,
    @SerialName("auto_closed") val autoClosed: Boolean? = null,
    val moved: Boolean,
    @SerialName("moved_to_tid") val movedToTid: ThreadId? = null,
    @SerialName("is_group_pointer") val isGroupPointer: Boolean? = null,
    @SerialName("linked_group_tid") val linkedGroupTid: ThreadId? = null,
    @SerialName("linked_group") val linkedGroup: LinkedGroup?,
    @SerialName("is_related_group_thread") val isRelatedGroupThread: Boolean? = null,
    @SerialName("ordertype") val orderType: Int? = null,
    val heats: Int? = null,
    @SerialName("heat_level") val heatLevel: Int? = null,
    val recommends: Int? = null,
    @SerialName("recommend_icon_level") val recommendIconLevel: Int? = null,
    val rate: Int? = null,
    @SerialName("reply_credit") val replyCredit: Int? = null,
    val cover: String,
    val highlight: ThreadHighlight? = null,
    val stamp: ThreadStamp? = null,
    @SerialName("mobile_source") val mobileSource: Int? = null,
    @SerialName("rush_reply") val rushReply: RushReply? = null,
    val hidden: Boolean? = null,
    @SerialName("hidden_value") val hiddenValue: Int? = null,
    val pages: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_preview") val canPreview: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_moderate") val canModerate: Boolean? = null,
)

@Serializable
data class AuthorVerification(val id: Int, val title: String, val icon: String)

@Serializable
data class ThreadStamp(val id: Int, val text: String, val image: String)

@Serializable
data class ThreadHighlight(
    val raw: Int,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val color: String,
    @SerialName("background_color") val backgroundColor: String,
    val css: String,
)

@Serializable
data class RushReply(
    @SerialName("start_timestamp") val startTimestamp: Long,
    @SerialName("end_timestamp") val endTimestamp: Long,
    @SerialName("starts_in") val startsIn: Long,
    @SerialName("ends_in") val endsIn: Long,
    val active: Boolean,
)

@Serializable
data class LinkedGroup(
    val tid: ThreadId,
    val fid: ForumId,
    val name: String,
    val type: String,
    val status: Int,
    val views: Int,
    val url: String,
)
