package io.github.littlesurvival.rest.home.spacecp.swfupload

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.model.RestViewer
import io.github.littlesurvival.rest.route
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/** Reads native upload configuration and creates a Discuz album image. */
class AlbumUploadApi internal constructor(private val transport: RestTransport) {
    private val upload = route("home", "mod" to "spacecp", "ac" to "swfupload")

    suspend fun get(): YamiboResult<AlbumUploadConfigResponse> =
        transport.get(upload, AlbumUploadConfigResponse.serializer())

    suspend fun post(request: AlbumUploadRequest): YamiboResult<AlbumUploadResponse> =
        transport.postMultipart(
            upload,
            AlbumUploadResponse.serializer(),
            MultiPartFormDataContent(formData {
                append("formhash", request.formHash.value)
                request.albumId?.let { append("albumid", it.value.toString()) }
                request.title?.let { append("title", it) }
                request.categoryId?.let { append("catid", it.value.toString()) }
                append(
                    "Filedata",
                    request.file.bytes,
                    Headers.build {
                        append(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                        append(HttpHeaders.ContentDisposition, "filename=\"${request.file.filename}\"")
                    },
                )
            }),
        )
}

/** The client sends one file. Discuz validates its contents, size, and permissions. */
class AlbumUploadFile(val filename: String, bytes: ByteArray) {
    init {
        require(filename.isNotBlank() && filename != "." && filename != "..") { "A filename is required" }
        require(filename.none { it.isISOControl() || it == '/' || it == '\\' || it == '"' }) {
            "Filename must be a single name without control characters or quotes"
        }
        require(bytes.isNotEmpty()) { "The image is empty" }
    }

    internal val bytes = bytes.copyOf()
}

class AlbumUploadRequest(
    val formHash: FormHash,
    val file: AlbumUploadFile,
    val albumId: AlbumId? = null,
    val title: String? = null,
    val categoryId: AlbumCategoryId? = null,
) {
    init { require(formHash.value.isNotBlank()) }
}

@Serializable
@JvmInline
value class AlbumId(val value: Int) {
    init { require(value >= 0) }
}

@JvmInline
value class AlbumCategoryId(val value: Int) {
    init { require(value >= 0) }
}

@Serializable
@JvmInline
value class AlbumPictureId(val value: Int)

@Serializable
data class AlbumUploadConfigResponse(
    val ac: String,
    val viewer: RestViewer,
    val data: AlbumUploadConfig,
)

@Serializable
data class AlbumUploadConfig(
    val enabled: Boolean,
    @SerialName("image_extensions") val imageExtensions: String,
    /** Discuz's per-image limit in bytes. Zero means this group has no per-image limit. */
    @SerialName("max_image_size") val maxImageSize: Long,
    @SerialName("upload_field") val uploadField: String,
    val albums: List<UploadAlbum>,
)

@Serializable
data class UploadAlbum(
    @SerialName("albumid") val albumId: AlbumId,
    @SerialName("albumname") val name: String,
    val friend: Int,
    @SerialName("picnum") val pictureCount: Int,
)

@Serializable
data class AlbumUploadResponse(
    val operation: String,
    @SerialName("picid") val pictureId: AlbumPictureId,
    @SerialName("albumid") val albumId: AlbumId,
    val url: String,
    val filename: String,
    val size: Long,
)
