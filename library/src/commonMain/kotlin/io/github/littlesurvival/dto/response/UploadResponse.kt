package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.AlbumCategory
import io.github.littlesurvival.dto.model.AlbumSpaceQuota
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UploadConfigResponse(
    val ac: String,
    val viewer: Viewer,
    @SerialName("data") val config: AlbumUploadConfig,
) {
    override fun toString(): String = "UploadConfigResponse(ac=$ac, enabled=${config.enabled})"
}

@Serializable
data class AlbumUploadConfig(
    @Serializable(with = RequiredPermissionFlag::class)
    val enabled: Boolean,
    @SerialName("image_extensions") val imageExtensions: String,
    /** Discuz's per-image limit in bytes. Zero means this group has no per-image limit. */
    @SerialName("max_image_size") val maxImageSize: Long,
    @SerialName("upload_field") val uploadField: String,
    val albums: List<UploadAlbum>,
    @SerialName("formhash") val formHash: FormHash? = null,
    @SerialName("space_quota") val spaceQuota: AlbumSpaceQuota? = null,
    val categories: List<AlbumCategory>? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("category_required") val categoryRequired: Boolean? = null,
)

@Serializable
data class UploadAlbum(
    @SerialName("albumid") val albumId: AlbumId,
    @SerialName("albumname") val name: String,
    val friend: Int,
    @SerialName("picnum") val pictureCount: Int,
) {
    override fun toString(): String = "UploadAlbum(albumId=$albumId, pictureCount=$pictureCount)"
}

@Serializable
data class UploadResponse(
    val operation: String,
    @SerialName("picid") val pictureId: AlbumPictureId,
    @SerialName("albumid") val albumId: AlbumId,
    val url: String,
    val filename: String,
    val size: Long,
    /** A pending photo has an empty URL. Older plugins omit the status entirely. */
    val status: Int? = null,
) {
    override fun toString(): String = "UploadResponse(pictureId=$pictureId, albumId=$albumId, status=$status)"
}
