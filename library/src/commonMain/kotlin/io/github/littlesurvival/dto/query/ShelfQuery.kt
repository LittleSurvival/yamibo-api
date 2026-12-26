package io.github.littlesurvival.dto.query

data class ShelfSnapshotQuery(val limit: Int? = null, val pageToken: String? = null) {
    init { require(limit == null || limit in 1..200) }
}

sealed interface ShelfChangesQuery {
    data class Since(val epoch: String, val since: String, val limit: Int? = null) : ShelfChangesQuery {
        init { require(limit == null || limit in 1..200) }
    }

    data class Next(val pageToken: String) : ShelfChangesQuery
}
