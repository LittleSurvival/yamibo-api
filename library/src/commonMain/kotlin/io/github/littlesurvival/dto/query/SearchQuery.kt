package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.SearchId

data class SearchQuery(val searchId: SearchId, val page: Int = 1)
