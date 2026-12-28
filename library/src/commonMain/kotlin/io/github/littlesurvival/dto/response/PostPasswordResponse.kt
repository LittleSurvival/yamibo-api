package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.Serializable

@Serializable
data class PostPasswordResponse(
    val operation: String,
    val tid: ThreadId,
    val pid: PostId,
    @Serializable(with = RequiredPermissionFlag::class)
    val unlocked: Boolean,
)
