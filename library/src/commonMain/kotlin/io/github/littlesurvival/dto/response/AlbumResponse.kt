package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.AlbumCategory
import io.github.littlesurvival.dto.model.AlbumPhoto
import io.github.littlesurvival.dto.model.AlbumPhotoDestination
import io.github.littlesurvival.dto.model.AlbumSummary
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlbumFormResponse(
    @SerialName("op") val operation: String,
    @SerialName("formhash") val formHash: FormHash,
    val album: AlbumSummary?,
    val categories: List<AlbumCategory>,
    @Serializable(with = PermissionFlag::class)
    @SerialName("category_required") val categoryRequired: Boolean? = null,
)

@Serializable
data class AlbumPhotoFormResponse(
    @SerialName("op") val operation: String,
    @SerialName("formhash") val formHash: FormHash,
    val album: AlbumSummary,
    val photos: List<AlbumPhoto>,
    val pagination: ListPagination,
)

@Serializable
data class AlbumWriteResponse(
    val operation: String,
    @SerialName("albumid") val albumId: AlbumId,
    /** An add may reuse an existing album. An edit omits this field. */
    @Serializable(with = PermissionFlag::class) val created: Boolean? = null,
)

@Serializable
data class AlbumDeleteResponse(
    val operation: String,
    @SerialName("albumid") val albumId: AlbumId,
    @SerialName("moveto") val destination: AlbumPhotoDestination,
    @SerialName("photo_count") val photoCount: Int,
)

@Serializable
data class AlbumPhotoWriteResponse(
    val operation: String,
    @SerialName("albumid") val albumId: AlbumId,
    @SerialName("picid") val pictureId: AlbumPictureId,
    val status: Int,
    @SerialName("subop") val subOperation: String? = null,
    val title: String? = null,
    @SerialName("newalbumid") val newAlbumId: AlbumId? = null,
) {
    override fun toString(): String =
        "AlbumPhotoWriteResponse(operation=$operation, albumId=$albumId, pictureId=$pictureId, status=$status)"
}
