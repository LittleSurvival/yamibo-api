package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Some routes omit admin or moderator status. An absent flag does not grant a permission. */
@Serializable
data class Viewer(
    val uid: UserId,
    @SerialName("username") val name: String,
    @SerialName("groupid") val groupId: Int,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("is_logged_in") val isLoggedIn: Boolean,
    @SerialName("is_moderator") val isModerator: Boolean? = null,
    @SerialName("is_admin") val isAdmin: Boolean? = null,
    @SerialName("read_access") val readAccess: Int? = null,
) {
    internal val isMember: Boolean get() = isLoggedIn && uid.value > 0
}
