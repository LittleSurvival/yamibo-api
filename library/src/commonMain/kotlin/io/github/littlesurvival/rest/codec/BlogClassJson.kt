package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.response.BlogClassListResponse
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** The legacy GET tool nests its list one level below the viewer. */
internal val blogClassListSerializer = BlogClassListResponse.serializer().mapping {
    require(required("ac") == JsonPrimitive("class"))
    val classes = required("data").jsonObject.required("classes")
    fields("viewer").edit { put("classes", classes) }
}
