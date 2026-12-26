package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SessionResponse(
    val user: User?,
    @SerialName("formhash") val formHash: FormHash?,
    val unread: UnreadFlags,
)

@Serializable
data class UnreadFlags(val pm: Boolean, val notice: Boolean)
