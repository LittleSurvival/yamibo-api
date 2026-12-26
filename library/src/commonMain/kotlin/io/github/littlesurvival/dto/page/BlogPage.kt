package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.BlogClass
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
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
)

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
)

@Serializable
data class BlogComment(
    @SerialName("cid") val commentId: BlogCommentId,
    @SerialName("message_text") val contentText: String,
    @SerialName("can_delete") val canDelete: Boolean,
    val author: User,
    @SerialName("message_html") val contentHtml: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
)

@Serializable
data class BlogPermissions(
    @SerialName("can_comment") val canComment: Boolean,
    @SerialName("can_edit") val canEdit: Boolean,
    @SerialName("can_favorite") val canFavorite: Boolean,
)
