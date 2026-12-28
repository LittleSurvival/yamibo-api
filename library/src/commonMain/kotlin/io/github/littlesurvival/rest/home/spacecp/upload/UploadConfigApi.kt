package io.github.littlesurvival.rest.home.spacecp.upload

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.response.UploadConfigResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route

/** Both upload tools expose the same config. Only swfupload accepts the multipart POST. */
class UploadConfigApi internal constructor(private val transport: RestTransport) {
    suspend fun get(): YamiboResult<UploadConfigResponse> =
        transport.get(route("home", "mod" to "spacecp", "ac" to "upload"), UploadConfigResponse.serializer())
}
