package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.page.Blog
import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FavoriteType(internal val value: String) {
    @SerialName("thread") Thread("thread"),
    @SerialName("forum") Forum("forum"),
    @SerialName("group") Group("group"),
    @SerialName("blog") Blog("blog"),
    @SerialName("album") Album("album"),
}

@Serializable
sealed interface FavoriteTarget {
    /** Native add operations supported by the SDK. */
    @Serializable
    sealed interface Writable : FavoriteTarget

    @Serializable data class Thread(val id: ThreadId) : Writable
    @Serializable data class Forum(val id: ForumId) : Writable
    @Serializable data class Group(val id: ForumId) : FavoriteTarget
    @Serializable data class Blog(val id: BlogId) : FavoriteTarget
    @Serializable data class Album(val id: AlbumId) : FavoriteTarget
    @Serializable data class Other(val typeName: String, val id: Long) : FavoriteTarget
}
