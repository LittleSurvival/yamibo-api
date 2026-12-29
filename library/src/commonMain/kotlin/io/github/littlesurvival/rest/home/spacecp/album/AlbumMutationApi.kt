package io.github.littlesurvival.rest.home.spacecp.album

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.model.AlbumPhotoDestination
import io.github.littlesurvival.dto.model.AlbumPrivacy
import io.github.littlesurvival.dto.model.wireValue
import io.github.littlesurvival.dto.payload.CreateAlbumPayload
import io.github.littlesurvival.dto.payload.DeleteAlbumPayload
import io.github.littlesurvival.dto.payload.DeleteAlbumPhotoPayload
import io.github.littlesurvival.dto.payload.MoveAlbumPhotoPayload
import io.github.littlesurvival.dto.payload.SetAlbumCoverPayload
import io.github.littlesurvival.dto.payload.UpdateAlbumPayload
import io.github.littlesurvival.dto.payload.UpdateAlbumPhotoPayload
import io.github.littlesurvival.dto.query.AlbumPhotosQuery
import io.github.littlesurvival.dto.query.DeleteAlbumQuery
import io.github.littlesurvival.dto.query.EditAlbumPhotoQuery
import io.github.littlesurvival.dto.query.EditAlbumQuery
import io.github.littlesurvival.dto.response.AlbumDeleteResponse
import io.github.littlesurvival.dto.response.AlbumFormResponse
import io.github.littlesurvival.dto.response.AlbumPhotoFormResponse
import io.github.littlesurvival.dto.response.AlbumPhotoWriteResponse
import io.github.littlesurvival.dto.response.AlbumWriteResponse
import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.albumPage
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.matchesAlbum
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

/** Native album management always binds the operation and source IDs in the URL. */
class AlbumMutationApi internal constructor(private val transport: RestTransport) {
    private fun endpoint(operation: String) = route("home", "mod" to "spacecp", "ac" to "album", "op" to operation)

    /** Load the empty creation form and current category requirements. */
    suspend fun get(): YamiboResult<AlbumFormResponse> = albumForm(null)

    suspend fun get(query: EditAlbumQuery): YamiboResult<AlbumFormResponse> = albumForm(query.albumId)

    suspend fun get(query: AlbumPhotosQuery): YamiboResult<AlbumPhotoFormResponse> =
        photoForm(query.albumId, null) { albumPage(query.page, query.perPage) }

    suspend fun get(query: EditAlbumPhotoQuery): YamiboResult<AlbumPhotoFormResponse> =
        photoForm(query.albumId, query.pictureId) {}

    suspend fun post(payload: CreateAlbumPayload): YamiboResult<AlbumWriteResponse> =
        transport.post(endpoint("add"), AlbumWriteResponse.serializer(), Parameters.Empty,
            form(payload.formHash, "albumsubmit") {
                settings(payload.name, payload.description, payload.categoryId, payload.privacy, payload.targetNamesField, payload.password)
            }).flatMapSuccess { result ->
                if (result.operation == "add" && result.albumId.value > 0) YamiboResult.Success(result)
                else YamiboResult.Failure("Unexpected new album result. Refresh the albums.")
            }

    suspend fun post(query: EditAlbumQuery, payload: UpdateAlbumPayload): YamiboResult<AlbumWriteResponse> =
        transport.post(endpoint("edit"), AlbumWriteResponse.serializer(), source(query.albumId),
            form(payload.formHash, "editsubmit") {
                settings(payload.name, payload.description, payload.categoryId, payload.privacy, payload.targetNamesField, payload.password)
            }).flatMapSuccess { result ->
                if (result.operation == "edit" && result.albumId == query.albumId) YamiboResult.Success(result)
                else YamiboResult.Failure("Unexpected album update result. Refresh the albums.")
            }

    /** Only DeletePhotos removes the files. A visibility conflict is returned for the caller to review. */
    suspend fun delete(query: DeleteAlbumQuery, payload: DeleteAlbumPayload): YamiboResult<AlbumDeleteResponse> {
        val destination = payload.destination
        require(destination !is AlbumPhotoDestination.MoveTo || destination.albumId != query.albumId)
        return transport.post(endpoint("delete"), AlbumDeleteResponse.serializer(), source(query.albumId),
            form(payload.formHash, "deletesubmit") {
                append("moveto", destination.wireValue.toString())
                if (payload.allowVisibilityChange) append("allow_visibility_change", "1")
            }).flatMapSuccess { result ->
                if (result.operation == "delete" && result.albumId == query.albumId &&
                    result.destination == destination && result.photoCount >= 0) {
                    YamiboResult.Success(result)
                } else {
                    YamiboResult.Failure("Unexpected album deletion result. Refresh the albums.")
                }
            }
    }

    suspend fun post(query: EditAlbumPhotoQuery, payload: UpdateAlbumPhotoPayload): YamiboResult<AlbumPhotoWriteResponse> =
        photoChange(query, payload.formHash, "update") { append("title", payload.title) }

    suspend fun setCover(query: EditAlbumPhotoQuery, payload: SetAlbumCoverPayload): YamiboResult<AlbumPhotoWriteResponse> {
        require(query.albumId.value > 0)
        return photoChange(query, payload.formHash, null)
    }

    suspend fun move(query: EditAlbumPhotoQuery, payload: MoveAlbumPhotoPayload): YamiboResult<AlbumPhotoWriteResponse> {
        require(query.albumId != payload.newAlbumId)
        return photoChange(query, payload.formHash, "move", payload.newAlbumId) {
            if (payload.allowVisibilityChange) append("allow_visibility_change", "1")
        }
    }

    suspend fun delete(query: EditAlbumPhotoQuery, payload: DeleteAlbumPhotoPayload): YamiboResult<AlbumPhotoWriteResponse> =
        photoChange(query, payload.formHash, "delete")

    private suspend fun albumForm(albumId: AlbumId?): YamiboResult<AlbumFormResponse> {
        val op = if (albumId == null) "add" else "edit"
        val query = if (albumId == null) Parameters.Empty else source(albumId)
        return transport.get(endpoint(op), AlbumFormResponse.serializer(), query).flatMapSuccess { form ->
            if (form.operation == op && form.album?.albumId == albumId && form.formHash.value.isNotBlank()) {
                YamiboResult.Success(form)
            } else {
                YamiboResult.Failure("Unexpected album form target")
            }
        }
    }

    private suspend fun photoForm(
        albumId: AlbumId,
        pictureId: AlbumPictureId?,
        paging: ParametersBuilder.() -> Unit,
    ): YamiboResult<AlbumPhotoFormResponse> =
        transport.get(endpoint("editpic"), AlbumPhotoFormResponse.serializer(), Parameters.build {
            append("albumid", albumId.value.toString())
            id("picid", pictureId?.value)
            paging()
        }).flatMapSuccess { form ->
            if (form.operation == "editpic" && form.album.albumId == albumId && form.formHash.value.isNotBlank() &&
                form.photos.matchesAlbum(albumId, pictureId)) {
                YamiboResult.Success(form)
            } else {
                YamiboResult.Failure("Unexpected album photo form target")
            }
        }

    private suspend fun photoChange(
        query: EditAlbumPhotoQuery,
        formHash: FormHash,
        subOperation: String?,
        destination: AlbumId? = null,
        fields: ParametersBuilder.() -> Unit = {},
    ): YamiboResult<AlbumPhotoWriteResponse> {
        val op = if (subOperation == null) "setpic" else "editpic"
        val target = Parameters.build {
            append("albumid", query.albumId.value.toString())
            id("picid", query.pictureId.value)
            subOperation?.let { append("subop", it) }
        }
        val body = form(formHash, "editpicsubmit") {
            destination?.let { append("newalbumid", it.value.toString()) }
            fields()
        }
        return transport.post(endpoint(op), AlbumPhotoWriteResponse.serializer(), target, body).flatMapSuccess { result ->
            if (result.operation == op && result.subOperation == subOperation && result.albumId == query.albumId &&
                result.pictureId == query.pictureId && result.newAlbumId == destination) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Unexpected photo operation or target. Refresh the album.")
            }
        }
    }

    private fun source(albumId: AlbumId) = Parameters.build { id("albumid", albumId.value) }

    private fun form(hash: FormHash, submit: String, fields: ParametersBuilder.() -> Unit) = signedForm(hash) {
        append(submit, "1")
        fields()
    }

    private fun ParametersBuilder.settings(
        name: String?,
        description: String?,
        categoryId: AlbumCategoryId?,
        privacy: AlbumPrivacy?,
        targetNames: String?,
        password: String?,
    ) {
        name?.let { append("albumname", it) }
        description?.let { append("depict", it) }
        categoryId?.let { append("catid", it.value.toString()) }
        privacy?.let { append("friend", it.value.toString()) }
        targetNames?.let { append("target_names", it) }
        password?.let { append("password", it) }
    }
}
