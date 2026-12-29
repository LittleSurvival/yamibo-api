package io.github.littlesurvival.dto.response

/** Private binary response. [range] is the actual inclusive slice for a partial download. */
class ForumFileResponse internal constructor(
    val contentType: String,
    val bytes: ByteArray,
    val totalSize: Long,
    val range: LongRange?,
)
