package io.github.littlesurvival.rest.forum.misc.viewratings

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.misc.RateQuery
import io.github.littlesurvival.rest.forum.misc.RatingLogResponse
import io.github.littlesurvival.rest.forum.misc.rate.parameters
import io.github.littlesurvival.rest.route

class ViewRatingsApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: RateQuery): YamiboResult<RatingLogResponse> =
        transport.get(route("forum", "mod" to "misc", "action" to "viewratings"), RatingLogResponse.serializer(), query.parameters())
}
