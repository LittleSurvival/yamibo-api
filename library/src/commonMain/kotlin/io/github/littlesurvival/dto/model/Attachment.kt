package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Attachment(
    val aid: AttachmentId,
    @SerialName("uid") val ownerId: UserId? = null,
    val filename: String,
    @SerialName("filesize") val fileSize: Long,
    @SerialName("filesize_text") val fileSizeText: String? = null,
    @SerialName("ext") val extension: String? = null,
    val description: String,
    val timeUpload: TimeInfo,
    val downloads: Int,
    @SerialName("is_image") val isImage: Boolean,
    val width: Int? = null,
    @SerialName("readperm") val readPermission: Int? = null,
    val price: Int? = null,
    @SerialName("payed") val paid: Boolean? = null,
    val remote: Boolean? = null,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_download") val canDownload: Boolean,
    @SerialName("download_url") val downloadUrl: String,
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
    @SerialName("api_download_url") val apiDownloadUrl: String,
    @SerialName("api_source_url") val apiSourceUrl: String,
    @SerialName("api_thumbnail_url") val apiThumbnailUrl: String,
)
