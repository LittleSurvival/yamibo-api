package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PostAttachments
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.model.PostEditor
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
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
    @SerialName("allow_post_tag") val allowPostTag: Boolean? = null,
)

@Serializable
data class ComposeForum(val fid: ForumId, val name: String, val url: String)

@Serializable
data class ThreadModes(val normal: ThreadMode, val poll: ThreadMode)

@Serializable
data class ThreadMode(val special: Int, val allowed: Boolean, val reason: String?)

@Serializable
data class ComposeThreadType(
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    val name: String,
    @SerialName("moderator_only") val moderatorOnly: Boolean,
)

@Serializable
data class ReadPermission(@SerialName("allow_set") val allowSet: Boolean, val options: List<ReadPermissionOption>)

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
