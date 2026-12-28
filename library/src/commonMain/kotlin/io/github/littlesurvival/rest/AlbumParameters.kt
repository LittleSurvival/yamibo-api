package io.github.littlesurvival.rest

import io.github.littlesurvival.dto.model.AlbumPhoto
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.ktor.http.ParametersBuilder

internal fun ParametersBuilder.albumPage(page: Int, perPage: Int?) {
    append("page", page.toString())
    perPage?.let { append("per_page", it.toString()) }
}

/** A picid lookup must yield exactly its own row. An empty album page is valid. */
internal fun List<AlbumPhoto>.matchesAlbum(albumId: AlbumId, pictureId: AlbumPictureId? = null): Boolean =
    all { it.albumId == albumId && it.pictureId.value > 0 } &&
        (pictureId == null || singleOrNull()?.pictureId == pictureId)
