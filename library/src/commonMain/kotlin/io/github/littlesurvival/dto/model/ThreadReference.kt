package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ThreadReference(
    val fid: ForumId,
    val tid: ThreadId,
    @SerialName("subject") val title: String,
    val url: String,
)
