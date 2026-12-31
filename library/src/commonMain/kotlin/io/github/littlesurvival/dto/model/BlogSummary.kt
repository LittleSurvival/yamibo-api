@file:OptIn(ExperimentalVersionOverloading::class)

package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.BlogCategoryId
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class BlogSummary(
    @SerialName("blogid") val blogId: BlogId,
    @SerialName("classid") val classId: BlogClassId,
    val author: User,
    @SerialName("subject") val title: String,
    @SerialName("summary") val description: String,
    val url: String,
    @SerialName("cover_url") val coverUrl: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
    val privacy: Int? = null,
    @SerialName("class_name") val className: String? = null,
    val hot: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("content_visible") val contentVisible: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("is_password_protected") val isPasswordProtected: Boolean? = null,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
    @IntroducedAt("2.0.6") @SerialName("catid") val categoryId: BlogCategoryId? = null,
    @IntroducedAt("2.0.6") @SerialName("catname") val categoryName: String? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("is_pinned") val isPinned: Boolean? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("can_edit") val canEdit: Boolean? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("can_stick") val canStick: Boolean? = null,
) {
    override fun toString(): String = "BlogSummary(blogId=$blogId)"
}

/** The public directory lists only the site category ID and name. */
@Serializable
data class BlogCategorySummary(@SerialName("catid") val categoryId: BlogCategoryId, val name: String)

/** List and detail use name. Editor and class-management rows use classname. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BlogClass(
    @SerialName("classid") val classId: BlogClassId,
    @JsonNames("classname") val name: String,
    val dateline: Long? = null,
) {
    override fun toString(): String = "BlogClass(classId=$classId)"
}
