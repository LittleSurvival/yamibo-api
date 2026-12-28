package io.github.littlesurvival.rest.forum.post.albumphoto

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.page.AlbumPhotoPage
import io.github.littlesurvival.dto.query.AlbumPhotosQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.albumPage
import io.github.littlesurvival.rest.matchesAlbum
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Here aid is an album ID. The returned picture IDs cannot be bound as forum attachments. */
class AlbumPhotoApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "post", "action" to "albumphoto")

    suspend fun get(query: AlbumPhotosQuery): YamiboResult<AlbumPhotoPage> =
        transport.get(endpoint, AlbumPhotoPage.serializer(), Parameters.build {
            append("aid", query.albumId.value.toString())
            albumPage(query.page, query.perPage)
        }).flatMapSuccess { page ->
            if (page.album.albumId == query.albumId && page.photos.matchesAlbum(query.albumId)) {
                YamiboResult.Success(page)
            } else {
                YamiboResult.Failure("Unexpected album picker target")
            }
        }
}
