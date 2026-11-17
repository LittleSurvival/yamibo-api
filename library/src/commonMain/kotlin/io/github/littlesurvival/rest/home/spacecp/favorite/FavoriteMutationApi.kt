package io.github.littlesurvival.rest.home.spacecp.favorite

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.Serializable

class FavoriteMutationApi internal constructor(private val transport: RestTransport) {
    suspend fun post(target: FavoriteTarget, request: AddFavoriteRequest): YamiboResult<MutationResponse<FavoriteIdentifiers>> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite"), serializer, Parameters.build {
            when (target) {
                is FavoriteTarget.Thread -> { append("type", "thread"); id("id", target.id.value) }
                is FavoriteTarget.Forum -> { append("type", "forum"); id("id", target.id.value) }
            }
        }, Parameters.build {
            append("formhash", request.formHash.value)
            append("favoritesubmit", "true")
            append("description", request.description)
        })

    suspend fun post(query: DeleteFavoriteQuery, request: DeleteFavoriteRequest): YamiboResult<MutationResponse<FavoriteIdentifiers>> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "favorite", "op" to "delete"), serializer,
            Parameters.build { id("favid", query.favoriteId.value) }, Parameters.build {
                append("formhash", request.formHash.value)
                append("deletesubmit", "true")
            })

    private val serializer = MutationResponse.serializer(FavoriteIdentifiers.serializer())
}

sealed interface FavoriteTarget {
    data class Thread(val id: ThreadId) : FavoriteTarget
    data class Forum(val id: ForumId) : FavoriteTarget
}
data class AddFavoriteRequest(val formHash: FormHash, val description: String = "") {
    init { require(formHash.value.isNotBlank()) }
}
data class DeleteFavoriteQuery(val favoriteId: FavoriteId)
data class DeleteFavoriteRequest(val formHash: FormHash) { init { require(formHash.value.isNotBlank()) } }
@Serializable
data class FavoriteIdentifiers(val favid: FavoriteId? = null, val id: Int? = null, val type: String? = null, val op: String? = null)
