package io.github.littlesurvival.rest.home.spacecp.swfupload

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.UploadPayload
import io.github.littlesurvival.dto.response.UploadConfigResponse
import io.github.littlesurvival.dto.response.UploadResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

/** Reads native upload configuration and creates a Discuz album image. */
class AlbumUploadApi internal constructor(private val transport: RestTransport) {
    private val upload = route("home", "mod" to "spacecp", "ac" to "swfupload")

    suspend fun get(): YamiboResult<UploadConfigResponse> =
        transport.get(upload, UploadConfigResponse.serializer())

    suspend fun post(payload: UploadPayload): YamiboResult<UploadResponse> =
        transport.postMultipart(
            upload,
            UploadResponse.serializer(),
            MultiPartFormDataContent(formData {
                append("formhash", payload.formHash.value)
                payload.albumId?.let { append("albumid", it.value.toString()) }
                payload.title?.let { append("title", it) }
                payload.categoryId?.let { append("catid", it.value.toString()) }
                append(
                    "Filedata",
                    payload.file.bytes,
                    Headers.build {
                        append(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                        append(HttpHeaders.ContentDisposition, "filename=\"${payload.file.filename}\"")
                    },
                )
            }),
        )
}
