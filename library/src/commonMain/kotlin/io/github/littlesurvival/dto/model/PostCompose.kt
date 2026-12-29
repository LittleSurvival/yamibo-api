package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AttachmentId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostCaptcha(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("seccode") val requiresCaptcha: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("secqaa") val requiresQuestion: Boolean,
    @SerialName("seccodehash") val captchaHash: String,
    @SerialName("secqaahash") val questionHash: String,
    @SerialName("seccode_url") val captchaUrl: String,
    @SerialName("secqaa_question") val question: String,
    @SerialName("seccodemodid") val moduleId: String? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("seccode_on_demand") val onDemand: Boolean? = null,
) {
    override fun toString() = "PostCaptcha(requiresCaptcha=$requiresCaptcha, requiresQuestion=$requiresQuestion)"
}

@Serializable
data class PostEditor(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("allowbbcode") val allowBbCode: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("allowsmilies") val allowSmilies: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("allowimgcode") val allowImageCode: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("allowhtml") val allowHtml: Boolean,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowhidecode") val allowHideCode: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowmediacode") val allowMediaCode: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowanonymous") val allowAnonymous: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowsetreadperm") val allowSetReadPermission: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allowsetattachperm") val allowSetAttachmentPermission: Boolean? = null,
    @SerialName("maxprice") val maxPrice: Int? = null,
)

@Serializable
data class PostAttachments(
    @Serializable(with = RequiredPermissionFlag::class)
    val allowed: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("files_allowed") val filesAllowed: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("images_allowed") val imagesAllowed: Boolean,
    val extensions: List<String>,
    @SerialName("max_size") val maxSize: Long,
    @SerialName("max_count") val maxCount: Int,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("upload_supported") val uploadSupported: Boolean,
    val unused: List<UnusedAttachment>,
    /** Only the author edit form enumerates the files already on this post. */
    val used: List<EditorAttachment>? = null,
    @SerialName("upload_url") val uploadUrl: String? = null,
    @SerialName("remaining_count") val remainingCount: Int? = null,
    @SerialName("remaining_bytes") val remainingBytes: Long? = null,
) {
    override fun toString() = "PostAttachments(unused=${unused.size}, used=${used?.size})"
}

@Serializable
data class UnusedAttachment(
    val aid: AttachmentId,
    val filename: String,
    val ext: String,
    @SerialName("filesize") val fileSize: Long,
    @SerialName("is_image") val isImage: Boolean,
    val description: String? = null,
    val price: Int? = null,
    @SerialName("readperm") val readPermission: Int? = null,
) {
    override fun toString() = "UnusedAttachment(aid=$aid)"
}

/** The AJAX lists include [unused]. Only the author form provides [canDelete]. */
@Serializable
data class EditorAttachment(
    val aid: AttachmentId,
    val filename: String,
    @SerialName("filesize") val fileSize: Long,
    @SerialName("is_image") val isImage: Boolean,
    val description: String? = null,
    val price: Int? = null,
    @SerialName("readperm") val readPermission: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
    val unused: Boolean? = null,
) {
    override fun toString() = "EditorAttachment(aid=$aid, unused=$unused)"
}
