package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AlbumId
import io.github.littlesurvival.dto.value.ArticleId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** List filters. The native write endpoint also accepts portal articles. */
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
    /** Valid for native add and delete-by-target. Unknown response types stay read-only. */
    @Serializable
    sealed interface Writable : FavoriteTarget

    @Serializable data class Thread(val id: ThreadId) : Writable
    @Serializable data class Forum(val id: ForumId) : Writable
    @Serializable data class Group(val id: ForumId) : Writable
    @Serializable data class Blog(val id: BlogId) : Writable
    @Serializable data class Album(val id: AlbumId) : Writable
    @Serializable data class Article(val id: ArticleId) : Writable
    @Serializable data class Other(val typeName: String, val id: Int) : FavoriteTarget
}
