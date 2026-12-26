package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class User(
    val uid: UserId,
    @SerialName("username") val name: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("profile_url") val profileUrl: String? = null,
    val anonymous: Boolean? = null,
)
