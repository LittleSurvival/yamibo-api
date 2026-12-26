package io.github.littlesurvival.rest.home.spacecp.appsession

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.response.SessionResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route

/** Reads the existing Cookie session and its unread flags without marking anything read. */
class AppSessionApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "appsession")

    suspend fun get(): YamiboResult<SessionResponse> =
        transport.get(endpoint, SessionResponse.serializer())
}
