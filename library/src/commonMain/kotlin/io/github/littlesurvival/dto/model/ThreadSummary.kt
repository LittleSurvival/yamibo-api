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
)

/** Board-specific navigation, permissions and display metadata. [viewTid] can differ from the row ID. */
@Serializable
data class ThreadListing(
    @SerialName("view_tid") val viewTid: ThreadId,
    @SerialName("source_forum") val sourceForum: ForumSummary,
    @SerialName("author_group_color") val authorGroupColor: String,
    @SerialName("author_verifications") val authorVerifications: List<AuthorVerification>,
    @SerialName("comments") val commentCount: Int,
    @SerialName("all_replies") val allReplies: Int,
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    @SerialName("threadtype_name") val threadTypeName: String,
    @SerialName("sortid") val sortId: ThreadSortId,
    @SerialName("threadsort_name") val threadSortName: String,
    @SerialName("is_sticky") val isSticky: Boolean,
    @SerialName("sticky_scope") val stickyScope: String,
    @SerialName("is_forum_sticky") val isForumSticky: Boolean,
    @SerialName("is_today") val isToday: Boolean,
    @SerialName("is_week_new") val isWeekNew: Boolean,
    @SerialName("auto_closed") val autoClosed: Boolean,
    val moved: Boolean,
    @SerialName("moved_to_tid") val movedToTid: ThreadId?,
    @SerialName("is_group_pointer") val isGroupPointer: Boolean,
    @SerialName("linked_group_tid") val linkedGroupTid: ThreadId?,
    @SerialName("linked_group") val linkedGroup: LinkedGroup?,
    @SerialName("is_related_group_thread") val isRelatedGroupThread: Boolean,
    @SerialName("ordertype") val orderType: Int,
    val heats: Int,
    @SerialName("heat_level") val heatLevel: Int,
    val recommends: Int,
    @SerialName("recommend_icon_level") val recommendIconLevel: Int,
    val rate: Int,
    @SerialName("reply_credit") val replyCredit: Int,
    val cover: String,
    val highlight: ThreadHighlight,
    val stamp: ThreadStamp?,
    @SerialName("mobile_source") val mobileSource: Int,
    @SerialName("rush_reply") val rushReply: RushReply?,
    val hidden: Boolean,
    @SerialName("hidden_value") val hiddenValue: Int,
    val pages: Int,
    @SerialName("can_preview") val canPreview: Boolean,
    @SerialName("can_moderate") val canModerate: Boolean,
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
