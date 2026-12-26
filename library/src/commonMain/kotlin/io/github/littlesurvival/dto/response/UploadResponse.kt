package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UploadConfigResponse(
    val ac: String,
    val viewer: Viewer,
    @SerialName("data") val config: AlbumUploadConfig,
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
data class UploadResponse(
    val operation: String,
    @SerialName("picid") val pictureId: AlbumPictureId,
    @SerialName("albumid") val albumId: AlbumId,
    val url: String,
    val filename: String,
    val size: Long,
)
