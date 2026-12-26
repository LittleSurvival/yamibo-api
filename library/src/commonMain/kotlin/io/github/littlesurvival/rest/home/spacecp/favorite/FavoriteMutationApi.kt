package io.github.littlesurvival.rest.home.spacecp.favorite

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.payload.DeleteFavoritePayload
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteQuery
import io.github.littlesurvival.dto.response.FavoriteResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.favoriteSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class FavoriteMutationApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: AddFavoriteQuery, payload: FavoritePayload): YamiboResult<FavoriteResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite"), favoriteSerializer, Parameters.build {
            when (val target = query.target) {
                is FavoriteTarget.Thread -> {
                    append("type", "thread")
                    id("id", target.id.value)
                }
                is FavoriteTarget.Forum -> {
                    append("type", "forum")
                    id("id", target.id.value)
                }
            }
        }, Parameters.build {
            append("formhash", payload.formHash.value)
            append("favoritesubmit", "true")
            append("description", payload.description)
        })

    suspend fun post(query: DeleteFavoriteQuery, payload: DeleteFavoritePayload): YamiboResult<FavoriteResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite", "op" to "delete"), favoriteSerializer,
            Parameters.build { id("favid", query.favoriteId.value) }, Parameters.build {
                append("formhash", payload.formHash.value)
                append("deletesubmit", "true")
            })
}
