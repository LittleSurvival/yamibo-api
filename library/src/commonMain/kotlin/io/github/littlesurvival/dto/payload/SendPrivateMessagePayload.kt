package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class SendPrivateMessagePayload(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }

    override fun toString() = "SendPrivateMessagePayload(****)"
}
