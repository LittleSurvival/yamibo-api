package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class ReplyPayload(
    val formHash: FormHash,
    val message: String,
    val useSignature: Boolean = false,
    val verification: PostVerification? = null,
    val bbCodeOff: Boolean? = null,
    val smileyOff: Boolean? = null,
    val parseUrlOff: Boolean? = null,
    val isAnonymous: Boolean? = null,
    val attachments: PostAttachmentChanges? = null,
) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }

    override fun toString(): String = "ReplyPayload(****)"
}

data class PostCommentPayload(
    val formHash: FormHash,
    val message: String,
    val verification: PostVerification? = null,
) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }

    override fun toString(): String = "PostCommentPayload(****)"
}
