package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.PollOptionId

data class VotePayload(val formHash: FormHash, val options: List<PollOptionId>) {
    init {
        require(formHash.value.isNotBlank() && options.isNotEmpty())
        require(options.all { it.value > 0 } && options.distinct().size == options.size)
    }
}
