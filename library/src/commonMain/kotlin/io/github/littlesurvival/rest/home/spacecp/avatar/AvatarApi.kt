package io.github.littlesurvival.rest.home.spacecp.avatar

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.AvatarUploadPayload
import io.github.littlesurvival.dto.payload.DeleteAvatarPayload
import io.github.littlesurvival.dto.response.AvatarFormResponse
import io.github.littlesurvival.dto.response.AvatarWriteResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.uploadMultipart
import io.ktor.http.Parameters

/** Only Discuz contacts UCenter. A 503 can mean an uncertain outcome and must not trigger a replay. */
class AvatarApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "avatar")

    suspend fun get(): YamiboResult<AvatarFormResponse> =
        transport.get(endpoint, AvatarFormResponse.serializer())

    /** Replace the current member's avatar using the whole image or all four crop fields. */
    suspend fun post(payload: AvatarUploadPayload): YamiboResult<AvatarWriteResponse> =
        transport.postMultipart(endpoint, AvatarWriteResponse.serializer(),
            uploadMultipart(payload.file, payload.formHash) {
                payload.crop?.let {
                    append("crop_x", it.x.toString())
                    append("crop_y", it.y.toString())
                    append("crop_width", it.width.toString())
                    append("crop_height", it.height.toString())
                }
            }).confirmed("replace", 1)

    suspend fun delete(payload: DeleteAvatarPayload): YamiboResult<AvatarWriteResponse> =
        transport.post(endpoint, AvatarWriteResponse.serializer(), Parameters.Empty, Parameters.build {
            append("formhash", payload.formHash.value)
            append("delete", "1")
        }).confirmed("delete", 0)

    private fun YamiboResult<AvatarWriteResponse>.confirmed(operation: String, status: Int) =
        flatMapSuccess { result ->
            if (result.operation == operation && result.avatarStatus == status && result.uid.value > 0) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Avatar change not confirmed. Refresh the avatar before resubmitting.")
            }
        }
}
