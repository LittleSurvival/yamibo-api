package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.PostAttachments
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.model.PostEditor
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadSortId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NewThreadComposeResponse(
    val viewer: Viewer,
    val forum: ComposeForum,
    val special: Int,
    val modes: ThreadModes,
    @SerialName("threadtype_required") val threadTypeRequired: Boolean,
    @SerialName("threadtypes") val threadTypes: List<ComposeThreadType>,
    @SerialName("readperm") val readPermission: ReadPermission,
    val limits: ThreadLimits,
    val poll: PollLimits,
    val editor: PostEditor,
    val attachments: PostAttachments,
    val captcha: PostCaptcha,
    @SerialName("formhash") val formHash: FormHash,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allow_post_tag") val allowPostTag: Boolean? = null,
    @SerialName("threadsort_required") val threadSortRequired: Boolean? = null,
    @SerialName("threadsorts") val threadSorts: List<ComposeThreadSort>? = null,
    val draft: DraftLimits? = null,
) {
    override fun toString(): String = "NewThreadComposeResponse(****)"
}

@Serializable
data class ComposeForum(val fid: ForumId, val name: String, val url: String)

@Serializable
data class ThreadModes(
    val normal: ThreadMode,
    val poll: ThreadMode,
    val sorted: SortedThreadMode? = null,
)

@Serializable
data class ThreadMode(
    val special: Int,
    @Serializable(with = RequiredPermissionFlag::class) val allowed: Boolean,
    val reason: String?,
)

/** A forum can require classification and disable ordinary posting without a sort. */
@Serializable
data class SortedThreadMode(
    val special: Int,
    @Serializable(with = PermissionFlag::class) val allowed: Boolean? = null,
    val reason: String? = null,
)

@Serializable
data class DraftLimits(
    @Serializable(with = PermissionFlag::class)
    @SerialName("allow_save") val allowSave: Boolean? = null,
    /** Zero means unlimited. */
    @SerialName("max_count") val maxCount: Int? = null,
)

@Serializable
data class ComposeThreadSort(
    @SerialName("sortid") val sortId: ThreadSortId,
    val name: String,
    @Serializable(with = PermissionFlag::class) val supported: Boolean? = null,
    val fields: List<ThreadSortField>,
)

@Serializable
data class ThreadSortField(
    val identifier: String,
    val title: String,
    val type: String,
    val required: Boolean,
    @SerialName("max_bytes") val maxBytes: Int,
    val min: Long?,
    val max: Long?,
    val choices: List<ThreadSortChoice>,
)

@Serializable
data class ThreadSortChoice(val value: String, val label: String)

@Serializable
data class ComposeThreadType(
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    val name: String,
    @SerialName("moderator_only") val moderatorOnly: Boolean,
)

@Serializable
data class ReadPermission(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("allow_set") val allowSet: Boolean,
    val options: List<ReadPermissionOption>,
)

@Serializable
data class ReadPermissionOption(@SerialName("readaccess") val readAccess: Int, val groups: List<ReadPermissionGroup>)

@Serializable
data class ReadPermissionGroup(@SerialName("groupid") val groupId: Int, val name: String)

@Serializable
data class ThreadLimits(
    @SerialName("min_subject") val minSubject: Int,
    @SerialName("max_subject") val maxSubject: Int,
    @SerialName("min_post") val minPost: Int,
    @SerialName("max_post") val maxPost: Int,
    @SerialName("max_poll_options") val maxPollOptions: Int,
)

@Serializable
data class PollLimits(
    @SerialName("min_options") val minOptions: Int,
    @SerialName("max_options") val maxOptions: Int,
    @SerialName("max_choices") val maxChoices: Int,
    @SerialName("expiration_unit") val expirationUnit: String,
    @SerialName("max_expiration") val maxExpiration: Int,
    @SerialName("supports_images") val supportsImages: Boolean,
)
