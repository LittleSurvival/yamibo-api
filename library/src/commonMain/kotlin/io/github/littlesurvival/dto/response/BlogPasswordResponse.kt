package io.github.littlesurvival.dto.response

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class BlogPasswordResponse(
    val operation: String,
    @SerialName("blogid") val blogId: BlogId,
    @Serializable(with = RequiredPermissionFlag::class)
    val unlocked: Boolean,
)

/** Only a password challenge from blog detail warrants prompting the reader. */
val YamiboResult.ApiFailure.requiresBlogPassword: Boolean
    get() = statusCode == 403 && code == "resource_private" &&
        (details as? JsonObject)?.get("password_required") == JsonPrimitive(true)
