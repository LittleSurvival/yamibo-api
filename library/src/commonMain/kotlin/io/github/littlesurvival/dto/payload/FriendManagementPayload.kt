package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

/** Decline, remove and unblock take no editable fields. Each requires an explicit method. */
data class FriendActionPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}

data class ChangeFriendGroupPayload(val formHash: FormHash, val groupId: Int) {
    init { require(formHash.value.isNotBlank() && groupId in 0..65535) }
}

/** Send an empty string to clear the saved note. Never trim nonempty input into a clear. */
data class EditFriendNotePayload(val formHash: FormHash, val note: String) {
    init { require(formHash.value.isNotBlank() && (note.isEmpty() || note.isNotBlank())) }

    override fun toString(): String = "EditFriendNotePayload(****)"
}

data class BlockUserPayload(val formHash: FormHash, val username: String) {
    init { require(formHash.value.isNotBlank() && username.isNotBlank()) }

    override fun toString(): String = "BlockUserPayload(****)"
}
