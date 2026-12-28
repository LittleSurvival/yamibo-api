package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.EditorAttachment
import io.github.littlesurvival.dto.value.AttachmentId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A new forum attachment remains unused until a post references its [aid]. */
@Serializable
data class ForumAttachmentUploadResponse(
    val aid: AttachmentId,
    val filename: String,
    @SerialName("filesize") val fileSize: Long,
    @SerialName("is_image") val isImage: Boolean,
    val unused: Boolean,
    @SerialName("preview_url") val previewUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
) {
    override fun toString(): String = "ForumAttachmentUploadResponse(aid=$aid, unused=$unused)"
}

/** [total] counts the unused [attachments] only. Legacy servers omit [usedAttachments]. */
@Serializable
data class ForumAttachmentListResponse(
    val operation: String,
    val attachments: List<EditorAttachment>,
    val total: Int,
    @SerialName("used_attachments") val usedAttachments: List<EditorAttachment>? = null,
) {
    override fun toString(): String = "ForumAttachmentListResponse(operation=$operation, total=$total)"
}

@Serializable
data class ForumAttachmentDeleteResponse(val operation: String, val deleted: Int)
