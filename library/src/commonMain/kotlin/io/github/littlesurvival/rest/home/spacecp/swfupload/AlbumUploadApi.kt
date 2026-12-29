package io.github.littlesurvival.rest.home.spacecp.swfupload

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.UploadPayload
import io.github.littlesurvival.dto.response.UploadConfigResponse
import io.github.littlesurvival.dto.response.UploadResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.uploadMultipart

/** Reads native upload configuration and creates a Discuz album image. */
class AlbumUploadApi internal constructor(private val transport: RestTransport) {
    private val upload = route("home", "mod" to "spacecp", "ac" to "swfupload")

    suspend fun get(): YamiboResult<UploadConfigResponse> =
        transport.get(upload, UploadConfigResponse.serializer())

    suspend fun post(payload: UploadPayload): YamiboResult<UploadResponse> =
        transport.postMultipart(
            upload,
            UploadResponse.serializer(),
            uploadMultipart(payload.file, payload.formHash) {
                payload.albumId?.let { append("albumid", it.value.toString()) }
                payload.newAlbumName?.let { append("albumid", "new:$it") }
                payload.title?.let { append("title", it) }
                payload.categoryId?.let { append("catid", it.value.toString()) }
            },
        )
}
