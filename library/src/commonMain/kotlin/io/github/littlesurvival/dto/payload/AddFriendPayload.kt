package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class AddFriendPayload(val formHash: FormHash, val note: String = "", val groupId: Int = 0) {
    init { require(formHash.value.isNotBlank() && groupId >= 0) }
}
