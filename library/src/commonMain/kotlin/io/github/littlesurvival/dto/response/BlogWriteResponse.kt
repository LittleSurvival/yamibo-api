package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogWriteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    /** A successful create may have no blog ID. */
    @SerialName("blogid") val blogId: BlogId? = null,
    @SerialName("op") val action: String? = null,
)
