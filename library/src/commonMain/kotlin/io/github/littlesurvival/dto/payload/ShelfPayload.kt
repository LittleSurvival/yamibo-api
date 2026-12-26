package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId

/** The exact JSON persisted before the first request. Retrying must not re-encode the batch. */
data class ShelfMutationPayload(val formHash: FormHash, val batch: String)

data class ShelfRefreshPayload(
    val formHash: FormHash,
    val expectedUid: UserId,
    val epoch: String,
    val baseRev: String,
    val afterTid: ThreadId? = null,
)

data class ShelfResetPayload(val formHash: FormHash, val expectedUid: UserId, val epoch: String, val baseRev: String)

data class ShelfBatch(
    val expectedUid: UserId,
    val epoch: String,
    val deviceId: String,
    val seq: String,
    val baseRev: String,
    val ops: List<ShelfOperation>,
) {
    init { require(ops.size in 1..100) }
}
