package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AlbumPictureId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.ShareId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Only these targets support new comments and replies. Management is limited to blog comments. */
@Serializable
sealed interface SpaceCommentTarget {
    @Serializable @SerialName("blogid") data class Blog(val id: BlogId) : SpaceCommentTarget
    @Serializable @SerialName("picid") data class Photo(val id: AlbumPictureId) : SpaceCommentTarget
    @Serializable @SerialName("sid") data class Share(val id: ShareId) : SpaceCommentTarget

    /** For a reply, select your own wall. Discuz delivers it to the original visitor's wall. */
    @Serializable @SerialName("uid") data class Wall(val id: UserId) : SpaceCommentTarget
}
