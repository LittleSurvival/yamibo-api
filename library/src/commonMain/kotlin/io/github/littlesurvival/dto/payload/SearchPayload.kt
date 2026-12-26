package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId

data class SearchPayload(val formHash: FormHash, val query: String, val forumId: ForumId? = null) {
    init { require(formHash.value.isNotBlank() && query.isNotBlank()) }
}
