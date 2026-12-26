package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash

data class FavoritePayload(val formHash: FormHash, val description: String = "") {
    init { require(formHash.value.isNotBlank()) }
}

data class DeleteFavoritePayload(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }
