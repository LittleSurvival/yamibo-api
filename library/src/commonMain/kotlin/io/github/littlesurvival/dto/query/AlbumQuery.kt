package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId

/** The default album is returned separately from these pages of named albums. */
data class AlbumListQuery(val page: Int = 1, val perPage: Int? = null) {
    init { validateAlbumPage(page, perPage) }
}

/** AlbumId(0) always means the current account's default album, including for the forum picker. */
data class AlbumPhotosQuery(val albumId: AlbumId, val page: Int = 1, val perPage: Int? = null) {
    init {
        require(albumId.value <= 16_777_215)
        validateAlbumPage(page, perPage)
    }
}

/** A single-photo lookup has no album filter or pagination. */
data class AlbumPhotoQuery(val pictureId: AlbumPictureId) {
    init { require(pictureId.value in 1..16_777_215) }
}

data class EditAlbumQuery(val albumId: AlbumId) {
    init { require(albumId.value in 1..16_777_215) }
}

data class DeleteAlbumQuery(val albumId: AlbumId) {
    init { require(albumId.value in 1..16_777_215) }
}

/** A photo operation must identify both the source album and its single photo. */
data class EditAlbumPhotoQuery(val albumId: AlbumId, val pictureId: AlbumPictureId) {
    init {
        require(albumId.value <= 16_777_215)
        require(pictureId.value in 1..16_777_215)
    }
}

private fun validateAlbumPage(page: Int, perPage: Int?) {
    require(page in 1..16_777_215)
    require(perPage == null || perPage in 1..50)
}
