package io.github.littlesurvival.rest.home.space.favorite

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.model.*
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=favorite endpoint. */
class FavoriteApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "favorite")

    suspend fun get(type: FavoriteType, page: Int = 1): YamiboResult<FavoriteResponse> =
        transport.get(endpoint, FavoriteResponse.serializer(), Parameters.build { append("type", type.value); page(page) })
}

enum class FavoriteType(internal val value: String) { Thread("thread"), Forum("forum"), Group("group"), Blog("blog"), Album("album") }
