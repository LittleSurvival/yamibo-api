package io.github.littlesurvival.rest.home.spacecp.favorite

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.payload.DeleteFavoritePayload
import io.github.littlesurvival.dto.payload.EditFavoritePayload
import io.github.littlesurvival.dto.payload.FavoritePayload
import io.github.littlesurvival.dto.query.AddFavoriteQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteQuery
import io.github.littlesurvival.dto.query.DeleteFavoriteTargetQuery
import io.github.littlesurvival.dto.query.EditFavoriteQuery
import io.github.littlesurvival.dto.response.FavoriteResponse
import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.favoriteSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

class FavoriteMutationApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: AddFavoriteQuery, payload: FavoritePayload): YamiboResult<FavoriteResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite"), favoriteSerializer, Parameters.build {
            target(query.target)
            id("spaceuid", query.spaceUserId?.value)
        }, Parameters.build {
            append("formhash", payload.formHash.value)
            append("favoritesubmit", "true")
            append("description", payload.description)
        }).checked(target = query.target)

    suspend fun post(query: EditFavoriteQuery, payload: EditFavoritePayload): YamiboResult<FavoriteResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite", "op" to "edit"), favoriteSerializer,
            Parameters.build { id("favid", query.favoriteId.value) }, Parameters.build {
                append("formhash", payload.formHash.value)
                append("editsubmit", "1")
                append("description", payload.description)
            }).checked(favoriteId = query.favoriteId, edit = true)

    suspend fun post(query: DeleteFavoriteQuery, payload: DeleteFavoritePayload): YamiboResult<FavoriteResponse> =
        delete(Parameters.build { id("favid", query.favoriteId.value) }, payload)
            .checked(favoriteId = query.favoriteId)

    suspend fun post(query: DeleteFavoriteTargetQuery, payload: DeleteFavoritePayload): YamiboResult<FavoriteResponse> =
        delete(Parameters.build { target(query.target) }, payload)
            .checked(target = query.target)

    private suspend fun delete(query: Parameters, payload: DeleteFavoritePayload): YamiboResult<FavoriteResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite", "op" to "delete"), favoriteSerializer,
            query, Parameters.build {
                append("formhash", payload.formHash.value)
                append("deletesubmit", "true")
            })

    // Discuz echoes op only for edits. Native add/delete echo the row or the typed object.
    private fun YamiboResult<FavoriteResponse>.checked(
        target: FavoriteTarget.Writable? = null,
        favoriteId: FavoriteId? = null,
        edit: Boolean = false,
    ): YamiboResult<FavoriteResponse> = flatMapSuccess { result ->
        if (result.operation == "favorite" && result.op == (if (edit) "edit" else null) &&
            (target == null || result.target == target) && (favoriteId == null || result.favoriteId == favoriteId)) {
            YamiboResult.Success(result)
        } else {
            YamiboResult.Failure("Unexpected favorite operation or target. Refresh the list.")
        }
    }

    private fun ParametersBuilder.target(target: FavoriteTarget.Writable) {
        val (type, targetId) = when (target) {
            is FavoriteTarget.Thread -> "thread" to target.id.value
            is FavoriteTarget.Forum -> "forum" to target.id.value
            is FavoriteTarget.Group -> "group" to target.id.value
            is FavoriteTarget.Blog -> "blog" to target.id.value
            is FavoriteTarget.Album -> "album" to target.id.value
            is FavoriteTarget.Article -> "article" to target.id.value
        }
        append("type", type)
        id("id", targetId)
    }
}
