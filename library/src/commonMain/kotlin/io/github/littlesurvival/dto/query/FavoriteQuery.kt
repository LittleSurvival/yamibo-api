package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.value.FavoriteId
import io.github.littlesurvival.dto.value.UserId

data class FavoriteQuery(val type: FavoriteType, val page: Int = 1)

/** Only blogs and named albums require the owner's [spaceUserId], even for one's own space. */
data class AddFavoriteQuery(val target: FavoriteTarget.Writable, val spaceUserId: UserId? = null) {
    init {
        val requiresOwner = target is FavoriteTarget.Blog || target is FavoriteTarget.Album
        require(requiresOwner == (spaceUserId != null)) { "Only blog and album favorites require their owner's user ID" }
        require(spaceUserId == null || spaceUserId.value > 0)
    }
}

data class EditFavoriteQuery(val favoriteId: FavoriteId) {
    init { require(favoriteId.value in 1..16_777_215) }
}

data class DeleteFavoriteQuery(val favoriteId: FavoriteId)

/** Delete only this account's favorite by object type and ID, without a favorite ID or space owner. */
data class DeleteFavoriteTargetQuery(val target: FavoriteTarget.Writable)
