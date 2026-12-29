package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PostCommentId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlin.jvm.JvmInline
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** [floor] is the original position. [number] is the display order after filtering and can be zero. */
@Serializable
data class Post(
    val pid: PostId,
    val tid: ThreadId,
    @SerialName("position") val floor: Int,
    val number: Int,
    @SerialName("first") val isFirst: Boolean,
    @SerialName("is_stick") val isPinned: Boolean,
    @SerialName("subject") val title: String,
    val author: User,
    val timeCreate: TimeInfo,
    /** May contain a restriction message or public preview. Consult [contentVisible] before rendering. */
    @SerialName("message") val contentHtml: String,
    @SerialName("content_visible") val contentVisible: Boolean,
    @SerialName("content_state") val contentState: ContentState,
    val deleted: Boolean,
    @SerialName("is_hot") val isHot: Boolean,
    val invisible: Int,
    val permissions: PostPermissions,
    val attachments: List<Attachment>,
    @SerialName("image_ids") val imageIds: List<AttachmentId>,
    @SerialName("attachment_ids") val attachmentIds: List<AttachmentId>,
    val comments: List<PostComment>,
    @SerialName("comment_count") val commentCount: Int,
    @SerialName("comment_summary") val commentSummaryHtml: String?,
    val rateBlock: RateBlock,
    val tags: Tags,
    val support: Int,
    val against: Int,
    val debate: PostDebate,
) {
    override fun toString() = "Post(tid=$tid, pid=$pid)"
}

/** Preserve unknown plugin states without interpreting them as visible. */
@Serializable
@JvmInline
value class ContentState(val value: String) {
    companion object {
        val Visible = ContentState("visible")
        val Deleted = ContentState("deleted")
        val Banned = ContentState("banned")
        val SingleBanned = ContentState("single_banned")
        val HiddenReply = ContentState("hidden_reply")
        val PaidThread = ContentState("paid_thread")
        val PasswordLocked = ContentState("password_locked")
    }
}

@Serializable
data class PostPermissions(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_reply") val canReply: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_comment") val canComment: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_rate") val canRate: Boolean,
    /** Only an explicit grant enables editing, including for anonymous authors. */
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_edit") val canEdit: Boolean? = null,
    /** An editor may lack access to the author's private source and settings. */
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_get_edit_form") val canGetEditForm: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_append") val canAppend: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_postreview") val canPostReview: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_select_bestanswer") val canSelectBestAnswer: Boolean? = null,
)

@Serializable
data class PostDebate(val stand: Int, val voters: Int)

@Serializable
data class PostComment(
    val id: PostCommentId,
    val pid: PostId,
    val tid: ThreadId,
    val author: User,
    @SerialName("comment") val contentHtml: String,
    val timeCreate: TimeInfo,
) {
    override fun toString() = "PostComment(id=$id)"
}
