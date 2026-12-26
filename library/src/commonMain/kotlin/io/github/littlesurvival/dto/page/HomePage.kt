package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ForumStats
import io.github.littlesurvival.dto.model.ForumSummary
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HomePage(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val site: SiteInfo,
    @SerialName("category_count") val categoryCount: Int,
    @SerialName("forum_count") val forumCount: Int,
    @SerialName("favorite_forum_count") val favoriteForumCount: Int,
    val categories: List<ForumCategory>,
    @SerialName("favorite_forums") val favoriteForums: List<ForumSummary>,
    val stats: ForumStats,
    @SerialName("mobile_swiper") val mobileSwiper: MobileSwiper,
    @SerialName("hot_recommendations") val hotRecommendations: HotRecommendations? = null,
)

@Serializable
data class HotRecommendations(
    @SerialName("configured_bid") val configuredBid: Int,
    val bid: Int,
    @SerialName("resolved_by") val resolvedBy: String,
    val status: String,
    val available: Boolean,
    val visible: Boolean,
    @SerialName("block_name") val blockName: String,
    @SerialName("block_class") val blockClass: String,
    val script: String,
    @SerialName("shownum") val showNum: Int,
    val cache: RecommendationCache,
    @SerialName("item_count") val itemCount: Int,
    val items: List<HotRecommendationItem>,
)

@Serializable
data class RecommendationCache(
    @SerialName("lifetime_seconds") val lifetimeSeconds: Long,
    @SerialName("updated_at") val updatedAt: Long?,
    @SerialName("expires_at") val expiresAt: Long?,
    @SerialName("is_stale") val isStale: Boolean,
    @SerialName("was_refreshed") val wasRefreshed: Boolean,
)

@Serializable
data class HotRecommendationItem(
    val tid: ThreadId,
    val title: String,
    val url: String?,
    val timeCreate: TimeInfo,
    val author: User,
    val forum: ForumSummary,
    val replies: Int,
    val views: Int,
    val heats: Int,
    val recommends: Int,
    val source: String,
)

@Serializable
data class SiteInfo(val name: String, val url: String, @SerialName("forum_url") val forumUrl: String)

@Serializable
data class MobileSwiper(
    val available: Boolean,
    val visible: Boolean,
    val status: String,
    val items: List<SwiperItem>,
    @SerialName("configured_bid") val configuredBid: Int,
    val bid: Int,
    @SerialName("resolved_by") val resolvedBy: String,
    @SerialName("block_name") val blockName: String,
    @SerialName("block_class") val blockClass: String,
    val script: String,
    @SerialName("shownum") val showNum: Int,
    @SerialName("pic_width") val pictureWidth: Int,
    @SerialName("pic_height") val pictureHeight: Int,
    val cache: RecommendationCache,
    @SerialName("item_count") val itemCount: Int,
)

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
data class ForumCategory(
    val fid: ForumId,
    @SerialName("name") val title: String,
    val description: String,
    @SerialName("description_html") val descriptionHtml: String,
    val url: String,
    @SerialName("display_order") val displayOrder: Int,
    val columns: Int,
    val moderators: List<String>,
    @SerialName("forum_count") val forumCount: Int,
    val forums: List<ForumSummary>,
)
