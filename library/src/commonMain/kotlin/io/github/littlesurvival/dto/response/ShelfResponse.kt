package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShelfSessionResponse(val uid: UserId, @SerialName("formhash") val formHash: FormHash)

@Serializable
data class ShelfReceipt(
    val uid: UserId,
    val epoch: String,
    @SerialName("device_id") val deviceId: String,
    val seq: String,
    @SerialName("committed_rev") val committedRev: String,
)

@Serializable
data class ShelfResetResponse(
    val uid: UserId,
    val epoch: String,
    @SerialName("committed_rev") val committedRev: String,
    @SerialName("imported_count") val importedCount: Long,
    @SerialName("next_reset_at_ms") val nextResetAtMs: Long,
)

@Serializable
data class ShelfRefreshResponse(
    val uid: UserId,
    val epoch: String,
    @SerialName("committed_rev") val committedRev: String,
    val checked: Int,
    val updated: Int,
    val skipped: Int,
    @SerialName("next_tid") val nextTid: ThreadId?,
)
