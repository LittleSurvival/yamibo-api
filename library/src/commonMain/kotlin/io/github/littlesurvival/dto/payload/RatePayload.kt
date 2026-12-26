package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.CreditId
import io.github.littlesurvival.dto.value.FormHash

data class CreditScore(val creditId: CreditId, val score: Int)

data class RatePayload(
    val formHash: FormHash,
    val scores: List<CreditScore>,
    val reason: String = "",
    val notifyAuthor: Boolean = false,
) {
    init {
        require(formHash.value.isNotBlank() && scores.isNotEmpty())
        require(scores.all { it.score != 0 })
        require(scores.map { it.creditId }.distinct().size == scores.size)
    }
}
