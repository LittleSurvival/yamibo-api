package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.FormHash

/** Discuz receives the exact input, including spaces and leading zeroes. */
class BlogPasswordPayload(val formHash: FormHash, val blogId: BlogId, val password: String) {
    init {
        require(formHash.value.isNotBlank() && blogId.value in 1..16_777_215)
        require(password.isValidSpacePassword()) { "Expected 1 to 10 password characters" }
    }
}
