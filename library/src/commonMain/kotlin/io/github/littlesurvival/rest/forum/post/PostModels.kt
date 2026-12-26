package io.github.littlesurvival.rest.forum.post

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.model.RestViewer
import io.ktor.http.ParametersBuilder
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Captcha and security question may both be required by the same compose response. */
data class PostVerification(val captcha: CaptchaAnswer? = null, val question: SecurityAnswer? = null)
data class CaptchaAnswer(val hash: String, val answer: String) {
    init { require(hash.isNotBlank() && answer.isNotBlank()) }
}
data class SecurityAnswer(val hash: String, val answer: String) {
    init { require(hash.isNotBlank() && answer.isNotBlank()) }
}

internal fun ParametersBuilder.verification(verification: PostVerification) {
    verification.captcha?.let {
        append("seccodehash", it.hash)
        append("seccodeverify", it.answer)
    }
    verification.question?.let {
        append("secqaahash", it.hash)
        append("secanswer", it.answer)
    }
}

@Serializable
data class PostMutationResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val moderated: Boolean,
    val fid: ForumId,
    val tid: ThreadId,
    /** Native moderation can return zero until a post identifier is available. */
    val pid: PostId,
    val url: String,
)

@Serializable
data class PostCaptcha(
    val seccode: Boolean,
    val secqaa: Boolean,
    val seccodehash: String,
    val secqaahash: String,
    @SerialName("seccode_url") val seccodeUrl: String,
    @SerialName("secqaa_question") val question: String,
)

@Serializable
data class PostEditor(val allowbbcode: Boolean, val allowsmilies: Boolean, val allowimgcode: Boolean, val allowhtml: Boolean)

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
data class UnusedAttachment(val aid: AttachmentId, val filename: String, val ext: String, val filesize: Long, @SerialName("is_image") val isImage: Boolean)

@Serializable
data class ReplyComposeResponse(
    val viewer: RestViewer,
    val thread: ReplyThread,
    val limits: ReplyLimits,
    val editor: PostEditor,
    val attachments: PostAttachments,
    val captcha: PostCaptcha,
    val quote: ReplyQuote?,
    @SerialName("formhash") val formHash: FormHash,
)

@Serializable
data class ReplyThread(val fid: ForumId, val tid: ThreadId, val subject: String, val url: String)
@Serializable
data class ReplyLimits(@SerialName("min_post") val minPost: Int, @SerialName("max_post") val maxPost: Int)
@Serializable
data class ReplyQuote(val pid: PostId, val bbcode: String, val html: String, val author: String)
