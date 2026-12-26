package io.github.littlesurvival.rest.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Identifiers are specific to each operation; native optional values are not used as success evidence. */
@Serializable
data class MutationResponse<T>(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    val identifiers: T,
)
