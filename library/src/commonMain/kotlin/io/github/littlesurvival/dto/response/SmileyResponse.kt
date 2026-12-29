package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.SmileyCategoryId
import io.github.littlesurvival.dto.value.SmileyId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Server display order is significant. Several items may share the same literal code. */
@Serializable
data class SmileyResponse(val categories: List<SmileyCategory>)

@Serializable
data class SmileyCategory(val id: SmileyCategoryId, val name: String, val items: List<SmileyItem>)

@Serializable
data class SmileyItem(
    val id: SmileyId,
    val code: String,
    /** Static assets may be hosted off-site. Never send forum credentials to that host. */
    @SerialName("image_url") val imageUrl: String,
)
