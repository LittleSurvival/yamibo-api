package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.response.ProfileWriteResponse

/** The mutation has top-level updated/pending lists. Only the optional group lives in identifiers. */
internal val profileWriteSerializer = ProfileWriteResponse.serializer().mapping {
    val identifiers = required("identifiers").phpMap()
    edit { identifiers["op"]?.let { put("op", it) } }
}
