package io.github.littlesurvival.rest.forum.misc.viewratings

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.RatingPage
import io.github.littlesurvival.dto.query.RateQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.ratingPageSerializer
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

class ViewRatingsApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: RateQuery): YamiboResult<RatingPage> =
        transport.get(route("forum", "mod" to "misc", "action" to "viewratings"), ratingPageSerializer, query.parameters())
}
