@file:OptIn(ExperimentalVersionOverloading::class)

package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.BlogClass
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.BlogCategoryId
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogPage(
    val viewer: Viewer,
    val blog: Blog,
    val comments: List<BlogComment>,
    val permissions: BlogPermissions,
    val pagination: ListPagination,
) {
    override fun toString(): String = "BlogPage(blogId=${blog.blogId})"
}

@Serializable
data class Blog(
    @SerialName("blogid") val blogId: BlogId,
    val author: User,
    @SerialName("subject") val title: String,
    @SerialName("message_html") val contentHtml: String,
    @SerialName("class") val blogClass: BlogClass,
    @SerialName("dateline") val timeCreate: TimeInfo,
    val privacy: Int,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
    val url: String,
    /** Unrendered source supplied only to editors. Never substitute contentHtml when absent. */
    @SerialName("message_raw") val messageRaw: String? = null,
    @IntroducedAt("2.0.6") @SerialName("catid") val categoryId: BlogCategoryId? = null,
    @IntroducedAt("2.0.6") @SerialName("catname") val categoryName: String? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("is_pinned") val isPinned: Boolean? = null,
) {
    override fun toString(): String = "Blog(blogId=$blogId)"
}

@Serializable
data class BlogComment(
    @SerialName("cid") val commentId: BlogCommentId,
    @SerialName("message_text") val contentText: String,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean,
    val author: User,
    @SerialName("message_html") val contentHtml: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
    @Serializable(with = PermissionFlag::class)
    @SerialName("content_visible") val contentVisible: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_reply") val canReply: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_edit") val canEdit: Boolean? = null,
) {
    override fun toString(): String = "BlogComment(commentId=$commentId)"
}

@Serializable
data class BlogPermissions(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_comment") val canComment: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_edit") val canEdit: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_favorite") val canFavorite: Boolean,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("can_stick") val canStick: Boolean? = null,
)
