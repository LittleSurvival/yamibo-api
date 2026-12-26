package io.github.littlesurvival.rest.home.space.profile

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ProfilePage
import io.github.littlesurvival.dto.query.ProfileQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.profilePageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=profile endpoint. */
class ProfileApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "profile")

    suspend fun get(query: ProfileQuery = ProfileQuery()): YamiboResult<ProfilePage> =
        transport.get(endpoint, profilePageSerializer, Parameters.build { id("uid", query.userId?.value) })
}
