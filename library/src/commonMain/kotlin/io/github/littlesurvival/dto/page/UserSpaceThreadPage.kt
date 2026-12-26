package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.ThreadSummary
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserSpaceThreadPage(
    val viewer: Viewer,
    val user: User,
    val type: String,
    val pagination: ListPagination,
    val threads: List<ThreadSummary>,
    val replies: List<SpaceReplyGroup>,
)

@Serializable
data class SpaceReplyGroup(val thread: ThreadSummary, val posts: List<SpaceReply>)

@Serializable
data class SpaceReply(
    val pid: PostId,
    val tid: ThreadId,
    val url: String,
    @SerialName("message_preview") val messagePreview: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
)
