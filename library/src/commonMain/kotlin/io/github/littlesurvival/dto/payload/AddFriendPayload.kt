package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.value.FormHash

data class AddFriendPayload(
    val formHash: FormHash,
    val note: String = "",
    val groupId: Int = 0,
    val submitField: FriendSubmitField = FriendSubmitField.Request,
) {
    init { require(formHash.value.isNotBlank() && groupId in 0..65535) }

    override fun toString(): String = "AddFriendPayload(****)"
}
