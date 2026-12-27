package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostCommentFormResponse(
    val viewer: Viewer,
    val tid: ThreadId,
    val pid: PostId,
    val author: User,
    @SerialName("can_submit") val canSubmit: Boolean,
    val fid: ForumId? = null,
    @SerialName("comment_length") val commentLength: Int? = null,
    @SerialName("comment_items") val commentItems: List<String>? = null,
    @SerialName("comment_firstpost") val commentFirstPost: Boolean? = null,
    @SerialName("formhash") val formHash: FormHash? = null,
)
