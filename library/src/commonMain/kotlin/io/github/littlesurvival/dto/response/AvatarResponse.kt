package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Preserve each URL and its cache parameters. UCenter may serve the images from a different host. */
@Serializable
data class AvatarUrls(val big: String, val middle: String, val small: String) {
    override fun toString(): String = "AvatarUrls(****)"
}

@Serializable
data class AvatarFormResponse(
    val uid: UserId,
    @SerialName("avatarstatus") val avatarStatus: Int,
    @SerialName("avatar_url") val avatarUrl: String,
    val avatars: AvatarUrls,
    @SerialName("formhash") val formHash: FormHash,
    @SerialName("upload_field") val uploadField: String,
    val formats: List<String>,
    @SerialName("max_upload_size") val maxUploadSize: Long,
    @SerialName("max_pixels") val maxPixels: Long,
) {
    override fun toString(): String = "AvatarFormResponse(uid=$uid, avatarStatus=$avatarStatus)"
}

@Serializable
data class AvatarWriteResponse(
    val operation: String,
    val uid: UserId,
    @SerialName("avatarstatus") val avatarStatus: Int,
    @SerialName("avatar_url") val avatarUrl: String,
    val avatars: AvatarUrls,
) {
    override fun toString(): String = "AvatarWriteResponse(operation=$operation, uid=$uid, avatarStatus=$avatarStatus)"
}
