package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class FavoritePayload(val formHash: FormHash, val description: String = "") {
    init { require(formHash.value.isNotBlank()) }

    override fun toString(): String = "FavoritePayload(****)"
}

/** Pass an empty string explicitly to remove a description. Native rendering accepts BBCode. */
data class EditFavoritePayload(val formHash: FormHash, val description: String) {
    init {
        require(formHash.value.isNotBlank())
        require(description.isEmpty() || description.isNotBlank()) { "Use an empty string to clear the description" }
        require('\u0000' !in description && description.encodeToByteArray().size <= 65535)
    }

    override fun toString(): String = "EditFavoritePayload(****)"
}

data class DeleteFavoritePayload(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }
