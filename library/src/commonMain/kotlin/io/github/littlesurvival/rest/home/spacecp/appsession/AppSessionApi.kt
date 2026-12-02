package io.github.littlesurvival.rest.home.spacecp.appsession

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Reads the existing Cookie session and its unread flags without marking anything read. */
class AppSessionApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "appsession")

    suspend fun get(): YamiboResult<AppSessionResponse> =
        transport.get(endpoint, AppSessionResponse.serializer())
}

@Serializable
data class AppSessionResponse(
    val user: AppSessionUser?,
    @SerialName("formhash") val formHash: FormHash?,
    val unread: AppSessionUnread,
)

@Serializable
data class AppSessionUser(val uid: UserId, val username: String)

@Serializable
data class AppSessionUnread(val pm: Boolean, val notice: Boolean)
