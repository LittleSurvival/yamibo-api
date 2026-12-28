package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.TagValue
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ThreadTagsResponse(
    val operation: String,
    @SerialName("tid") val threadId: ThreadId,
    @SerialName("current_tags") val currentTags: List<TagValue>,
    @SerialName("recent_tags") val recentTags: List<TagValue>,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_manage") val canManage: Boolean? = null,
) {
    init { require(operation == "manage") }
    override fun toString() = "ThreadTagsResponse(threadId=$threadId)"
}

/** The stored names in server order, after Discuz filtering and its five-tag limit. */
@Serializable
data class SetThreadTagsResponse(
    val operation: String,
    @SerialName("tid") val threadId: ThreadId,
    val tags: List<String>,
) {
    init { require(operation == "set") }
    override fun toString() = "SetThreadTagsResponse(threadId=$threadId)"
}
