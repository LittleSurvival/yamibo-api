package io.github.littlesurvival.rest.home.space.favorite

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.FavoritePage
import io.github.littlesurvival.dto.query.FavoriteQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.favoritePageSerializer
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Native home.php?mod=space&do=favorite endpoint. */
class FavoriteApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "favorite")

    suspend fun get(query: FavoriteQuery): YamiboResult<FavoritePage> =
        transport.get(endpoint, favoritePageSerializer, Parameters.build {
            append("type", query.type.value)
            page(query.page)
        })
}
