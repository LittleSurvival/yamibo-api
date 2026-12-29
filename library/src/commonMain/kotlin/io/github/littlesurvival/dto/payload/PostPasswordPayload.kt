package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Leading and trailing spaces are significant. */
class PostPasswordPayload(val formHash: FormHash, val password: String) {
    init { require(formHash.value.isNotBlank() && password.isNotEmpty()) }
}
