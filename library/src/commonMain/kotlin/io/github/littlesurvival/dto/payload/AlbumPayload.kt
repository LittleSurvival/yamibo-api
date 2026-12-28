package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.AlbumPhotoDestination
import io.github.littlesurvival.dto.model.AlbumPrivacy
import io.github.littlesurvival.dto.value.AlbumCategoryId
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.FormHash

/** Creation has no implicit audience. Selected readers and password access need their own values. */
class CreateAlbumPayload(
    val formHash: FormHash,
    val name: String,
    val privacy: AlbumPrivacy,
    val description: String? = null,
    val categoryId: AlbumCategoryId? = null,
    targetNames: List<String>? = null,
    internal val password: String? = null,
) {
    internal val targetNamesField = validateAlbumPrivacy(privacy, targetNames?.toList(), password)

    init {
        require(formHash.value.isNotBlank())
        validateAlbumName(name)
        require(categoryId == null || categoryId.value <= 65535)
        require(privacy != AlbumPrivacy.Selected || targetNames != null)
        require(privacy != AlbumPrivacy.Password || password != null)
    }
}

/**
 * Null preserves a field. Pass an empty description to clear it. Changing a password or reader
 * list alone keeps the current mode, so a concurrent mode change can be rejected by the server.
 */
class UpdateAlbumPayload(
    val formHash: FormHash,
    val name: String? = null,
    val description: String? = null,
    val categoryId: AlbumCategoryId? = null,
    val privacy: AlbumPrivacy? = null,
    targetNames: List<String>? = null,
    internal val password: String? = null,
) {
    internal val targetNamesField = validateAlbumPrivacy(privacy, targetNames?.toList(), password)

    init {
        require(formHash.value.isNotBlank())
        require(name != null || description != null || categoryId != null ||
            privacy != null || targetNames != null || password != null)
        name?.let(::validateAlbumName)
        require(categoryId == null || categoryId.value <= 65535)
    }
}

data class DeleteAlbumPayload(
    val formHash: FormHash,
    val destination: AlbumPhotoDestination,
    val allowVisibilityChange: Boolean = false,
) {
    init {
        require(formHash.value.isNotBlank())
        require(!allowVisibilityChange || destination is AlbumPhotoDestination.MoveTo)
    }
}

/** Supply an empty title to clear it. PHP may put the photo back in moderation. */
class UpdateAlbumPhotoPayload(val formHash: FormHash, val title: String) {
    init {
        require(formHash.value.isNotBlank())
        require('\u0000' !in title)
    }
}

data class SetAlbumCoverPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}

data class MoveAlbumPhotoPayload(
    val formHash: FormHash,
    val newAlbumId: AlbumId,
    val allowVisibilityChange: Boolean = false,
) {
    init {
        require(formHash.value.isNotBlank())
        require(newAlbumId.value <= 16_777_215)
    }
}

data class DeleteAlbumPhotoPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}

/** Native length checks run after escaping and filtering. A name of "0" isn't a valid named album. */
internal fun validateAlbumName(name: String) {
    require(name.isNotBlank() && name.trim() != "0")
    require(name.none { it.code < 32 || it.code == 127 })
}

/** Capture the validated audience before a caller can mutate their list. */
private fun validateAlbumPrivacy(privacy: AlbumPrivacy?, targetNames: List<String>?, password: String?): String? {
    if (targetNames != null) {
        require(privacy == null || privacy == AlbumPrivacy.Selected)
        require(targetNames.isNotEmpty() && targetNames.all { name ->
            name.isNotEmpty() && name.none { it.isWhitespace() || it == ',' || it.isISOControl() }
        })
    }
    if (password != null) {
        require(privacy == null || privacy == AlbumPrivacy.Password)
        require(targetNames == null)
        require(password.isValidSpacePassword() && password != "0" && password.trim(' ') == password)
        require(password.none { it.code < 32 || it.code == 127 || it in "<>\"&" })
    }
    return targetNames?.joinToString(" ")
}
