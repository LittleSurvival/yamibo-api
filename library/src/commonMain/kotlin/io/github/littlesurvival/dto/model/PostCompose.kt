package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AttachmentId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostCaptcha(
    @SerialName("seccode") val requiresCaptcha: Boolean,
    @SerialName("secqaa") val requiresQuestion: Boolean,
    @SerialName("seccodehash") val captchaHash: String,
    @SerialName("secqaahash") val questionHash: String,
    @SerialName("seccode_url") val captchaUrl: String,
    @SerialName("secqaa_question") val question: String,
)

@Serializable
data class PostEditor(
    @SerialName("allowbbcode") val allowBbCode: Boolean,
    @SerialName("allowsmilies") val allowSmilies: Boolean,
    @SerialName("allowimgcode") val allowImageCode: Boolean,
    @SerialName("allowhtml") val allowHtml: Boolean,
)

@Serializable
data class PostAttachments(
    val allowed: Boolean,
    @SerialName("files_allowed") val filesAllowed: Boolean,
    @SerialName("images_allowed") val imagesAllowed: Boolean,
    val extensions: List<String>,
    @SerialName("max_size") val maxSize: Long,
    @SerialName("max_count") val maxCount: Int,
    @SerialName("upload_supported") val uploadSupported: Boolean,
    val unused: List<UnusedAttachment>,
)

@Serializable
data class UnusedAttachment(
    val aid: AttachmentId,
    val filename: String,
    val ext: String,
    @SerialName("filesize") val fileSize: Long,
    @SerialName("is_image") val isImage: Boolean,
)
