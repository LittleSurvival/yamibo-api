package io.github.littlesurvival.rest.home.space.album

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.page.AlbumListPage
import io.github.littlesurvival.dto.page.AlbumPhotoPage
import io.github.littlesurvival.dto.query.AlbumListQuery
import io.github.littlesurvival.dto.query.AlbumPhotoQuery
import io.github.littlesurvival.dto.query.AlbumPhotosQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.albumPage
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.matchesAlbum
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** All queries use the current account. No user ID is accepted. */
class AlbumApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "space", "do" to "album", "view" to "me")

    suspend fun get(query: AlbumListQuery = AlbumListQuery()): YamiboResult<AlbumListPage> =
        transport.get(endpoint, AlbumListPage.serializer(), Parameters.build {
            albumPage(query.page, query.perPage)
        })

    suspend fun get(query: AlbumPhotosQuery): YamiboResult<AlbumPhotoPage> =
        transport.get(endpoint, AlbumPhotoPage.serializer(), Parameters.build {
            // Only the owner list's id parameter uses -1 for the default album.
            append("id", if (query.albumId.value == 0) "-1" else query.albumId.value.toString())
            albumPage(query.page, query.perPage)
        }).flatMapSuccess { page ->
            if (page.album.albumId == query.albumId && page.photos.matchesAlbum(query.albumId)) {
                YamiboResult.Success(page)
            } else {
                YamiboResult.Failure("Unexpected album target")
            }
        }

    suspend fun get(query: AlbumPhotoQuery): YamiboResult<AlbumPhotoPage> =
        transport.get(endpoint, AlbumPhotoPage.serializer(), Parameters.build {
            id("picid", query.pictureId.value)
        }).flatMapSuccess { page ->
            if (page.photos.matchesAlbum(page.album.albumId, query.pictureId)) {
                YamiboResult.Success(page)
            } else {
                YamiboResult.Failure("Unexpected photo target")
            }
        }
}
