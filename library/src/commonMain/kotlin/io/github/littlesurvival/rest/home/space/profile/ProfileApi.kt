package io.github.littlesurvival.rest.home.space.profile

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=profile endpoint. */
class ProfileApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "profile")

    suspend fun get(userId: UserId? = null): YamiboResult<ProfileResponse> =
        transport.get(endpoint, ProfileResponse.serializer(), Parameters.build { id("uid", userId?.value) })
}
