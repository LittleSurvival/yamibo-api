package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.PostAttachments
import io.github.littlesurvival.dto.model.PostEditor
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.ThreadSortId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Private, session-bound author form. Submit only the changes accepted by EditPostPayload. */
@Serializable
data class EditPostComposeResponse(
    val view: String,
    val operation: String,
    val viewer: Viewer,
    val thread: EditThreadSettings,
    val post: EditPostSource,
    val poll: EditPoll?,
    val limits: ReplyLimits,
    val editor: PostEditor,
    val attachments: PostAttachments,
    @SerialName("formhash") val formHash: FormHash,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
) {
    init { require(view == "post_compose" && operation == "edit" && formHash.value.isNotBlank()) }

    override fun toString(): String = "EditPostComposeResponse(****)"
}

@Serializable
data class EditThreadSettings(
    val fid: ForumId,
    val tid: ThreadId,
    /** Thread display value. The editable title is EditPostSource.subject. */
    val subject: String,
    val special: Int,
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    @SerialName("sortid") val sortId: ThreadSortId,
    @SerialName("readperm") val readPermission: Int,
    val price: Int,
    @SerialName("hiddenreplies") val hiddenReplies: Boolean,
    @SerialName("ordertype") val orderType: Int,
    @SerialName("allownoticeauthor") val allowNoticeAuthor: Boolean,
    val tags: List<String>,
) {
    override fun toString() = "EditThreadSettings(tid=$tid)"
}

@Serializable
data class EditPostSource(
    val pid: PostId,
    @SerialName("first") val isFirst: Boolean,
    val subject: String,
    val message: String,
    @SerialName("isanonymous") val isAnonymous: Boolean,
    @SerialName("usesig") val useSignature: Boolean,
    @SerialName("htmlon") val htmlOn: Boolean,
    @SerialName("parseurloff") val parseUrlOff: Boolean,
    @SerialName("bbcodeoff") val bbCodeOff: Boolean,
    @SerialName("smileyoff") val smileyOff: Boolean,
) {
    override fun toString(): String = "EditPostSource(pid=$pid)"
}

/** Read-only text poll settings. No ballots, vote totals or submit fields. */
@Serializable
data class EditPoll(
    val multiple: Boolean,
    @SerialName("maxchoices") val maxChoices: Int,
    val visible: Boolean,
    @SerialName("overt") val publicVoters: Boolean,
    val expiration: Long,
    val options: List<EditPollOption>,
)

@Serializable
data class EditPollOption(
    @SerialName("polloptionid") val id: PollOptionId,
    @SerialName("polloption") val text: String,
    @SerialName("displayorder") val displayOrder: Int,
) {
    override fun toString() = "EditPollOption(id=$id)"
}
