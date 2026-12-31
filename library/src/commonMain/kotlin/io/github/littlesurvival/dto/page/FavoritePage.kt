@file:OptIn(ExperimentalVersionOverloading::class)

package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FavoriteId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FavoritePage(
    val viewer: Viewer,
    val type: FavoriteType,
    val pagination: ListPagination,
    val items: List<FavoriteItem>,
) {
    override fun toString(): String = "FavoritePage(type=$type, count=${items.size})"
}

@Serializable
data class FavoriteItem(
    @SerialName("favorite_id") val favoriteId: FavoriteId,
    val target: FavoriteTarget,
    val name: String,
    val url: String,
    val description: String,
    @SerialName("description_html") val descriptionHtml: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
    /** Only visible thread favorites include a display name. No author UID is supplied. */
    @SerialName("author") val authorName: String? = null,
    @SerialName("replies") val replyCount: Int? = null,
    /** A missing or inaccessible forum has unknown counts, including today's posts. */
    @IntroducedAt("2.0.6") @SerialName("threads") val threadCount: Int? = null,
    @IntroducedAt("2.0.6") @SerialName("posts") val postCount: Int? = null,
    @IntroducedAt("2.0.6") @SerialName("today_posts") val todayPostCount: Int? = null,
) {
    override fun toString(): String = "FavoriteItem(favoriteId=$favoriteId)"
}
