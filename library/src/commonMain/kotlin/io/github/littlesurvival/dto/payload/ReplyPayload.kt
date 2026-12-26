package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class ReplyPayload(
    val formHash: FormHash,
    val message: String,
    val useSignature: Boolean = false,
    val verification: PostVerification? = null,
) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}

data class PostCommentPayload(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
