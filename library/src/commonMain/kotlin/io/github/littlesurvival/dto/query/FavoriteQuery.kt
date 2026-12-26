package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.model.FavoriteType
import io.github.littlesurvival.dto.value.FavoriteId

data class FavoriteQuery(val type: FavoriteType, val page: Int = 1)

data class AddFavoriteQuery(val target: FavoriteTarget.Writable)

data class DeleteFavoriteQuery(val favoriteId: FavoriteId)
