package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class PlatformInfo(@SerialName("discuz_version") val discuzVersion: String, val family: String)

/** Board identity as returned by a thread, the home index or a subforum list. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ForumSummary(
    val fid: ForumId,
    val name: String,
    val url: String? = null,
    @SerialName("parent_fid") val parentId: ForumId? = null,
    val type: String? = null,
    val status: Int? = null,
    @JsonNames("description_text") val description: String? = null,
    @SerialName("description_html") val descriptionHtml: String? = null,
    @SerialName("icon_url") @JsonNames("icon") val iconUrl: String? = null,
    @SerialName("icon_width") val iconWidth: Int? = null,
    @SerialName("name_color") val nameColor: String? = null,
    @SerialName("redirect_url") val redirectUrl: String? = null,
    @SerialName("is_link") val isLink: Boolean? = null,
    @SerialName("display_order") val displayOrder: Int? = null,
    @SerialName("threads") val threadCount: Int? = null,
    @SerialName("posts") val postCount: Int? = null,
    @SerialName("today_posts") val todayCount: Int? = null,
    @SerialName("member_count") val memberCount: Int? = null,
    @SerialName("has_new_posts") val hasNewPosts: Boolean? = null,
    @SerialName("is_favorite") val isFavorite: Boolean? = null,
    @SerialName("is_group") val isGroup: Boolean? = null,
    @SerialName("is_moderator") val isModerator: Boolean? = null,
    @SerialName("is_private") val isPrivate: Boolean? = null,
    val permission: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_view") val canView: Boolean? = null,
    val moderators: List<String>? = null,
    @SerialName("last_post") @JsonNames("lastpost") val lastPost: ForumLastPost? = null,
)

@Serializable
data class ForumLastPost(
    val tid: ThreadId,
    @SerialName("subject") val title: String,
    @SerialName("author") val authorName: String,
    val timeCreate: TimeInfo,
    val url: String? = null,
)

@Serializable
data class ForumStats(
    val threads: Int,
    val posts: Int,
    @SerialName("today_posts") val todayPosts: Int,
    @SerialName("yesterday_posts") val yesterdayPosts: Int? = null,
    val rank: Int? = null,
    @SerialName("previous_rank") val previousRank: Int? = null,
)
