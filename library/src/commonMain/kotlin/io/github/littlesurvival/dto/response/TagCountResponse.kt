package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.TagId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Counts tag associations across all types. Visibility filters can reduce the returned lists. */
@Serializable
data class TagCountResponse(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val view: String,
    @SerialName("tag_id") val tagId: TagId,
    val count: Int,
) {
    init { require(view == "countitem" && tagId.value > 0 && count >= 0) }
}
