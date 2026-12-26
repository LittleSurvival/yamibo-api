package io.github.littlesurvival.dto.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Discuz display text and Unix seconds. A missing timestamp and a server value of zero stay distinct. */
@Serializable
data class TimeInfo(
    @SerialName("datetime") val text: String,
    @SerialName("timestamp") val epoch: Long? = null,
)
