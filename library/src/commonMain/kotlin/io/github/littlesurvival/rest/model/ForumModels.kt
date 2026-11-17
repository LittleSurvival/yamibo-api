package io.github.littlesurvival.rest.model

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ForumIndexResponse(
    val viewer: RestViewer,
    val categories: List<ForumCategory>,
    @SerialName("favorite_forums") val favoriteForums: List<ForumIndexItem>,
    val stats: ForumStats,
    @SerialName("mobile_swiper") val mobileSwiper: MobileSwiper,
)

@Serializable
data class MobileSwiper(val available: Boolean, val visible: Boolean, val status: String, val items: List<SwiperItem>)
@Serializable
data class SwiperItem(
    val tid: ThreadId,
    val title: String,
    @SerialName("image_url") val imageUrl: String?,
    @SerialName("link_url") val linkUrl: String?,
    @SerialName("has_link") val hasLink: Boolean,
    val source: String,
)

@Serializable
data class ForumCategory(val fid: ForumId, val name: String, val description: String, val forums: List<ForumIndexItem>)
@Serializable
data class ForumIndexItem(
    val fid: ForumId,
    val name: String,
    val description: String,
    val threads: Int,
    val posts: Int,
    @SerialName("today_posts") val todayPosts: Int,
    @SerialName("icon_url") val iconUrl: String,
    val url: String,
    @SerialName("can_view") val canView: Boolean,
)
@Serializable
data class ForumStats(val threads: Int, val posts: Int, @SerialName("today_posts") val todayPosts: Int)

@Serializable
data class ForumDisplayResponse(
    val viewer: RestViewer,
    val forum: DisplayForum,
    val threads: List<ForumThread>,
    val pagination: RestPagination,
    val permissions: ForumPermissions,
    val subforums: List<Subforum>,
    val announcement: ForumAnnouncement?,
)

@Serializable
data class DisplayForum(
    val fid: ForumId,
    val name: String,
    @SerialName("description_html") val descriptionHtml: String,
    @SerialName("rules_html") val rulesHtml: String,
    val stats: ForumStats,
    @SerialName("is_password_protected") val isPasswordProtected: Boolean,
    @SerialName("thread_types") val threadTypes: List<ForumClassification>,
    @SerialName("thread_sorts") val threadSorts: List<ForumClassification>,
)

@Serializable
data class ForumClassification(
    val id: ForumFilterTypeId,
    val name: String,
    val icon: String,
    val count: Int?,
    @SerialName("is_current") val isCurrent: Boolean,
)
@Serializable
data class Subforum(
    val fid: ForumId,
    val name: String,
    val icon: String,
    @SerialName("description_html") val descriptionHtml: String,
    val threads: Int,
    val posts: Int,
    @SerialName("today_posts") val todayPosts: Int,
    @SerialName("can_view") val canView: Boolean,
    val url: String,
)
@Serializable
data class ForumAnnouncement(
    val id: Int,
    val subject: String,
    val type: String,
    val authorid: UserId,
    val author: String,
    val url: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("displayed_on_this_page") val displayedOnThisPage: Boolean,
)

@Serializable
data class ForumThread(
    val tid: ThreadId,
    val fid: ForumId,
    val subject: String,
    val author: String,
    val authorid: UserId,
    val anonymous: Boolean,
    val dateline: String,
    @SerialName("dateline_timestamp") val datelineTimestamp: Long,
    val lastpost: String,
    val lastposter: String,
    val replies: Int,
    val views: Int,
    val special: Int,
    val url: String,
    @SerialName("is_sticky") val isSticky: Boolean,
    @SerialName("threadtype_name") val threadTypeName: String,
)

@Serializable
data class ForumPermissions(
    @SerialName("can_view") val canView: Boolean,
    @SerialName("can_post_thread") val canPostThread: Boolean,
    @SerialName("can_reply") val canReply: Boolean,
    @SerialName("can_moderate") val canModerate: Boolean,
)
