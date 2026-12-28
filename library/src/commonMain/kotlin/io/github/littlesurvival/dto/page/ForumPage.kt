package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ForumPagination
import io.github.littlesurvival.dto.model.ForumStats
import io.github.littlesurvival.dto.model.ForumSummary
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.ThreadSummary
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.Id
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.ThreadSortId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ForumPage(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val forum: ForumInfo,
    val threads: List<ThreadSummary>,
    val pagination: ForumPagination,
    val permissions: ForumPermissions,
    val breadcrumbs: List<ForumSummary>,
    val filters: ForumFilters,
    val archives: List<ForumArchive>,
    val sections: ForumSections,
    @SerialName("subforums") val subForums: List<ForumSummary>,
    val announcement: ForumAnnouncement?,
    @SerialName("recommended_threads") val recommendedThreads: List<RecommendedThread>,
    @SerialName("recommended_groups") val recommendedGroups: List<ForumSummary>,
    @SerialName("live_thread") val liveThread: LiveThread?,
)

@Serializable
data class ForumInfo(
    val fid: ForumId,
    @SerialName("parent_fid") val parentId: ForumId,
    val name: String,
    val type: String,
    val status: Int,
    val url: String,
    @SerialName("description_html") val descriptionHtml: String,
    @SerialName("description_text") val description: String,
    @SerialName("rules_html") val rulesHtml: String,
    @SerialName("rules_text") val rulesText: String,
    @SerialName("rules_displayed_on_this_page") val rulesDisplayedOnThisPage: Boolean,
    @SerialName("icon") val iconUrl: String,
    val banner: String,
    @SerialName("domain_url") val domainUrl: String,
    val moderators: List<String>,
    @SerialName("is_group") val isGroup: Boolean,
    @SerialName("is_subforum_only") val isSubforumOnly: Boolean,
    @SerialName("list_style") val listStyle: String,
    @SerialName("is_password_protected") val isPasswordProtected: Boolean,
    val price: Int,
    @SerialName("paid_credits") val paidCredits: Int,
    @SerialName("archive_enabled") val archiveEnabled: Boolean,
    @SerialName("favorite_count") val favoriteCount: Int,
    @SerialName("online_count") val onlineCount: Int?,
    @SerialName("viewer_pending_thread_count") val viewerPendingThreadCount: Int?,
    val stats: ForumStats,
    @SerialName("thread_types") val threadTypes: List<ForumClassification<ForumFilterTypeId>>,
    @SerialName("thread_sorts") val threadSorts: List<ForumClassification<ThreadSortId>>,
)

@Serializable
data class ForumClassification<T : Id>(
    val id: T,
    val name: String,
    val icon: String,
    val count: Int?,
    @SerialName("is_current") val isCurrent: Boolean,
)

@Serializable
data class ForumSections(
    @SerialName("sticky_thread_ids") val stickyThreadIds: List<ThreadId>,
    @SerialName("normal_thread_ids") val normalThreadIds: List<ThreadId>,
)

@Serializable
data class ForumArchive(
    @SerialName("archiveid") val id: Int,
    val name: String,
    val threads: Int,
    val posts: Int,
    val url: String,
)

@Serializable
data class ForumFilters(
    val current: ForumSelection,
    @SerialName("allowed_filters") val allowedFilters: List<String>,
    @SerialName("allowed_orderby") val allowedOrderBy: List<String>,
    @SerialName("allowed_special_types") val allowedSpecialTypes: List<String>,
    @SerialName("thread_type_counts") val threadTypeCounts: Map<Int, Int>,
    @SerialName("thread_sort_counts") val threadSortCounts: Map<Int, Int>,
)

@Serializable
data class ForumSelection(
    val filter: String,
    @SerialName("orderby") val orderBy: String,
    @SerialName("ascdesc") val direction: String,
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    @SerialName("sortid") val sortId: ThreadSortId,
    @SerialName("specialtype") val specialType: String,
    @SerialName("rewardtype") val rewardType: String,
    @SerialName("dateline") val sinceSeconds: Long,
    val digest: Boolean,
    @SerialName("sortall") val sortAll: Boolean,
    val time: String,
    @SerialName("archiveid") val archiveId: Int,
)

@Serializable
data class ForumAnnouncement(
    val id: Int,
    @SerialName("subject") val title: String,
    val type: String,
    val author: User,
    val url: String,
    val startTime: TimeInfo,
    @SerialName("displayed_on_this_page") val displayedOnThisPage: Boolean,
    @SerialName("end_timestamp") val endTimestamp: Long,
)

@Serializable
data class RecommendedThread(
    val tid: ThreadId,
    @SerialName("subject") val title: String,
    val author: User,
    @SerialName("highlight_css") val highlightCss: String,
    val image: String,
    val url: String,
)

@Serializable
data class LiveThread(
    val tid: ThreadId,
    @SerialName("subject") val title: String,
    val author: User,
    @SerialName("message_excerpt_html") val messageExcerptHtml: String,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_reply") val canReply: Boolean,
    val url: String,
)

@Serializable
data class ForumPermissions(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_view") val canView: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_thread") val canPostThread: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_normal_thread") val canPostNormalThread: Boolean,
    @SerialName("requires_special_thread") val requiresSpecialThread: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_reply") val canReply: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_attachment") val canPostAttachment: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_moderate") val canModerate: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_fast_post") val canFastPost: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_poll") val canPostPoll: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_trade") val canPostTrade: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_reward") val canPostReward: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_activity") val canPostActivity: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_post_debate") val canPostDebate: Boolean,
)
