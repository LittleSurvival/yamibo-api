package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Supply the editor source as [message] and include [subject] when editing the first post. */
data class EditPostPayload(val formHash: FormHash, val message: String, val subject: String? = null) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
