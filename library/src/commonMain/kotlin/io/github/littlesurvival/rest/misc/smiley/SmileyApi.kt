package io.github.littlesurvival.rest.misc.smiley

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.response.SmileyResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route

/** Members can read the catalogue independently of a particular editor's allowSmilies flag. */
class SmileyApi internal constructor(private val transport: RestTransport) {
    suspend fun get(): YamiboResult<SmileyResponse> =
        transport.get(route("misc", "mod" to "smiley"), SmileyResponse.serializer())
}
