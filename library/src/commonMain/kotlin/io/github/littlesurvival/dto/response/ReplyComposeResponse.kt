package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PostAttachments
import io.github.littlesurvival.dto.model.PostCaptcha
import io.github.littlesurvival.dto.model.PostEditor
import io.github.littlesurvival.dto.model.ThreadReference
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.PostId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReplyComposeResponse(
    val viewer: Viewer,
    val thread: ThreadReference,
    val limits: ReplyLimits,
    val editor: PostEditor,
    val attachments: PostAttachments,
    val captcha: PostCaptcha,
    val quote: ReplyQuote?,
    @SerialName("formhash") val formHash: FormHash,
) {
    override fun toString(): String = "ReplyComposeResponse(****)"
}

@Serializable
data class ReplyLimits(@SerialName("min_post") val minPost: Int, @SerialName("max_post") val maxPost: Int)

@Serializable
data class ReplyQuote(val pid: PostId, val bbcode: String, val html: String, @SerialName("author") val authorName: String) {
    override fun toString(): String = "ReplyQuote(pid=$pid)"
}
