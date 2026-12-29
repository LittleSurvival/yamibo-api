package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.SpaceCommentTarget
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogCommentResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("id") val blogId: BlogId,
    @SerialName("idtype") val targetType: String,
    @SerialName("cid") val commentId: BlogCommentId? = null,
    @SerialName("op") val action: String? = null,
    val replyTo: BlogCommentId? = null,
    @Serializable(with = PermissionFlag::class) val moderated: Boolean? = null,
) {
    override fun toString(): String = "BlogCommentResponse(commentId=$commentId)"
}

@Serializable
data class SpaceCommentResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    /** Echo of the selected source, including for a visitor's wall reply. */
    val target: SpaceCommentTarget,
    @SerialName("cid") val commentId: BlogCommentId? = null,
    val replyTo: BlogCommentId? = null,
    @Serializable(with = PermissionFlag::class) val moderated: Boolean? = null,
) {
    override fun toString(): String = "SpaceCommentResponse(commentId=$commentId)"
}

@Serializable
data class BlogCommentFormResponse(
    val view: String,
    val operation: String,
    @SerialName("formhash") val formHash: FormHash,
    val comment: BlogCommentSource,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
) {
    init { require(view == "blog_comment_form" && operation == "edit" && formHash.value.isNotBlank()) }

    override fun toString(): String = "BlogCommentFormResponse(****)"
}

@Serializable
data class BlogCommentSource(
    @SerialName("idtype") val targetType: String,
    @SerialName("id") val blogId: BlogId,
    @SerialName("cid") val commentId: BlogCommentId,
    val message: String,
) {
    init { require(targetType == "blogid") }

    override fun toString(): String = "BlogCommentSource(commentId=$commentId)"
}
