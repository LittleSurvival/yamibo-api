package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Use the edit form's BBCode text. Editing has no verification or quote fields. */
data class EditBlogCommentPayload(val formHash: FormHash, val message: String) {
    init {
        require(formHash.value.isNotBlank() && message.isNotBlank())
        validateBlogCommentSize(message)
    }

    override fun toString(): String = "EditBlogCommentPayload(****)"
}

data class DeleteBlogCommentPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}

internal fun validateBlogCommentSize(message: String) {
    require(message.length <= 65535 && message.encodeToByteArray().size <= 65535) {
        "Blog comments are limited to 65535 UTF-8 bytes"
    }
}
