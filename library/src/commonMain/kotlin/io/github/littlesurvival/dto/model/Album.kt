package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.AlbumPictureId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class AlbumPrivacy(val value: Int) {
    Public(0), Friends(1), Selected(2), Private(3), Password(4)
}

@Serializable
data class AlbumCategory(
    @SerialName("catid") val categoryId: AlbumCategoryId,
    @SerialName("upid") val parentId: AlbumCategoryId,
    @SerialName("catname") val name: String,
)

/** Unlimited accounts have null limits and balances. Zero remaining bytes means exhausted. */
@Serializable
data class AlbumSpaceQuota(
    @SerialName("used_bytes") val usedBytes: Long,
    @SerialName("limit_bytes") val limitBytes: Long?,
    @SerialName("remaining_bytes") val remainingBytes: Long?,
)

/** The forum picker only supplies the first three fields. Only the edit form includes privacy details. */
@Serializable
data class AlbumSummary(
    @SerialName("albumid") val albumId: AlbumId,
    @SerialName("albumname") val name: String,
    @SerialName("picnum") val pictureCount: Int,
    @SerialName("depict") val description: String? = null,
    @SerialName("catid") val categoryId: AlbumCategoryId? = null,
    val friend: Int? = null,
    /** Zero means there is no verified cover. */
    @SerialName("cover_picid") val coverPictureId: AlbumPictureId? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("updatetime") val timeUpdate: TimeInfo? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("has_password") val hasPassword: Boolean? = null,
    /** Null also covers an allowlist with missing accounts. Never use it as a replacement list. */
    @SerialName("target_names") val targetNames: String? = null,
) {
    val privacy: AlbumPrivacy? get() = AlbumPrivacy.entries.firstOrNull { it.value == friend }
    override fun toString(): String = "AlbumSummary(albumId=$albumId, pictureCount=$pictureCount)"
}

/** Pending and forum-backed photos have empty URLs. Only the owner endpoints return action flags. */
@Serializable
data class AlbumPhoto(
    @SerialName("picid") val pictureId: AlbumPictureId,
    @SerialName("albumid") val albumId: AlbumId,
    val title: String,
    val filename: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
    val size: Long? = null,
    val status: Int? = null,
    val url: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_edit") val canEdit: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_move") val canMove: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_set_cover") val canSetCover: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_delete") val canDelete: Boolean? = null,
) {
    override fun toString(): String = "AlbumPhoto(pictureId=$pictureId, albumId=$albumId, status=$status)"
}
