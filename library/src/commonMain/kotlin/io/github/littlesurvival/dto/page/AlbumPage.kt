package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.AlbumPhoto
import io.github.littlesurvival.dto.model.AlbumSummary
import io.github.littlesurvival.dto.model.ListPagination
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlbumListPage(
    @SerialName("default_album") val defaultAlbum: AlbumSummary,
    val albums: List<AlbumSummary>,
    val pagination: ListPagination,
)

@Serializable
data class AlbumPhotoPage(
    val album: AlbumSummary,
    val photos: List<AlbumPhoto>,
    val pagination: ListPagination,
)
